//#file MC >= 1.21.11 && MC < 26.1
package de.xletxzx.visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.xletxzx.visuals.CustomSky;
import de.xletxzx.visuals.SkyDraw;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extras > Custom Sky: our own sky instead of Minecraft's one (only in worlds with a normal sky). */
@Mixin(SkyRenderer.class)
public abstract class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void xletxzx$skyState(ClientLevel level, float partial, Camera camera, SkyRenderState state, CallbackInfo ci) { SkyDraw.state(state); }

    @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$sky(int color, CallbackInfo ci) { if (SkyDraw.sky()) ci.cancel(); }

    @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$sunrise(PoseStack pose, float angle, int color, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }

    @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), require = 0)
    private void xletxzx$lights(PoseStack pose, float sun, float moon, float stars, MoonPhase phase, float rain, float bright, CallbackInfo ci) {
        if (CustomSky.active()) SkyDraw.sunAndMoon(sun, moon);
    }

    @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$sun(float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }

    @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$moon(MoonPhase phase, float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }

    @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$stars(float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }

    @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$dark(CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
}