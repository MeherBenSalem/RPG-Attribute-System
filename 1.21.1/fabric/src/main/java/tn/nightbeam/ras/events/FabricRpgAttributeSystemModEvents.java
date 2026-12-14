package tn.nightbeam.ras.events;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;

import tn.nightbeam.ras.platform.Services;
import tn.nightbeam.ras.util.ItemLocks;
import tn.nightbeam.ras.network.PlayerVariables;
import tn.nightbeam.ras.procedures.OnPlayerSpawnProcedure;
import tn.nightbeam.ras.procedures.GiveXpCmdProcedure;
import tn.nightbeam.ras.procedures.GameplayRulesProcedure;
import tn.nightbeam.ras.procedures.LevelingService;
import tn.nightbeam.ras.procedures.VanillaXpConversion;
import tn.nightbeam.ras.RpgAttributeSystemMod;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;

public class FabricRpgAttributeSystemModEvents {

    private static boolean isItemLocked(ItemStack itemStack, Player player) {
        return ItemLocks.isLocked(player, itemStack);
    }

    // The block itself or the tool in the main hand can be locked.
    private static boolean shouldCancelBlockBreak(BlockState blockstate, Player entity) {
        if (entity == null || blockstate == null) {
            return false;
        }
        return isItemLocked(entity.getMainHandItem(), entity)
                || ItemLocks.isLocked(entity, BuiltInRegistries.BLOCK.getKey(blockstate.getBlock()).toString());
    }

    public static void register() {
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            PlayerVariables oldVars = Services.PLATFORM.getPlayerVariables(oldPlayer);
            PlayerVariables newVars = Services.PLATFORM.getPlayerVariables(newPlayer);
            newVars.readNBT(oldVars.writeNBT());
            OnPlayerSpawnProcedure.execute(newPlayer);
            Services.PLATFORM.syncPlayerVariables(newVars, newPlayer);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            // Logic from WhenPlayerRespawnsProcedure
            if (Services.CONFIG.getBooleanValue("ras", "settings", "on_death_reset")) {
                LevelingService.resetProgress(newPlayer);
            }
            OnPlayerSpawnProcedure.execute(newPlayer);
            // Sync updated vars to client after respawn — the new player entity has a fresh
            // client-side attachment; without this the client shows default (Level 0) stats.
            Services.PLATFORM.syncPlayerVariables(Services.PLATFORM.getPlayerVariables(newPlayer), newPlayer);
        });

        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            Services.PLATFORM.syncAttributeConfig(handler.getPlayer());
            Services.PLATFORM.syncItemsLockConfig(handler.getPlayer());
            Services.PLATFORM.syncStatsDisplayConfig(handler.getPlayer());
            OnPlayerSpawnProcedure.execute(handler.getPlayer());
            Services.PLATFORM.syncPlayerVariables(Services.PLATFORM.getPlayerVariables(handler.getPlayer()),
                    handler.getPlayer());
        });

        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, origin, destination) -> {
                    OnPlayerSpawnProcedure.execute(player);
                    Services.PLATFORM.syncPlayerVariables(Services.PLATFORM.getPlayerVariables(player), player);
                });

        // vanilla_xp_conversion leaves out the orbs a mob drops when it dies; they spawn during die().
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register(
                (entity, damageSource) -> VanillaXpConversion.tagOrbsAround(entity));

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            GameplayRulesProcedure.handleEntityKill(world, entity, killedEntity);
            GameplayRulesProcedure.handleVanillaKillXp(world, entity, killedEntity);
        });

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (shouldCancelBlockBreak(state, player) || GameplayRulesProcedure.shouldCancelBlockBreak(state, player)) {
                if (!world.isClientSide()) {
                    GameplayRulesProcedure.sendBlockRequirementMessage(state, player);
                }
                return false;
            }
            return true;
        });

        // Locked armor comes off whichever way it was put on (inventory, dispenser, command).
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (net.minecraft.server.level.ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.tickCount % 5 == 0 && ItemLocks.removeLockedArmor(player)) {
                    player.displayClientMessage(Component.literal("\u00A74You can't wear this item yet"), true);
                }
            }
        });

        // Attack Entity Event (Left Click)
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && isItemLocked(player.getItemInHand(hand), player)) {
                player.displayClientMessage(Component.literal("\u00A74You can't use this item yet"), true);
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        // Use Item Event (Right Click)
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!world.isClientSide() && isItemLocked(player.getItemInHand(hand), player)) {
                player.displayClientMessage(Component.literal("\u00A74You can't use this item yet"), true);
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        });
    }
}
