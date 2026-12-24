package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.ItemScale;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extras > Item Scale: items in the hotbar (the number and the durability bar keep their size). */
@Mixin(Gui.class)
public abstract class HotbarScaleMixin {
    //#if MC >= 26.1
    //$$ @WrapOperation(method = "extractSlot", at = @At(value = "INVOKE",
    //$$     target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;III)V"), require = 0)
    //#else
    @WrapOperation(method = "renderSlot", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;III)V"), require = 0)
    //#endif
    private void xletxzx$size(GuiGraphics ctx, LivingEntity who, ItemStack stack, int x, int y, int seed, Operation<Void> original) {
        float f = ItemScale.of(1, stack);
        if (f != 1f) ItemScale.push(ctx, x, y, f);
        original.call(ctx, who, stack, x, y, seed);
        if (f != 1f) ItemScale.pop(ctx);
    }
}