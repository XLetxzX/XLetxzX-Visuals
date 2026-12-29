package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Freelook: the camera uses the freelook direction instead of your player's. Wrapping setRotation inside setup also
 * moves the third person camera the right way (Minecraft moves it back along the rotation afterwards).
 * 26.x: the method is called alignWithEntity (until 2026-12-28 Freelook did nothing there).
 * (No @Redirect - see NameBgStorageMixin.)
 */
@Mixin(Camera.class)
public abstract class FreelookCameraMixin {
    @WrapOperation(method = {"setup", "alignWithEntity"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"), require = 0)
    private void xletxzx$freelook(Camera cam, float yRot, float xRot, Operation<Void> op) {
        if (de.xletxzx.visuals.Freelook.active()) op.call(cam, de.xletxzx.visuals.Freelook.yaw(), de.xletxzx.visuals.Freelook.pitch());
        else op.call(cam, yRot, xRot);
    }
}
