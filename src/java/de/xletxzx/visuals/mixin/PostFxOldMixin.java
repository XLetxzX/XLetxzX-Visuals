//#file MC < 1.21.5
package de.xletxzx.visuals.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Motion Blur and Saturation in 1.21.4: at the place where Minecraft runs its own screen effects (see PostFx.draw). */
@Mixin(GameRenderer.class)
public abstract class PostFxOldMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = At.Shift.AFTER), require = 0)
    private void xletxzx$fx(CallbackInfo ci) {
        de.xletxzx.visuals.PostFx.draw();
    }
}