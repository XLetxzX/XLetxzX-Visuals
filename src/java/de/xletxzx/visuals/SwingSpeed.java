package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;

/**
 * Extras > Custom Swingspeed (user 2026-12-22): how fast your own hand swings and an own field of view up to 160.
 * Only what you see: the server gets the same hits at the same time, damage and cooldown do not change.
 */
public final class SwingSpeed {
    private SwingSpeed() {}

    /** How many ticks one swing of the player takes (Minecraft: 6). */
    public static int duration(Object who, int normal) {
        Config.Swing c = Config.get().swing;
        if (!c.on || who != Minecraft.getInstance().player) return normal;
        return Math.max(1, Math.round(normal * 100f / Math.max(5, c.speed)));
    }

    /** Field of view of the world, v = what Minecraft would take (with sprinting and so on). The Minecraft setting is not changed. */
    public static float fov(float v) {
        Config.Swing c = Config.get().swing;
        if (!c.fovOn) return v;
        return Math.min(170f, v * c.fov / Math.max(1f, Minecraft.getInstance().options.fov().get()));
    }

    /** The field of view you have chosen, without sprinting. */
    static double base(Minecraft mc) {
        Config.Swing c = Config.get().swing;
        return c.fovOn ? c.fov : mc.options.fov().get();
    }
}