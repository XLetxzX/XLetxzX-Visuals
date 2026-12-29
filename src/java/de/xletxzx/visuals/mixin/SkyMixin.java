package de.xletxzx.visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.xletxzx.visuals.CustomSky;
import de.xletxzx.visuals.SkyDraw;
import de.xletxzx.visuals.SkyPacks;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC >= 26.1
//$$ import net.minecraft.client.renderer.state.level.SkyRenderState;
//#elif MC >= 1.21.11
import net.minecraft.client.renderer.state.SkyRenderState;
//#endif
//#if MC >= 1.21.11
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.MoonPhase;
//#else
//$$ import net.minecraft.client.renderer.MultiBufferSource;
//#endif
//#if MC >= 26.3
//$$ import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
//$$ import com.mojang.renderpearl.api.commands.RenderPass;
//$$ import de.xletxzx.visuals.SkyGl;
//$$ import org.joml.Vector3fc;
//$$ import org.joml.Vector4fc;
//#endif
//#if MC < 1.21.8
//$$ import net.minecraft.client.renderer.FogParameters;
//#endif

/** Extras > Custom Sky: our own sky instead of Minecraft's one. Extras > Skys: the sky of a resource pack on top of it. */
@Mixin(SkyRenderer.class)
public abstract class SkyMixin {
    //#if MC >= 1.21.11
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void xletxzx$skyState(ClientLevel level, float partial, Camera camera, SkyRenderState state, CallbackInfo ci) { SkyDraw.state(state.sunAngle, state.rainBrightness); }
    //#endif

    //#if MC >= 26.3
    //$$ // 26.3 draws everything in one go, so new things are made before it is opened
    //$$ @Unique private boolean xletxzx$own;
    //$$
    //#if MC >= 26.4
    //$$ @Inject(method = "prepare", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$before(SkyRenderState state, CallbackInfo ci) {
    //#else
    //$$ @Inject(method = "render", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$before(GpuBufferSlice fog, SkyRenderState state, CallbackInfo ci) {
    //#endif
    //$$     xletxzx$own = CustomSky.first() && SkyDraw.prepare();
    //$$     if (!xletxzx$own) SkyPacks.prepare();
    //$$ }
    //$$
    //$$ @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$sky(RenderPass pass, Vector3fc color, CallbackInfo ci) {
    //$$     SkyGl.pass = pass;
    //$$     if (xletxzx$own && SkyDraw.sky()) ci.cancel();
    //$$ }
    //$$
    //$$ @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$sunrise(RenderPass pass, PoseStack pose, float angle, Vector4fc color, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //$$
    //$$ @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$lights(RenderPass pass, PoseStack pose, float sun, float moon, float stars, MoonPhase phase, float rain, float bright, CallbackInfo ci) {
    //$$     SkyGl.pass = pass;
    //$$     if (CustomSky.active()) SkyDraw.sunAndMoon(sun, moon); else SkyPacks.draw();
    //$$ }
    //$$
    //$$ @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$sun(RenderPass pass, float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //$$
    //$$ @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$moon(RenderPass pass, MoonPhase phase, float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //$$
    //$$ @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$stars(RenderPass pass, float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active() || SkyPacks.active()) ci.cancel(); }
    //$$
    //$$ @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true, require = 0)
    //#if MC >= 26.4
    //$$ private void xletxzx$dark(RenderPass pass, org.joml.Vector4f fog, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //#else
    //$$ private void xletxzx$dark(RenderPass pass, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //#endif
    //$$
    //$$ @Inject(method = "renderEndSky", at = @At("TAIL"), require = 0)
    //$$ private void xletxzx$end(RenderPass pass, CallbackInfo ci) { SkyGl.pass = pass; SkyPacks.draw(); }
    //#else
    /** True = our own sky is drawn instead of Minecraft's. */
    @Unique private static boolean xletxzx$own() {
        SkyDraw.stateFromWorld();
        if (SkyDraw.prepare() && SkyDraw.sky()) return true;
        SkyPacks.prepare();
        return false;
    }

    @Inject(method = "renderEndSky", at = @At("TAIL"), require = 0)
    private void xletxzx$end(CallbackInfo ci) { if (SkyPacks.prepare()) SkyPacks.draw(); }
    //#endif

    //#if MC >= 1.21.11 && MC < 26.3
    @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$sky(int color, CallbackInfo ci) { if (xletxzx$own()) ci.cancel(); }

    @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$sunrise(PoseStack pose, float angle, int color, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }

    @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), require = 0)
    private void xletxzx$lights(PoseStack pose, float sun, float moon, float stars, MoonPhase phase, float rain, float bright, CallbackInfo ci) {
        if (CustomSky.active()) SkyDraw.sunAndMoon(sun, moon); else SkyPacks.draw();
    }

    @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$sun(float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }

    @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$moon(MoonPhase phase, float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //#endif

    //#if MC < 1.21.11
    //$$ @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$sky(float r, float g, float b, CallbackInfo ci) { if (xletxzx$own()) ci.cancel(); }
    //$$
    //$$ @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$sunrise(PoseStack pose, MultiBufferSource.BufferSource buffers, float angle, int color, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //$$
    //$$ @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$sun(float a, MultiBufferSource buffers, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //$$
    //$$ @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$moon(int phase, float a, MultiBufferSource buffers, PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //$$
    //$$ /** day = 0 - 1, the sun and the moon stand opposite each other. The sunset waits in the buffers and belongs under the sky pack. */
    //$$ @Unique private static void xletxzx$lights(MultiBufferSource.BufferSource buffers, float day) {
    //$$     buffers.endBatch();
    //$$     float sun = day * (float) (Math.PI * 2);
    //$$     if (CustomSky.active()) SkyDraw.sunAndMoon(sun, sun + (float) Math.PI); else SkyPacks.draw();
    //$$ }
    //#endif

    //#if MC < 1.21.8
    //$$ @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$lights(PoseStack pose, MultiBufferSource.BufferSource buffers, float day, int phase, float rain, float bright, FogParameters fog, CallbackInfo ci) { xletxzx$lights(buffers, day); }
    //$$
    //$$ @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$stars(FogParameters fog, float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active() || SkyPacks.active()) ci.cancel(); }
    //$$
    //$$ @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$dark(PoseStack pose, CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //#elif MC < 1.21.11
    //$$ @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$lights(PoseStack pose, MultiBufferSource.BufferSource buffers, float day, int phase, float rain, float bright, CallbackInfo ci) { xletxzx$lights(buffers, day); }
    //#endif

    //#if MC >= 1.21.8 && MC < 26.3
    @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$stars(float a, PoseStack pose, CallbackInfo ci) { if (CustomSky.active() || SkyPacks.active()) ci.cancel(); }

    @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$dark(CallbackInfo ci) { if (CustomSky.active()) ci.cancel(); }
    //#endif
}