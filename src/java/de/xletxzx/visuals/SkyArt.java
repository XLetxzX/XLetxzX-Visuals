package de.xletxzx.visuals;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Extras > Custom Sky: the list of the skies. The pictures are painted before (Projekt/tools/SkyBake.java, all own work)
 * and lie finished in the jar under assets/xletxzx/skies, so nothing has to be calculated in the game.
 */
final class SkyArt {
    private SkyArt() {}

    static final String[] NAMES;
    static final int COUNT;
    private static final int[][] HORIZON;
    private static final float[][] STAR_AMOUNT;
    private static final boolean[] SCENE;

    static {
        String[] lines = {};
        try (InputStream in = open("skies.txt")) {
            if (in != null) lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim().split("\\r?\\n");
        } catch (Throwable ignored) {}
        int n = lines.length;
        String[] names = new String[n];
        int[][] hor = new int[n][2];
        float[][] st = new float[n][2];
        try {
            for (int i = 0; i < n; i++) {   // name|horizon day|horizon night|stars day|stars night
                String[] p = lines[i].split("\\|");
                names[i] = p[0];
                for (int k = 0; k < 2; k++) { hor[i][k] = Integer.parseInt(p[1 + k], 16); st[i][k] = Float.parseFloat(p[3 + k]); }
            }
        } catch (Throwable t) { n = 0; }
        SCENE = new boolean[n];
        for (int i = 0; i < n; i++) SCENE[i] = SkyArt.class.getResource("/assets/xletxzx/skies/" + i + "p.jpg") != null;
        NAMES = names; HORIZON = hor; STAR_AMOUNT = st; COUNT = n;
    }

    static InputStream open(String name) { return SkyArt.class.getResourceAsStream("/assets/xletxzx/skies/" + name); }

    /** A big scene (planet, black hole ...): one picture for day and night, it lies in the jar (tools/SceneBake). No sun and no moon. */
    static boolean scene(int id) { return id >= 0 && id < COUNT && SCENE[id]; }

    static float starAmount(int id, boolean night) { return STAR_AMOUNT[id][night ? 1 : 0]; }

    /** Colour of the fog in the distance, so the land melts into the sky. */
    static int horizon(int id, boolean night) { return HORIZON[id][night ? 1 : 0]; }

    static int mix(int a, int b, float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return (int) lerp((a >> 16) & 255, (b >> 16) & 255, t) << 16 | (int) lerp((a >> 8) & 255, (b >> 8) & 255, t) << 8 | (int) lerp(a & 255, b & 255, t);
    }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static float hash(int x, int y, int z, int s) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177 + s * 144665;
        h = (h ^ (h >>> 13)) * 1103515245;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0xFFFFFF;
    }

    // ---------------------------------------------------------------- stars
    static final int STARS = 1500;

    /** Star i: {x, y, z, size (degrees), brightness 0 - 1, colour}. The same stars for every sky (and the same as in SkyBake). */
    static float[] star(int i) {
        float y = hash(i, 1, 3, 77) * 1.08f - 0.08f, a = hash(i, 2, 3, 77) * (float) (Math.PI * 2);
        float r = (float) Math.sqrt(Math.max(0, 1 - y * y)), m = hash(i, 4, 3, 77), t = hash(i, 5, 3, 77);
        m = m * m * m * m;                                    // many small ones, a few big ones
        int col = t < 0.55f ? 0xFFFFFF : t < 0.75f ? 0xCFE0FF : t < 0.9f ? 0xFFF0D2 : 0xFFD9E8;
        return new float[]{r * (float) Math.sin(a), y, r * (float) Math.cos(a), 0.17f + 0.42f * m, 0.40f + 0.60f * Math.max(m, hash(i, 6, 3, 77) * 0.75f), col};
    }

    /** For every star: how much of it can be seen (0 = behind a cloud, 255 = free sky). */
    static byte[] free(int id) {
        try (InputStream in = open(id + "s.bin")) {
            byte[] b = in.readAllBytes();
            if (b.length >= STARS) return b;
        } catch (Throwable ignored) {}
        byte[] b = new byte[STARS];
        java.util.Arrays.fill(b, (byte) 255);
        return b;
    }
}
