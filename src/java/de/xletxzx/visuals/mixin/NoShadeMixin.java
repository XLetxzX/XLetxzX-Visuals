package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.Config;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Extras > Simply No Shading: every side of a block is equally bright (no darker sides / bottoms). */
@Mixin(ClientLevel.class)
public abstract class NoShadeMixin {
    //#if MC >= 26.1
    //$$ // 26.x: the brightness of all six sides comes from one small record
    //$$ @Inject(method = "cardinalLighting", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$noShade(CallbackInfoReturnable<net.minecraft.world.level.CardinalLighting> cir) {
    //$$     try {
    //$$         Config.Light l = Config.get().light;
    //$$         if (l != null && l.noShade) cir.setReturnValue(new net.minecraft.world.level.CardinalLighting(1f, 1f, 1f, 1f, 1f, 1f));
    //$$     } catch (Throwable ignored) {}
    //$$ }
    //#else
    @Inject(method = "getShade", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$noShade(Direction dir, boolean shade, CallbackInfoReturnable<Float> cir) {
        try {
            Config.Light l = Config.get().light;
            if (l != null && l.noShade) cir.setReturnValue(1.0f);
        } catch (Throwable ignored) {}
    }
    //#endif
}
