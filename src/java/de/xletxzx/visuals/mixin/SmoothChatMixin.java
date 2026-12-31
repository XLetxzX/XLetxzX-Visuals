package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.Glide;
import de.xletxzx.visuals.GlideNames;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Smooth Scroll: the open chat glides when you scroll. A new message does not start it. */
@Mixin(ChatComponent.class)
public abstract class SmoothChatMixin {
    @Shadow private int chatScrollbarPos;
    @Shadow private int getLineHeight() { return 9; }
    //#if MC >= 1.21.11
    @Shadow private double getScale() { return 1; }
    //#else
    @Shadow public abstract double getScale();
    //#endif
    @Shadow public abstract int getLinesPerPage();
    @Unique private int xletxzx$was, xletxzx$newer, xletxzx$older;
    @Unique private boolean xletxzx$message, xletxzx$moving;

    @WrapOperation(method = "addMessageToDisplayQueue", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;scrollChat(I)V"), require = 0)
    private void xletxzx$stay(ChatComponent chat, int lines, Operation<Void> scroll) {
        xletxzx$message = true;
        scroll.call(chat, lines);
        xletxzx$message = false;
    }

    @Inject(method = "scrollChat", at = @At("HEAD"), require = 0)
    private void xletxzx$before(int lines, CallbackInfo ci) { xletxzx$was = chatScrollbarPos; }
    @Inject(method = "scrollChat", at = @At("RETURN"), require = 0)
    private void xletxzx$after(int lines, CallbackInfo ci) {
        if (!xletxzx$message && chatScrollbarPos != xletxzx$was) Glide.CHAT.push((xletxzx$was - chatScrollbarPos) * getLineHeight(), getLinesPerPage() * getLineHeight());
    }
    @Inject(method = "resetChatScroll", at = @At("HEAD"), require = 0)
    private void xletxzx$reset(CallbackInfo ci) { Glide.CHAT.stop(); }

    @Inject(method = GlideNames.CHAT, at = @At("HEAD"), require = 0)
    //#if MC >= 26.4
    private void xletxzx$start(GuiGraphics g, Font font, int ticks, ChatComponent.DisplayMode mode, boolean cursor, CallbackInfo ci) {
        if (!mode.foreground) return;
    //#elif MC >= 26.1
    private void xletxzx$start(GuiGraphics g, Font font, int ticks, int mx, int my, ChatComponent.DisplayMode mode, boolean cursor, CallbackInfo ci) {
        if (!mode.foreground) return;
    //#elif MC >= 1.21.11
    private void xletxzx$start(GuiGraphics g, Font font, int ticks, int mx, int my, boolean open, boolean cursor, CallbackInfo ci) {
        if (!open) return;
    //#else
    private void xletxzx$start(GuiGraphics g, int ticks, int mx, int my, boolean open, CallbackInfo ci) {
        if (!open) return;
    //#endif
        float off = Glide.CHAT.step();
        if (off == 0) return;
        int h = getLineHeight(), bottom = g.guiHeight() - 40;
        float s = (float) getScale();
        xletxzx$moving = true;
        xletxzx$newer = Math.min(chatScrollbarPos, Glide.below(off, h));
        xletxzx$older = Glide.above(off, h, Integer.MAX_VALUE);
        Glide.begin(g, 0, bottom - (int) Math.ceil(getLinesPerPage() * h * s), g.guiWidth(), bottom, off * s);
    }

    // while it glides, a few more lines are drawn: newer ones under the first line, older ones above the last line
    //#if MC >= 1.21.11
    @ModifyExpressionValue(method = "forEachLine", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/ChatComponent;chatScrollbarPos:I", opcode = 180), require = 0)
    private int xletxzx$from(int pos) { return pos - xletxzx$newer; }
    @ModifyExpressionValue(method = "forEachLine", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;getLinesPerPage()I"), require = 0)
    private int xletxzx$count(int lines) { return lines + xletxzx$newer + xletxzx$older; }
    @ModifyArg(method = "forEachLine", at = @At(value = "INVOKE", target = GlideNames.LINE), index = 1, require = 0)
    private int xletxzx$place(int line) { return line - xletxzx$newer; }
    //#elif MC >= 1.21.6
    @ModifyExpressionValue(method = "forEachLine", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/ChatComponent;chatScrollbarPos:I", opcode = 180), require = 0)
    private int xletxzx$from(int pos) { return pos - xletxzx$newer; }
    @ModifyVariable(method = "forEachLine", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private int xletxzx$count(int lines) { return lines + xletxzx$newer + xletxzx$older; }
    @ModifyVariable(method = "forEachLine", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private int xletxzx$place(int bottom) { return bottom + xletxzx$newer * getLineHeight(); }
    //#else
    @ModifyExpressionValue(method = "render", at = {@At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/ChatComponent;chatScrollbarPos:I", opcode = 180, ordinal = 0), @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/ChatComponent;chatScrollbarPos:I", opcode = 180, ordinal = 1)}, require = 0)
    private int xletxzx$from(int pos) { return pos - xletxzx$newer; }
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;getLinesPerPage()I"), require = 0)
    private int xletxzx$count(int lines) { return lines + xletxzx$newer + xletxzx$older; }
    @ModifyVariable(method = "render", at = @At(value = "STORE", ordinal = 0), index = 32, require = 0)
    private int xletxzx$place(int y) { return y + xletxzx$newer * getLineHeight(); }
    //#endif

    @Inject(method = GlideNames.CHAT, at = @At("RETURN"), require = 0)
    //#if MC >= 26.4
    private void xletxzx$stop(GuiGraphics g, Font font, int ticks, ChatComponent.DisplayMode mode, boolean cursor, CallbackInfo ci) {
    //#elif MC >= 26.1
    private void xletxzx$stop(GuiGraphics g, Font font, int ticks, int mx, int my, ChatComponent.DisplayMode mode, boolean cursor, CallbackInfo ci) {
    //#elif MC >= 1.21.11
    private void xletxzx$stop(GuiGraphics g, Font font, int ticks, int mx, int my, boolean open, boolean cursor, CallbackInfo ci) {
    //#else
    private void xletxzx$stop(GuiGraphics g, int ticks, int mx, int my, boolean open, CallbackInfo ci) {
    //#endif
        if (!xletxzx$moving) return;
        xletxzx$moving = false;
        xletxzx$newer = xletxzx$older = 0;
        Glide.end(g);
    }
}
