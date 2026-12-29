package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
/** Draws the Custom Sky into the world: a ball with the picture, sharp stars, a round sun and moon (called by SkyMixin). */
public final class SkyDraw {
    private SkyDraw() {}

    private static final int SLICES = 64, STACKS = 32;
    private static final Identifier LIGHTS = Identifier.fromNamespaceAndPath("xletxzx", "sky/lights");
    private static final int LS = 256;            // sun, moon and star: three pictures next to each other
    private static SkyGl.Mesh ball, sun, moon;
    private static final SkyGl.Mesh[] stars = new SkyGl.Mesh[2];
    private static int starsOf = -1;
    private static boolean broken;

    /** From the game, once per frame: where the sun is (in radians, 0 = noon) and how bright it is because of the rain. */
    public static void state(float sunAngle, float rainBrightness) {
        CustomSky.sunAngle = sunAngle;
        CustomSky.rain = 1 - rainBrightness;
    }

    /** Older versions do not collect these values, so they are taken from the world. */
    public static void stateFromWorld() {
        //#if MC < 1.21.11
        //$$ Minecraft mc = Minecraft.getInstance();
        //$$ if (mc.level == null) return;
        //$$ float part = V.partial(mc);
        //$$ state(mc.level.getTimeOfDay(part) * (float) (Math.PI * 2), 1 - mc.level.getRainLevel(part));
        //#endif
    }

    /** Everything that is new is made here, before something is drawn. False = Minecraft draws its own sky. */
    public static boolean prepare() {
        if (broken || !CustomSky.on() || !CustomSky.prepare()) return false;
        try {
            if (ball == null) ball = ball();
            if (sun == null) { sun = light(0, 13f); moon = light(1, 9f); }
            lights();
            if (starsOf != CustomSky.shown) {
                for (int n = 0; n < 2; n++) {
                    if (stars[n] != null) { stars[n].close(); stars[n] = null; }
                    stars[n] = stars(n);
                }
                starsOf = CustomSky.shown;
            }
            SkyGl.ready(Math.max(SLICES * STACKS, SkyArt.STARS), SkyGl.ALPHA);
            SkyLive.prepare();
            return true;
        } catch (Throwable t) { return broken(t); }
    }

    private static boolean broken(Throwable t) {
        broken = true;   // never crash the game because of a sky
        System.err.println("[XLetxzX] Custom Sky cannot be drawn: " + t);
        return false;
    }

    /** The sky turns very slowly, so the clouds move (radians). */
    static float turn() { return (float) (System.currentTimeMillis() % 86_400_000L / 1000.0 * 0.0018 % (Math.PI * 2)); }

    /** Instead of Minecraft's sky (after prepare). */
    public static boolean sky() {
        if (broken || ball == null) return false;
        try {
            float night = SkyArt.scene(CustomSky.shown) ? 0 : CustomSky.night(), d = CustomSky.dim();
            Matrix4f m = SkyGl.view().rotateY(turn());
            if (night < 1) SkyGl.draw(m, ball, CustomSky.DAY, true, d, d, d, 1, SkyGl.ALPHA);
            if (night > 0) SkyGl.draw(m, ball, CustomSky.NIGHT, true, d, d, d, night, SkyGl.ALPHA);
            float sa = 1 - CustomSky.rain;
            for (int n = 0; n < 2; n++) {
                float a = Math.min(1, sa) * (n == 1 ? night : 1 - night);
                if (stars[n] != null && a > 0.01f) SkyGl.draw(m, stars[n], LIGHTS, false, 1, 1, 1, a, SkyGl.ALPHA);
            }
            SkyLive.draw(LIGHTS, d);
            CustomSky.drawn();
            return true;
        } catch (Throwable t) { return broken(t); }
    }

    /** Round sun and moon at the place where Minecraft has them. */
    public static void sunAndMoon(float sunAngle, float moonAngle) {
        if (broken || sun == null || SkyArt.scene(CustomSky.shown)) return;
        try {
            float a = 1 - 0.85f * Math.max(0, Math.min(1, CustomSky.rain));
            // only above the horizon, and the moon only at night (user 2026-12-22: no moon by day)
            float s = a * step(-0.02f, 0.10f, (float) Math.cos(sunAngle)), m = a * step(-0.02f, 0.10f, (float) Math.cos(moonAngle)) * step(0.45f, 1f, CustomSky.night());
            if (s > 0.01f) SkyGl.draw(at(sunAngle), sun, LIGHTS, false, 1, 1, 1, s, SkyGl.ALPHA);
            if (m > 0.01f) SkyGl.draw(at(moonAngle), moon, LIGHTS, false, 1, 1, 1, m, SkyGl.ALPHA);
        } catch (Throwable t) { broken(t); }
    }

    private static Matrix4f at(float angle) { return SkyGl.view().rotateY((float) (-Math.PI / 2)).rotateX(angle); }

    // ---------------------------------------------------------------- shapes (made once)
    private static SkyGl.Mesh ball() {
        return SkyGl.mesh("sky ball", SLICES * STACKS, b -> {
            for (int j = 0; j < STACKS; j++) for (int i = 0; i < SLICES; i++) {   // seen from inside
                ballPoint(b, i + 1, j); ballPoint(b, i + 1, j + 1); ballPoint(b, i, j + 1); ballPoint(b, i, j);
            }
        });
    }

