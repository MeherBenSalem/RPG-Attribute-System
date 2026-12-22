package tn.nightbeam.ras;

import com.google.gson.JsonObject;
import java.nio.file.*;
import java.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.*;
import tn.nightbeam.ras.config.*;
import tn.nightbeam.ras.network.PlayerVariables;
import tn.nightbeam.ras.platform.Services;
import tn.nightbeam.ras.procedures.*;
import tn.nightbeam.ras.util.LevelRequirements;

/** Actual gameplay/config source with minimal Minecraft/platform test doubles.
 * This is a regression harness, not in-game or loader/event integration evidence. */
public final class GameplayRegressionTest {
    private static int checks;
    public static void main(String[] args) throws Exception {
        Path directory=Files.createTempDirectory("ras-gameplay-test-");
        Services.CONFIG.directory=directory;
        try {
            testFreshAndImportedConfigs(directory);
            testKillAndSharing(directory);
            testMigrationDeathAndFiniteAmounts();
            testServerAllocationGuard(args[0]);
            testAtomicCommit();
            testMoreThanFifteenAttributes();
            testLevelRequirementsSwitch();
            testHighLevelCurveIsCachedAndBlockBreaksStayCheap();
            System.out.println("PASS GameplayRegressionTest: " + checks + " assertions (actual config/gameplay source, test doubles)");
        } finally {
            try (var paths=Files.walk(directory)) { for(Path p:paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(p); }
        }
    }
    private static void testFreshAndImportedConfigs(Path directory) throws Exception {
        ConfigInitializer.init();
        String fresh=Files.readString(directory.resolve("ras/mob_xp.json"));
        check(!MobXpRules.parse(fresh).rules().enabled(), "fresh extension disabled");
        check(Services.CONFIG.getStringArray("ras","stats_display","totals").stream().anyMatch(s->s.contains("Total Attack Speed Bonus")), "fresh attribute3 label corrected");
        Path settings=directory.resolve("ras/settings.json");
        String importedSettings="{\"strict_config_mode\":true,\"use_vanilla_xp\":false,\"custom\":{\"keep\":7}}";
        String importedDrop="{\"default_vp_rates\":2.5,\"bosses_list\":[\"pack:dragon\"],\"min_drop_rate\":42,\"max_drop_rate\":55,\"dimensions_drop_rates\":[\"pack:moon/3\"],\"custom\":\"keep\"}";
        String importedStats="{\"totals\":[\"[label]My Mana[labelEnd][ids]3[idsEnd][mode]bonus[modeEnd]\"],\"gui_shadow_color\":\"#123456\",\"custom\":42}";
        String importedMob="{\"schema_version\":1,\"enabled\":false,\"extension\":{\"keep\":42},\"rules\":[]}";
        Files.writeString(settings,importedSettings);
        Files.writeString(directory.resolve("ras/droprate.json"),importedDrop);
        Files.writeString(directory.resolve("ras/stats_display.json"),importedStats);
        Files.writeString(directory.resolve("ras/mob_xp.json"),importedMob);
        ConfigInitializer.init();
        String upgraded=Files.readString(settings);
        check(upgraded.startsWith(importedSettings.substring(0,importedSettings.length()-1)+","),"imported strict settings keep every value and unknown key");
        check(upgraded.contains("\"vanilla_xp_conversion\":false") && upgraded.contains("\"level_requirements_enabled\":true")
                && !upgraded.contains("max_player_level"),"imported strict settings gain only the keys new since they were written");
        ConfigInitializer.init();
        check(Files.readString(settings).equals(upgraded),"new keys are added once");
        check(Files.readString(directory.resolve("ras/droprate.json")).equals(importedDrop), "imported rates and loader-specific boss item-drop fields preserved");
        check(Files.readString(directory.resolve("ras/stats_display.json")).equals(importedStats), "imported custom stats labels/colors preserved");
        check(Files.readString(directory.resolve("ras/mob_xp.json")).equals(importedMob), "imported mob unknown keys preserved");
        Services.CONFIG.setStringValue("ras","settings","validation_mode","fail");
        Files.writeString(directory.resolve("ras/mob_xp.json"),"{\"schema_version\":99}");
        check(ConfigValidator.run().shouldAbortStartup(), "unsupported schema strict validation fails");
        Services.CONFIG.setStringValue("ras","settings","validation_mode","warn");
        check(!ConfigValidator.run().shouldAbortStartup(), "unsupported schema warn validation allows legacy fallback");
        Files.writeString(directory.resolve("ras/mob_xp.json"),fresh);
        check(MobXpConfig.reload().loaded(), "startup defaults load");
    }
    private static void testKillAndSharing(Path directory) throws Exception {
        Services.CONFIG.setBooleanValue("ras","settings","use_vanilla_xp",false);
        Services.CONFIG.setBooleanValue("ras","settings","allowSummonXP",true);
        Services.CONFIG.setBooleanValue("ras","settings","shared_xp_enabled",true);
        Services.CONFIG.setNumberValue("ras","settings","shared_xp_radius",16);
        Services.CONFIG.setNumberValue("ras","settings","shared_xp_percentage",50);
        Services.CONFIG.setNumberValue("ras","settings","max_player_level",20);
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_max_level",20);
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_first_level_xp",100);
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_default_scale",1);
        Services.CONFIG.setStringArray("ras","settings","exp_curve_scale_intervals",List.of());
        Services.CONFIG.setNumberValue("ras","droprate","default_vp_rates",9);
        Services.CONFIG.setStringArray("ras","droprate","dimensions_drop_rates",List.of("minecraft:overworld/1.5"));
        ServerLevel world=new ServerLevel("minecraft:overworld");
        ServerPlayer owner=new ServerPlayer(world,0); ServerPlayer near=new ServerPlayer(world,4);
        ServerPlayer edge=new ServerPlayer(world,16);ServerPlayer far=new ServerPlayer(world,17);
        ServerLevel otherWorld=new ServerLevel("pack:moon");ServerPlayer other=new ServerPlayer(otherWorld,0);
        LivingEntity zombie=new LivingEntity(world,"minecraft:zombie",20,10);
        GameplayRulesProcedure.handleEntityKill(world,owner,zombie);
        eq(15,vars(owner).totalXp,"owner retains unshared half");eq(7.5,vars(near).totalXp,"near share");
        eq(7.5,vars(edge).totalXp,"radius edge inclusive");eq(0,vars(far).totalXp,"outside radius");
        eq(0,vars(other).totalXp,"other dimension excluded");eq(30,sum(owner,near,edge,far,other),"disabled extension pool conserved, dimension replaces global");
        String weighted="{\"schema_version\":1,\"enabled\":true,\"difficulty_weighting\":{\"enabled\":true,\"hard\":2},"
                + "\"armor_weighting\":{\"enabled\":true,\"per_armor_point\":0.1,\"max_multiplier\":5},\"rules\":["
                + "{\"id\":\"tag\",\"tag\":\"pack:boss\",\"priority\":99,\"base_xp\":1000},"
                + "{\"id\":\"entity\",\"entity\":\"minecraft:zombie\",\"base_xp\":40,\"multiplier\":1.25}]}";
        Files.writeString(directory.resolve("ras/mob_xp.json"),weighted);check(MobXpConfig.reload().loaded(),"weighted reload");
        zombie.getType().tags.add("pack:boss");world.difficulty="hard";
        GameplayRulesProcedure.handleEntityKill(world,owner,zombie);
        eq(165,vars(owner).totalXp,"entity winner weighted owner share");
        eq(82.5,vars(near).totalXp,"weighted near share");eq(330,sum(owner,near,edge,far,other),"weighted pool conserved");
        Services.CONFIG.setBooleanValue("ras","settings","use_vanilla_xp",true);
        GameplayRulesProcedure.handleEntityKill(world,owner,zombie);eq(330,sum(owner,near,edge,far,other),"vanilla XP bypass preserved");
        Services.CONFIG.setBooleanValue("ras","settings","use_vanilla_xp",false);
        world.client=true;GameplayRulesProcedure.handleEntityKill(world,owner,zombie);world.client=false;
        eq(330,sum(owner,near,edge,far,other),"client never awards XP");
        Services.CONFIG.setBooleanValue("ras","settings","shared_xp_enabled",false);
        Summon summon=new Summon(world,owner);
        GameplayRulesProcedure.handleEntityKill(world,summon,zombie);eq(465,vars(owner).totalXp,"summon owner receives complete XP when sharing disabled");
        Services.CONFIG.setBooleanValue("ras","settings","allowSummonXP",false);
        GameplayRulesProcedure.handleEntityKill(world,summon,zombie);eq(465,vars(owner).totalXp,"summon disabled ignores kill");
        Services.CONFIG.setBooleanValue("ras","settings","shared_xp_enabled",true);
        Services.CONFIG.setNumberValue("ras","settings","shared_xp_radius",0);
        GameplayRulesProcedure.handleEntityKill(world,owner,zombie);eq(765,vars(owner).totalXp,"zero sharing radius leaves owner full XP");
        Services.CONFIG.setNumberValue("ras","settings","shared_xp_radius",16);
        Services.CONFIG.setNumberValue("ras","settings","shared_xp_percentage",100);
        GameplayRulesProcedure.handleEntityKill(world,owner,zombie);eq(765,vars(owner).totalXp,"100 percent shared owner zero");
        eq(232.5,vars(near).totalXp,"100 percent shared recipient amount");
        double total=sum(owner,near,edge,far,other);
        Files.writeString(directory.resolve("ras/mob_xp.json"),"{\"schema_version\":1,\"enabled\":true,\"rules\":["
                +"{\"id\":\"overflow\",\"entity\":\"minecraft:zombie\",\"base_xp\":1e308,\"multiplier\":1e308}]}");
        MobXpConfig.reload();GameplayRulesProcedure.handleEntityKill(world,owner,zombie);
        eq(total,sum(owner,near,edge,far,other),"overflow kill does not poison multiplayer progress");
        GameplayRulesProcedure.handleEntityKill(world,null,zombie);GameplayRulesProcedure.handleEntityKill(world,owner,null);
        eq(total,sum(owner,near,edge,far,other),"null event ignored");
        Files.writeString(directory.resolve("ras/mob_xp.json"),"{\"schema_version\":1,\"enabled\":true,\"rules\":["
                +"{\"id\":\"tag\",\"tag\":\"pack:dynamic\",\"base_xp\":50}]}");MobXpConfig.reload();
        eq(30,MobXpConfig.calculate(zombie,1.5),"adapter unmatched tag baseline");
        zombie.getType().tags.add("pack:dynamic");eq(75,MobXpConfig.calculate(zombie,1.5),"adapter reads current tag membership");
        Files.writeString(directory.resolve("ras/mob_xp.json"),"{\"schema_version\":1,\"enabled\":true,\"armor_weighting\":{\"enabled\":true,\"per_armor_point\":0.1},\"rules\":[]}");
        MobXpConfig.reload();
        LivingEntity fractional=new LivingEntity(world,"pack:fractional",20,2.5);
        eq(37.5,MobXpConfig.calculate(fractional,1.5),"adapter weights fractional effective armor attribute");
    }
    public static final class Summon extends Entity {
        private final ServerPlayer owner;
        public Summon(ServerLevel level,ServerPlayer owner){super(level,"pack:summon");this.owner=owner;}
        public Player getOwner(){return owner;}
    }
    private static void testMigrationDeathAndFiniteAmounts() {
        ServerPlayer migrated=new ServerPlayer(new ServerLevel("minecraft:overworld"),0);
        PlayerVariables vars=vars(migrated);vars.totalXp=-1;vars.Level=2;vars.currentXpTLevel=25;vars.pointsGrantedThroughLevel=-1;
        LevelingService.initializeOrMigrate(migrated);eq(225,vars.totalXp,"legacy migration derives total");eq(2,vars.Level,"legacy level retained");
        LevelingService.addXp(migrated,Double.NaN);LevelingService.addXp(migrated,Double.POSITIVE_INFINITY);
        LevelingService.setTotalXp(migrated,Double.NaN);eq(225,vars.totalXp,"invalid command or API amount ignored");
        LevelingService.addXp(migrated,75);eq(3,vars.Level,"actual level calculation");
        double points=vars.SparePoints;LevelingService.initializeOrMigrate(migrated);eq(points,vars.SparePoints,"repeat sync does not duplicate level points");
        LevelingService.resetProgress(migrated);eq(0,vars.totalXp,"death/reset total cleared");eq(0,vars.Level,"death/reset level cleared");
        LevelingService.addXp(migrated,25);eq(25,vars.totalXp,"new kill after reset awards fresh total");
        LevelingService.setTotalXp(migrated,Double.MAX_VALUE);double finite=vars.totalXp;
        LevelingService.addXp(migrated,Double.MAX_VALUE);eq(finite,vars.totalXp,"total overflow rejected");
    }
    private static AttributeData allocationData(boolean locked) {
        try {
            for (var constructor:AttributeData.class.getConstructors()) {
                if (constructor.getParameterCount()==8)
                    return (AttributeData)constructor.newInstance(1,0.5,20.0,locked,"","Health",10.0,"");
                if (constructor.getParameterCount()==9)
                    return (AttributeData)constructor.newInstance(1,0.5,20.0,locked,"","Health",10.0,"",0);
            }
            throw new AssertionError("Unknown version's AttributeData constructor");
        } catch (ReflectiveOperationException error) {throw new AssertionError(error);}
    }

    private static void testServerAllocationGuard(String root) {
        ServerLevel world=new ServerLevel("minecraft:overworld");
        ServerPlayer player=new ServerPlayer(world,0);
        PlayerVariables vars=vars(player);vars.SparePoints=5;vars.modifier=2;
        vars.attributes.put("attribute_1",10.0);
        Services.CONFIG.setNumberValue("ras/attributes","attribute_1","init_val_attribute",10);
        Services.CONFIG.setNumberValue("ras/attributes","attribute_1","max_level",20);
        Services.CONFIG.setNumberValue("ras/attributes","attribute_1","base_value_per_point",0.5);
        Services.CONFIG.setStringArray("ras/attributes","attribute_1","cmd_to_exc",List.of(""));
        Services.CONFIG.setStringValue("ras/attributes","attribute_1","on_level_event","say allocation");
        tn.nightbeam.ras.util.AttributeManager.updateCache(1,allocationData(true));
        int sync=Services.PLATFORM.syncCount,commands=ProcedureCommandHelper.calls;
        tn.nightbeam.ras.network.GenericButtonActionPacket.handleAction(player,101,0,0,0);
        tn.nightbeam.ras.network.GenericButtonActionPacket.handleAction(player,100,0,0,0);
        tn.nightbeam.ras.network.GenericButtonActionPacket.handleAction(player,Integer.MAX_VALUE,0,0,0);
        for(int invalid:new int[]{-1,0,99,999,Integer.MAX_VALUE}) AddPointsAttributeGenericProcedure.execute(world,player,invalid);
        AddPointsAttributeGenericProcedure.execute(null,player,1);
        AddPointsAttributeGenericProcedure.execute(world,null,1);
        eq(5,vars.SparePoints,"locked/invalid allocation cannot spend points");
        eq(10,vars.attributes.get("attribute_1"),"locked allocation cannot change value");
        check(vars.attributePoints.isEmpty(),"locked/invalid allocation cannot create invested keys");
        check(Services.PLATFORM.syncCount==sync && ProcedureCommandHelper.calls==commands,"locked/invalid allocation executes no commands or sync");
        if(root.equals("1.20.1")) {
            vars.playerUnlockedAttributes.add("attribute_1");
            AddPointsAttributeGenericProcedure.execute(world,player,1);
            eq(3,vars.SparePoints,"1.20 personal unlock remains usable");
            eq(11,vars.attributes.get("attribute_1"),"1.20 personal unlock preserves normal value");
            vars.SparePoints=5;vars.attributes.put("attribute_1",10.0);vars.attributePoints.clear();
        }
        tn.nightbeam.ras.util.AttributeManager.updateCache(1,allocationData(false));
        world.client=true;AddPointsAttributeGenericProcedure.execute(world,player,1);world.client=false;
        eq(5,vars.SparePoints,"client allocation cannot spend points");
        AddPointsAttributeGenericProcedure.execute(world,player,1);
        eq(3,vars.SparePoints,"valid unlocked allocation preserves modifier cost");
        eq(2,vars.attributePoints.get("attribute_1"),"valid unlocked allocation preserves invested points");
        eq(11,vars.attributes.get("attribute_1"),"valid unlocked allocation preserves final value");
        vars.attributes.put("attribute_1",20.0);double spare=vars.SparePoints;
        AddPointsAttributeGenericProcedure.execute(world,player,1);
        eq(spare,vars.SparePoints,"at-cap allocation cannot spend points");
        tn.nightbeam.ras.util.AttributeManager.DATA.clear();
    }

    /** Level Up Confirm: every request is validated before anything is spent, then applied with one sync. */
    private static void testAtomicCommit() {
        ServerLevel world=new ServerLevel("minecraft:overworld");
        ServerPlayer player=new ServerPlayer(world,0);
        PlayerVariables vars=vars(player);vars.SparePoints=5;vars.modifier=7;
        vars.attributes.put("attribute_1",10.0);vars.attributes.put("attribute_2",0.0);
        Services.CONFIG.setNumberValue("ras/attributes","attribute_1","init_val_attribute",10);
        Services.CONFIG.setNumberValue("ras/attributes","attribute_1","max_level",20);
        Services.CONFIG.setNumberValue("ras/attributes","attribute_1","base_value_per_point",0.5);
        Services.CONFIG.setStringArray("ras/attributes","attribute_1","cmd_to_exc",List.of(""));
        Services.CONFIG.setStringValue("ras/attributes","attribute_1","on_level_event","say allocation");
        Services.CONFIG.setNumberValue("ras/attributes","attribute_2","init_val_attribute",0);
        Services.CONFIG.setNumberValue("ras/attributes","attribute_2","max_level",1);
        Services.CONFIG.setNumberValue("ras/attributes","attribute_2","base_value_per_point",0.25);
        Services.CONFIG.setStringArray("ras/attributes","attribute_2","cmd_to_exc",List.of(""));
        Services.CONFIG.setStringValue("ras/attributes","attribute_2","on_level_event","");
        tn.nightbeam.ras.util.AttributeManager.updateCache(1,allocationData(false));
        tn.nightbeam.ras.util.AttributeManager.updateCache(2,allocationData(false));
        tn.nightbeam.ras.util.AttributeManager.updateCache(3,allocationData(true));
        int sync=Services.PLATFORM.syncCount,commands=ProcedureCommandHelper.calls;
        List<Map<Integer,Integer>> rejected=new ArrayList<>(List.of(Map.of(),Map.of(1,4,2,2),Map.of(1,1,99,1),Map.of(1,1,3,1),
                Map.of(1,0),Map.of(1,-2),Map.of(1,CommitAttributeAllocationProcedure.MAX_POINTS_PER_ATTRIBUTE+1)));
        Map<Integer,Integer> oversized=new HashMap<>();
        for(int id=1;id<=CommitAttributeAllocationProcedure.MAX_ENTRIES+1;id++) oversized.put(id,1);
        rejected.add(oversized);
        Map<Integer,Integer> nullPoints=new HashMap<>();nullPoints.put(1,null);rejected.add(nullPoints);
        for(Map<Integer,Integer> request:rejected) {
            check(CommitAttributeAllocationProcedure.execute(world,player,request)==-1,"invalid commit rejected: "+request.size());
        }
        check(CommitAttributeAllocationProcedure.execute(world,player,null)==-1,"null commit rejected");
        check(CommitAttributeAllocationProcedure.execute(null,player,Map.of(1,1))==-1,"commit without world rejected");
        world.client=true;
        check(CommitAttributeAllocationProcedure.execute(world,player,Map.of(1,1))==-1,"client-side commit rejected");
        world.client=false;
        eq(5,vars.SparePoints,"rejected commits spend nothing");
        check(vars.attributePoints.isEmpty() && Services.PLATFORM.syncCount==sync && ProcedureCommandHelper.calls==commands,
                "rejected commits mutate, command and sync nothing");
        check(CommitAttributeAllocationProcedure.execute(world,player,Map.of(2,3,1,2))==5,"valid commit spends every requested point");
        eq(0,vars.SparePoints,"commit spends exact points regardless of the allocation modifier");
        eq(2,vars.attributePoints.get("attribute_1"),"commit invests attribute 1");
        eq(11,vars.attributes.get("attribute_1"),"commit final value attribute 1");
        eq(3,vars.attributePoints.get("attribute_2"),"commit invests attribute 2");
        eq(0.75,vars.attributes.get("attribute_2"),"commit final value attribute 2");
        check(Services.PLATFORM.syncCount==sync+1,"one sync per commit");
        check(ProcedureCommandHelper.calls==commands+2,"per-point level events still run");
        vars.SparePoints=10;
        check(CommitAttributeAllocationProcedure.execute(world,player,Map.of(2,3))==1,"cap stops a commit at the server's last point");
        eq(9,vars.SparePoints,"capped commit keeps unspent points");
        eq(1.0,vars.attributes.get("attribute_2"),"capped commit reaches cap");
        tn.nightbeam.ras.util.AttributeManager.DATA.clear();
    }

    /** Attribute ids above 15 take points one by one and in one Confirm, next to the default ids. */
    private static void testMoreThanFifteenAttributes() {
        ServerLevel world=new ServerLevel("minecraft:overworld");
        ServerPlayer player=new ServerPlayer(world,0);
        PlayerVariables vars=vars(player);vars.SparePoints=101;vars.modifier=1;
        Map<Integer,Integer> request=new HashMap<>();
        for(int id=1;id<=100;id++) {
            String file="attribute_"+id;
            Services.CONFIG.setNumberValue("ras/attributes",file,"init_val_attribute",0);
            Services.CONFIG.setNumberValue("ras/attributes",file,"max_level",50);
            Services.CONFIG.setNumberValue("ras/attributes",file,"base_value_per_point",0.5);
            Services.CONFIG.setStringArray("ras/attributes",file,"cmd_to_exc",List.of(""));
            Services.CONFIG.setStringValue("ras/attributes",file,"on_level_event","");
            tn.nightbeam.ras.util.AttributeManager.updateCache(id,allocationData(false));
            request.put(id,1);
        }
        tn.nightbeam.ras.network.GenericButtonActionPacket.handleAction(player,116,0,0,0);
        eq(1,vars.attributePoints.get("attribute_16"),"single allocation reaches attribute 16");
        check(CommitAttributeAllocationProcedure.execute(world,player,request)==100,"one Confirm spends points on 100 attributes");
        eq(0,vars.SparePoints,"100 attributes cost exactly 100 points");
        eq(2,vars.attributePoints.get("attribute_16"),"attribute 16 keeps its own points");
        eq(1,vars.attributes.get("attribute_16"),"attribute 16 value follows its own points");
        eq(0.5,vars.attributes.get("attribute_100"),"attribute 100 value");
        eq(1,vars.attributePoints.get("attribute_6"),"attribute 16 does not spill into attribute 6");
        tn.nightbeam.ras.util.AttributeManager.DATA.clear();
    }

    /** level_requirements_enabled turns item and block requirements off together; without the key they stay on. */
    private static void testLevelRequirementsSwitch() throws Exception {
        ServerPlayer miner=new ServerPlayer(new ServerLevel("minecraft:overworld"),0);
        net.minecraft.world.level.block.state.BlockState stone=new net.minecraft.world.level.block.state.BlockState();
        Services.CONFIG.setBooleanValue("ras","items_lock","enabled",true);
        Services.CONFIG.setBooleanValue("ras","blocks_lock","enabled",true);
        Services.CONFIG.setStringArray("ras","blocks_lock","blocks_list",List.of("[block]minecraft:stone[blockEnd][level]12[levelEnd]"));
        JsonObject settings=ConfigFiles.readObject(Services.CONFIG.getConfigDirectory().resolve("ras/settings.json"));
        settings.remove("level_requirements_enabled");
        Files.writeString(Services.CONFIG.getConfigDirectory().resolve("ras/settings.json"),settings.toString());
        check(!Services.CONFIG.arrayKeyExists("ras","settings","level_requirements_enabled"),"switch deleted from settings");
        check(LevelRequirements.itemsEnabled() && LevelRequirements.blocksEnabled(),"missing switch keeps requirements on");
        check(GameplayRulesProcedure.shouldCancelBlockBreak(stone,miner),"missing switch still blocks the break");
        Services.CONFIG.setBooleanValue("ras","settings","level_requirements_enabled",false);
        check(!LevelRequirements.itemsEnabled() && !LevelRequirements.blocksEnabled(),"switch off covers items and blocks");
        check(!GameplayRulesProcedure.shouldCancelBlockBreak(stone,miner),"switch off lets a level 0 player break the block");
        Services.CONFIG.setBooleanValue("ras","settings","level_requirements_enabled",true);
        check(GameplayRulesProcedure.shouldCancelBlockBreak(stone,miner),"switch on restores the block requirement");
        Services.CONFIG.setBooleanValue("ras","items_lock","enabled",false);
        check(!LevelRequirements.itemsEnabled() && LevelRequirements.blocksEnabled(),"each file's own switch still works");
        Services.CONFIG.setBooleanValue("ras","blocks_lock","enabled",false);
    }

    /** Level 300+ players made the server lag: every block broken re-ran the XP curve and synced stats. */
    private static void testHighLevelCurveIsCachedAndBlockBreaksStayCheap() {
        Services.CONFIG.setNumberValue("ras","settings","max_player_level",500);
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_max_level",500);
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_start_level",3);
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_first_level_xp",100);
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_default_scale",1.01);
        Services.CONFIG.setStringArray("ras","settings","exp_curve_scale_intervals",List.of("[range]10-20[rangeEnd][scale]1.2[scaleEnd]"));
        Services.CONFIG.setStringArray("ras","settings","exp_required_per_level",List.of("[level]5[levelEnd][xp]777[xpEnd]","[level]5[levelEnd][xp]1[xpEnd]"));
        double requirement=100,total=0;
        for(int level=1;level<=500;level++){
            if(level>3)requirement=Math.max(1,Math.round(requirement*(level-1>=10&&level-1<=20?1.2:1.01)));
            double expected=level==5?777:requirement;total+=expected;
            eq(expected,LevelingService.getXpRequiredForLevel(level),"cached curve matches the old formula at level "+level);
            eq(total,LevelingService.getTotalXpForLevel(level),"cached total matches the old sum at level "+level);
        }
        eq(total,LevelingService.getTotalXpForLevel(9999),"total stops at the max level");
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_first_level_xp",50);
        eq(50,LevelingService.getXpRequiredForLevel(1),"changed settings rebuild the cached curve");
        Services.CONFIG.setNumberValue("ras","settings","exp_curve_first_level_xp",100);

        ServerPlayer miner=new ServerPlayer(new ServerLevel("minecraft:overworld"),0);
        LevelingService.setTotalXp(miner,LevelingService.getTotalXpForLevel(330)+5);
        eq(330,vars(miner).Level,"player reaches level 330");
        net.minecraft.world.level.block.state.BlockState stone=new net.minecraft.world.level.block.state.BlockState();
        Services.CONFIG.setBooleanValue("ras","blocks_lock","enabled",false);
        int syncs=Services.PLATFORM.syncCount;long start=System.nanoTime();
        for(int i=0;i<200;i++)check(!GameplayRulesProcedure.shouldCancelBlockBreak(stone,miner),"unlocked block breaks");
        check(Services.PLATFORM.syncCount==syncs,"breaking blocks with locks off sends no stats sync");
        Services.CONFIG.setBooleanValue("ras","blocks_lock","enabled",true);
        Services.CONFIG.setStringArray("ras","blocks_lock","blocks_list",List.of("[block]minecraft:stone[blockEnd][level]400[levelEnd]"));
        for(int i=0;i<200;i++)check(GameplayRulesProcedure.shouldCancelBlockBreak(stone,miner),"stone locked until level 400");
        check(Services.PLATFORM.syncCount==syncs,"level checks on locked blocks send no sync when nothing changed");
        Services.CONFIG.setStringArray("ras","blocks_lock","blocks_list",List.of("[block]minecraft:stone[blockEnd][level]300[levelEnd]"));
        check(!GameplayRulesProcedure.shouldCancelBlockBreak(stone,miner),"level 330 may break a level 300 block");
        Services.CONFIG.setBooleanValue("ras","blocks_lock","enabled",false);
        double seconds=(System.nanoTime()-start)/1e9;
        check(seconds<5,"401 block checks at level 330 took "+seconds+"s");
    }
    private static PlayerVariables vars(Entity entity){return Services.PLATFORM.getPlayerVariables(entity);}
    private static double sum(Entity... players){return Arrays.stream(players).mapToDouble(p->vars(p).totalXp).sum();}
    private static void eq(double expected,double actual,String label){check(Double.isFinite(actual)&&Math.abs(expected-actual)<=Math.max(1e-9,Math.abs(expected)*1e-12),label+": "+expected+" != "+actual);}
    private static void check(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
}
