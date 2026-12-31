package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.TitleGuard;
import de.xletxzx.visuals.XTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Options, Mods, joining a server and the other menus outside of a world have the same background as our title screen
 * (user 2026-12-31) instead of Minecraft's turning picture with blur. In a world nothing changes. Only when our title
 * screen is shown. Other mods are the reason for the small steps: WalksyLib gives the Mods screen a renderBackground of
 * its own that only calls renderPanorama and renderBlurredBackground; PolyPlus draws its own picture in the same places,
 * so ours has to be first (low priority number = first at HEAD).
 */
@Mixin(value = Screen.class, priority = 100)
public abstract class MenuSkyMixin {
    //#if MC >= 26.4
    //$$ @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$menuSky(GuiGraphics g, CallbackInfo ci) {
    //#else
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$menuSky(GuiGraphics g, int mx, int my, float pt, CallbackInfo ci) {
    //#endif
        if (Minecraft.getInstance().level == null && XTitleScreen.menuBackground(g)) ci.cancel();
    }

    /** Everything that still shows the turning picture (also while a world is being loaded). */
    //#if MC >= 26.4
    //$$ @Inject(method = "renderPanorama(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$menuSky2(GuiGraphics g, CallbackInfo ci) {
    //#else
    @Inject(method = "renderPanorama(Lnet/minecraft/client/gui/GuiGraphics;F)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$menuSky2(GuiGraphics g, float pt, CallbackInfo ci) {
    //#endif
        if (XTitleScreen.menuBackground(g)) ci.cancel();
    }

    /** Right after it our background stays sharp ... */
    //#if MC < 1.21.6
    //$$ @Inject(method = "renderBlurredBackground()V", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$noBlur(CallbackInfo ci) {
    //#else
    @Inject(method = "renderBlurredBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$noBlur(GuiGraphics g, CallbackInfo ci) {
    //#endif
        if (XTitleScreen.menuJustDrawn()) ci.cancel();
    }

    /** ... and does not get darker. */
    @Inject(method = "renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$noDark(GuiGraphics g, CallbackInfo ci) {
        if (XTitleScreen.menuJustDrawn()) ci.cancel();
    }
}
