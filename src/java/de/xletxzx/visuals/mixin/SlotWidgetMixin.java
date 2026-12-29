//#file MC >= 26.4
package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.ItemScale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Since 26.4 every slot is an own widget: Item Scale, and no other tooltip while the shulker window is held. */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
    @WrapOperation(method = "extractWidgetRenderState", at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;III)V"),
        @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fakeItem(Lnet/minecraft/world/item/ItemStack;III)V")}, require = 0)
    private void xletxzx$size(GuiGraphics ctx, ItemStack stack, int x, int y, int seed, Operation<Void> original) {
        float f = ItemScale.of(2, stack);
        if (f != 1f) ItemScale.push(ctx, x, y, f);
        original.call(ctx, stack, x, y, seed);
        if (f != 1f) ItemScale.pop(ctx);
    }

    @Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$held(GuiGraphics g, CallbackInfo ci) {
        if (de.xletxzx.visuals.ShulkerTip.held()) ci.cancel();
    }
}