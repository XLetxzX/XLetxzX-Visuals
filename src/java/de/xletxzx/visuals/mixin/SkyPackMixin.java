//#file MC >= 1.21.11 && MC < 26.1
package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.CustomSky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Custom Sky goes first: sky packs (drawn by Skyboxify) pause while it is on, otherwise they would lie on top of it. */
@Pseudo
@Mixin(targets = "btw.lowercase.skyboxify.skybox.SkyboxManager", remap = false)
public abstract class SkyPackMixin {
    @Inject(method = "isEnabled", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void xletxzx$customSkyFirst(CallbackInfoReturnable<Boolean> cir) { if (CustomSky.first()) cir.setReturnValue(false); }
}
