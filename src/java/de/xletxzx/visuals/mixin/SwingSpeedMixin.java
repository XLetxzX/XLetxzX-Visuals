package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.SwingSpeed;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Extras > Custom Swingspeed: how long one swing of your own hand takes (only what you see). */
@Mixin(LivingEntity.class)
public abstract class SwingSpeedMixin {
    //#if MC >= 26.3
    //$$ @Inject(method = "getModifiedSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
    //$$ private void xletxzx$swing(net.minecraft.world.item.component.SwingAnimation a, CallbackInfoReturnable<Integer> cir) {
    //#else
    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
    private void xletxzx$swing(CallbackInfoReturnable<Integer> cir) {
    //#endif
        int now = cir.getReturnValue(), own = SwingSpeed.duration(this, now);
        if (own != now) cir.setReturnValue(own);
    }
}