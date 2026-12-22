package de.xletxzx.visuals.mixin;

import de.xletxzx.visuals.CustomSky;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Custom Sky has its own clouds: Minecraft's square ones are hidden meanwhile (your video setting is not changed). */
@Mixin(Options.class)
public abstract class SkyCloudsMixin {
    //#if MC >= 26.1
    //$$ @Inject(method = "getCloudStatus", at = @At("RETURN"), cancellable = true, require = 0)
    //#else
    @Inject(method = "getCloudsType", at = @At("RETURN"), cancellable = true, require = 0)
    //#endif
    private void xletxzx$noClouds(CallbackInfoReturnable<CloudStatus> cir) {
        if (CustomSky.active()) cir.setReturnValue(CloudStatus.OFF);
    }
}