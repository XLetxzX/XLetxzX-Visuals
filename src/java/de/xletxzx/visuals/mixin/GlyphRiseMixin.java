package de.xletxzx.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Letters between two pixels: a font file can only say whole pixels ("ascent"). Our fonts xletxzx:rise1-16 write
 * -(1000 + n) there, which means "n quarter pixels higher than a normal letter". Used by the wave of Animated Names.
 * Every other font keeps its value.
 */
@Mixin(targets = "net.minecraft.client.gui.font.providers.BitmapProvider$Glyph$1")
public abstract class GlyphRiseMixin {
    @Inject(method = "getBearingTop", at = @At("RETURN"), cancellable = true)
    private void xletxzx$rise(CallbackInfoReturnable<Float> cir) {
        float v = cir.getReturnValueF();
        if (v <= -1000f && v >= -1016f) cir.setReturnValue(7f + (-v - 1000f) / 4f);
    }
}
