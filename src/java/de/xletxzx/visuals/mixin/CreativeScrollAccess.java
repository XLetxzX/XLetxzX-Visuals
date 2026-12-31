package de.xletxzx.visuals.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.Mixin;

/** Smooth Scroll: how far the creative inventory is scrolled (0 - 1). */
@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeScrollAccess {
    @Accessor("scrollOffs")
    float xletxzx$scroll();
}
