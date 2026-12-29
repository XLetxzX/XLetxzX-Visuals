package de.xletxzx.visuals.mixin;

import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shulker Box Tooltip: the window with the items lies inside of the tooltip. */
@Mixin(ItemStack.class)
public abstract class ShulkerImageMixin {
    @Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$shulker(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
        TooltipComponent c = de.xletxzx.visuals.ShulkerTip.image((ItemStack) (Object) this);
        if (c != null) cir.setReturnValue(Optional.of(c));
    }
}