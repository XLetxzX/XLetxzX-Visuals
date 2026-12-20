//#file MC >= 1.21.9 && MC < 26.1
package de.xletxzx.visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wavy capes: instead of Minecraft's stiff cape our cape made of waving strips is drawn (WavyCape). */
@Mixin(CapeLayer.class)
public abstract class WavyCapeMixin {
    @Shadow private boolean hasLayer(ItemStack stack, EquipmentClientInfo.LayerType type) { return false; }

    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
        at = @At("HEAD"), cancellable = true, require = 0)
    @SuppressWarnings("unchecked")
    private void xletxzx$wavy(PoseStack ps, SubmitNodeCollector nodes, int light, AvatarRenderState st, float yRot, float xRot, CallbackInfo ci) {
        boolean pushed = false;
        try {
            if (st.isInvisible || !st.showCape || st.skin == null || st.skin.cape() == null || !de.xletxzx.visuals.WavyCape.use(st)) return;
            if (hasLayer(st.chestEquipment, EquipmentClientInfo.LayerType.WINGS)) return;   // elytra: Minecraft shows no cape
            ps.pushPose();
            pushed = true;
            if (hasLayer(st.chestEquipment, EquipmentClientInfo.LayerType.HUMANOID)) ps.translate(0f, -0.053125f, 0.06875f);
            ((RenderLayer<AvatarRenderState, PlayerModel>) (Object) this).getParentModel().body.translateAndRotate(ps);
            de.xletxzx.visuals.WavyCape.draw(ps, nodes, light, st, st.skin.cape().texturePath());
            ps.popPose();
            pushed = false;
            ci.cancel();
        } catch (Throwable t) {
            if (pushed) ps.popPose();   // something unexpected: Minecraft's own cape is drawn
        }
    }
}
