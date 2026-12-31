package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.SmoothScroll;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Mixin;

/** Smooth Scroll: the mouse wheel glides on the page of the advancements. */
@Mixin(AdvancementsScreen.class)
public abstract class SmoothAdvancementsMixin {
    @WrapOperation(method = "mouseScrolled", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/advancements/AdvancementTab;scroll(DD)V"), require = 0)
    private void xletxzx$glide(AdvancementTab tab, double x, double y, Operation<Void> jump) {
        if (!SmoothScroll.lists()) { jump.call(tab, x, y); return; }
        SmoothScroll.list(tab, y, v -> tab.scroll(0, v));
        SmoothScroll.list(this, x, v -> tab.scroll(v, 0));
    }
}
