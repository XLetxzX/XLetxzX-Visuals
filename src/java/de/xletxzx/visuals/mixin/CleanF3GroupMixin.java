//#file MC >= 26.4
package de.xletxzx.visuals.mixin;

import com.mojang.datafixers.util.Pair;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.debug.DebugColumn;
import net.minecraft.client.gui.components.debug.DebugCustomRenderer;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugGroupContents;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Clean F3: since 26.4 the debug screen is made of groups (title, facts, lines). Groups with charts stay Minecraft's. */
@Mixin(DebugGroupContents.class)
public abstract class CleanF3GroupMixin {
    @Shadow @Final private DebugGroup group;
    @Shadow @Final private List<String> lines;
    @Shadow @Final private List<Pair<String, Component>> facts;
    @Shadow @Final private List<DebugCustomRenderer> customRenderers;

    @Inject(method = "extract", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$cleanF3(GuiGraphics g, int y, Font font, DebugColumn.Side side, int screenW, CallbackInfoReturnable<Rect2i> cir) {
        try {
            if (!customRenderers.isEmpty()) return;
            List<String> l = new ArrayList<>();
            l.add(group.title().getString());
            for (Pair<String, Component> f : facts) l.add(f.getFirst() + ": " + f.getSecond().getString());
            for (String s : lines) if (s != null && !s.isBlank()) l.add(s);
            int h = de.xletxzx.visuals.CleanF3.group(g, font, l, side == DebugColumn.Side.LEFT, y);
            if (h >= 0) cir.setReturnValue(new Rect2i(0, y, 0, h - 9));   // Minecraft adds 9 below every group
        } catch (Throwable t) { /* fall back to Minecraft's own */ }
    }
}