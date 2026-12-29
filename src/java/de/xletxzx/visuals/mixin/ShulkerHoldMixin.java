//#file MC >= 26.4
package de.xletxzx.visuals.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shulker Box Tooltip: with the hold key the window stays where it is (older versions: ShulkerLockMixin). */
@Mixin(AbstractContainerScreen.class)
public abstract class ShulkerHoldMixin {
    @Shadow protected abstract SlotWidget getHoveredSlot();

    @Inject(method = "extractContents", at = @At("HEAD"), require = 0)
    private void xletxzx$hold(GuiGraphics g, CallbackInfo ci) {
        AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) (Object) this;
        SlotWidget over = getHoveredSlot();
        de.xletxzx.visuals.ShulkerTip.hold((Screen) s, g, over == null ? ItemStack.EMPTY : over.slot().getItem(), !s.getMenu().getCarried().isEmpty(), g.mouseX(), g.mouseY());
    }
}