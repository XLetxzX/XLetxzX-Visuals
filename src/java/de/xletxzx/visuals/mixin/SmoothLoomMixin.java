//#file MC < 26.4
package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.xletxzx.visuals.Glide;
import de.xletxzx.visuals.GlideNames;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.LoomMenu;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
//#if MC < 1.21.5
import org.spongepowered.asm.mixin.injection.ModifyArg;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Smooth Scroll: the patterns of the loom glide (4 rows of 4, 14 points each). */
@Mixin(LoomScreen.class)
public abstract class SmoothLoomMixin extends AbstractContainerScreen<LoomMenu> {
    @Shadow private int startRow;
    @Shadow private boolean scrolling;
    @Shadow private int totalRowCount() { return 0; }
    @Unique private int xletxzx$above, xletxzx$below;
    @Unique private boolean xletxzx$moving;
    //#if MC < 1.21.5
    @Unique private float xletxzx$lower;

    // the pictures of the patterns do not listen to the matrix of the menu there
    @ModifyArg(method = "renderPattern", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 0), index = 1, require = 0)
    private float xletxzx$pattern(float y) { return y + xletxzx$lower; }
    //#endif

    private SmoothLoomMixin(LoomMenu m, Inventory i, Component c) { super(m, i, c); }

    @ModifyExpressionValue(method = GlideNames.BG, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/LoomScreen;scrollOffs:F", opcode = 180), require = 0)
    private float xletxzx$bar(float at) {
        float off = Glide.LOOM.now();
        return off == 0 || scrolling ? at : Glide.bar(at, off, 14, totalRowCount() - 4);
    }

    @Inject(method = GlideNames.BG, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/LoomMenu;getSelectablePatterns()Ljava/util/List;"), require = 0)
    //#if MC >= 26.1
    private void xletxzx$start(GuiGraphics g, int mx, int my, float dt, CallbackInfo ci) {
    //#else
    private void xletxzx$start(GuiGraphics g, float dt, int mx, int my, CallbackInfo ci) {
    //#endif
        if (xletxzx$moving) return;
        float off = Glide.LOOM.rows(menu.getSelectablePatterns().size(), startRow, 14, 4);
        if (off == 0) return;
        xletxzx$moving = true;
        xletxzx$above = Glide.above(off, 14, startRow);
        xletxzx$below = Glide.below(off, 14);
        //#if MC < 1.21.5
        xletxzx$lower = off - xletxzx$above * 14;
        //#endif
        Glide.begin(g, leftPos + 60, topPos + 13, leftPos + 116, topPos + 69, off - xletxzx$above * 14);
    }

    @ModifyExpressionValue(method = GlideNames.BG, at = @At(value = "CONSTANT", args = "intValue=4", ordinal = 0), require = 0)
    private int xletxzx$count(int rows) { return rows + xletxzx$above + xletxzx$below; }
    @ModifyExpressionValue(method = GlideNames.BG, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/LoomScreen;startRow:I", opcode = 180), require = 0)
    private int xletxzx$from(int row) { return row - xletxzx$above; }

    @Inject(method = GlideNames.BG, at = @At("RETURN"), require = 0)
    //#if MC >= 26.1
    private void xletxzx$stop(GuiGraphics g, int mx, int my, float dt, CallbackInfo ci) {
    //#else
    private void xletxzx$stop(GuiGraphics g, float dt, int mx, int my, CallbackInfo ci) {
    //#endif
        if (!xletxzx$moving) return;
        xletxzx$moving = false;
        xletxzx$above = xletxzx$below = 0;
        //#if MC < 1.21.5
        xletxzx$lower = 0;
        //#endif
        Glide.end(g);
    }
}
