package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.Glide;
import de.xletxzx.visuals.GlideNames;
import de.xletxzx.visuals.SmoothScroll;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Smooth Scroll: the frame of the chosen slot glides in the hotbar. The item itself changes at once like always. */
@Mixin(Gui.class)
public abstract class SmoothHotbarMixin {
    @Shadow @Final private Minecraft minecraft;
    @Unique private int xletxzx$slot;
    @Unique private boolean xletxzx$moving;

    @Inject(method = "renderItemHotbar", at = @At(value = "INVOKE", target = GlideNames.SPRITE, ordinal = 1), require = 0)
    //#if MC >= 26.4
    private void xletxzx$start(GuiGraphics g, CallbackInfo ci) {
    //#else
    private void xletxzx$start(GuiGraphics g, DeltaTracker d, CallbackInfo ci) {
    //#endif
        if (!SmoothScroll.lists() || minecraft.player == null) return;
        int slot = de.xletxzx.visuals.V.selectedSlot(minecraft.player.getInventory());
        float off = Glide.HOTBAR.rows(0, slot, -20, 9);
        if (Math.abs(slot - xletxzx$slot) == 8) { Glide.HOTBAR.stop(); off = 0; }   // from the last to the first slot: not across the whole bar
        xletxzx$slot = slot;
        if (off == 0) return;
        xletxzx$moving = true;
        g.pose().pushMatrix();
        g.pose().translate(off, 0f);
    }

    @Inject(method = "renderItemHotbar", at = @At(value = "INVOKE", target = GlideNames.SPRITE, ordinal = 1, shift = At.Shift.AFTER), require = 0)
    //#if MC >= 26.4
    private void xletxzx$stop(GuiGraphics g, CallbackInfo ci) {
    //#else
    private void xletxzx$stop(GuiGraphics g, DeltaTracker d, CallbackInfo ci) {
    //#endif
        if (!xletxzx$moving) return;
        xletxzx$moving = false;
        g.pose().popMatrix();
    }
}
