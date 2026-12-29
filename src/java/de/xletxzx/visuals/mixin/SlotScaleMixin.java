package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.ItemScale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extras > Item Scale: items in the inventory, in chests and at the mouse (number and durability bar keep their size). */
@Mixin(AbstractContainerScreen.class)
public abstract class SlotScaleMixin {
    //#if MC < 26.4
    //#if MC >= 26.1
    //$$ @WrapOperation(method = "extractSlot", at = {
    //$$     @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;III)V"),
    //$$     @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fakeItem(Lnet/minecraft/world/item/ItemStack;III)V")}, require = 0)
    //#else
    @WrapOperation(method = "renderSlot", at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;III)V"),
        @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderFakeItem(Lnet/minecraft/world/item/ItemStack;III)V")}, require = 0)
    //#endif
    private void xletxzx$size(GuiGraphics ctx, ItemStack stack, int x, int y, int seed, Operation<Void> original) {
        float f = ItemScale.of(2, stack);
        if (f != 1f) ItemScale.push(ctx, x, y, f);
        original.call(ctx, stack, x, y, seed);
        if (f != 1f) ItemScale.pop(ctx);
    }
    //#endif

    //#if MC >= 26.1
    //$$ @WrapOperation(method = "extractFloatingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;II)V"), require = 0)
    //#else
    @WrapOperation(method = "renderFloatingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;II)V"), require = 0)
    //#endif
    private void xletxzx$sizeAtMouse(GuiGraphics ctx, ItemStack stack, int x, int y, Operation<Void> original) {
        float f = ItemScale.of(2, stack);
        if (f != 1f) ItemScale.push(ctx, x, y, f);
        original.call(ctx, stack, x, y);
        if (f != 1f) ItemScale.pop(ctx);
    }
}