//#file MC < 26.4
package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.xletxzx.visuals.Glide;
import de.xletxzx.visuals.GlideNames;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Smooth Scroll: the trades of a villager glide (7 rows, 20 points each). */
@Mixin(MerchantScreen.class)
public abstract class SmoothTradesMixin extends AbstractContainerScreen<MerchantMenu> {
    //#if MC >= 26.1
    @Shadow private int scrollOff;
    //#else
    @Shadow int scrollOff;
    //#endif
    @Unique private int xletxzx$above, xletxzx$below;
    @Unique private boolean xletxzx$moving;

    private SmoothTradesMixin(MerchantMenu m, Inventory i, Component c) { super(m, i, c); }

    @Inject(method = GlideNames.TRADES, at = @At(value = "INVOKE", target = GlideNames.SCROLLER, shift = At.Shift.AFTER), require = 0)
    private void xletxzx$start(GuiGraphics g, int mx, int my, float dt, CallbackInfo ci) {
        float off = Glide.TRADES.rows(menu.getOffers().size(), scrollOff, 20, 7);
        if (off == 0) return;
        xletxzx$moving = true;
        xletxzx$above = Glide.above(off, 20, scrollOff);
        xletxzx$below = Glide.below(off, 20);
        Glide.begin(g, leftPos + 5, topPos + 18, leftPos + 94, topPos + 158, off - xletxzx$above * 20);
    }

    @ModifyExpressionValue(method = GlideNames.TRADES, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/MerchantScreen;scrollOff:I", opcode = 180, ordinal = 0), require = 0)
    private int xletxzx$from(int row) { return row - xletxzx$above; }
    @ModifyExpressionValue(method = GlideNames.TRADES, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/MerchantScreen;scrollOff:I", opcode = 180, ordinal = 1), require = 0)
    private int xletxzx$to(int row) { return row + xletxzx$below; }

    @Inject(method = GlideNames.TRADES, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/MerchantScreen;shopItem:I", opcode = 180, ordinal = 0), require = 0)
    private void xletxzx$stop(GuiGraphics g, int mx, int my, float dt, CallbackInfo ci) {
        if (!xletxzx$moving) return;
        xletxzx$moving = false;
        xletxzx$above = xletxzx$below = 0;
        Glide.end(g);
    }
}
