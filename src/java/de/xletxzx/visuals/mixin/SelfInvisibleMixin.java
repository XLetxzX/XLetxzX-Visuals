package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tweaks > Invisibility (user 2026-12-23): you look to yourself as if you had the invisibility effect - no body, no
 * empty hand, no cape; armour and held items stay, like in Minecraft. Nothing is sent and there is no effect:
 * the question "is this entity invisible" is only answered differently for your own player in your own game, and there
 * only the drawing asks it. Everybody else sees you as always. The skin in our menu stays visible (SelfStateMixin).
 */
@Mixin(Entity.class)
public abstract class SelfInvisibleMixin {
    @Inject(method = "isInvisible", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$onlyForMe(CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof LocalPlayer me)) return;
        Config c = Config.get();
        if (c.tweaks != null && c.tweaks.selfInvisible && me == Minecraft.getInstance().player) cir.setReturnValue(true);
    }
}