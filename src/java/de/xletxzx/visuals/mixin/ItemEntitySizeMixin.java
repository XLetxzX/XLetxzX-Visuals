package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.ItemScale;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Extras > Item Scale: the size of this dropped item. */
@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntitySizeMixin implements ItemScale.Holder {
    @Unique private float xletxzx$size = 1f;
    @Override public float xletxzx$itemSize() { return xletxzx$size; }
    @Override public void xletxzx$itemSize(float size) { xletxzx$size = size; }
}