package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.xletxzx.visuals.SmoothScroll;
import net.minecraft.client.gui.components.AbstractScrollArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extras > Smooth Scroll: the mouse wheel glides in Minecraft's own lists (worlds, servers, options, packs ...). */
@Mixin(AbstractScrollArea.class)
public abstract class SmoothListMixin {
    @WrapOperation(method = "mouseScrolled", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractScrollArea;setScrollAmount(D)V"), require = 0)
    private void xletxzx$glide(AbstractScrollArea list, double to, Operation<Void> jump) {
        if (!SmoothScroll.lists()) { jump.call(list, to); return; }
        SmoothScroll.list(list, to - list.scrollAmount(), d -> list.setScrollAmount(list.scrollAmount() + d));
    }
}
