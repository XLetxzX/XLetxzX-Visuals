package de.xletxzx.visuals.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freelook: while it is on, the mouse turns only the camera, not your player. */
@Mixin(Entity.class)
public abstract class FreelookTurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void xletxzx$freelook(double dx, double dy, CallbackInfo ci) {
        if (de.xletxzx.visuals.Freelook.active() && (Object) this == Minecraft.getInstance().player) {
            de.xletxzx.visuals.Freelook.turn(dx, dy);
            ci.cancel();
        }
    }
}
