//#file MC < 1.21.9
package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Extras > Cleaner Hit > Bedrock hit: older versions let the item sink after every hit until the attack is loaded again.
 * Bedrock has no attack cooldown, so the item stays up there (only the look, the cooldown itself stays).
 */
@Mixin(ItemInHandRenderer.class)
public abstract class BedrockHitMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"), require = 0)
    private float xletxzx$noSink(float scale) {
        return de.xletxzx.visuals.CleanerHit.bedrock() ? 1f : scale;
    }
}
