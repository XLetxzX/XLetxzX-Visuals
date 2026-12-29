package de.xletxzx.visuals.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import de.xletxzx.visuals.ShulkerTip;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shulker Box Tooltip: its keys (Shift, Alt, Ctrl) only count while you point at a box, so they may be the same as
 * sneaking, sprinting or freelook: not shown as a conflict, and before 1.21.9 (one key = one action) the other action keeps the key.
 */
@Mixin(KeyMapping.class)
public abstract class ShulkerKeysMixin {
    @Inject(method = "same", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$shared(KeyMapping other, CallbackInfoReturnable<Boolean> cir) {
        if (ShulkerTip.isKey(this) || ShulkerTip.isKey(other)) cir.setReturnValue(false);
    }

    //#if MC < 1.21.9
    //$$ @Shadow @org.spongepowered.asm.mixin.Final private static java.util.Map<String, KeyMapping> ALL;
    //$$ @Shadow @org.spongepowered.asm.mixin.Final private static java.util.Map<InputConstants.Key, KeyMapping> MAP;
    //$$ @Shadow private InputConstants.Key key;
    //$$
    //$$ @Inject(method = "resetMapping", at = @At("TAIL"), require = 0)
    //$$ private static void xletxzx$others(CallbackInfo ci) {
    //$$     for (KeyMapping k : ALL.values()) if (!ShulkerTip.isKey(k)) MAP.put(((ShulkerKeysMixin) (Object) k).key, k);
    //$$ }
    //#endif
}