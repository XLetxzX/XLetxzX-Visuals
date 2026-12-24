package de.xletxzx.visuals;

import java.util.ArrayList;
import java.util.List;

import static de.xletxzx.visuals.CosmeticsWings.light;
import static de.xletxzx.visuals.CosmeticsWings.mix;

/**
 * Painted, moving pictures for cosmetics (2026-12-24): capes with 40x64 pixels.
 * Only numbers in, pixels out - no Minecraft code, so the menu pictures and the game use the same art. All own designs.
 */
final class CosmeticsArt {
    private CosmeticsArt() {}

    // ================================================================ small tools
    static float h(int a, int b, int s) {
        int h = a * 374761393 + b * 668265263 + s * 974634777;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }
    private static int fl(float v) { int i = (int) v; return v < i ? i - 1 : i; }
    private static float sm(float t) { return t * t * (3 - 2 * t); }
    private static float cl(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static float sin(double v) { return (float) Math.sin(v); }
    /** Soft noise 0..1 on a plane. */
    static float no(float x, float y, int s) {
        int i = fl(x), j = fl(y); float u = sm(x - i), v = sm(y - j);
        float a = h(i, j, s), b = h(i + 1, j, s), c = h(i, j + 1, s), d = h(i + 1, j + 1, s);
        return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
    }
    /** Soft noise 0..1 in space: has no seams where two sides of a body part meet. */
    static float no3(float x, float y, float z, int s) {
        int k = fl(z); float w = sm(z - k), a = no(x, y, s + k * 57);
        return a + (no(x, y, s + (k + 1) * 57) - a) * w;
    }
    private static int argb(int rgb, float a) { return (int) (cl(a) * 255) << 24 | rgb & 0xFFFFFF; }

    // ================================================================ CAPES
    static final int W = 40, H = 64;
    interface CapeArt { int at(int x, int y, float t); }   // x 0..39, y 0..63, t = seconds
    record ArtCape(String key, String name, CapeArt art) {
        void paint(int[] out, int from, float t) { for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) out[from + y * W + x] = 0xFF000000 | art.at(x, y, t); }
    }

    // r = red, d = dark red, b = brown, k = black, w = cream, o = beak, e = eye
    private static final String[] BIRD = {
        ".....rrr.......", "...rrrrrr......", "..rrrrrrrr.....", "oorrerrrddd....", "oowwwrrdddd....", "..wwwwwrdddd...", ".wwwwwwddrddb..", ".wwwwwwddrrdbb.",
        ".wwwwwwwdrrdbb.", "..wwwwwwddrdbbb", "..wwwwwwwddbbbb", "...wwwwwwwdbbkb", ".....wwwwwwbkbk", ".......o.o.bkkk", ".......o.o..bkk", "............bkk", ".............kk", ".............kb"};
    static final List<ArtCape> CAPES = new ArrayList<>();
    static {
        CAPES.add(new ArtCape("snowstorm", "Snowstorm Cape", snowstorm()));
        CAPES.add(new ArtCape("obsidian", "Obsidian Cape", obsidian()));
        CAPES.add(new ArtCape("beach", "Beach Cape", beach()));
        CAPES.add(new ArtCape("cherrybird", "Cherry Blossom Bird", cherry()));
        CAPES.add(new ArtCape("aethercloak", "Aether Cloak", cloak(new int[]{0x1C4F94, 0x2A68B4, 0x3A82CE, 0x5A9FE0, 0x8CC4F2}, 0xD88A3C, 0xF6E6B8, 0xF4FAFF, 3)));
        CAPES.add(new ArtCape("endcloak", "End Cloak", cloak(new int[]{0x0C2E2C, 0x144640, 0x1E6056, 0x3A8472, 0x9CC8A0}, 0x14161A, 0x22282A, 0xDCF6E8, 11)));
        CAPES.add(new ArtCape("nethercloak", "Nether Cloak", cloak(new int[]{0x2E0A5A, 0x44107E, 0x5A18A2, 0x7A2CCA, 0xA85CF0}, 0x100A18, 0x1E1230, 0xF2E4FF, 23)));
        CAPES.add(new ArtCape("heavenly", "Heavenly Cape", heavenly()));
    }
    static ArtCape cape(String key) { for (ArtCape c : CAPES) if (c.key.equals(key)) return c; return null; }

