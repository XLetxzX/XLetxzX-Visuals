package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

/** The moving parts of some Custom Skies: curtains of light that wave (Living Aurora), a galaxy that turns (Spiral Galaxy) and the 3D skies (Sky3D). */
final class SkyLive {
    private SkyLive() {}

    private static final Identifier SPIRAL = Identifier.fromNamespaceAndPath("xletxzx", "sky/spiral");
    private static final int PIC = 512, STEPS = 90, CURTAINS = 3;
    private static final SkyGl.Mesh[] curtain = new SkyGl.Mesh[CURTAINS * 2];
    private static SkyGl.Mesh disc;
    static long drawnAt;

    private static boolean is(String name) { int s = CustomSky.shown; return s >= 0 && s < SkyArt.COUNT && SkyArt.NAMES[s].equals(name); }

    /** Before something is drawn (SkyDraw.prepare). */
    static void prepare() {
        boolean aurora = is("Living Aurora"), galaxy = is("Spiral Galaxy");
        three();
        if (!aurora && !galaxy) return;
        if (aurora && curtain[0] == null) for (int i = 0; i < curtain.length; i++) curtain[i] = curtain(i);
        if (galaxy && disc == null) { paint(); disc = SkyGl.mesh("sky spiral", 1, b -> {
            float s = 62;
            float[][] k = {{-1, 1}, {-1, -1}, {1, -1}, {1, 1}};
            for (float[] q : k) b.addVertex(q[0] * s, 97, q[1] * s).setUv(q[0] < 0 ? 0.002f : 0.998f, q[1] > 0 ? 0.002f : 0.998f).setColor(0xFFFFFFFF);
        }); }
        SkyGl.ready(STEPS * 3, SkyGl.ADD);
    }

    static void draw(Identifier white, float d) {
        double t = System.currentTimeMillis() % 86_400_000L / 1000.0;
        if (scene != null) {
            SkyGl.draw(SkyGl.view().rotateY(SkyDraw.turn()), scene[at], white, false, d, d, d, 1, SkyGl.ALPHA);
            drawnAt = System.currentTimeMillis();
        }
        if (is("Living Aurora") && curtain[0] != null) {
            for (int i = 0; i < curtain.length; i++) {   // two shapes per curtain that fade into each other and drift apart
                int k = i / 2;
                float in = 0.5f + 0.5f * (float) Math.sin(t * (0.21 + 0.05 * k) + k * 2.1 + (i & 1) * Math.PI);
                Matrix4f m = SkyGl.view().rotateY((float) ((k & 1) == 0 ? t * 0.011 : -t * 0.009) + 0.10f * (float) Math.sin(t * 0.17 + i));
                SkyGl.draw(m, curtain[i], white, false, d, d, d, 0.20f + 0.80f * in, SkyGl.ADD);
            }
            drawnAt = System.currentTimeMillis();
        }
        if (is("Spiral Galaxy") && disc != null) {
            SkyGl.draw(SkyGl.view().rotateY(1.0f).rotateX(0.92f).rotateY((float) (t / 80 * Math.PI * 2 % (Math.PI * 2))), disc, SPIRAL, false, d, d, d, 1, SkyGl.ADD);
            drawnAt = System.currentTimeMillis();
        }
    }

    // ---------------------------------------------------------------- 3D skies: a thread of its own makes the shape, here it only goes to the graphics card
    private static final int EVERY = 30;           // milliseconds between two shapes (turning your head is smooth at every FPS)
    private static SkyGl.Mesh[] scene;             // the newest and the ones before, the card may still draw those
    private static int at;
    private static final Sky3D.Out shape = new Sky3D.Out();
    private static volatile String shapeOf;        // the shape is ready and belongs to this sky
    private static volatile boolean working, broken3d;
    private static long asked;
    private static java.util.concurrent.ExecutorService maker;

