//#file MC < 26.4
package de.xletxzx.visuals.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shulker Box Tooltip: with the hold key the window stays where it is. */
@Mixin(AbstractContainerScreen.class)
public abstract class ShulkerLockMixin {
    @Shadow protected Slot hoveredSlot;

    //#if MC >= 26.1
    //$$ @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true, require = 0)
    //#else
    @Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true, require = 0)
    //#endif
    private void xletxzx$hold(GuiGraphics g, int mx, int my, CallbackInfo ci) {
        AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) (Object) this;
        ItemStack over = hoveredSlot == null ? ItemStack.EMPTY : hoveredSlot.getItem();
        if (de.xletxzx.visuals.ShulkerTip.hold((Screen) s, g, over, !s.getMenu().getCarried().isEmpty(), mx, my)) ci.cancel();
    }
}