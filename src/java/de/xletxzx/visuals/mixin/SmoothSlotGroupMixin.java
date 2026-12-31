//#file MC >= 26.4
package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.Glide;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Mixin;

/** Smooth Scroll in 26.4: there every slot is a button of its own, the creative ones glide (see SmoothSlotsMixin). */
@Mixin(SlotGroup.class)
public abstract class SmoothSlotGroupMixin {
    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget;extractRenderState(Lnet/minecraft/client/gui/GuiGraphics;)V"), require = 0)
    private void xletxzx$slot(SlotWidget s, GuiGraphics g, Operation<Void> draw) {
        if (Glide.slots == 0 || s.slot().container instanceof Inventory) { draw.call(s, g); return; }
        Glide.creativeBox(g, Glide.slots);
        draw.call(s, g);
        Glide.end(g);
    }
}