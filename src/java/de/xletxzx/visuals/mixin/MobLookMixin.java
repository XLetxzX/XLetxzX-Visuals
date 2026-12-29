package de.xletxzx.visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.xletxzx.visuals.MobLook;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cosmetics > World > Mobs: the model of a mob is drawn by MobLook (glass or bones), the normal picture and its layers are left out. */
@Mixin(LivingEntityRenderer.class)
public abstract class MobLookMixin {
    @Shadow protected EntityModel<?> model;

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$none(LivingEntityRenderState st, boolean a, boolean b, boolean c, CallbackInfoReturnable<Object> cir) {
        if (MobLook.on(st)) cir.setReturnValue(null);
    }

    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$noLayers(LivingEntityRenderState st, CallbackInfoReturnable<Boolean> cir) {
        if (MobLook.on(st)) cir.setReturnValue(false);
    }

    //#if MC >= 1.21.9
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Z"), require = 0)
    private void xletxzx$look(LivingEntityRenderState st, PoseStack ps, SubmitNodeCollector nodes, net.minecraft.client.renderer.state.CameraRenderState cam, CallbackInfo ci) {
    //#else
    //$$ @Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
    //$$     at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Z"), require = 0)
    //$$ private void xletxzx$look(LivingEntityRenderState st, PoseStack ps, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
    //#endif
        try { if (MobLook.on(st)) MobLook.draw(st, model, ps, nodes); } catch (Throwable ignored) {}
    }
}