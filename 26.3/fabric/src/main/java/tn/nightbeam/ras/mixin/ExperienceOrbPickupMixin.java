package tn.nightbeam.ras.mixin;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tn.nightbeam.ras.procedures.VanillaXpConversion;

/** Fabric has no XP pickup event: {@code vanilla_xp_conversion} hooks the orb's pickup, as NeoForge's PickupXp does. */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbPickupMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"))
    private void rpg_attribute_system$convertPickup(Player player, CallbackInfo ci) {
        if (!player.level().isClientSide() && player.takeXpDelay == 0) {
            VanillaXpConversion.onOrbPickup(player, (ExperienceOrb) (Object) this);
        }
    }
}
