package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.Glide;
import de.xletxzx.visuals.GlideNames;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;
//#if MC >= 26.4
import org.spongepowered.asm.mixin.Shadow;
//#endif
import org.spongepowered.asm.mixin.Unique;

/** Smooth Scroll: the items of the creative inventory glide. All other windows do not scroll and are drawn as always. */
@Mixin(AbstractContainerScreen.class)
public abstract class SmoothSlotsMixin {
    @Unique private float xletxzx$off;
    //#if MC >= 26.4
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    //#endif

    @Inject(method = GlideNames.SLOTS, at = @At("HEAD"), require = 0)
    //#if MC >= 26.4
    private void xletxzx$start(GuiGraphics g, CallbackInfo ci) {
        Glide.boxX = leftPos;   // the slots count from the edge of the screen there
        Glide.boxY = topPos;
    //#elif MC >= 1.21.11
    private void xletxzx$start(GuiGraphics g, int mx, int my, CallbackInfo ci) {
    //#else
    private void xletxzx$start(GuiGraphics g, CallbackInfo ci) {
    //#endif
        xletxzx$off = (Object) this instanceof CreativeModeInventoryScreen s ? Glide.creative(s) : 0;
        //#if MC >= 26.4
        Glide.slots = xletxzx$off;   // the slots themselves: SmoothSlotGroupMixin
        //#endif
    }

    //#if MC < 26.4
    @WrapOperation(method = GlideNames.SLOTS, at = @At(value = "INVOKE", target = GlideNames.ONE_SLOT), require = 0)
    //#endif
    //#if MC < 1.21.11
    //$$ private void xletxzx$slot(AbstractContainerScreen<?> s, GuiGraphics g, Slot slot, Operation<Void> draw) {
    //$$     if (xletxzx$off == 0 || slot.container instanceof Inventory) { draw.call(s, g, slot); return; }
    //$$     Glide.creativeBox(g, xletxzx$off);
    //$$     draw.call(s, g, slot);
    //$$     Glide.end(g);
    //$$ }
    //#elif MC < 26.4
    private void xletxzx$slot(AbstractContainerScreen<?> s, GuiGraphics g, Slot slot, int mx, int my, Operation<Void> draw) {
        if (xletxzx$off == 0 || slot.container instanceof Inventory) { draw.call(s, g, slot, mx, my); return; }
        Glide.creativeBox(g, xletxzx$off);
        draw.call(s, g, slot, mx, my);
        Glide.end(g);
    }
    //#endif

    @Inject(method = GlideNames.SLOTS, at = @At("RETURN"), require = 0)
    //#if MC >= 26.4
    private void xletxzx$rest(GuiGraphics g, CallbackInfo ci) {
        Glide.slots = 0;
    //#elif MC >= 1.21.11
    private void xletxzx$rest(GuiGraphics g, int mx, int my, CallbackInfo ci) {
    //#else
    private void xletxzx$rest(GuiGraphics g, CallbackInfo ci) {
    //#endif
        if (xletxzx$off != 0) Glide.creativeRest((CreativeModeInventoryScreen) (Object) this, g, xletxzx$off);
    }
}
