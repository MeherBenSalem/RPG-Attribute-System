package tn.nightbeam.ras.procedures;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import tn.nightbeam.ras.platform.Services;
import tn.nightbeam.ras.util.VanillaXpRules;

/**
 * {@code vanilla_xp_conversion}: vanilla XP orbs a player picks up (ores, breeding, Bottles o' Enchanting, smelting,
 * fishing, trading) also count as RPG XP. Orbs from mob deaths are left out by default, because kills already pay
 * RPG XP; {@code vanilla_xp_conversion_from_mob_kills} counts them too. The player keeps the vanilla XP.
 */
public final class VanillaXpConversion {
    private static final String DIR = "ras";
    private static final String FILE = "settings";
    private static final double MOB_DROP_RADIUS_SQR = 4.0;

    /** Orbs spawned by a mob's death. Weak, so a removed orb is forgotten. Server thread only. */
    private static final Set<Entity> MOB_ORBS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** Mob XP drops announced this tick (Forge and NeoForge), matched against the orbs that join right after. */
    private static final List<PendingDrop> PENDING = new ArrayList<>();

    private record PendingDrop(WeakReference<Level> level, double x, double y, double z, long gameTime) {
    }

    private VanillaXpConversion() {
    }

    public static boolean isEnabled() {
        return Services.CONFIG.getBooleanValue(DIR, FILE, "vanilla_xp_conversion");
    }

    private static double rate() {
        return Services.CONFIG.arrayKeyExists(DIR, FILE, "vanilla_xp_conversion_rate")
                ? Services.CONFIG.getNumberValue(DIR, FILE, "vanilla_xp_conversion_rate")
                : VanillaXpRules.DEFAULT_RATE;
    }

    /** Forge and NeoForge: a mob is about to drop its XP orbs (LivingExperienceDropEvent). */
    public static synchronized void noteMobXpDrop(LivingEntity dying) {
        if (dying == null || dying.level().isClientSide() || !isEnabled()) {
            return;
        }
        long now = dying.level().getGameTime();
        PENDING.removeIf(drop -> drop.gameTime() != now || drop.level().get() == null);
        PENDING.add(new PendingDrop(new WeakReference<>(dying.level()), dying.getX(), dying.getY(), dying.getZ(), now));
    }

    /** Forge and NeoForge: an entity joined the level (EntityJoinLevelEvent, not loaded from disk). */
    public static synchronized void onEntityJoin(Entity entity) {
        if (!(entity instanceof ExperienceOrb orb) || PENDING.isEmpty() || orb.level().isClientSide()) {
            return;
        }
        long now = orb.level().getGameTime();
        PENDING.removeIf(drop -> drop.gameTime() != now || drop.level().get() == null);
        for (PendingDrop drop : PENDING) {
            if (drop.level().get() == orb.level() && orb.distanceToSqr(drop.x(), drop.y(), drop.z()) <= MOB_DROP_RADIUS_SQR) {
                MOB_ORBS.add(orb);
                return;
            }
        }
    }

    /** Fabric: after a mob died, the orbs it just dropped are the ones next to it that haven't ticked yet. */
    public static void tagOrbsAround(LivingEntity dead) {
        if (dead == null || dead.level().isClientSide() || dead instanceof Player || !isEnabled()) {
            return;
        }
        MOB_ORBS.addAll(dead.level().getEntitiesOfClass(ExperienceOrb.class, dead.getBoundingBox().inflate(1.5),
                orb -> orb.tickCount == 0));
    }

    /** A player is picking up one unit of this orb (server side, pickup delay over). */
    public static void onOrbPickup(Player player, ExperienceOrb orb) {
        if (player == null || orb == null || player.level().isClientSide() || !isEnabled()) {
            return;
        }
        boolean includeMobKills = Services.CONFIG.getBooleanValue(DIR, FILE, "vanilla_xp_conversion_from_mob_kills");
        if (!VanillaXpRules.counts(MOB_ORBS.contains(orb), includeMobKills)) {
            return;
        }
        double xp = VanillaXpRules.converted(orb.getValue(), rate());
        if (xp <= 0) {
            return;
        }
        LevelingService.addXp(player, xp);
        if (Services.CONFIG.getBooleanValue(DIR, FILE, "show_vp_inaction_bar")) {
            player.displayClientMessage(Component.literal("§a+" + VanillaXpRules.actionBarAmount(xp) + " VP"), true);
        }
    }
}
