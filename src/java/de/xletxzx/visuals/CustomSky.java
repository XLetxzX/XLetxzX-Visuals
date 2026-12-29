package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import java.io.InputStream;

/**
 * Extras > Custom Sky (user 2026-12-22, for everybody, every Minecraft version): own skies, each with a day and
 * a night picture that melt into each other with the time of the world. Only a switch and the skies, no settings.
 *
 * The pictures are finished (SkyArt), the big ones are loaded once from the internet (SkyFiles). The chosen one is read while the game starts, another one in a moment
 * in the background; until then the old sky stays. A frame only draws a ball with them (SkyDraw).
 */
public final class CustomSky {
    private CustomSky() {}

    private static final int TW = 320, TH = 180;   // small pictures of the menu

    /** The page exists in this jar. */
    static boolean available() {
        return SkyArt.COUNT > 0;
    }

    public static boolean on() { return Config.get() != null && Config.get().csky.on && available() && (PremiumThings.can() || !PremiumThings.sky(chosen())); }

    /** Sky packs pause while Custom Sky is on (not in the Nether and the End, there it does nothing). */
    public static boolean first() {
        if (!on()) return false;
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() != Level.NETHER && level.dimension() != Level.END;
    }

    /** Our sky can really be drawn: only then the skies of another mod pause (while it loads they stay). */
    public static boolean covers() { return first() && shown >= 0; }

    // ---------------------------------------------------------------- the pictures of the chosen sky
    static final Identifier DAY = id("sky/day"), NIGHT = id("sky/night");
    /** The sky whose pictures are on the graphics card, -1 = none yet. */
    static int shown = -1;
    private static volatile int wanted = -1, failed = -1;
    private static volatile long failedAt;

