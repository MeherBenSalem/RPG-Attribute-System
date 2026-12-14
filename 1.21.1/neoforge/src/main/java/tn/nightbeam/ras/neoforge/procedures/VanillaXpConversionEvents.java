package tn.nightbeam.ras.neoforge.procedures;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import tn.nightbeam.ras.RpgAttributeSystemMod;
import tn.nightbeam.ras.procedures.VanillaXpConversion;

/** NeoForge hooks for {@code vanilla_xp_conversion}: which orbs a mob dropped, and orb pickups. */
@EventBusSubscriber(modid = RpgAttributeSystemMod.MOD_ID)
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
