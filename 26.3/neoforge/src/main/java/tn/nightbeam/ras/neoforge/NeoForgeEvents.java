package tn.nightbeam.ras.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import tn.nightbeam.ras.network.PlayerVariables;
import tn.nightbeam.ras.platform.Services;

/**
 * NeoForge-specific event handlers
 */
public class NeoForgeEvents {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        tn.nightbeam.ras.command.RpgAttributeSystemModCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
            // Sync config and variables
            Services.PLATFORM.syncAttributeConfig(serverPlayer);
            Services.PLATFORM.syncItemsLockConfig(serverPlayer);
            Services.PLATFORM.syncItemsLockConfig(serverPlayer);
            Services.PLATFORM.syncStatsDisplayConfig(serverPlayer);
            tn.nightbeam.ras.procedures.OnPlayerSpawnProcedure.execute(serverPlayer);
            Services.PLATFORM.syncPlayerVariables(Services.PLATFORM.getPlayerVariables(serverPlayer), serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
            // Logic from WhenPlayerRespawnsProcedure
            if (Services.CONFIG.getBooleanValue("ras", "settings", "on_death_reset")) {
                tn.nightbeam.ras.procedures.LevelingService.resetProgress(serverPlayer);
            }
            tn.nightbeam.ras.procedures.OnPlayerSpawnProcedure.execute(serverPlayer);
            Services.PLATFORM.syncPlayerVariables(Services.PLATFORM.getPlayerVariables(serverPlayer), serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
            tn.nightbeam.ras.procedures.OnPlayerSpawnProcedure.execute(serverPlayer);
            Services.PLATFORM.syncPlayerVariables(Services.PLATFORM.getPlayerVariables(serverPlayer), serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        // Use NBT round-trip for a clean, complete copy — consistent with Fabric's COPY_FROM handler.
        // readNBT now clears the attribute map first, so no stale keys survive.
        Services.PLATFORM.getPlayerVariables(event.getEntity())
                .readNBT(Services.PLATFORM.getPlayerVariables(event.getOriginal()).writeNBT());
        if (!event.getEntity().level().isClientSide()) {
            tn.nightbeam.ras.procedures.OnPlayerSpawnProcedure.execute(event.getEntity());
            Services.PLATFORM.syncPlayerVariables(Services.PLATFORM.getPlayerVariables(event.getEntity()),
                    event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        tn.nightbeam.ras.procedures.GameplayRulesProcedure.handleEntityKill(event.getEntity().level(),
                event.getSource().getEntity(), event.getEntity());
    }

    @SubscribeEvent
    public static void onBlockBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (shouldCancelBlockBreak(event.getState(), event.getPlayer())
                || tn.nightbeam.ras.procedures.GameplayRulesProcedure.shouldCancelBlockBreak(event.getState(),
                        event.getPlayer())) {
            if (!event.getPlayer().level().isClientSide()) {
                tn.nightbeam.ras.procedures.GameplayRulesProcedure.sendBlockRequirementMessage(event.getState(),
                        event.getPlayer());
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide() && isItemLocked(
                event.getEntity().getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND), event.getEntity())) {
            event.getEntity().sendSystemMessage(
                    net.minecraft.network.chat.Component.literal("\u00A74You can't use this item yet"));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(
            net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide() && isItemLocked(event.getItemStack(), event.getEntity())) {
            event.getEntity().sendSystemMessage(
                    net.minecraft.network.chat.Component.literal("\u00A74You can't use this item yet"));
            event.setCanceled(true);
        }
    }

    private static boolean isItemLocked(net.minecraft.world.item.ItemStack itemStack,
            net.minecraft.world.entity.player.Player player) {
        return tn.nightbeam.ras.util.ItemLocks.isLocked(player, itemStack);
    }

    // The block itself or the tool in the main hand can be locked.
    private static boolean shouldCancelBlockBreak(net.minecraft.world.level.block.state.BlockState blockstate,
            net.minecraft.world.entity.player.Player entity) {
        if (entity == null || blockstate == null) {
            return false;
        }
        return isItemLocked(entity.getMainHandItem(), entity) || tn.nightbeam.ras.util.ItemLocks.isLocked(entity,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(blockstate.getBlock()).toString());
    }

    // Locked armor comes off whichever way it was put on (inventory, dispenser, command).
    @SubscribeEvent
    public static void onServerTickArmorLocks(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.tickCount % 5 == 0 && tn.nightbeam.ras.util.ItemLocks.removeLockedArmor(player)) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("\u00A74You can't wear this item yet"));
            }
        }
    }
}
