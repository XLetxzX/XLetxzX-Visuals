//#file MC >= 26.4
package de.xletxzx.visuals.mixin;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hit Color (26.4): the picture of the red flash cannot be painted over any more, so ours is used instead. */
@Mixin(OverlayTexture.class)
public abstract class OverlayPictureMixin {
    @Inject(method = "getTextureView", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$hit(CallbackInfoReturnable<GpuTextureView> cir) {
        GpuTextureView v = de.xletxzx.visuals.HitColor.view;
        if (v != null) cir.setReturnValue(v);
    }
}