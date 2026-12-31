package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.xletxzx.visuals.Glide;
import de.xletxzx.visuals.GlideNames;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Smooth Scroll: the scroll bar of the creative inventory glides with the items. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class SmoothCreativeBarMixin {
    @Shadow private boolean scrolling;

    @ModifyExpressionValue(method = GlideNames.BG, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;scrollOffs:F", opcode = 180), require = 0)
    private float xletxzx$bar(float at) { return scrolling ? at : Glide.creativeBar((CreativeModeInventoryScreen) (Object) this, at); }
}
