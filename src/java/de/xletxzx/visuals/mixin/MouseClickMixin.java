package de.xletxzx.visuals.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every press of a mouse button is counted before Minecraft gets it (CPS and the clicks in our menus). */
@Mixin(MouseHandler.class)
public abstract class MouseClickMixin {
    //#if MC >= 26.3
    //$$ @Inject(method = "onButton", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$click(long window, net.minecraft.client.input.MouseButtonInfo b, int action, CallbackInfo ci) {
    //$$     if (action == 1 && (b.button() == 1 || b.button() == 3)) de.xletxzx.visuals.XLetxzXVisuals.clicked(b.button() == 1);
    //$$ }
    //#elif MC >= 1.21.9
    @Inject(method = "onButton", at = @At("HEAD"), require = 0)
    private void xletxzx$click(long window, net.minecraft.client.input.MouseButtonInfo b, int action, CallbackInfo ci) {
        if (action == 1 && (b.button() == 0 || b.button() == 1)) de.xletxzx.visuals.XLetxzXVisuals.clicked(b.button() == 0);
    }
    //#else
    //$$ @Inject(method = "onPress", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$click(long window, int button, int action, int mods, CallbackInfo ci) {
    //$$     if (action == 1 && (button == 0 || button == 1)) de.xletxzx.visuals.XLetxzXVisuals.clicked(button == 0);
    //$$ }
    //#endif
}
