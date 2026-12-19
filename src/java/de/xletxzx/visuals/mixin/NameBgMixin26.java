//#file MC >= 26.1
package de.xletxzx.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.xletxzx.visuals.Config;
import de.xletxzx.visuals.NameBgState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Names on 26.x: no dark box behind the name tag (your own, or every one).
 * 26.x builds every name tag in SubmitNodeCollection.submitNameTag; your own tag is the
 * Component that SelfStateMixin put into your render state (NameBgState.selfTag).
 */
@Mixin(net.minecraft.client.renderer.SubmitNodeCollection.class)
public abstract class NameBgMixin26 {
    @ModifyExpressionValue(method = "submitNameTag", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;getBackgroundOpacity(F)F"), require = 0)
    private float xletxzx$bg(float original, @Local(argsOnly = true) Component text) {
        Config.Names n = Config.get().names;
        if (n.noBgAll) return 0f;
        if (n.noBg && text != null && text == NameBgState.selfTag) return 0f;
        return original;
    }
}
