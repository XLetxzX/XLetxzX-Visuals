package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.ShieldSync;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Marks the moment Minecraft fills the render state of an entity (Shield Fixes changes only what is drawn). */
// before 1.21.9 there is no extractEntity: the renderer of the entity fills the state itself
//#if MC >= 1.21.9
@Mixin(EntityRenderDispatcher.class)
//#else
//$$ @Mixin(net.minecraft.client.renderer.entity.EntityRenderer.class)
//#endif
public abstract class RenderWindowMixin {
    //#if MC >= 1.21.9
    @Inject(method = "extractEntity", at = @At("HEAD"), require = 0)
    //#else
    //$$ @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("HEAD"), require = 0)
    //#endif
    private void xletxzx$start(CallbackInfoReturnable<?> cir) {
        ShieldSync.rendering = true;
        if (!ShieldSync.hookLogged) { ShieldSync.hookLogged = true; System.out.println("[XLetxzX] shield fixes: render hook active"); }
    }

    //#if MC >= 1.21.9
    @Inject(method = "extractEntity", at = @At("RETURN"), require = 0)
    //#else
    //$$ @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"), require = 0)
    //#endif
    private void xletxzx$end(CallbackInfoReturnable<?> cir) { ShieldSync.rendering = false; }
}
