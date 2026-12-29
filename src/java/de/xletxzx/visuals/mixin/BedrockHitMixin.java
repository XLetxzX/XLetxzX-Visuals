package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Extras > Cleaner Hit > 1.8 hit / Bedrock hit: since 1.9 the item in the hand comes up as slowly as the attack is loaded
 * again (up to 1.21.8 after every hit, later only after a change of the item). See CleanerHit.raise.
 */
//#if MC >= 26.3
//$$ @Mixin(net.minecraft.client.player.FirstPersonHandsAndItems.class)
//#else
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
//#endif
public abstract class BedrockHitMixin {
    //#if MC >= 1.21.9
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"), require = 0)
    //#else
    //$$ @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"), require = 0)
    //#endif
    private float xletxzx$noSink(float scale) {
        return de.xletxzx.visuals.CleanerHit.raise(scale);
    }
}