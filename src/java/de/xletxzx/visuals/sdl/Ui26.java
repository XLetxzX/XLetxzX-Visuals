//#file MC >= 26.4
package de.xletxzx.visuals.sdl;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.DyeColor;

/** Small things that work differently since Minecraft 26.4 (swaps.txt of 26.4 points here). */
public final class Ui26 {
    private Ui26() {}

    /** Drawing on top of a screen, with the mouse and the part of the tick like before (26.4 keeps them in the graphics object). */
    public interface After { void draw(Screen s, GuiGraphicsExtractor g, int mx, int my, float dt); }

    public static final class AfterEvent {
        private final Screen own;
        AfterEvent(Screen s) { own = s; }
        public void register(After a) { ScreenEvents.afterExtract(own).register((s, g) -> a.draw(s, g, g.mouseX(), g.mouseY(), g.partialTicks())); }
    }
    public static AfterEvent afterExtract(Screen s) { return new AfterEvent(s); }

    /** A sound only for you; the sound may be the event itself or its holder. */
    public static SimpleSoundInstance forUI(Object sound, float pitch) { return forUI(sound, pitch, 0.25f); }
    @SuppressWarnings("unchecked")
    public static SimpleSoundInstance forUI(Object sound, float pitch, float volume) {
        return SimpleSoundInstance.forUI(sound instanceof Holder<?> h ? (Holder<SoundEvent>) h : Holder.direct((SoundEvent) sound), pitch, volume);
    }

    private static final int[] DYE = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
        0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};
    /** The colour of things in this dye colour (the enum does not know it any more). */
    public static int dye(DyeColor c) { return 0xFF000000 | DYE[c.ordinal() & 15]; }
}
