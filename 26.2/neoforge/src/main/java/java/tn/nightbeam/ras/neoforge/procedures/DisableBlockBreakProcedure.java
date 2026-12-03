package tn.nightbeam.ras.neoforge.procedures;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import tn.nightbeam.ras.RpgAttributeSystemMod;
import tn.nightbeam.ras.platform.Services;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import java.util.List;

@EventBusSubscriber(modid = RpgAttributeSystemMod.MOD_ID)
public class DisableBlockBreakProcedure {
    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
        // Handled centrally by NeoForgeEvents to keep loader hooks thin.
    }
}
