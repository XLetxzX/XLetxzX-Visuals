package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.TitleGuard;
import de.xletxzx.visuals.XTitleScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clean start (user 2026-12-30 / 31): the loading screen already has the sky of our title screen instead of red (another
 * background is chosen: only dark), and it goes over into the title screen faster (0.4 instead of 1 second for each half).
 * Only when our title screen is shown.
 */
@Mixin(net.minecraft.client.gui.screens.LoadingOverlay.class)
public abstract class CleanStartMixin {
    /** How strong Minecraft would draw its colour right now (0..255): the sky takes it over. */
    @Unique private int xletxzx$strong = 255;

    //#if MC >= 26.1
    //$$ @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"), require = 0)
    //#else
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"), require = 0)
    //#endif
    private int xletxzx$dark(int color) {
        try { return TitleGuard.on() ? 0xFF08080C : color; } catch (Throwable t) { return color; }
    }

    //#if MC >= 26.4
    //$$ @ModifyExpressionValue(method = "fadeOutAnim", at = @At(value = "CONSTANT", args = "floatValue=1000.0"), require = 0)
    //#elif MC >= 26.1
    //$$ @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "CONSTANT", args = "floatValue=1000.0"), require = 0)
    //#else
    @ModifyExpressionValue(method = "render", at = @At(value = "CONSTANT", args = "floatValue=1000.0"), require = 0)
    //#endif
    private float xletxzx$fast(float ms) {
        try { return TitleGuard.on() ? 400f : ms; } catch (Throwable t) { return ms; }
    }

    //#if MC >= 26.1
    //$$ @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"), require = 0)
    //#elif MC < 1.21.6
    //$$ @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"), require = 0)
    //#else
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"), require = 0)
    //#endif
    //#if MC >= 1.21.6
    private void xletxzx$noFill(GuiGraphics g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        xletxzx$strong = color >>> 24;
        if (!XTitleScreen.skyOn()) original.call(g, x0, y0, x1, y1, color);
    }
    //#else
    //$$ // the dark layer stays here: things in front (the figure) would shine through the sky while it fades
    //$$ private void xletxzx$noFill(GuiGraphics g, net.minecraft.client.renderer.RenderType type, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
    //$$     xletxzx$strong = color >>> 24;
    //$$     original.call(g, type, x0, y0, x1, y1, color);
    //$$ }
    //#endif

    // right before the size of the logo is worked out: the background is done, the logo and the bar come on top
    //#if MC >= 26.4
    //$$ @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D", ordinal = 0), require = 0)
    //$$ private void xletxzx$sky(GuiGraphics g, CallbackInfo ci) {
    //#elif MC >= 26.1
    //$$ @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D", ordinal = 0), require = 0)
    //$$ private void xletxzx$sky(GuiGraphics g, int mx, int my, float pt, CallbackInfo ci) {
    //#else
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D", ordinal = 0), require = 0)
    private void xletxzx$sky(GuiGraphics g, int mx, int my, float pt, CallbackInfo ci) {
    //#endif
        if (XTitleScreen.skyOn()) XTitleScreen.loadingSky(g, xletxzx$strong / 255f);
        xletxzx$strong = 255;
    }
}
