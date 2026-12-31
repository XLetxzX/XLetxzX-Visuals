//#file MC < 26.4
package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.Glide;
import de.xletxzx.visuals.GlideNames;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.StonecutterMenu;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Smooth Scroll: the recipes of the stonecutter glide (3 rows of 4, 18 points each). */
@Mixin(StonecutterScreen.class)
public abstract class SmoothCutterMixin extends AbstractContainerScreen<StonecutterMenu> {
    @Shadow private int startIndex;
    @Shadow private boolean scrolling;
    @Shadow protected abstract int getOffscreenRows();
    @Unique private int xletxzx$start;

    private SmoothCutterMixin(StonecutterMenu m, Inventory i, Component c) { super(m, i, c); }

    @ModifyExpressionValue(method = GlideNames.BG, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/StonecutterScreen;scrollOffs:F", opcode = 180), require = 0)
    private float xletxzx$bar(float at) {
        float off = Glide.CUTTER.now();
        return off == 0 || scrolling ? at : Glide.bar(at, off, 18, getOffscreenRows());
    }

    @WrapOperation(method = GlideNames.BG, at = @At(value = "INVOKE", target = GlideNames.BUTTONS), require = 0)
    private void xletxzx$buttons(StonecutterScreen s, GuiGraphics g, int mx, int my, int x, int y, int end, Operation<Void> draw) {
        float off = Glide.CUTTER.rows(menu.getNumberOfVisibleRecipes(), startIndex / 4, 18, 3);
        if (off == 0) { draw.call(s, g, mx, my, x, y, end); return; }
        int up = xletxzx$begin(g, x, y, off);
        draw.call(s, g, mx, my - Math.round(off), x, y - up * 18, end + Glide.below(off, 18) * 4);
        xletxzx$end(g);
    }

    @WrapOperation(method = GlideNames.BG, at = @At(value = "INVOKE", target = GlideNames.RECIPES), require = 0)
    private void xletxzx$recipes(StonecutterScreen s, GuiGraphics g, int x, int y, int end, Operation<Void> draw) {
        float off = Glide.CUTTER.now();
        if (off == 0) { draw.call(s, g, x, y, end); return; }
        int up = xletxzx$begin(g, x, y, off);
        draw.call(s, g, x, y - up * 18, end + Glide.below(off, 18) * 4);
        xletxzx$end(g);
    }

    /** The loops start at startIndex: it is lowered only while they draw. Returns the extra rows above. */
    @Unique private int xletxzx$begin(GuiGraphics g, int x, int y, float off) {
        int up = Glide.above(off, 18, startIndex / 4);
        Glide.begin(g, x, y + 1, x + 64, y + 55, off);
        xletxzx$start = startIndex;
        startIndex -= up * 4;
        return up;
    }
    @Unique private void xletxzx$end(GuiGraphics g) { startIndex = xletxzx$start; Glide.end(g); }
}
