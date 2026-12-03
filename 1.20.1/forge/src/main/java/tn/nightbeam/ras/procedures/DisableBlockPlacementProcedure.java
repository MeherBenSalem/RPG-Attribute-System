package tn.nightbeam.ras.procedures;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.Level;

import tn.nightbeam.ras.platform.Services;
import tn.nightbeam.ras.network.PlayerVariables;
import tn.nightbeam.ras.RpgAttributeSystemMod;
import tn.naizo.jauml.JaumlConfigLib;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import javax.annotation.Nullable;

@Mod.EventBusSubscriber
public class DisableBlockPlacementProcedure {
	@SubscribeEvent
	public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
		execute(event, event.getState(), event.getEntity());
	}

	public static void execute(BlockState blockstate, Entity entity) {
		execute(null, blockstate, entity);
	}

	private static void execute(@Nullable Event event, BlockState blockstate, Entity entity) {
		if (entity == null)
			return;
		if (entity instanceof Player _player
				&& tn.nightbeam.ras.util.ItemLocks.isLocked(_player, ForgeRegistries.BLOCKS.getKey(blockstate.getBlock()).toString())) {
			if (!_player.level().isClientSide())
				_player.displayClientMessage(Component.literal("\u00A74you can't place this block"), true);
			if (event != null && event.isCancelable())
				event.setCanceled(true);
		}
	}
}
