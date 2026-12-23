package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extras > Skys (user 2026-12-22: "our own Skyboxify"): draws the skies of resource packs without another mod.
 * Own work, written after the public description of the sky format (skyN.properties: times, rotation, weather, blending).
 *
 * The highest pack with a sky wins. Its files are read in the background; a picture is only loaded when its time of the
 * day comes near and leaves the memory again when it was not seen for a minute (sky pictures are very big).
 */
public final class SkyPacks {
    private SkyPacks() {}

    /** One sky file of a pack. */
    static final class Layer {
        Picture pic;
        int blend = SkyGl.ADD;
        boolean rotate = true, always, clear, rain, thunder, biomesNot;
        float speed = 1, transition = 1;
        final Vector3f axis = new Vector3f(0, 0, 1);
        int inA, inB, outA, outB, loop = 8;
        List<int[]> days, heights;
        List<String> biomes;
        float cond = -1;      // 0 - 1: how much the place fits (melts slowly)
        long condAt;
    }

    /** One picture; two layers with the same picture share it. */
    static final class Picture {
        Identifier source, tex;
        boolean solid;                    // "replace": see-through places do not count
        IoSupplier<InputStream> file;
        volatile NativeImage read;
        volatile int state;               // 0 = not loaded, 1 = on its way, 2 = on the graphics card, 3 = cannot be read
        SkyGl.Mesh cube;
        long used;
    }

    record Sky(String pack, List<Layer> layers, List<Picture> pictures) {}

    private static volatile Sky[] skies = new Sky[2];        // 0 = normal world, 1 = End
    private static volatile int round;                       // counts up when the packs change
    private static int signature;
    private static long lookedAt, drawnAt;
    private static int errors;                               // three in one session = we stop
    private static long errorAt;
    private static volatile String foreign;
    private static Boolean other;
    private static int nextId;

    // ---------------------------------------------------------------- on / off

    /** Another sky mod is installed: it draws the packs, not we (otherwise everything would be there twice). */
    static boolean otherMod() {
        if (other == null) other = Skys.skyboxify() || Skys.otherSkyMod() != null;
        return other;
    }

    static boolean on() { return !broken() && Config.get() != null && Config.get().skyPacks && !otherMod(); }

    /** A sky pack was on the screen just now: Minecraft's own stars stay away. */
    public static boolean active() { return System.currentTimeMillis() - drawnAt < 500; }

    /** Name of the pack whose sky is used, null = none (world: 0 = normal, 1 = End). */
    static String current(int world) { Sky s = skies[world]; return s == null ? null : s.pack; }

    /** A pack that only has a sky in the FabricSkyBoxes format, null = none. */
    static String foreign() { return foreign; }

    /** A picture that belongs on the screen now is still on its way. */
    static boolean loading() {
        long now = System.currentTimeMillis();
        for (Sky s : skies) if (s != null) for (Picture p : s.pictures) if (p.state == 1 && now - p.used < 1000) return true;
        return false;
    }

    /** One error is no reason to stay without a sky until the next start: it tries again after a moment. */
    private static boolean broken() { return errors >= 3 || errors > 0 && System.currentTimeMillis() - errorAt < 5000; }