    private static void ballPoint(VertexConsumer b, int i, int j) {
        double a = i / (double) SLICES * Math.PI * 2, lat = Math.PI / 2 - j / (double) STACKS * Math.PI, r = Math.cos(lat) * 100;
        // the sky above you has 4/5 of the rows of the picture, so it is sharp there (same as SkyBake.lat)
        float v = j * 2 <= STACKS ? j * 2 / (float) STACKS * 0.8f : 0.8f + (j * 2 - STACKS) / (float) STACKS * 0.2f;
        v = Math.max(0.0005f, Math.min(0.9995f, v));
        b.addVertex((float) (Math.sin(a) * r), (float) (Math.sin(lat) * 100), (float) (Math.cos(a) * r)).setUv(i / (float) SLICES, v).setColor(0xFFFFFFFF);
    }

    /** A flat picture in the direction d, size = degrees from its middle to its edge, pic = 0 sun, 1 moon, 2 star. */
    private static void flat(VertexConsumer b, Vector3f d, float size, int pic, int color) {
        Vector3f r = new Vector3f(d).cross(Math.abs(d.y) > 0.99f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0)).normalize(), u = new Vector3f(r).cross(d).normalize();
        float s = (float) Math.tan(Math.toRadians(size)) * 99;
        float e = 0.5f / (3 * LS), u0 = pic / 3f + e, u1 = (pic + 1) / 3f - e;
        int[][] k = {{-1, 1}, {-1, -1}, {1, -1}, {1, 1}};
        for (int[] q : k)
            b.addVertex(d.x * 99 + (r.x * q[0] + u.x * q[1]) * s, d.y * 99 + (r.y * q[0] + u.y * q[1]) * s, d.z * 99 + (r.z * q[0] + u.z * q[1]) * s)
                .setUv(q[0] < 0 ? u0 : u1, q[1] > 0 ? 0.002f : 0.998f).setColor(color);
    }

    private static SkyGl.Mesh light(int pic, float size) {
        return SkyGl.mesh("sky light", 1, b -> flat(b, new Vector3f(0, 1, 0), size, pic, 0xFFFFFFFF));
    }

    private static SkyGl.Mesh stars(int n) {
        int id = CustomSky.shown, all = Math.round(SkyArt.STARS * Math.min(1, SkyArt.starAmount(id, n == 1)));
        byte[] free = SkyArt.free(id);
        java.util.List<float[]> l = new java.util.ArrayList<>();
        for (int i = 0; i < all; i++) {
            float[] s = SkyArt.star(i);
            s[4] *= (free[i] & 255) / 255f;   // behind the clouds there are no stars
            if (s[4] > 0.03f) l.add(s);
        }
        if (l.isEmpty()) return null;
        return SkyGl.mesh("sky stars", l.size(), b -> {
            for (float[] s : l) flat(b, new Vector3f(s[0], s[1], s[2]), s[3], 2, (int) (255 * Math.min(1, s[4])) << 24 | (int) s[5]);
        });
    }

    private static boolean lightsMade;

    /** The pictures of sun, moon and star, painted once. */
    private static void lights() {
        if (lightsMade) return;
        lightsMade = true;
        NativeImage img = new NativeImage(LS * 3, LS, false);
        for (int y = 0; y < LS; y++) for (int x = 0; x < LS; x++) {
            float u = (x + 0.5f) / LS * 2 - 1, v = (y + 0.5f) / LS * 2 - 1, d = (float) Math.sqrt(u * u + v * v), out = Math.max(0, 1 - d);
            // sun: bright disc with a wide soft shine
            float disc = step(0.25f, 0.225f, d), shine = out * out * out * 0.62f;
            img.setPixel(x, y, argb(Math.max(disc, shine), 0xFFE9B0, 0xFFFDF2, disc));
            // moon: disc with a few soft dark spots and a faint shine
            float md = step(0.36f, 0.335f, d), spots = 0;
            float[][] sp = {{-0.12f, -0.08f, 0.13f}, {0.10f, 0.05f, 0.10f}, {0.02f, -0.20f, 0.07f}, {-0.05f, 0.17f, 0.09f}, {0.20f, -0.12f, 0.06f}};
            for (float[] s : sp) spots = Math.max(spots, step(s[2], s[2] * 0.35f, (float) Math.hypot(u - s[0], v - s[1])));
            float edge = 1 - 0.18f * step(0.12f, 0.36f, d);
            int moonCol = SkyArt.mix(0xF4F6FF, 0xC3CBE2, spots * 0.75f);
            moonCol = SkyArt.mix(0x8E9AC0, moonCol, edge);
            img.setPixel(LS + x, y, argb(Math.max(md, out * out * out * 0.36f), 0xC4D2FF, moonCol, md));
            // star: soft dot
            float st = Math.min(1, (float) Math.exp(-d * d * 9) * 1.35f) * step(1f, 0.75f, d);
            img.setPixel(2 * LS + x, y, argb(st, 0xFFFFFF, 0xFFFFFF, 1));
        }
        DynamicTexture t = new DynamicTexture(() -> "xletxzx sky lights", img);
        Minecraft.getInstance().getTextureManager().register(LIGHTS, t);
        SkyGl.smooth(t, false);
    }

    /** Soft step: 0 at a, 1 at b. */
    private static float step(float a, float b, float v) {
        v = Math.max(0, Math.min(1, (v - a) / (b - a)));
        return v * v * (3 - 2 * v);
    }

    private static int argb(float a, int far, int near, float k) {
        return (int) (255 * Math.max(0, Math.min(1, a))) << 24 | SkyArt.mix(far, near, k);
    }
}
