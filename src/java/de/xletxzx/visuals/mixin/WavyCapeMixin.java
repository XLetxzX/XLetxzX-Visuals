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

    //#if MC >= 1.21.9
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
    //#else
    //$$ @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/renderer/entity/state/PlayerRenderState;FF)V",
    //#endif
        at = @At("HEAD"), cancellable = true, require = 0)
    @SuppressWarnings("unchecked")
    private void xletxzx$wavy(PoseStack ps, SubmitNodeCollector nodes, int light, AvatarRenderState st, float yRot, float xRot, CallbackInfo ci) {
        boolean pushed = false;
        try {
            if (st.isInvisible || !st.showCape || st.skin == null || !de.xletxzx.visuals.WavyCape.use(st)) return;
            //#if MC >= 1.21.9
            net.minecraft.resources.Identifier cape = st.skin.cape() == null ? null : st.skin.cape().texturePath();
            //#else
            //$$ net.minecraft.resources.Identifier cape = st.skin.capeTexture();
            //#endif
            if (cape == null) return;
            if (hasLayer(st.chestEquipment, EquipmentClientInfo.LayerType.WINGS)) return;   // elytra: Minecraft shows no cape
            ps.pushPose();
            pushed = true;
            if (hasLayer(st.chestEquipment, EquipmentClientInfo.LayerType.HUMANOID)) ps.translate(0f, -0.053125f, 0.06875f);
            ((RenderLayer<AvatarRenderState, PlayerModel>) (Object) this).getParentModel().body.translateAndRotate(ps);
            de.xletxzx.visuals.WavyCape.draw(ps, nodes, light, st, cape);
            ps.popPose();
            pushed = false;
            ci.cancel();
        } catch (Throwable t) {
            if (pushed) ps.popPose();   // something unexpected: Minecraft's own cape is drawn
            de.xletxzx.visuals.WavyCape.failed(t);
        }
    }
}
