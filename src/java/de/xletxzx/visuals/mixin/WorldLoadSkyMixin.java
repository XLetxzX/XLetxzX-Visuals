package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.XTitleScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The background of our title screen while a world or server is being loaded; going through a portal still shows the portal. */
@Mixin(value = LevelLoadingScreen.class, priority = 100)
public abstract class WorldLoadSkyMixin {
    //#if MC >= 26.1
    //$$ // not checked there yet: MenuSkyMixin takes the turning picture
    //#elif MC >= 1.21.9
    @Shadow private LevelLoadingScreen.Reason reason;

    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$worldSky(GuiGraphics g, int mx, int my, float pt, CallbackInfo ci) {
        if (reason == LevelLoadingScreen.Reason.OTHER && XTitleScreen.menuBackground(g)) ci.cancel();
    }
    //#endif
}
