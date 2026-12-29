//#file MC < 1.21.5
package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.Config;
import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Extras > Simply No Shading, clouds in 1.21.4: the brightness of their sides is still in the code there, not in a shader file (Tweaks). */
@Mixin(CloudRenderer.class)
public abstract class NoShadeCloudMixin {
    @Unique
    private static float xletxzx$side(float old) {
        try {
            Config.Light l = Config.get().light;
            return l != null && l.noShade ? 1f : old;
        } catch (Throwable t) { return old; }
    }

    @ModifyArg(method = "buildMesh", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 1, require = 0)
    private float xletxzx$red(float v) { return xletxzx$side(v); }

    @ModifyArg(method = "buildMesh", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 2, require = 0)
    private float xletxzx$green(float v) { return xletxzx$side(v); }

    @ModifyArg(method = "buildMesh", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"), index = 3, require = 0)
    private float xletxzx$blue(float v) { return xletxzx$side(v); }
}
