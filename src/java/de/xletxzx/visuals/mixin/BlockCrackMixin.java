//#file MC < 1.21.9
package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.Config;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CPvP "No block break particles", the particles while you mine (1.21.9 and newer: BlockParticleMixin). */
@Mixin(ParticleEngine.class)
public abstract class BlockCrackMixin {
    @Inject(method = "crack", at = @At("HEAD"), cancellable = true, require = 0)
    private void xletxzx$noCrack(BlockPos pos, Direction dir, CallbackInfo ci) {
        if (Config.get().cpvp.noBreakParticles) ci.cancel();
    }
}