    private static ExecutorService pool;
    private static synchronized void work(Runnable r) {
        if (pool == null) pool = Executors.newSingleThreadExecutor(k -> {
            Thread t = new Thread(k, "XLetxzX-SkyPacks");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
        pool.execute(r);
    }

    // ---------------------------------------------------------------- the packs

    /** Once per second: other packs, or loaded again (F3 + T)? */
    private static void look(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (now - lookedAt < 1000) return;
        lookedAt = now;
        List<PackResources> packs = mc.getResourceManager().listPacks().toList();
        int sig = 1;
        for (PackResources p : packs) sig = sig * 31 + System.identityHashCode(p);
        if (sig != signature) {
            signature = sig;
            int r = ++round;
            Sky[] old = skies;
            skies = new Sky[2];
            foreign = null;
            for (Sky s : old) if (s != null) for (Picture p : s.pictures) free(p);
            work(() -> scan(packs, r));
            return;
        }
        for (Sky s : skies) if (s != null) for (Picture p : s.pictures) if (p.state == 2 && now - p.used > 60_000) free(p);
    }

    private static void free(Picture p) {
        if (p.tex != null) { Minecraft.getInstance().getTextureManager().release(p.tex); p.tex = null; }
        if (p.cube != null) { p.cube.close(); p.cube = null; }
        NativeImage i = p.read;
        if (i != null) { p.read = null; i.close(); }
        if (p.state == 2) p.state = 0;
    }

    private static void scan(List<PackResources> packs, int r) {
        Sky[] out = new Sky[2];
        for (int w = 0; w < 2; w++) {
            for (int i = packs.size() - 1; i >= 0 && out[w] == null; i--) {   // the last one lies on top
                if (r != round) return;
                PackResources pack = packs.get(i);
                for (String root : new String[]{"optifine", "mcpatcher"}) {
                    try {
                        List<Layer> l = layers(pack, root, w);
                        if (l.isEmpty()) continue;
                        List<Picture> pics = new ArrayList<>();
                        for (Layer x : l) if (!pics.contains(x.pic)) pics.add(x.pic);
                        out[w] = new Sky(pack.packId(), l, pics);
                        break;
                    } catch (Throwable t) { System.err.println("[XLetxzX] Sky pack " + pack.packId() + ": " + t); }
                }
            }
        }
        String far = null;
        if (out[0] == null) for (PackResources p : packs) {
            try {
                boolean[] has = {false};
                p.listResources(PackType.CLIENT_RESOURCES, "fabricskyboxes", "sky", (id, io) -> { if (id.getPath().endsWith(".json")) has[0] = true; });
                if (has[0]) far = p.packId();
            } catch (Throwable ignored) {}
        }
        if (r == round) { foreign = far; skies = out; }
    }

    private static List<Layer> layers(PackResources pack, String root, int world) {
        String dir = root + "/sky/world" + world;
        Pattern name = Pattern.compile(Pattern.quote(dir) + "/sky(\\d{1,4})\\.properties");
        TreeMap<Integer, IoSupplier<InputStream>> files = new TreeMap<>();
        pack.listResources(PackType.CLIENT_RESOURCES, "minecraft", dir, (id, io) -> {
            Matcher m = name.matcher(id.getPath());
            if (m.matches()) files.put(Integer.parseInt(m.group(1)), io);
        });
        List<Layer> out = new ArrayList<>();
        Map<String, Picture> pics = new HashMap<>();
        for (Map.Entry<Integer, IoSupplier<InputStream>> e : files.entrySet()) {
            Properties p = new Properties();
            try (InputStream in = e.getValue().get()) { p.load(new InputStreamReader(in, StandardCharsets.UTF_8)); }
            catch (Exception x) { continue; }
            Layer l = layer(p);
            if (l == null) continue;
            Identifier src = source(p.getProperty("source", ""), root, dir, e.getKey());
            if (src == null) continue;
            boolean solid = "replace".equals(p.getProperty("blend", "").trim().toLowerCase(Locale.ROOT));
            l.pic = pics.computeIfAbsent(src + "|" + solid, k -> {
                IoSupplier<InputStream> io = pack.getResource(PackType.CLIENT_RESOURCES, src);
                if (io == null) {
                    var res = Minecraft.getInstance().getResourceManager().getResource(src);
                    if (res.isEmpty()) return null;
                    io = res.get()::open;
                }
                Picture q = new Picture();
                q.source = src; q.solid = solid; q.file = io;
                return q;
            });
            if (l.pic != null) out.add(l);
        }
        return out;
    }

    // ---------------------------------------------------------------- reading a sky file

    /** Where the picture lies: "./x" next to the file, "~/x" in the main folder, "name:x" somewhere else, nothing = skyN.png. */
    static Identifier source(String s, String root, String dir, int n) {
        s = s.trim().replace('\\', '/');
        String space = "minecraft";
        if (s.isEmpty()) s = dir + "/sky" + n + ".png";
        else if (s.startsWith("./")) s = dir + "/" + s.substring(2);
        else if (s.startsWith("~/")) s = root + "/" + s.substring(2);
        else if (s.startsWith("assets/")) {
            int k = s.indexOf('/', 7);
            if (k < 0) return null;
            space = s.substring(7, k); s = s.substring(k + 1);
        } else if (s.indexOf(':') > 0) { space = s.substring(0, s.indexOf(':')); s = s.substring(s.indexOf(':') + 1); }
        else if (s.indexOf('/') < 0) s = dir + "/" + s;
        if (s.startsWith("/")) s = s.substring(1);
        for (int k; (k = s.indexOf("/../")) > 0; ) s = s.substring(0, Math.max(0, s.lastIndexOf('/', k - 1) + 1)) + s.substring(k + 4);
        if (!s.toLowerCase(Locale.ROOT).endsWith(".png")) s += ".png";
        return Identifier.tryParse(space + ":" + s);
    }

    /** The settings of one sky file, null = it cannot be used. */
    static Layer layer(Properties p) {
        Layer l = new Layer();
        switch (p.getProperty("blend", "add").trim().toLowerCase(Locale.ROOT)) {
            case "alpha", "replace" -> l.blend = SkyGl.ALPHA;
            case "subtract" -> l.blend = SkyGl.SUBTRACT;
            case "multiply" -> l.blend = SkyGl.MULTIPLY;
            case "dodge" -> l.blend = SkyGl.DODGE;
            case "burn" -> l.blend = SkyGl.BURN;
            case "screen" -> l.blend = SkyGl.SCREEN;
            case "overlay" -> l.blend = SkyGl.OVERLAY;
            default -> l.blend = SkyGl.ADD;
        }
        l.rotate = !"false".equals(p.getProperty("rotate", "true").trim().toLowerCase(Locale.ROOT));
        l.speed = number(p.getProperty("speed"), 1);
        l.transition = Math.max(0, number(p.getProperty("transition"), 1));
        String[] ax = p.getProperty("axis", "").trim().split("\\s+");
        if (ax.length == 3) {
            Vector3f v = new Vector3f(number(ax[0], 0), number(ax[1], 0), number(ax[2], 0));
            if (v.lengthSquared() > 1e-8f) l.axis.set(v.normalize());
        }
        int a = time(p.getProperty("startFadeIn")), b = time(p.getProperty("endFadeIn")), c = time(p.getProperty("startFadeOut")), d = time(p.getProperty("endFadeOut"));
        if (a < 0 || b < 0 || d < 0) l.always = true;
        else {
            l.inA = a; l.inB = b; l.outB = d;
            l.outA = c >= 0 ? c : Math.floorMod(d - Math.floorMod(b - a, 24000), 24000);   // goes as fast as it came
        }
        for (String w : p.getProperty("weather", "clear").trim().toLowerCase(Locale.ROOT).split("[\\s,]+")) {
            if (w.equals("clear")) l.clear = true;
            if (w.equals("rain")) l.rain = true;
            if (w.equals("thunder")) l.thunder = true;
        }
        if (!l.clear && !l.rain && !l.thunder) l.clear = true;
        l.days = ranges(p.getProperty("days"));
        l.loop = Math.max(1, (int) number(p.getProperty("daysLoop"), 8));
        l.heights = ranges(p.getProperty("heights"));
        String bio = p.getProperty("biomes", "").trim().toLowerCase(Locale.ROOT);
        if (bio.startsWith("!")) { l.biomesNot = true; bio = bio.substring(1).trim(); }
        if (!bio.isEmpty()) {
            l.biomes = new ArrayList<>();
            for (String s : bio.split("[\\s,]+")) l.biomes.add(s.indexOf(':') < 0 ? "minecraft:" + s : s);
        }
        return l;
    }

    private static float number(String s, float def) {
        try { return s == null ? def : Float.parseFloat(s.trim()); } catch (NumberFormatException e) { return def; }
    }

    /** "18:30" -> ticks of the day (6:00 = 0), -1 = missing. */
    static int time(String s) {
        if (s == null) return -1;
        Matcher m = Pattern.compile("\\s*(\\d{1,2}):(\\d{1,2})\\s*").matcher(s);
        if (!m.matches()) return -1;
        int h = Integer.parseInt(m.group(1)), min = Integer.parseInt(m.group(2));
        return h > 24 || min > 59 ? -1 : Math.floorMod(h * 1000 + min * 1000 / 60 - 6000, 24000);
    }

    /** "1-3 5 (-10)-20" -> from / to pairs, null = nothing said. */
    static List<int[]> ranges(String s) {
        if (s == null || s.isBlank()) return null;
        List<int[]> out = new ArrayList<>();
        Matcher m = Pattern.compile("\\(?(-?\\d{1,6})\\)?(?:\\s*(-)\\s*\\(?(-?\\d{1,6})?\\)?)?").matcher(s);
        while (m.find()) {
            int a = Integer.parseInt(m.group(1)), b = m.group(2) == null ? a : m.group(3) == null ? Integer.MAX_VALUE : Integer.parseInt(m.group(3));
            out.add(new int[]{Math.min(a, b), Math.max(a, b)});
        }
        return out.isEmpty() ? null : out;
    }

    private static boolean in(List<int[]> r, int v) {
        for (int[] x : r) if (v >= x[0] && v <= x[1]) return true;
        return false;
    }

    // ---------------------------------------------------------------- how strong a layer is

    /** 0 - 1 at this time of the day (ticks). */
    static float fade(Layer l, float t) {
        if (l.always) return 1;
        float in = Math.floorMod(l.inB - l.inA, 24000), hold = Math.floorMod(l.outA - l.inA, 24000), end = Math.floorMod(l.outB - l.inA, 24000);
        if (end == 0) end = 24000;                    // the whole day
        if (hold < in || hold > end) hold = Math.min(in, end);
        float d = (t - l.inA) % 24000;
        if (d < 0) d += 24000;
        if (d >= end) return 0;
        if (d < in) return d / in;
        if (d <= hold) return 1;
        return end > hold ? 1 - (d - hold) / (end - hold) : 1;
    }

    static float weather(Layer l, float rain, float thunder) {
        float w = (l.clear ? 1 - rain : 0) + (l.rain ? rain - thunder : 0) + (l.thunder ? thunder : 0);
        return Math.max(0, Math.min(1, w));
    }

    private static boolean day(Layer l, long time) {
        if (l.days == null) return true;
        return in(l.days, (int) Math.floorMod(Math.floorDiv(time - (l.always ? 0 : l.inA), 24000L), (long) l.loop));
    }

    /** The place of the player fits (biome, height); it changes softly. */
    private static float place(Layer l, Minecraft mc) {
        if (l.biomes == null && l.heights == null) return 1;
        Entity e = mc.getCameraEntity();
        if (e == null || mc.level == null) return 1;
        BlockPos pos = e.blockPosition();
        boolean ok = l.heights == null || in(l.heights, pos.getY());
        if (ok && l.biomes != null) ok = l.biomes.contains(mc.level.getBiome(pos).getRegisteredName()) != l.biomesNot;
        long now = System.nanoTime();
        float want = ok ? 1 : 0;
        if (l.cond < 0 || l.transition <= 0) l.cond = want;
        else {
            float step = (now - l.condAt) / 1e9f / l.transition;
            l.cond = want > l.cond ? Math.min(want, l.cond + step) : Math.max(want, l.cond - step);
        }
        l.condAt = now;
        return l.cond;
    }

    /** Where the sun stands (0 = noon, 0.25 = sunset ...), the same curve as Minecraft's. */
    static double sun(double time) {
        double d = time / 24000 - 0.25;
        d -= Math.floor(d);
        double e = 0.5 - Math.cos(d * Math.PI) / 2;
        return d + (e - d) / 3;
    }

    // ---------------------------------------------------------------- drawing

    private static final List<Layer> NOW = new ArrayList<>();
    private static final List<Float> HOW = new ArrayList<>();
    private static double turns;
    private static long lastTick = -1, lastDay;
    private static boolean moving;

    private static int world(Minecraft mc) {
        if (mc.level == null || mc.level.dimension() == Level.NETHER) return -1;
        return mc.level.dimension() == Level.END ? 1 : 0;
    }

    /** Before the sky is drawn: which layers can be seen, and new pictures go to the graphics card. */
    public static boolean prepare() {
        NOW.clear(); HOW.clear();
        if (!on()) return false;
        try {
            Minecraft mc = Minecraft.getInstance();
            int w = world(mc);
            if (w < 0) return false;
            look(mc);
            Sky sky = skies[w];
            if (sky == null) return false;
            float part = V.partial(mc);
            long time = V.dayTime(mc.level), tick = mc.level.getGameTime();
            if (tick != lastTick) { moving = time - lastDay == 1; lastTick = tick; lastDay = time; }
            double soft = time + (moving ? part : 0);     // between two ticks, so a fast sky does not jump
            float t = (float) (soft - Math.floor(soft / 24000) * 24000);
            float rain = mc.level.getRainLevel(part), thunder = mc.level.getThunderLevel(part);
            turns = Math.floor((soft + 18000) / 24000) + sun(soft);
            boolean loaded = false;
            for (Layer l : sky.layers) {
                float a = fade(l, t);
                if (a <= 0 && fade(l, (t + 300) % 24000) <= 0 && fade(l, (t + 700) % 24000) <= 0) continue;
                if (!day(l, time) && !day(l, time + 700)) continue;
                float we = weather(l, rain, thunder), pl = place(l, mc);
                if (we <= 0 || pl <= 0) continue;
                Picture p = l.pic;
                p.used = System.currentTimeMillis();
                if (p.state == 0) ask(p);
                if (p.read != null && !loaded) { loaded = true; upload(mc, p); }     // one big picture per frame is enough
                a *= day(l, time) ? we * pl : 0;
                if (p.state != 2 || a < 0.004f) continue;
                NOW.add(l); HOW.add(a);
                SkyGl.ready(6, l.blend);
            }
            return !NOW.isEmpty();
        } catch (Throwable t) { return broken(t); }
    }

    private static boolean broken(Throwable t) {
        errors++;        // never crash the game because of a sky
        errorAt = System.currentTimeMillis();
        lookedAt = 0;
        NOW.clear(); HOW.clear();
        System.err.println("[XLetxzX] Sky packs cannot be drawn: " + t);
        return false;
    }

    /** Over Minecraft's sky, under the sun and the moon (after prepare). */
    public static void draw() {
        if (NOW.isEmpty()) return;
        try {
            for (int i = 0; i < NOW.size(); i++) {
                Layer l = NOW.get(i);
                float a = HOW.get(i);
                Matrix4f m = SkyGl.view();
                if (l.rotate) {
                    double r = turns * l.speed;
                    m.rotate((float) ((r - Math.floor(r)) * Math.PI * 2), l.axis);
                }
                boolean alpha = l.blend == SkyGl.ALPHA || l.blend == SkyGl.ADD;   // the others get darker instead of see-through
                float c = alpha ? 1 : a;
                SkyGl.draw(m, l.pic.cube, l.pic.tex, false, c, c, c, alpha || l.blend == SkyGl.MULTIPLY ? a : 1, l.blend);
            }
            drawnAt = System.currentTimeMillis();
        } catch (Throwable t) { broken(t); }
    }

    // ---------------------------------------------------------------- pictures

    private static final int MAX = 8192;

    private static void ask(Picture p) {
        p.state = 1;
        int r = round;
        work(() -> {
            NativeImage img = null;
            try {
                if (r != round) { p.state = 0; return; }
                byte[] b;
                try (InputStream in = p.file.get()) { b = in.readAllBytes(); }
                img = read(b);
                while (img.getWidth() > MAX || img.getHeight() > MAX) img = half(img);
                if (p.solid) for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) img.setPixel(x, y, img.getPixel(x, y) | 0xFF000000);
                if (r != round) { img.close(); p.state = 0; return; }
                p.read = img;
                if (r != round) { p.read = null; img.close(); }   // the packs changed right now
            } catch (Throwable t) {
                if (img != null) img.close();
                p.state = r == round ? 3 : 0;
                System.err.println("[XLetxzX] Sky picture " + p.source + ": " + t);
            }
        });
    }

    private static NativeImage read(byte[] b) throws java.io.IOException {
        try { return NativeImage.read(new ByteArrayInputStream(b)); }
        catch (java.io.IOException e) {   // some packs have a jpg that is only called png
            java.awt.image.BufferedImage i = javax.imageio.ImageIO.read(new ByteArrayInputStream(b));
            if (i == null) throw e;
            NativeImage n = new NativeImage(i.getWidth(), i.getHeight(), false);
            for (int y = 0; y < i.getHeight(); y++) for (int x = 0; x < i.getWidth(); x++) n.setPixel(x, y, i.getRGB(x, y));
            return n;
        }
    }

    private static NativeImage half(NativeImage a) {
        NativeImage b = new NativeImage(Math.max(1, a.getWidth() / 2), Math.max(1, a.getHeight() / 2), false);
        for (int y = 0; y < b.getHeight(); y++) for (int x = 0; x < b.getWidth(); x++) b.setPixel(x, y, a.getPixel(Math.min(a.getWidth() - 1, x * 2), Math.min(a.getHeight() - 1, y * 2)));
        a.close();
        return b;
    }

    private static void upload(Minecraft mc, Picture p) {
        NativeImage img = p.read;
        p.read = null;
        int w = img.getWidth(), h = img.getHeight();
        p.tex = Identifier.fromNamespaceAndPath("xletxzx", "sky/pack" + nextId++);
        DynamicTexture t = new DynamicTexture(() -> "xletxzx sky pack", img);
        mc.getTextureManager().register(p.tex, t);
        SkyGl.smooth(t, false);
        p.cube = SkyGl.mesh("sky cube", 6, b -> cube(w, h, (v, uv) -> b.addVertex(v.x, v.y, v.z).setUv(uv[0], uv[1]).setColor(0xFFFFFFFF)));
        p.state = 2;
        //#if MC < 26.1
        img.close();   // it is on the graphics card now, the copy in the memory is not needed (up to 100 MB)
        //#endif
    }

    interface Point { void add(Vector3f v, float[] uv); }

    /**
     * The six sides in the picture (3 next to each other, 2 rows): bottom, top, south / west, north, east.
     * For every side: where it lies, where the picture goes to the right, where it goes down.
     */
    static final float[][] SIDES = {
        {0, -1, 0, 1, 0, 0, 0, 0, 1}, {0, 1, 0, 1, 0, 0, 0, 0, -1}, {0, 0, 1, -1, 0, 0, 0, -1, 0},
        {-1, 0, 0, 0, 0, -1, 0, -1, 0}, {0, 0, -1, 1, 0, 0, 0, -1, 0}, {1, 0, 0, 0, 0, 1, 0, -1, 0}};
    private static final int[][] CORNERS = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};

    static void cube(int w, int h, Point out) {
        for (int s = 0; s < 6; s++) {
            float[] k = SIDES[s];
            for (int[] c : CORNERS) {
                float a = c[0] * 200 - 100, d = c[1] * 200 - 100;
                // half a pixel away from the edge, otherwise the neighbour picture shines through
                float u = (s % 3 + c[0]) / 3f + (c[0] == 0 ? 0.5f : -0.5f) / w, v = (s / 3 + c[1]) / 2f + (c[1] == 0 ? 0.5f : -0.5f) / h;
                out.add(new Vector3f(k[0] * 100 + k[3] * a + k[6] * d, k[1] * 100 + k[4] * a + k[7] * d, k[2] * 100 + k[5] * a + k[8] * d), new float[]{u, v});
            }
        }
    }
}
