package tn.nightbeam.ras.procedures;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import tn.nightbeam.ras.util.ItemLocks;

/**
 * Locked armor comes off whichever way it was put on (shift-click, drag, number keys, right-click, dispensers,
 * commands) and when a respec drops the player below the requirement. Checked on the server every 5 ticks.
 */
@Mod.EventBusSubscriber
public class EntityChangesEquipementProcedure {
	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !event.side.isServer()) {
			return;
		}
		Player player = event.player;
		if (player != null && player.tickCount % 5 == 0 && ItemLocks.removeLockedArmor(player)) {
			player.displayClientMessage(Component.literal("§4You can't wear this item yet"), true);
		}
	}
}
