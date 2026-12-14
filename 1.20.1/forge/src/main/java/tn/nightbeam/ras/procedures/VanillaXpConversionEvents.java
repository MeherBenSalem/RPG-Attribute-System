package tn.nightbeam.ras.procedures;

import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Forge hooks for {@code vanilla_xp_conversion}: which orbs a mob dropped, and orb pickups. */
@Mod.EventBusSubscriber
public class VanillaXpConversionEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onMobXpDrop(LivingExperienceDropEvent event) {
		if (!event.isCanceled()) {
			VanillaXpConversion.noteMobXpDrop(event.getEntity());
		}
	}

	@SubscribeEvent
	public static void onEntityJoin(EntityJoinLevelEvent event) {
		if (!event.loadedFromDisk()) {
			VanillaXpConversion.onEntityJoin(event.getEntity());
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onPickupXp(PlayerXpEvent.PickupXp event) {
		if (!event.isCanceled()) {
			VanillaXpConversion.onOrbPickup(event.getEntity(), event.getOrb());
		}
	}
}
