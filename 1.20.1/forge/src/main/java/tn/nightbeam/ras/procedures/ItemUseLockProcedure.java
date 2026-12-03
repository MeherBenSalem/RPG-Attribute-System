package tn.nightbeam.ras.procedures;

import net.minecraft.world.level.Level;

import tn.nightbeam.ras.platform.Services;
import tn.nightbeam.ras.network.PlayerVariables;
import tn.nightbeam.ras.RpgAttributeSystemMod;
import tn.naizo.jauml.JaumlConfigLib;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import javax.annotation.Nullable;

@Mod.EventBusSubscriber
public class ItemUseLockProcedure {
	@SubscribeEvent
	public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
		if (event != null && event.getEntity() != null) {
			execute(event, event.getEntity());
		}
	}

	public static void execute(Entity entity) {
		execute(null, entity);
	}

	private static void execute(@Nullable Event event, Entity entity) {
		if (entity == null)
			return;
		if (entity instanceof Player _player && tn.nightbeam.ras.util.ItemLocks.isLocked(_player,
				event instanceof LivingEntityUseItemEvent _use ? _use.getItem() : _player.getUseItem())) {
			if (!_player.level().isClientSide())
				_player.displayClientMessage(Component.literal("\u00A74you can't use this item"), true);
			if (event != null && event.isCancelable())
				event.setCanceled(true);
		}
	}
}