    private static void three() {
        int s = CustomSky.shown;
        String name = s >= 0 && s < SkyArt.COUNT ? SkyArt.NAMES[s] : "";
        if (broken3d || !Sky3D.has(name)) {
            if (scene != null) { for (SkyGl.Mesh m : scene) if (m != null) m.close(); scene = null; }
            return;
        }
        String done = shapeOf;
        if (done != null) {
            if (done.equals(name) && shape.n > 0) {
                if (scene == null) { scene = new SkyGl.Mesh[4]; at = 0; }
                int next = (at + 1) % scene.length;
                if (scene[next] != null) scene[next].close();
                scene[next] = SkyGl.mesh("sky 3d", shape.n, SkyLive::fill);
                at = next;
            }
            shapeOf = null;
            working = false;
        }
        if (scene != null) SkyGl.ready(scene[at].quads, SkyGl.ALPHA);
        long now = System.currentTimeMillis();
        if (working || now - asked < EVERY && now >= asked) return;
        asked = now;
        working = true;
        if (maker == null) maker = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "XLetxzX-Sky3D");
            t.setDaemon(true);
            t.setPriority(Thread.NORM_PRIORITY - 1);
            return t;
        });
        maker.execute(() -> {
            try {
                Sky3D.build(name, now % 86_400_000L / 1000.0, shape);
                shapeOf = name;
            } catch (Throwable e) {   // never crash the game because of a sky: the picture behind it stays
                broken3d = true;
                System.err.println("[XLetxzX] 3D sky failed: " + e);
            }
        });
    }

    private static void fill(com.mojang.blaze3d.vertex.VertexConsumer b) {
        for (int n = 0; n < shape.n; n++) {
            int q = shape.order[n];
            boolean dot = shape.soft[q];
            for (int e = 0; e < 4; e++) {
                int p = q * 12 + e * 3;
                // the middle of the sun picture is plain white, the star picture is a soft dot
                float u = dot ? (e < 2 ? 0.669f : 0.998f) : 1 / 6f, v = dot ? (e == 0 || e == 3 ? 0.002f : 0.998f) : 0.5f;
                b.addVertex(shape.pos[p], shape.pos[p + 1], shape.pos[p + 2]).setUv(u, v).setColor(shape.col[q * 4 + e]);
            }
        }
    }

    private static SkyGl.Mesh curtain(int n) {
        int k = n / 2;
        double from = k * 2.2 + (n & 1) * 0.25, arc = 3.6;
        int[][] col = {{0x2CF0A8, 0x28D8D0, 0x5A6CF0}, {0x30E8E0, 0x2CA8F0, 0x7A58E8}, {0x4CF58C, 0x24E0B8, 0x3C90F0}};
        return SkyGl.mesh("sky curtain", STEPS * 3, b -> {
            for (int i = 0; i < STEPS; i++) for (int j = 0; j < 3; j++) {
                point(b, n, k, from, arc, i, j + 1, col); point(b, n, k, from, arc, i, j, col); point(b, n, k, from, arc, i + 1, j, col); point(b, n, k, from, arc, i + 1, j + 1, col);
            }
        });
    }

    private static void point(com.mojang.blaze3d.vertex.VertexConsumer b, int n, int k, double from, double arc, int i, int j, int[][] col) {
        double u = i / (double) STEPS, p = n * 1.7;
        double a = from + u * arc + 0.10 * Math.sin(u * 17 + p), low = 0.24 + 0.16 * k + 0.10 * Math.sin(u * 7 + p) + 0.05 * Math.sin(u * 19 + p * 2);
        double tall = 0.30 + 0.12 * Math.sin(u * 11 + p * 1.3), el = low + tall * (j == 0 ? 0 : j == 1 ? 0.12 : j == 2 ? 0.5 : 1);
        double ray = 0.55 + 0.45 * Math.sin(u * 63 + 4 * Math.sin(u * 9 + p)), ends = Math.min(1, Math.min(u, 1 - u) * 6);
        float al = (float) (ends * (j == 0 || j == 3 ? 0 : j == 1 ? 0.62 * (0.55 + 0.45 * ray) : 0.30 * ray));
        double c = Math.cos(el) * 98;
        // the middle of the sun picture is plain white
        b.addVertex((float) (Math.sin(a) * c), (float) (Math.sin(el) * 98), (float) (Math.cos(a) * c)).setUv(1 / 6f, 0.5f).setColor(BoxPen.alpha(col[k][Math.min(2, Math.max(0, j - 1))], al));
    }

    /** A spiral with two big arms, a bright middle and fine dust, painted once. */
    private static void paint() {
        NativeImage img = new NativeImage(PIC, PIC, false);
        for (int y = 0; y < PIC; y++) for (int x = 0; x < PIC; x++) {
            double u = (x + 0.5) / PIC * 2 - 1, v = (y + 0.5) / PIC * 2 - 1, r = Math.sqrt(u * u + v * v), a = Math.atan2(v, u) - 3.1 * Math.log(r + 0.07);
            double arm = Math.pow(0.5 + 0.5 * Math.cos(2 * a), 2.6), fine = 0.5 + 0.5 * Math.cos(7 * a + 9 * r), out = Math.max(0, 1 - r), core = Math.exp(-r * r * 60);
            double grain = 0.80 + 0.20 * Math.sin(u * 91 + 5 * Math.sin(v * 37)) * Math.sin(v * 83 + 4 * Math.sin(u * 41));
            double l = (arm * (0.78 + 0.22 * fine) * grain * Math.pow(out, 1.15) * 1.25 + 0.20 * out * out) * Math.min(1, out * 6) + core * 1.2;
            int c = SkyArt.mix(0x5A48D8, 0xD8C0FF, (float) (l * 1.1)); c = SkyArt.mix(c, 0xFFFFFF, (float) (core * 1.5 + Math.max(0, l - 0.75)));
            img.setPixel(x, y, BoxPen.alpha(c, (float) l));
        }
        DynamicTexture t = new DynamicTexture(() -> "xletxzx sky spiral", img);
        Minecraft.getInstance().getTextureManager().register(SPIRAL, t);
        SkyGl.smooth(t, false);
    }
}