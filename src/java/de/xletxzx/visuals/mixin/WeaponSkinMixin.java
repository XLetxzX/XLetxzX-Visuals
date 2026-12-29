package de.xletxzx.visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.xletxzx.visuals.WeaponSkin;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cosmetics > Weapons: the sword in your own hand is drawn by us (WeaponSkin). Every other item goes on to Minecraft. */
@Mixin(ItemStackRenderState.class)
public abstract class WeaponSkinMixin {
    //#if MC >= 1.21.9
    @Inject(method = "submit", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$weapon(PoseStack ps, SubmitNodeCollector nodes, int light, int overlay, int outline, CallbackInfo ci) {
    //#else
    //$$ @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    //$$ private void xletxzx$weapon(PoseStack ps, SubmitNodeCollector nodes, int light, int overlay, CallbackInfo ci) {
    //#endif
        if (WeaponSkin.next && WeaponSkin.draw(ps, nodes, light)) ci.cancel();
    }
}