    /** The chosen sky: 0 = there, 1 = is being loaded, 2 = could not be loaded (it tries again by itself). */
    static int state() {
        int id = chosen();
        return !on() || shown == id ? 0 : failed == id ? 2 : 1;
    }
    private static volatile Object[] ready;    // {id, day, night}

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("xletxzx", path); }

    static int chosen() { return Math.max(0, Math.min(SkyArt.COUNT - 1, Config.get().csky.id)); }

    /** While the game starts: the chosen sky and the small pictures are ready before you need them. */
    static void preload() {
        try {
            if (!available()) return;
            if (on()) ask(chosen());
            thumbs();
        } catch (Throwable t) { System.err.println("[XLetxzX] Custom Sky failed: " + t); }
    }

    private static void ask(int id) {
        wanted = id;
        work(() -> read(id));
    }

    /** Render thread, every frame while the sky is on: true = there is a sky to draw. */
    static boolean prepare() {
        int id = chosen();
        if (failed >= 0 && (id != failed || System.currentTimeMillis() - failedAt > 20000)) failed = -1;   // no internet a moment ago: try again
        if (id != shown && id != wanted && id != failed) ask(id);
        Object[] r = ready;
        if (r != null) {
            ready = null;
            NativeImage day = (NativeImage) r[1], night = (NativeImage) r[2];
            if ((Integer) r[0] != id) { day.close(); night.close(); if (wanted == (Integer) r[0]) wanted = -1; }   // another one was chosen in the meantime
            else {
                var tm = Minecraft.getInstance().getTextureManager();
                DynamicTexture td = new DynamicTexture(() -> "xletxzx sky day", day), tn = new DynamicTexture(() -> "xletxzx sky night", night);
                tm.register(DAY, td);
                tm.register(NIGHT, tn);
                SkyGl.smooth(td, true);
                SkyGl.smooth(tn, true);
                //#if MC < 26.1
                day.close();     // they are on the graphics card now, the copies in the memory are not needed (40 MB)
                night.close();
                //#endif
                shown = id;
                wanted = -1;
            }
        }
        return shown >= 0;
    }

    private static void read(int id) {
        if (wanted != id) return;   // clicked on already
        NativeImage day = null, night = null;
        try {
            boolean scene = SkyArt.scene(id);
            day = image(id + (scene ? "p.jpg" : "d.jpg"));
            night = scene ? new NativeImage(1, 1, true) : image(id + "n.jpg");
            ready = new Object[]{id, day, night};
        } catch (Throwable t) {
            if (day != null) day.close();
            failedAt = System.currentTimeMillis();
            failed = id;
            if (wanted == id) wanted = -1;
            System.err.println("[XLetxzX] Custom Sky failed: " + t);
        }
    }

    private static NativeImage image(String name) throws java.io.IOException {
        java.awt.image.BufferedImage b;
        try (InputStream in = name.endsWith("t.jpg") || name.endsWith("p.jpg") ? SkyArt.open(name) : SkyFiles.open(name)) {
            if (in == null) throw new java.io.FileNotFoundException(name);
            b = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(in.readAllBytes()));
        }
        int w = b.getWidth(), h = b.getHeight();
        int[] row = new int[w];
        NativeImage img = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            b.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) img.setPixel(x, y, 0xFF000000 | row[x]);
        }
        return img;
    }

    private static java.util.concurrent.ExecutorService pool;
    private static synchronized void work(Runnable r) {
        if (pool == null) pool = java.util.concurrent.Executors.newSingleThreadExecutor(k -> {
            Thread t = new Thread(k, "XLetxzX-Sky");
            t.setDaemon(true);
            return t;
        });
        pool.execute(r);
    }

    // ---------------------------------------------------------------- time of the world
    /** From the game, once per frame. */
    static float sunAngle, rain;
    private static long drawnAt;

    static void drawn() { drawnAt = System.currentTimeMillis(); }

    /** Our sky was on the screen just now (not in the Nether, not under water). */
    public static boolean active() { return on() && shown >= 0 && System.currentTimeMillis() - drawnAt < 500; }

    /** 0 = day picture, 1 = night picture, in between while the sun goes up or down. */
    static float night() {
        float v = Math.max(0, Math.min(1, ((float) Math.cos(sunAngle) + 0.22f) / 0.40f));
        return 1 - v * v * (3 - 2 * v);
    }

    /** A little darker while it rains. */
    static float dim() { return 1 - 0.35f * Math.max(0, Math.min(1, rain)); }

    /** The land far away gets the colour of the sky at the horizon. */
    public static void fog(org.joml.Vector4f c) {
        int col = SkyArt.mix(SkyArt.horizon(shown, false), SkyArt.horizon(shown, true), night());
        float d = dim();
        c.x = ((col >> 16) & 255) / 255f * d;
        c.y = ((col >> 8) & 255) / 255f * d;
        c.z = (col & 255) / 255f * d;
    }

    // ---------------------------------------------------------------- small pictures for the menu (only the day)
    private static final Identifier[] THUMB = new Identifier[SkyArt.COUNT];
    private static final NativeImage[] THUMB_READY = new NativeImage[SkyArt.COUNT];
    private static boolean thumbsAsked;

    private static void thumbs() {
        if (thumbsAsked) return;
        thumbsAsked = true;
        work(() -> {
            for (int i = 0; i < SkyArt.COUNT; i++) {
                try {
                    NativeImage img = image(i + "t.jpg");
                    synchronized (THUMB_READY) { THUMB_READY[i] = img; }
                } catch (Throwable t) { System.err.println("[XLetxzX] Custom Sky failed: " + t); }
            }
        });
    }

    /** The picture of a sky on its card, cut at the edges and never stretched. */
    static void card(GuiGraphics g, int id, int x, int y, int w, int h) {
        thumbs();
        if (THUMB[id] == null) {
            NativeImage img;
            synchronized (THUMB_READY) { img = THUMB_READY[id]; THUMB_READY[id] = null; }
            if (img == null) return;
            Identifier t = id("sky/thumb" + id);
            Minecraft.getInstance().getTextureManager().register(t, new DynamicTexture(() -> "xletxzx sky thumb", img));
            THUMB[id] = t;
        }
        float s = Math.max(w / (float) TW, h / (float) TH);
        int rw = Math.max(1, Math.round(w / s)), rh = Math.max(1, Math.round(h / s));
        g.blit(RenderPipelines.GUI_TEXTURED, THUMB[id], x, y, (TW - rw) / 2f, (TH - rh) / 2f, w, h, rw, rh, TW, TH, 0xFFFFFFFF);
    }
}
