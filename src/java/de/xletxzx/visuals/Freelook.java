package de.xletxzx.visuals;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/**
 * Freelook: while the key is held (or switched on), the mouse turns only the camera - your player keeps looking and
 * walking where it did. The camera goes behind you (can be switched off). Let go: everything is as before.
 * Hooks: FreelookTurnMixin (mouse) and FreelookCameraMixin (camera rotation).
 */
public final class Freelook {
    private Freelook() {}

    private static boolean active, keyWas;
    private static float yaw, pitch;
    private static CameraType prevCam;

    static Config.Freelook cfg() { return Config.get().freelook; }

    public static boolean active() { return active; }
    public static float yaw() { return yaw; }
    public static float pitch() { return pitch; }

    /** Every client tick with the key state (from the menu module). */
    public static void key(boolean down) {
        Minecraft mc = Minecraft.getInstance();
        Config.Freelook c = cfg();
        boolean pressed = down && !keyWas;
        keyWas = down;
        if (!c.on || mc.player == null || mc.level == null || V.screen(mc) != null && !active) { if (active) end(mc); return; }
        boolean want = c.toggle ? (pressed ? !active : active) : down;
        if (want && !active) start(mc);
        else if (!want && active) end(mc);
    }

    private static void start(Minecraft mc) {
        active = true;
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
        prevCam = mc.options.getCameraType();
        if (cfg().thirdPerson && prevCam.isFirstPerson()) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    private static void end(Minecraft mc) {
        active = false;
        if (prevCam != null && mc.options.getCameraType() != prevCam) mc.options.setCameraType(prevCam);
        prevCam = null;
    }

    /** The mouse moved (same numbers as Entity.turn): only our camera turns. */
    public static void turn(double dx, double dy) {
        float s = Math.max(10, cfg().sens) / 100f;
        yaw += (float) (dx * 0.15) * s;
        pitch += (float) (dy * 0.15) * s * (cfg().invert ? -1 : 1);
        pitch = Math.max(-90f, Math.min(90f, pitch));
    }
}