    /** Brightness of a snowflake with six arms at (dx, dy) from its middle, r = size (0 = nothing there). */
    private static float flake(float dx, float dy, float r, float line) {
        float d = (float) Math.hypot(dx, dy);
        if (d > r + 0.5f) return 0;
        if (d < 0.8f) return 1;
        double a = Math.atan2(dx, -dy), six = Math.PI / 3;
        a = Math.abs(a - Math.round(a / six) * six);
        float along = d * (float) Math.cos(a), off = d * (float) Math.sin(a);
        if (off < line) return 1;
        for (float p : r > 6 ? new float[]{0.28f, 0.52f, 0.76f} : new float[]{0.55f}) {   // little branches, 60 degrees
            float q = along - p * r, len = r * (r > 6 ? 0.34f - p * 0.22f : 0.3f);
            float s = q * 0.5f + off * 0.866f, e = Math.abs(-q * 0.866f + off * 0.5f);
            if (s > 0 && s < len && e < line) return 0.92f;
        }
        return 0;
    }

    private static CapeArt snowstorm() {
        // broken ice: cells around loose points, bright cracks between them
        float[][] p = new float[24][];
        for (int i = 0; i < 24; i++) p[i] = new float[]{(i % 4) * 11 + h(i, 1, 5) * 9 - 1, (i / 4) * 12 + h(i, 2, 5) * 10 - 1};
        float[] crack = new float[W * H]; int[] cell = new int[W * H];
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            float a = 1e9f, b = 1e9f; int id = 0;
            for (int i = 0; i < p.length; i++) { float d = (float) Math.hypot(x - p[i][0], y - p[i][1]); if (d < a) { b = a; a = d; id = i; } else if (d < b) b = d; }
            crack[y * W + x] = b - a; cell[y * W + x] = id;
        }
        int[][] small = {{8, 11, 3}, {31, 14, 3}, {20, 6, 2}, {7, 49, 3}, {31, 48, 3}, {19, 58, 2}, {36, 31, 2}, {4, 30, 2}};
        return (x, y, t) -> {
            int i = y * W + x; float px = x + 0.5f, py = y + 0.5f, tone = h(cell[i], 3, 5);
            int c = mix(0x1C548F, 0x4C97D2, tone * 0.75f + 0.25f * no(px * 0.3f, py * 0.3f, 9));
            // light runs along the cracks
            float run = 0.55f + 0.45f * sin(px * 0.16 + py * 0.11 - t * 2.1);
            if (crack[i] < 1.1f) c = mix(0x74CFEE, 0xF2FDFF, run); else if (crack[i] < 3) c = mix(c, 0x8ADDF6, 0.32f * run + 0.1f);
            int e = Math.min(Math.min(x, W - 1 - x), Math.min(y, H - 1 - y));   // frozen edge
            float jag = 1.6f + 3.2f * no(px * 0.45f, py * 0.45f, 14);
            if (e < 1) c = mix(0xBDEEFC, 0xFFFFFF, run); else if (e < jag) c = mix(0xC8F2FE, c, 0.25f + e / jag * 0.6f);
            for (int[] s : small) {   // small flakes, set pixel by pixel so they stay clean
                int a = Math.abs(x - s[0]), b = Math.abs(y - s[1]), r = s[2];
                if (a > r || b > r) continue;
                if (a == 0 || b == 0 || a == b && a < r || r == 3 && (a == 3 && b == 1 || a == 1 && b == 3)) c = mix(c, 0xFFFFFF, 0.72f + 0.28f * sin(t * 1.7 + s[0]));
            }
            float dx = px - 20, dy = py - 31, d = (float) Math.hypot(dx, dy);
            if (d < 15) c = mix(c, 0xBFF0FF, (1 - d / 15) * (0.32f + 0.14f * sin(t * 1.5)));
            float big = flake(dx, dy, 11.5f, 0.75f);
            if (big > 0) c = mix(c, 0xFFFFFF, big);
            for (int k = 0; k < 14; k++) {   // falling snow
                float fy = (h(k, 1, 77) * 70 + t * (5 + 6 * h(k, 2, 77))) % 70 - 3, fx = h(k, 3, 77) * 40 + 1.8f * sin(t * 0.9 + k);
                if (fl(fx) == x && fl(fy) == y) return 0xFFFFFF;
            }
            return c;
        };
    }

    private static CapeArt obsidian() {
        float[][] bolt = {{23, 17}, {13.5f, 33}, {19.5f, 33}, {15.5f, 46}, {27.5f, 28}, {21, 28}};
        int[][] veins = {{8, 9}, {30, 7}, {5, 51}, {17, 55}, {32, 52}, {35, 26}, {4, 26}};
        return (x, y, t) -> {
            float px = x + 0.5f, py = y + 0.5f, n = no(px * 0.16f, py * 0.16f, 31), m = no(px * 0.5f, py * 0.5f, 32);
            int c = mix(0x07060C, 0x231238, cl(n * 1.5f - 0.35f + (m - 0.5f) * 0.4f));
            if (m > 0.74f) c = mix(c, 0x26302A, 0.5f);
            int e = Math.min(x, W - 1 - x);
            if (e < 3) c = mix(c, 0x5A2A9A, (0.7f - e * 0.2f) * (0.75f + 0.25f * sin(py * 0.2 + t * 2)));
            // thin glowing cracks that flare up one after the other
            for (int k = 0; k < veins.length; k++) {
                float vy = py - veins[k][1]; if (vy < 0 || vy > 10) continue;
                float vx = veins[k][0] + 2.1f * sin(vy * 0.75 + k * 2) + 0.9f * sin(vy * 1.9 + k), d = Math.abs(px - vx), on = cl(0.35f + 0.75f * sin(t * 1.9 + k * 1.7));
                if (d < 0.6f) c = mix(c, vy < 5 ? 0xE03CFF : 0x7A3CFF, 0.35f + 0.65f * on); else if (d < 1.8f) c = mix(c, 0x6A1CB8, 0.4f * on);
            }
            // the burst behind the bolt breathes
            float dx = px - 20.5f, dy = py - 31.5f, d = (float) Math.hypot(dx * 1.1f, dy * 0.95f);
            double a = Math.atan2(dy, dx);
            float beat = 0.5f + 0.5f * sin(t * 2.6), rad = 9 + 2.2f * beat + 4.6f * no((float) (Math.cos(a) * 3 + 9), (float) (Math.sin(a) * 3 + 9 + t * 0.9f), 41);
            if (d < rad) { float q = 1 - d / rad; c = mix(c, h(x, y, 5) > 0.35f + q ? 0x5A2AA8 : 0x9C62E8, cl(0.28f + q * 1.1f)); }
            float ed = 1e9f; boolean in = false;
            for (int i = 0, j = bolt.length - 1; i < bolt.length; j = i++) {
                float ax = bolt[i][0], ay = bolt[i][1], bx = bolt[j][0], by = bolt[j][1];
                if ((ay > py) != (by > py) && px < (bx - ax) * (py - ay) / (by - ay) + ax) in = !in;
                float u = cl(((px - ax) * (bx - ax) + (py - ay) * (by - ay)) / ((bx - ax) * (bx - ax) + (by - ay) * (by - ay)));
                ed = Math.min(ed, (float) Math.hypot(ax + (bx - ax) * u - px, ay + (by - ay) * u - py));
            }
            if (in) { float glint = 1 - Math.abs(px + py * 0.6f - (t * 26 % 110) + 12) / 5; c = mix(ed < 1 ? 0xB8AEC8 : mix(0xFFFFFF, 0xCFC8DA, (py - 17) / 30), 0xFFFFFF, cl(glint)); }
            else if (ed < 1.3f) c = mix(0xB23CFF, 0xF0A0FF, beat);
            // sometimes a short flash over everything
            float fl = t % 5.3f; if (t > 1 && fl < 0.35f) c = mix(c, 0xA070FF, 0.4f * (1 - fl / 0.35f));
            return c;
        };
    }

    private static CapeArt beach() {
        return (x, y, t) -> {
            float px = x + 0.5f, py = y + 0.5f;
            float palm = 3.6f + 2.4f * no(1, py * 0.23f, 51) + 1.3f * Math.abs(sin(py * 0.62));
            float swell = 1.6f * sin(t * 0.85) + 0.8f * sin(t * 0.85 + py * 0.09);
            float shore = 17.5f + 2.6f * sin(py * 0.085 + 0.6) + 1.6f * (no(2, py * 0.4f, 52) - 0.5f) + swell, wet = 19.6f + 2.6f * sin(py * 0.085 + 0.6) + 0.6f;
            if (px < palm) {   // palm trees from above: leaves in three greens, a shadow at the border
                float n = no(px * 0.9f, py * 0.55f, 53) + 0.25f * sin(px * 1.7 + py * 2.3 + sin(t * 1.3 + py * 0.3) * 0.7);
                return palm - px < 0.9f ? 0x0E4A22 : n > 0.72f ? 0x3FA04A : n > 0.42f ? 0x22803A : 0x156030;
            }
            if (px < shore) {
                float k = h(x, y, 54); int sand = mix(0xB98A5A, 0xE2B988, cl((px - palm) / 5));
                if (px - palm < 1.6f) sand = mix(sand, 0x8A6440, 0.55f);
                if (px > wet - 3.4f) sand = mix(sand, 0xB08058, 0.55f);   // wet sand the last wave left
                return light(sand, k > 0.9f ? 1.08f : k < 0.1f ? 0.9f : 1);
            }
            float in = px - shore, foam = 1.1f + 1.5f * no(3 + t * 0.5f, py * 0.5f, 55);
            if (in < foam) return in > foam - 0.7f ? 0xD8F4F2 : 0xFFFFFF;
            float deep = cl(in / 21 + (no(px * 0.35f, py * 0.35f + t * 0.4f, 56) - 0.5f) * 0.28f);
            int c = deep < 0.2f ? 0x2FB4A6 : deep < 0.4f ? 0x1E9A9A : deep < 0.6f ? 0x147E92 : deep < 0.8f ? 0x0E6488 : 0x0A4C78;
            // small waves run to the beach
            for (int k = 0; k < 3; k++) {
                float go = (t * 0.09f + k / 3f) % 1, wx = shore + 2 + (1 - go) * 19 + 1.2f * sin(py * 0.17 + k * 2), len = no(k * 5, py * 0.16f + k * 9, 57);
                if (Math.abs(px - wx) < 0.62f && len > 0.5f) c = mix(c, 0xE8FBFA, 0.85f * cl(go * 5) * cl(0.4f + go));
            }
            if (h(x, y + (int) (t * 2), 58) > 0.988f) c = mix(c, 0xBFF4F0, 0.7f);
            return c;
        };
    }

    private static CapeArt cherry() {
        int[] base = new int[W * H];
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) base[y * W + x] = mix(0xBFE0E4, 0xDCF0F0, y / 63f);
        // branches: from the right edge to the left, thinner and thinner
        float[][] br = {{41, 27, 30, 35, 3.4f, 2.6f}, {30, 35, 17, 40, 2.6f, 1.8f}, {17, 40, 4, 46, 1.8f, 1}, {4, 46, -1, 45, 1, 0.8f}, {17, 40, 8, 34, 1.4f, 0.8f}, {8, 34, 3, 28, 0.8f, 0.6f},
            {36, 30, 33, 16, 1.6f, 0.9f}, {33, 16, 26, 6, 0.9f, 0.6f}, {34, 18, 39, 8, 0.8f, 0.6f}, {41, 52, 28, 53, 1.6f, 1}, {28, 53, 15, 57, 1, 0.7f}};
        for (float[] b : br) for (float s = 0; s <= 1; s += 0.01f) {
            float cx = b[0] + (b[2] - b[0]) * s, cy = b[1] + (b[3] - b[1]) * s + 0.6f * sin(s * 7), w = b[4] + (b[5] - b[4]) * s;
            for (int y = fl(cy - w); y <= cy + w; y++) for (int x = fl(cx - w); x <= cx + w; x++) {
                float d = (float) Math.hypot(x + 0.5f - cx, y + 0.5f - cy);
                if (x >= 0 && y >= 0 && x < W && y < H && d <= w / 1.6f) base[y * W + x] = y + 0.5f < cy - w * 0.15f ? 0x7A5240 : h(x, y, 3) > 0.7f ? 0x4A2E26 : 0x5A3A2E;
            }
        }
        float[][] fl = {{27, 7, 2.6f}, {32, 11, 3}, {24, 11, 2}, {37, 8, 2.7f}, {35, 3, 2.4f}, {30, 3, 2}, {38, 15, 2.2f}, {33, 18, 2.2f}, {5, 25, 2.6f}, {8, 29, 2.9f}, {2, 29, 2.2f}, {11, 34, 2}, {2, 42, 2.6f}, {5, 47, 2.4f}, {1, 48, 2},
            {14, 55, 2.8f}, {18, 58, 2.4f}, {22, 53, 2.2f}, {28, 51, 2.8f}, {33, 55, 2.6f}, {37, 50, 2.6f}, {38, 45, 2}, {25, 57, 2}, {12, 59, 1.8f}};
        for (int i = 0; i < fl.length; i++) {
            float[] f = fl[i];
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                float dx = x + 0.5f - f[0], dy = y + 0.5f - f[1], d = (float) Math.hypot(dx, dy);
                double a = Math.atan2(dy, dx) + i;
                float r = f[2] * (0.98f + 0.26f * sin(a * 5));
                if (d <= r) base[y * W + x] = d < 0.75f ? 0xC84878 : d < f[2] * 0.5f ? 0xE890B4 : d > r - 0.8f && dy > 0 ? 0xEBA6C2 : i % 3 == 0 ? 0xFFE6F0 : 0xFAC8DC;
            }
        }
        for (int y = 0; y < BIRD.length; y++) for (int x = 0; x < 15; x++) {
            int c; float n = h(x, y, 8);
            switch (BIRD[y].charAt(x)) {
                case 'r': c = n > 0.6f ? 0xD23A24 : 0xBC2A1C; break;
                case 'd': c = n > 0.6f ? 0x9A1C1C : 0x7E1418; break;
                case 'b': c = n > 0.5f ? 0x5A3226 : 0x44241E; break;
                case 'k': c = 0x241818; break;
                case 'w': c = n > 0.6f ? 0xFBE6C4 : 0xF0D0A4; break;
                case 'o': c = 0xD89048; break;
                case 'e': c = 0x14100E; break;
                default: continue;
            }
            base[(20 + y) * W + 15 + x] = c;
        }
        return (x, y, t) -> {
            for (int k = 0; k < 7; k++) {   // petals come down
                float fy = (h(k, 1, 61) * 74 + t * (3.4f + 2.4f * h(k, 2, 61))) % 74 - 4, fx = h(k, 3, 61) * 42 + 3.2f * sin(t * 0.8 + k * 1.9) - fy * 0.08f;
                int ix = fl(fx), iy = fl(fy); boolean wide = sin(t * 2.2 + k) > 0;
                if (y == iy && (x == ix || x == ix + 1) || (wide ? y == iy + 1 && x == ix : y == iy - 1 && x == ix + 1)) return k % 2 == 0 ? 0xF8A8C8 : 0xFFD8E6;
            }
            return base[y * W + x];
        };
    }

    /** The three cloaks: a turning whirl, a frame with stepped corners and signs down the middle that light up one by one. */
    private static CapeArt cloak(int[] tones, int frame, int frame2, int sign, int seed) {
        float[] ang = new float[W * H], rad = new float[W * H], rough = new float[W * H]; float[] rune = new float[W * H];
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            float dx = x + 0.5f - 18, dy = (y + 0.5f - 35) * 0.86f; int i = y * W + x;
            ang[i] = (float) Math.atan2(dy, dx); rad[i] = (float) Math.hypot(dx, dy); rough[i] = no(x * 0.22f, y * 0.22f, seed);
        }
        for (int g = 0; g < 7; g++) {   // own signs: one long stroke, short strokes and dots
            int gy = 9 + g * 7, gx = 17; boolean flip = h(g, 1, seed) > 0.5f; int kind = (int) (h(g, 2, seed) * 4);
            for (int a = 0; a < 6; a++) for (int b = 0; b < 5; b++) {
                int u = flip ? 5 - a : a; boolean on;
                switch (kind) {
                    case 0: on = b == 2 || u == 1 && b < 2 || u == 4 && b == 4; break;
                    case 1: on = u == 2 && b < 4 || b == 4 && u > 2 || u == 5 && b == 0; break;
                    case 2: on = b == 0 && u < 4 || u == 3 && b < 4 || u == 0 && b == 3; break;
                    default: on = u == b || u == 5 && b == 1 || u == 0 && b == 4; break;
                }
                if (on) rune[(gy + b) * W + gx + a] = g + 1;
            }
        }
        return (x, y, t) -> {
            int i = y * W + x, ex = Math.min(x, W - 1 - x), ey = Math.min(y, H - 1 - y);
            boolean corner = ex + ey < 9 && ex < 7 && ey < 7;
            if (ex < 2 || ey < 2 || corner) {
                boolean rim = ex == 1 && ey > 6 || ey == 1 && ex > 6 || ex + ey == 8 && corner;
                float n = h(x, y, seed);
                if (frame2 > 0x808080 && ex < 2 && ey > 12 && ey < 52) return mix(frame, frame2, 0.5f + 0.5f * sin(y * 0.16 - 1) + (n - 0.5f) * 0.2f);
                return light(rim ? mix(frame, frame2, 0.75f) : frame, 0.92f + 0.16f * n);
            }
            float r = rad[i], v = 0.5f + 0.34f * sin(ang[i] * 2 + Math.log(r + 2.5) * 4.6 - t * 0.9) + 0.2f * sin(ang[i] * 3 + Math.log(r + 2) * 7.5 - t * 1.5 + rough[i] * 3) + (rough[i] - 0.5f) * 0.36f;
            int k = Math.max(0, Math.min(4, (int) (v * 4.6f)));
            int c = tones[k];
            if (r < 5) c = mix(tones[0], c, 0.3f + r / 7);
            if (rune[i] > 0) {
                float on = 0.72f + 0.28f * sin(t * 2.4 - rune[i] * 0.9);
                return mix(c, sign, on);
            }
            // soft light around the signs
            for (int d = 1; d <= 2; d++) if (x + d < W && rune[i + d] > 0 || x - d >= 0 && rune[i - d] > 0) return mix(c, sign, 0.26f / d * (0.6f + 0.4f * sin(t * 2.4 - (y - 9) / 7f * 0.9)));
            return c;
        };
    }

    private static CapeArt heavenly() {
        float[] at = new float[1 + 9 * 4 * 2]; at[0] = -1;   // places of the sparks and their tails in this moment
        return (x, y, t) -> {
            if (at[0] != t) {
                at[0] = t;
                for (int k = 0; k < 9; k++) for (int q = 0; q < 4; q++) {
                    int way = k % 2 == 0 ? 1 : -1; double b = t * (0.35 + 0.25 * h(k, 1, 75)) * way + k * 2.1 - q * 0.14 * way; float r = 5 + 10 * h(k, 2, 75);
                    at[1 + (k * 4 + q) * 2] = 20 + 3 * h(k, 3, 75) + (float) Math.cos(b) * r; at[2 + (k * 4 + q) * 2] = 12 + 40 * h(k, 4, 75) + sin(b) * r * 0.8f;
                }
            }
            float px = x + 0.5f, py = y + 0.5f;
            float n = no(px * 0.11f + t * 0.12f, py * 0.11f - t * 0.1f, 71) * 0.65f + no(px * 0.27f - t * 0.16f, py * 0.27f, 72) * 0.35f;
            int c = mix(0x2A2406, 0x8A7614, cl(n * 1.7f - 0.42f));
            // thin light threads that wander
            float w = Math.abs(no(px * 0.13f, py * 0.13f + t * 0.17f, 73) - 0.5f), on = cl(no(px * 0.08f + 40, py * 0.08f - t * 0.3f, 74) * 3 - 1.5f);
            if (w < 0.022f) c = mix(c, 0xFFF9B8, on); else if (w < 0.07f) c = mix(c, 0xE8CC2E, on * 0.55f);
            // sparks with a short tail
            for (int k = 0; k < 9; k++) for (int q = 0; q < 4; q++) {
                float a = Math.abs(px - at[1 + (k * 4 + q) * 2]), b = Math.abs(py - at[2 + (k * 4 + q) * 2]);
                if (a > 2.5f || b > 2.5f) continue;
                float shine = 0.65f + 0.35f * sin(t * 3 + k);
                if (q == 0) { if (a < 0.7f && b < 0.7f) c = 0xFFFFF0; else if (a < 0.7f && b < 2.2f || b < 0.7f && a < 2.2f) c = mix(c, 0xFFF27A, 0.85f * shine); else if (a + b < 2.6f) c = mix(c, 0xF8D838, 0.4f * shine); }
                else if (a < 0.8f && b < 0.8f) c = mix(c, 0xFFE650, (0.8f - q * 0.2f) * shine);
            }
            int e = Math.min(Math.min(x, W - 1 - x), Math.min(y, H - 1 - y));
            float run = 0.7f + 0.3f * sin((x + y) * 0.17 - t * 3);
            if (e == 1) return mix(0xE8C820, 0xFFFCC8, run);
            if (e < 7) c = mix(c, 0xF4D830, (e == 0 ? 0.62f : 0.62f / e) * run);
            return c;
        };
    }
}
