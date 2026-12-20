//#file MC >= 1.21.11 && MC < 26.1
package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.HudCache;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Only counts the GUI frames for HudCache.
 * 2026-12-20 REMOVED: the trick that told Minecraft "this enchanted item does not move" on most frames. Minecraft keeps
 * all GUI item pictures on one shared atlas; animated and still items get their places there in different ways, so
 * switching an item between the two mixed the places up and hotbar / inventory slots showed the picture of a random
 * other item. Never change isAnimated() of GUI items again.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiGlintMixin {
    @Inject(method = "prepareItemElements", at = @At("HEAD"), require = 0)
    private void xletxzx$frame(CallbackInfo ci) { HudCache.glintFrame(); }
}
