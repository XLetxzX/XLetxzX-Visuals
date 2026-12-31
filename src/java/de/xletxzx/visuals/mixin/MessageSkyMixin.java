package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.XTitleScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The background of our title screen behind the short messages ("Saving world", "Disconnecting" ...). */
@Mixin(value = GenericMessageScreen.class, priority = 100)
public abstract class MessageSkyMixin {
    //#if MC >= 26.4
    //$$ @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$messageSky(GuiGraphics g, CallbackInfo ci) {
    //#else
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$messageSky(GuiGraphics g, int mx, int my, float pt, CallbackInfo ci) {
    //#endif
        if (XTitleScreen.menuBackground(g)) ci.cancel();
    }
}
