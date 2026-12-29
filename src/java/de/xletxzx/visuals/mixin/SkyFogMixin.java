package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.CustomSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
//#if MC >= 1.21.8
import net.minecraft.client.renderer.fog.FogRenderer;
//#else
//$$ import net.minecraft.client.renderer.FogRenderer;
//#endif
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Custom Sky: the land far away melts into the colour of the sky. Water, lava, blindness and darkness stay as they are. */
@Mixin(FogRenderer.class)
public abstract class SkyFogMixin {
    //#if MC >= 26.1
    //$$ @Inject(method = "computeFogColor", at = @At("RETURN"), require = 0)
    //$$ private void xletxzx$skyFog(Camera camera, float partial, ClientLevel level, int distance, float dark, Vector4f color, CallbackInfo ci) { xletxzx$fog(camera, color); }
    //#elif MC >= 1.21.11
    @Inject(method = "computeFogColor", at = @At("RETURN"), require = 0)
    private void xletxzx$skyFog(Camera camera, float partial, ClientLevel level, int distance, float dark, CallbackInfoReturnable<Vector4f> cir) { xletxzx$fog(camera, cir.getReturnValue()); }
    //#elif MC >= 1.21.8
    //$$ @Inject(method = "computeFogColor", at = @At("RETURN"), require = 0)
    //$$ private void xletxzx$skyFog(Camera camera, float partial, ClientLevel level, int distance, float dark, boolean thick, CallbackInfoReturnable<Vector4f> cir) { xletxzx$fog(camera, cir.getReturnValue()); }
    //#else
    //$$ @Inject(method = "computeFogColor", at = @At("RETURN"), require = 0)
    //$$ private static void xletxzx$skyFog(Camera camera, float partial, ClientLevel level, int distance, float dark, CallbackInfoReturnable<Vector4f> cir) { xletxzx$fog(camera, cir.getReturnValue()); }
    //#endif

    @Unique private static void xletxzx$fog(Camera camera, Vector4f color) {
        try {
            //#if MC >= 26.4
            //$$ if (!CustomSky.active() || camera.getFogType() != FogType.NONE && camera.getFogType() != FogType.ATMOSPHERIC) return;
            //#else
            if (!CustomSky.active() || camera.getFluidInCamera() != FogType.NONE) return;
            //#endif
            //#if MC >= 1.21.11
            var who = camera.entity();
            //#else
            //$$ var who = camera.getEntity();
            //#endif
            if (who instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS))) return;
            CustomSky.fog(color);
        } catch (Throwable ignored) {}
    }
}