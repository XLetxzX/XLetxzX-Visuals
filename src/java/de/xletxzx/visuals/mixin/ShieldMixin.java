package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.ShieldFx;
import de.xletxzx.visuals.ThirdItem;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import de.xletxzx.visuals.Config;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Shield Status (a colour layer over the own shield), the size of the shield and the Opacity Editor opacity. */
@Mixin(targets = "net.minecraft.client.renderer.special.ShieldSpecialRenderer")
public abstract class ShieldMixin {
    private static int xletxzx$logs;
    //#if MC >= 1.21.11
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private net.minecraft.client.model.object.equipment.ShieldModel model;
    //#else
    //$$ @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private net.minecraft.client.model.ShieldModel model;
    //#endif

    /** Shield Status: the whole shield once more on top of itself, see-through in the colour of its state. */
    private void xletxzx$status(ItemDisplayContext c, PoseStack p, SubmitNodeCollector n, int l, int o) {
        int col = ShieldFx.layer(c);
        if (col == 0) return;
        p.pushPose();
        try {
            //#if MC < 26.1
            p.scale(1f, -1f, -1f);   // like Minecraft itself does it for the shield (26.x: already done outside)
            //#endif
            net.minecraft.client.renderer.rendertype.RenderType rt = RenderTypes.entityTranslucent(ShieldFx.white());
            //#if MC >= 26.3
            //$$ n.order(50).submitModel(model, net.minecraft.util.Unit.INSTANCE, p, rt, l, o, col, null, 0);
            //#elif MC >= 1.21.9
            n.order(50).submitModel(model, net.minecraft.util.Unit.INSTANCE, p, rt, l, o, col, null, 0, null);
            //#else
            //$$ if (n instanceof net.minecraft.client.renderer.MultiBufferSource.BufferSource b) b.endBatch();   // the shield and its banner first
            //$$ model.renderToBuffer(p, n.getBuffer(rt), l, o, col);
            //#endif
        } catch (Throwable ex) {
            if (xletxzx$logs++ < 3) System.out.println("[XLetxzX] shield status error: " + ex);
        }
        p.popPose();
    }
    /** Small shield: scales the shield model itself (works in hand and from outside). */
    //#if MC >= 26.1
    //$$ @Inject(method = "submit", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$smallHead(DataComponentMap m, PoseStack p, SubmitNodeCollector n, int l, int o, boolean f, int out, CallbackInfo ci) {
    //$$     ItemDisplayContext c = ThirdItem.ctx;
    //#elif MC >= 1.21.9
    @Inject(method = "submit", at = @At("HEAD"), require = 0)
    private void xletxzx$smallHead(DataComponentMap m, ItemDisplayContext c, PoseStack p, SubmitNodeCollector n, int l, int o, boolean f, int out, CallbackInfo ci) {
    //#else
    //$$ @Inject(method = "render(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIZ)V", at = @At("HEAD"), require = 0)
    //$$ private void xletxzx$smallHead(DataComponentMap m, ItemDisplayContext c, PoseStack p, SubmitNodeCollector n, int l, int o, boolean f, CallbackInfo ci) {
    //#endif
        p.pushPose();
        try {
            Config.Tweaks t = Config.get().tweaks;
            // CPvP > Shield: own look for the hand, other players and yourself in F5
            int view = -1;
            if (c == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || c == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) view = 0;
            else if (c == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || c == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) view = ThirdItem.self ? 2 : 1;
            if (view >= 0) {
                Config.ShieldView v = Config.get().cpvp.shieldViews[view];
                if (v != null && v.on) {
                    boolean left = c == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || c == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
                    p.translate((left ? -v.x : v.x) / 16f, v.y / 16f, -v.z / 16f);
                    if (v.tilt != 0) p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(v.tilt));
                    float s = v.size / 100f;
                    if (s != 1f) p.scale(s, s, s);
                }
            }
            if (t.smallShield && view == 0) {
                float s = t.shieldScale / 100f;
                p.scale(s, s, s);
            }
        } catch (Throwable ignored) {
        }
    }

    //#if MC >= 26.1
    //$$ @Inject(method = "submit", at = @At("RETURN"), require = 0)
    //$$ private void xletxzx$smallTail(DataComponentMap m, PoseStack p, SubmitNodeCollector n, int l, int o, boolean f, int out, CallbackInfo ci) {
    //$$     ItemDisplayContext c = ThirdItem.ctx;
    //#elif MC >= 1.21.9
    @Inject(method = "submit", at = @At("RETURN"), require = 0)
    private void xletxzx$smallTail(DataComponentMap m, ItemDisplayContext c, PoseStack p, SubmitNodeCollector n, int l, int o, boolean f, int out, CallbackInfo ci) {
    //#else
    //$$ @Inject(method = "render(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIZ)V", at = @At("RETURN"), require = 0)
    //$$ private void xletxzx$smallTail(DataComponentMap m, ItemDisplayContext c, PoseStack p, SubmitNodeCollector n, int l, int o, boolean f, CallbackInfo ci) {
    //#endif
        xletxzx$status(c, p, n, l, o);
        p.popPose();
    }

    //#if MC >= 1.21.9 && MC < 26.1
    // shield opacity (1.21.9+: the model part is handed over as a submit node; 26.x hands over the whole model, no opacity there)
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "submit",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModelPart(Lnet/minecraft/client/model/geom/ModelPart;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ZZILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;I)V"),
        require = 0)
    private void xletxzx$shield(SubmitNodeCollector nodes, net.minecraft.client.model.geom.ModelPart part, PoseStack pose, net.minecraft.client.renderer.rendertype.RenderType type,
                                int light, int overlay, TextureAtlasSprite sprite, boolean sheeted, boolean foil, int tint,
                                net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumbling, int outline,
                                com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        int col = tint;
        net.minecraft.client.renderer.rendertype.RenderType rt = type;
        boolean last = false;
        try {
            int al = ThirdItem.alpha;
            if (al < 100 && sprite != null) {
                int a = Math.max(0, Math.min(255, al * 255 / 100));
                col = (a << 24) | (col & 0xFFFFFF);
                last = ThirdItem.outside();
                rt = last ? RenderTypes.entityNoOutline(sprite.atlasLocation()) : RenderTypes.entityTranslucent(sprite.atlasLocation());
                if (xletxzx$logs++ < 3) System.out.println("[XLetxzX] shield opacity applied, alpha=" + al);
            }
        } catch (Throwable ex) {
            col = tint; rt = type; last = false;
            if (xletxzx$logs++ < 3) System.out.println("[XLetxzX] shield opacity error: " + ex);
        }
        // a see-through shield of a player: after everybody's body and armour, and it never hides what is behind it
        if (last) nodes.order(ThirdItem.LAST).submitModelPart(part, pose, rt, light, overlay, sprite, sheeted, false, col, crumbling, 0);   // no outline: entityNoOutline would crash
        else original.call(nodes, part, pose, rt, light, overlay, sprite, sheeted, foil, col, crumbling, outline);
    }
    //#endif
}
