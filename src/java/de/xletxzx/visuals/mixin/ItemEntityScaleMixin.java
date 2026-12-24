package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.ItemScale;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extras > Item Scale: notes how big a dropped item is; ItemPhysMixin draws it that big. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityScaleMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"), require = 0)
    private void xletxzx$noteSize(ItemEntity entity, ItemEntityRenderState state, float partial, CallbackInfo ci) {
        if (state instanceof ItemScale.Holder h) h.xletxzx$itemSize(ItemScale.of(0, entity.getItem()));
    }
}