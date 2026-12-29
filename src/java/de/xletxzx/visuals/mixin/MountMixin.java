package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.Bridge;
import de.xletxzx.visuals.Mount;
import de.xletxzx.visuals.SelfArmor;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cosmetics > World > Ride a dragon: your own figure sits a little higher, on the back of the dragon. */
//#if MC >= 1.21.9
@Mixin(net.minecraft.client.renderer.entity.player.AvatarRenderer.class)
//#else
//$$ @Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
//#endif
public abstract class MountMixin {
    @Inject(method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true, require = 0)
    private void xletxzx$higher(AvatarRenderState st, CallbackInfoReturnable<Vec3> cir) {
        if (!Bridge.menuPreview && st.isPassenger && SelfArmor.isMine(st) && Mount.on()) cir.setReturnValue(cir.getReturnValue().add(0, Mount.UP, 0));
    }
}