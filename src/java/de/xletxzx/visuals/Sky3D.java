package de.xletxzx.visuals;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The real 3D things in some Custom Skies (user 2026-12-31): whales under water, floating islands, hot-air balloons, a planet
 * with a ring of rocks. Only numbers, nothing of Minecraft in here, so it works in a thread of its own and
 * tools/Sky3DPreview.java can draw it into a picture. The eye is always at the zero point, so everything can be sorted
 * and lit here; the game only turns the finished shape with the camera (SkyLive).
 */
final class Sky3D {
    private Sky3D() {}

    static final String[] NAMES = {"Whale Ocean", "Sky Islands", "Balloon Sunset", "Ringed Planet", "Purple Planet"};
    static boolean has(String name) { return Arrays.asList(NAMES).contains(name); }

    /** Where the small picture in the menu looks (the same as SceneBake.AZ). */
    static final float AZ = 1.0f;
    private static final float FAR = 96, PI = (float) Math.PI, TAU = PI * 2;

    // ================================================================ the finished shape: squares, sorted from far to near
    static final class Out {
        float[] pos = new float[12 * 4096];
        int[] col = new int[4 * 4096];
        boolean[] soft = new boolean[4096];
        private long[] key = new long[4096];
        int n, layer;
        int[] order = new int[0];

        void clear() { n = 0; layer = 0; }

        /** Four corners around the square (12 numbers) with their colours (ARGB); soft = a round soft dot instead of a full square. */
        void quad(float[] p, int c0, int c1, int c2, int c3, boolean dot) {
            if ((c0 | c1 | c2 | c3) >>> 24 == 0) return;
            if (n == soft.length) {
                pos = Arrays.copyOf(pos, pos.length * 2); col = Arrays.copyOf(col, col.length * 2);
                soft = Arrays.copyOf(soft, n * 2); key = Arrays.copyOf(key, n * 2);
            }
            float mx = (p[0] + p[3] + p[6] + p[9]) / 4, my = (p[1] + p[4] + p[7] + p[10]) / 4, mz = (p[2] + p[5] + p[8] + p[11]) / 4;
            float dist = (float) Math.sqrt(mx * mx + my * my + mz * mz);
            // seen from the eye the corners must go round the same way as in SkyDraw.ball
            float ax = p[3] - p[9], ay = p[4] - p[10], az = p[5] - p[11], bx = p[6] - p[0], by = p[7] - p[1], bz = p[8] - p[2];
            boolean turn = ((ay * bz - az * by) * mx + (az * bx - ax * bz) * my + (ax * by - ay * bx) * mz) > 0;
            int o = n * 12, k = n * 4;
            for (int i = 0; i < 4; i++) {
                int from = turn ? 3 - i : i;
                float x = p[from * 3], y = p[from * 3 + 1], z = p[from * 3 + 2], d = (float) Math.sqrt(x * x + y * y + z * z), s = d > FAR ? FAR / d : 1;
                pos[o + i * 3] = x * s; pos[o + i * 3 + 1] = y * s; pos[o + i * 3 + 2] = z * s;
                col[k + i] = from == 0 ? c0 : from == 1 ? c1 : from == 2 ? c2 : c3;
            }
            soft[n] = dot;
            key[n] = ((long) layer << 56) + ((long) ((4000 - Math.min(4000, dist)) * 10000) << 24) + n;
            n++;
        }

        void sort() {
            Arrays.sort(key, 0, n);
            if (order.length < n) order = new int[soft.length];
            for (int i = 0; i < n; i++) order[i] = (int) (key[i] & 0xFFFFFF);
        }

        /** A round soft spot that looks at you. */
        void dot(float x, float y, float z, float size, int c) {
            float d = (float) Math.sqrt(x * x + y * y + z * z), h = (float) Math.sqrt(x * x + z * z) + 1e-5f;
            float rx = z / h * size, rz = -x / h * size, ux = -x * y / (h * d) * size, uy = h / d * size, uz = -z * y / (h * d) * size;
            quad(new float[]{x - rx + ux, y + uy, z - rz + uz, x - rx - ux, y - uy, z - rz - uz, x + rx - ux, y - uy, z + rz - uz, x + rx + ux, y + uy, z + rz + uz}, c, c, c, c, true);
        }
    }

    // ================================================================ a thing made of squares, in its own coordinates
    interface Form { void at(float u, float v, float[] p); }
    interface Paint { int at(float u, float v, float[] p); }

    static final class Solid {
        float[] p = new float[12 * 64], nor = new float[12 * 64];
        int[] c = new int[4 * 64], back = new int[4 * 64];
        boolean[] two = new boolean[64];
        int n;
        private final String key;   // a moving thing keeps its colours, only its form is new every time
        private int part;
        boolean cells;                // every square has one colour, so stripes have clear edges
        Solid() { this(null); }
        Solid(String key) { this.key = key; }

        /** A bent sheet of nu x nv squares. closed = only its outside is seen (mid = a place inside per u), else both sides. */
        Solid sheet(int nu, int nv, Form f, Form mid, boolean smooth, Paint front, Paint behind) {
            int w = nv + 1;
            float[][] q = new float[(nu + 1) * w][3], m = new float[(nu + 1) * w][3];
            int[][] had = key == null ? null : PAINTED.get(key + part);
            int[] a = had != null ? had[0] : new int[q.length], b = had != null ? had[1] : new int[q.length];
            float[] in = new float[3];
            for (int i = 0; i <= nu; i++) for (int j = 0; j <= nv; j++) f.at(i / (float) nu, j / (float) nv, q[i * w + j]);
            for (int i = 0; i <= nu; i++) for (int j = 0; j <= nv; j++) {
                int k = i * w + j;
                boolean round = mid != null;
                float[] u0 = q[Math.max(0, i - 1) * w + j], u1 = q[Math.min(nu, i + 1) * w + j];
                float[] v0 = q[i * w + (j > 0 ? j - 1 : round ? nv - 1 : 0)], v1 = q[i * w + (j < nv ? j + 1 : round ? 1 : nv)];
                cross(u1, u0, v1, v0, m[k]);
                if (round) { mid.at(i / (float) nu, j / (float) nv, in); flip(m[k], q[k], in); }
                if (had != null) continue;
                a[k] = front.at(i / (float) nu, j / (float) nv, q[k]);
                b[k] = behind == null ? a[k] : behind.at(i / (float) nu, j / (float) nv, q[k]);
            }
            if (key != null && had == null) PAINTED.put(key + part, new int[][]{a, b});
            part++;
            float[] flat = new float[3], c0 = new float[3];
            for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
                int[] k = {i * w + j, (i + 1) * w + j, (i + 1) * w + j + 1, i * w + j + 1};
                if (!smooth) {
                    cross(q[k[2]], q[k[0]], q[k[3]], q[k[1]], flat);
                    if (mid != null) { mid.at((i + .5f) / nu, (j + .5f) / nv, in); for (int d = 0; d < 3; d++) c0[d] = (q[k[0]][d] + q[k[2]][d]) / 2; flip(flat, c0, in); }
                }
                room();
                for (int e = 0; e < 4; e++) for (int d = 0; d < 3; d++) { p[n * 12 + e * 3 + d] = q[k[e]][d]; nor[n * 12 + e * 3 + d] = smooth ? m[k[e]][d] : flat[d]; }
                if (cells) { mid.at((i + .5f) / nu, (j + .5f) / nv, in); int one = front.at((i + .5f) / nu, (j + .5f) / nv, in); for (int e = 0; e < 4; e++) c[n * 4 + e] = back[n * 4 + e] = one; }
                else for (int e = 0; e < 4; e++) { c[n * 4 + e] = smooth ? a[k[e]] : a[k[0]]; back[n * 4 + e] = smooth ? b[k[e]] : b[k[0]]; }
                two[n++] = mid == null;
            }
            return this;
        }

        /** A round thing that stands upright: radius and height by u, seen from outside. */
        Solid lathe(int nu, int nv, float x, float y, float z, float[][] prof, boolean smooth, Paint paint) {
            return sheet(nu, nv, (u, v, o) -> { float r = curve(prof, u, 1), a = v * TAU; o[0] = x + r * sin(a); o[1] = y + curve(prof, u, 2); o[2] = z + r * cos(a); },
                (u, v, o) -> { o[0] = x; o[1] = y + curve(prof, Math.max(.05f, Math.min(.95f, u)), 2); o[2] = z; }, smooth, paint, null);
        }

        private void room() {
            if (n < two.length) return;
            p = Arrays.copyOf(p, p.length * 2); nor = Arrays.copyOf(nor, nor.length * 2); c = Arrays.copyOf(c, c.length * 2); back = Arrays.copyOf(back, back.length * 2); two = Arrays.copyOf(two, n * 2);
        }

        private static void cross(float[] a1, float[] a0, float[] b1, float[] b0, float[] o) {
            float ax = a1[0] - a0[0], ay = a1[1] - a0[1], az = a1[2] - a0[2], bx = b1[0] - b0[0], by = b1[1] - b0[1], bz = b1[2] - b0[2];
            float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx, l = (float) Math.sqrt(x * x + y * y + z * z);
            if (l < 1e-9f) { o[0] = 0; o[1] = 0; o[2] = 0; return; }
            o[0] = x / l; o[1] = y / l; o[2] = z / l;
        }
        private static void flip(float[] m, float[] at, float[] in) {
            float x = at[0] - in[0], y = at[1] - in[1], z = at[2] - in[2];
            if (m[0] == 0 && m[1] == 0 && m[2] == 0) { float l = (float) Math.sqrt(x * x + y * y + z * z) + 1e-6f; m[0] = x / l; m[1] = y / l; m[2] = z / l; return; }
            if (m[0] * x + m[1] * y + m[2] * z < 0) { m[0] = -m[0]; m[1] = -m[1]; m[2] = -m[2]; }
        }
    }

    // ================================================================ light of a scene
    private static final class Light {
        float lx, ly, lz, amb, dif, rim, near, far, most, water;   // water: moving light on the backs of the animals
        int sun = 0xFFFFFF, shade = 0xFFFFFF, haze;
        double t;
        Light(float az, float el) { lx = cos(el) * sin(az); ly = sin(el); lz = cos(el) * cos(az); }

        int at(int c, float nx, float ny, float nz, float x, float y, float z) {
            float d = (float) Math.sqrt(x * x + y * y + z * z), l = nx * lx + ny * ly + nz * lz, k = Math.max(0, l * .6f + .4f);
            k = k * k * dif;
            float see = Math.abs(nx * x + ny * y + nz * z) / d, edge = 1 - see; edge = edge * edge * edge * rim;
            float w = water > 0 && ny > 0 ? ripple(x * .22f, z * .22f, t) * ny * water : 0;
            float h = most * cl((d - near) / (far - near));
            int out = c & 0xFF000000;
            for (int s = 16; s >= 0; s -= 8) {
                float base = c >> s & 255, v = base * (amb * (shade >> s & 255) + k * (sun >> s & 255)) / 255f + (edge * .5f + w) * (haze >> s & 255) + w * 90;
                out |= b(v + ((haze >> s & 255) - v) * h) << s;
            }
            return out;
        }
    }

    /** Puts a thing into the sky: m = side, up, forward (3 x 3, with the size in it), then the place. */
    private static void put(Out o, Solid s, float[] m, float x, float y, float z, Light li, float dark) {
        float[] q = new float[12], w = new float[12];
        int[] c = new int[4];
        float size = 1 / (float) Math.sqrt(m[0] * m[0] + m[1] * m[1] + m[2] * m[2]);
        for (int i = 0; i < s.n; i++) {
            float fx = 0, fy = 0, fz = 0, mx = 0, my = 0, mz = 0;
            for (int e = 0; e < 4; e++) {
                int k = i * 12 + e * 3;
                float a = s.p[k], b = s.p[k + 1], d = s.p[k + 2];
                q[e * 3] = x + a * m[0] + b * m[3] + d * m[6]; q[e * 3 + 1] = y + a * m[1] + b * m[4] + d * m[7]; q[e * 3 + 2] = z + a * m[2] + b * m[5] + d * m[8];
                a = s.nor[k] * size; b = s.nor[k + 1] * size; d = s.nor[k + 2] * size;
                w[e * 3] = a * m[0] + b * m[3] + d * m[6]; w[e * 3 + 1] = a * m[1] + b * m[4] + d * m[7]; w[e * 3 + 2] = a * m[2] + b * m[5] + d * m[8];
                fx += w[e * 3]; fy += w[e * 3 + 1]; fz += w[e * 3 + 2]; mx += q[e * 3]; my += q[e * 3 + 1]; mz += q[e * 3 + 2];
            }
            boolean away = fx * mx + fy * my + fz * mz > 0;
            if (away && !s.two[i]) continue;
            float f = away ? -1 : 1;
            for (int e = 0; e < 4; e++) {
                int v = away ? s.back[i * 4 + e] : s.c[i * 4 + e];
                if (dark < 1) v = v & 0xFF000000 | mix(0, v, dark);
                c[e] = li.at(v, w[e * 3] * f, w[e * 3 + 1] * f, w[e * 3 + 2] * f, q[e * 3], q[e * 3 + 1], q[e * 3 + 2]);
            }
            o.quad(q, c[0], c[1], c[2], c[3], false);
        }
    }

    /** Looks along yaw (0 = +z, like the sky), nose up by pitch, leans to the side by roll. */
    private static float[] turn(float yaw, float pitch, float roll, float size) {
        float sy = sin(yaw), cy = cos(yaw), sp = sin(pitch), cp = cos(pitch), sr = sin(roll), cr = cos(roll);
        float[] f = {sy * cp, sp, cy * cp}, r = {cy, 0, -sy}, u = {-sy * sp, cp, -cy * sp};
        float[] m = new float[9];
        for (int i = 0; i < 3; i++) { m[i] = (r[i] * cr + u[i] * sr) * size; m[3 + i] = (u[i] * cr - r[i] * sr) * size; m[6 + i] = f[i] * size; }
        return m;
    }

    // ================================================================ all scenes
    /** Fills o with the scene at the time t (seconds). */
    static void build(String name, double t, Out o) {
        o.clear();
        switch (name) {
            case "Whale Ocean": ocean(o, t); break;
            case "Sky Islands": islands(o, t); break;
            case "Balloon Sunset": balloons(o, t); break;
            case "Ringed Planet": planet(o, t, false); break;
            case "Purple Planet": planet(o, t, true); break;
            default: return;
        }
        o.sort();
    }

    private static final Map<String, int[][]> PAINTED = new HashMap<>();
    private static final Map<String, Solid> KEEP = new HashMap<>();   // things that do not change their form

    // ---------------------------------------------------------------- whales under water
    private static void ocean(Out o, double t) {
        Light li = new Light(AZ + .5f, 1.15f);
        li.amb = .74f; li.dif = .85f; li.rim = .35f; li.shade = 0xA4D8F0; li.sun = 0xF0FCFF; li.haze = 0x1E86B4; li.near = 26; li.far = 120; li.most = .72f; li.water = .45f; li.t = t;
        // the surface of the water above you, light runs over it
        int rings = 30, parts = 90;
        float[][] g = new float[(rings + 1) * (parts + 1)][3]; int[] gc = new int[g.length];
        for (int i = 0; i <= rings; i++) for (int j = 0; j <= parts; j++) {
            float r = 6 + 300 * (float) Math.pow(i / (float) rings, 2.1), a = j / (float) parts * TAU, x = r * sin(a), z = r * cos(a);
            if (i == 0) { x = 0; z = 0; }
            float[] p = g[i * (parts + 1) + j]; p[0] = x; p[1] = 64 + 1.4f * sin(x * .12f + t * .9) + 1.1f * sin(z * .15f - t * .7); p[2] = z;
            float l = ripple(x * .15f, z * .15f, t * .8), away = cl(1 - r / 290f);
            gc[i * (parts + 1) + j] = argb((.05f + .62f * l) * away, mix(0x58C8E8, 0xF2FFFF, l));
        }
        float[] q = new float[12];
        for (int i = 0; i < rings; i++) for (int j = 0; j < parts; j++) {
            int[] k = {i * (parts + 1) + j, (i + 1) * (parts + 1) + j, (i + 1) * (parts + 1) + j + 1, i * (parts + 1) + j + 1};
            for (int e = 0; e < 4; e++) System.arraycopy(g[k[e]], 0, q, e * 3, 3);
            o.quad(q, gc[k[0]], gc[k[1]], gc[k[2]], gc[k[3]], false);
        }
        // light that falls through the water
        o.layer = 1;
        for (int i = 0; i < 13; i++) {
            float a = AZ + (h(i, 1) - .5f) * 5.6f, r = 34 + 40 * h(i, 2), w = 2.2f + 4 * h(i, 3), x = r * sin(a), z = r * cos(a), nx = cos(a) * w, nz = -sin(a) * w;
            float al = .10f + .10f * sin(t * (.25 + .3 * h(i, 4)) + i * 2.1), lean = 9 + 5 * h(i, 5);
            for (int side = -1; side <= 1; side += 2) {
                int hot = argb(al, 0xC8F6FF), no = argb(0, 0xC8F6FF);
                // soft at the top, brightest a bit below the surface, gone in the deep
                float mx = lean * .28f, k = 1.35f;
                o.quad(new float[]{x, 66, z, x + nx * side, 66, z + nz * side, x + nx * side * k + mx, 46, z + nz * side * k, x + mx, 46, z}, no, no, no, hot, false);
                o.quad(new float[]{x + mx, 46, z, x + nx * side * k + mx, 46, z + nz * side * k, x + nx * side * 2.2f + lean, -6, z + nz * side * 2.2f, x + lean, -6, z}, hot, no, no, no, false);
            }
        }
        o.layer = 2;
        // one big whale with its calf, another one far away
        double a = AZ - .10 + t * TAU / 120;
        swim(o, li, t, a, 47, 31 + 2.5f * sin(t * .11), 46, 0, 1);
        swim(o, li, t, a - .30, 37, 18 + 1.5f * sin(t * .16 + 1), 15, 2.0f, 1);
        swim(o, li, t, AZ + 2.7 - t * TAU / 170, 74, 50 + 3 * sin(t * .09 + 2), 40, 4.0f, -1);
        for (int i = 0; i < 4; i++) manta(o, li, t, AZ + .9 + i * 1.7 + t * TAU / 95 * (i % 2 == 0 ? -1 : 1), 36 + 7 * i, 27 + 6 * (i % 3) + 2 * sin(t * .2 + i), 8.5f - i, i, i % 2 == 0 ? -1 : 1);
        for (int s = 0; s < 3; s++) school(o, li, t, s);
        // air that goes up
        for (int i = 0; i < 80; i++) {
            float up = (float) ((t * (2.2 + 2 * h(i, 21)) + h(i, 22) * 70) % 70), b = h(i / 8, 23) * TAU + (h(i, 24) - .5f) * .12f, r = 24 + 26 * h(i / 8, 25), s = .16f + .30f * h(i, 26);
            float x = r * sin(b) + .8f * sin(t * 1.7 + i), y = up - 6, z = r * cos(b) + .8f * cos(t * 1.4 + i * 2);
            float al = cl(up / 6) * cl((70 - up) / 10);
            o.dot(x, y, z, s * 1.7f, argb(.45f * al, 0xBFF2FF)); o.dot(x * .995f + s * .2f, y * .995f + s * .4f, z * .995f, s * .55f, argb(.95f * al, 0xFFFFFF));
        }
    }

    private static final float[][] WIDE = {{0, .004f}, {.02f, .034f}, {.07f, .066f}, {.15f, .092f}, {.27f, .112f}, {.40f, .110f}, {.55f, .088f}, {.70f, .056f}, {.84f, .028f}, {.94f, .013f}, {1, .009f}};
    private static final float[][] HIGH = {{0, .004f}, {.02f, .018f}, {.07f, .036f}, {.15f, .058f}, {.27f, .084f}, {.40f, .092f}, {.55f, .078f}, {.70f, .056f}, {.84f, .035f}, {.94f, .020f}, {1, .010f}};
    private static final float[][] DEEP = {{0, .006f}, {.02f, .040f}, {.07f, .074f}, {.15f, .108f}, {.27f, .126f}, {.40f, .112f}, {.55f, .082f}, {.70f, .052f}, {.84f, .030f}, {.94f, .017f}, {1, .009f}};

    /** A humpback whale on its way around you. way = 1 or -1. */
    private static void swim(Out o, Light li, double t, double a, float r, float y, float len, float phase, int way) {
        double w = t * (len > 30 ? 1.05 : 1.7) + phase;
        int fine = len > 20 ? 1 : 0;
        Solid s = new Solid("whale" + phase + ".");
        // the body, the tail goes up and down
        s.sheet(fine == 1 ? 46 : 28, fine == 1 ? 48 : 28, (u, v, p) -> {
            float an = v * TAU, c = cos(an);
            p[0] = curve(WIDE, u, 1) * sin(an); p[1] = (c > 0 ? curve(HIGH, u, 1) : curve(DEEP, u, 1)) * c + bend(u, w); p[2] = .5f - u;
        }, (u, v, p) -> { p[0] = 0; p[1] = bend(u, w); p[2] = .5f - Math.max(.02f, Math.min(.985f, u)); }, true, (u, v, p) -> {
            float an = v * TAU, c = cos(an), spot = noise(u * 13, c * 3 + 5, sin(an) * 3 + phase * 3), small = noise(u * 44, c * 9, sin(an) * 9 + 9);
            int top = mix(0x1C3850, 0x4A7492, spot * .8f + .25f * small), low = mix(0xB8D0DC, 0xF4FAFC, spot);
            float belly = sm(.02f, -.38f, c + (spot - .5f) * .35f) * sm(.97f, .60f, u);
            if (u < .54f && c < -.05f) low = mix(low, 0x5E8298, (Math.round(v * 48) & 1) * .62f * sm(.54f, .44f, u) * sm(.02f, .07f, u));   // the folds of its throat
            int col = mix(top, low, belly);
            float mouth = Math.abs(c - (-.02f - u * 1.6f + (u > .13f ? (u - .13f) * 5 : 0)));
            if (u < .19f && u > .01f) col = mix(col, 0x0C1C2A, .75f * sm(.16f, .02f, mouth));
            if (u < .12f && c > .25f) col = mix(col, 0x86A8BC, .7f * sm(.62f, .80f, small));                                                    // bumps on its head
            return 0xFF000000 | col;
        }, null);
        // two long arms
        for (int side = -1; side <= 1; side += 2) {
            int sd = side;
            float y0 = bend(.27f, w) - .062f;
            s.sheet(14, 5, (u, v, p) -> {
                float fl = .34f + .30f * sin(w * .8 - u * .9 + (sd > 0 ? .3 : 0)) * (.4f + u), out = u * .30f, chord = (.078f * (float) Math.sqrt(1 - u * .93f) + .010f * sin(u * 24) * (1 - u)) * (u > .97f ? .5f : 1);
                p[0] = sd * (.080f + out * cos(fl)); p[1] = y0 - out * sin(fl) + .012f * (float) Math.pow(u, 2); p[2] = .5f - .25f - out * .42f - v * chord;
            }, null, true, (u, v, p) -> 0xFF000000 | mix(0x24425A, 0x5A8098, noise(u * 7, v * 3, sd + 3)), (u, v, p) -> 0xFF000000 | mix(0xE8F4F8, 0x86A4B4, noise(u * 9, v * 4, sd + 7) * .7f + .4f * sm(.12f, 0, v)));
            // the tail fin
            double lag = w - 5.0;
            float tilt = .62f * cos(lag), ty = bend(1, w);
            s.sheet(10, 5, (u, v, p) -> {
                float lead = u * .055f + u * u * .055f, end = .050f + .062f * sin(Math.min(1, u * 1.05f) * PI * .62f) - .010f * (1 - u), z = lead + (Math.max(end, lead + .002f) - lead) * v;
                p[0] = sd * u * .165f; p[1] = ty - z * sin(tilt) - .030f * u * u * sin(lag - .7); p[2] = -.488f - z * cos(tilt);
            }, null, true, (u, v, p) -> 0xFF000000 | mix(0x1E3A52, 0x46708C, noise(u * 6, v * 3, sd + 11)), (u, v, p) -> 0xFF000000 | mix(0xDCECF2, 0x2C4C64, cl(sm(.55f, 1, v) + sm(.2f, 0, v) * .6f + sm(.85f, 1, u))));
        }
        // the small fin on its back
        s.sheet(4, 4, (u, v, p) -> { p[0] = 0; p[1] = bend(.64f, w) + .060f + .040f * u; p[2] = .5f - .60f - .035f * u - v * .070f * (1 - u * .8f); }, null, true, (u, v, p) -> 0xFF2C4C64, null);
        float ya = (float) (a + (way > 0 ? PI / 2 : -PI / 2)), px = r * sin(a), pz = r * cos(a);
        float[] m = turn(ya, .06f * cos(w * .5), .20f * way + .05f * sin(w * .4), len);
        put(o, s, m, px, y, pz, li, 1);
        // its eyes
        for (int side = -1; side <= 1; side += 2) {
            float ex = side * .0935f, ey = bend(.165f, w) - .030f, ez = .5f - .165f;
            float x = px + ex * m[0] + ey * m[3] + ez * m[6], yy = y + ex * m[1] + ey * m[4] + ez * m[7], z = pz + ex * m[2] + ey * m[5] + ez * m[8];
            if ((m[0] * x + m[1] * yy + m[2] * z) * side > 0) continue;   // on the other side
            float e = len * .0085f, n = .985f;
            o.dot(x * n, yy * n, z * n, e * 1.9f, 0xD0E4F0F4 & 0x90FFFFFF); o.dot(x * (n - .004f), yy * (n - .004f), z * (n - .004f), e * 1.35f, 0xFF060C14);
            o.dot(x * (n - .008f), yy * (n - .008f) + e * .35f, z * (n - .008f), e * .42f, 0xFFFFFFFF);
        }
    }
    private static float bend(float u, double w) { return (.003f + .058f * u * u) * sin(w - 4.2 * u) + .010f * sin(w + .8) * (1 - u); }

    private static void manta(Out o, Light li, double t, double a, float r, float y, float size, int no, int way) {
        double w = t * 1.5 + no * 1.9;
        Solid s = new Solid("manta" + no + ".");
        s.sheet(26, 7, (u, v, p) -> {
            float x = u * 2 - 1, q = Math.abs(x), chord = .50f * (float) Math.pow(1 - q, .72) + .025f, z = .24f - .30f * q * q;
            p[0] = x; p[1] = .36f * (float) Math.pow(q, 1.6) * sin(w - q * 1.3) + .06f * sin(v * PI) * (1 - q) * (1 - q); p[2] = z - v * chord;
        }, null, true, (u, v, p) -> 0xFF000000 | mix(0x16283C, 0x3C5A74, noise(u * 9, v * 5, no)), (u, v, p) -> 0xFF000000 | mix(0xEEF6FA, 0x4C6880, sm(.55f, 1, Math.abs(u * 2 - 1)) + .4f * sm(.8f, 1, v)));
        for (int k = -1; k <= 1; k += 2) { int sd = k; s.sheet(3, 1, (u, v, p) -> { p[0] = sd * (.12f - .02f * u) + (v - .5f) * .085f * (1 - u * .6f); p[1] = -.02f * u; p[2] = .16f + .18f * u; }, null, true, (u, v, p) -> 0xFF1C3044, null); }
        s.sheet(8, 1, (u, v, p) -> { p[0] = (v - .5f) * .022f * (1 - u) + .06f * sin(w - u * 3) * u; p[1] = .03f * sin(w * .8 - u * 2) * u; p[2] = -.26f - .75f * u; }, null, true, (u, v, p) -> 0xFF1C3044, null);
        put(o, s, turn((float) (a + way * PI / 2), .05f, .28f * way, size), r * sin(a), y, r * cos(a), li, 1);
    }

    private static void school(Out o, Light li, double t, int s) {
        int way = s % 2 == 0 ? 1 : -1;
        int[] cols = {0xFFC24A, 0xB8E4F4, 0xFF7E5A};
        double a0 = AZ - .7 + s * 2.2 + way * t * TAU / (60 + 14 * s);
        for (int i = 0; i < 46; i++) {
            double a = a0 + way * ((h(i, 41 + s) - .5) * .55 + .02 * Math.sin(t * .9 + i));
            float r = 33 + 9 * s + 7 * (h(i, 44 + s) - .5f) + sin(t * .7 + i * .8), y = 13 + 7 * s + 6 * (h(i, 47 + s) - .5f) + 1.2f * sin(t * .5 + i * .37 + s), len = .8f + .5f * h(i, 50 + s);
            double w = t * 9 + i * 1.7;
            Solid f = KEEP.computeIfAbsent("fish" + s, k -> {   // a small smooth body
                float[][] pr = {{0, .01f}, {.15f, .13f}, {.4f, .20f}, {.7f, .11f}, {1, .02f}};
                return new Solid().sheet(5, 6, (u, v, p) -> { float q = curve(pr, u, 1), an = v * TAU; p[0] = q * .45f * sin(an); p[1] = q * cos(an); p[2] = .5f - u; }, (u, v, p) -> { p[0] = 0; p[1] = 0; p[2] = .5f - u; }, true,
                    (u, v, p) -> 0xFF000000 | mix(cols[s], 0xFFFFFF, cl(-cos(v * TAU)) * .7f), null);
            });
            float[] m = turn((float) (a + way * PI / 2) + .16f * sin(w), .10f * cos(t * .5 + i * .37 + s), 0, len * 1.5f);
            float x = r * sin(a), z = r * cos(a);
            put(o, f, m, x, y, z, li, 1);
            float[] q = new float[12]; float sw = .22f * sin(w - 1);
            float[][] tail = {{0, 0, -.42f}, {sw, .22f, -.78f}, {sw * .6f, 0, -.66f}, {sw, -.22f, -.78f}};
            for (int e = 0; e < 4; e++) for (int d = 0; d < 3; d++) q[e * 3 + d] = (d == 0 ? x : d == 1 ? y : z) + tail[e][0] * m[d] + tail[e][1] * m[3 + d] + tail[e][2] * m[6 + d];
            int c = li.at(0xFF000000 | mix(cols[s], 0x604020, .15f), 0, .1f, 0, x, y, z);
            o.quad(q, c, c, c, c, false);
        }
    }

    // ---------------------------------------------------------------- islands that fly
    private static void islands(Out o, double t) {
        Light li = new Light(AZ + .9f, .75f);
        li.amb = .82f; li.dif = .72f; li.rim = .20f; li.shade = 0xD4DCFA; li.sun = 0xFFF2D8; li.haze = 0xB4DCF8; li.near = 35; li.far = 130; li.most = .62f; li.t = t;
        // {direction, height, distance, size}
        float[][] is = {{0, .34f, 52, 14}, {.95f, .26f, 66, 11}, {-.85f, .60f, 64, 9}, {2.1f, .46f, 54, 11}, {3.0f, .24f, 74, 13}, {-1.75f, .30f, 60, 11}, {-2.6f, .68f, 56, 8}, {.45f, .95f, 62, 7}};
        for (int i = 0; i < is.length; i++) {
            int no = i;
            float a = AZ + is[i][0] + (float) (t * .0032), el = is[i][1], r = is[i][2], size = is[i][3];
            float x = r * cos(el) * sin(a), y = r * sin(el) + 1.1f * sin(t * .22 + i * 1.9), z = r * cos(el) * cos(a), yaw = i * 1.3f + (float) (t * .012 % TAU) * (i % 2 == 0 ? 1 : -1);
            float[] m = mul(turn(a + PI, -.34f + .02f * sin(t * .17 + i), .02f * cos(t * .14 + i), 1), yaw, size);   // it leans to you a little, so you see what is on it
            put(o, KEEP.computeIfAbsent("island" + i, k -> island(no)), m, x, y, z, li, 1);
            if (i % 3 != 2) fall(o, li, t, no, m, x, y, z);
        }
        for (int i = 0; i < 11; i++) {   // clouds go by between them
            float a = h(i, 61) * TAU + (float) (t * (.004 + .004 * h(i, 62))), el = .05f + .55f * h(i, 63), r = 44 + 40 * h(i, 64);
            for (int k = 0; k < 15; k++) {
                float b = a + (h(k, 70 + i) - .5f) * .36f, e = el + (h(k, 90 + i) - .3f) * .06f * (1 - Math.abs(h(k, 70 + i) - .5f) * 1.6f), s = (6.5f + 5f * h(k, 110 + i)) * (1.05f - 1.1f * Math.abs(h(k, 70 + i) - .5f));
                o.dot(r * cos(e) * sin(b), r * sin(e) + .3f * sin(t * .3 + k), r * cos(e) * cos(b), s, argb(.42f, mix(0xD4E0F6, 0xFFFFFF, h(k, 130 + i))));
            }
        }
        birds(o, t, 0xF8FBFF, AZ + .55f, 46, 34, 1.4f);
        birds(o, t + 60, 0xF8FBFF, AZ + 2.9f, 44, 24, 1.4f);
    }

    /** One island: grass on top, rock below, trees, a small house on some of them. */
    private static Solid island(int no) {
        Solid s = new Solid();
        int sd = no * 13;
        Form edge = (u, v, p) -> { float a = v * TAU; p[0] = .78f + .30f * noise(cos(a) * 1.7f + 5, sin(a) * 1.7f + 5, sd); };
        float[] e = new float[3];
        // the grass
        s.sheet(9, 34, (u, v, p) -> { edge.at(u, v, e); float r = u * e[0], a = v * TAU; p[0] = r * sin(a); p[2] = r * cos(a); p[1] = hill(p[0], p[2], sd, u); }, (u, v, p) -> { p[0] = 0; p[1] = -9; p[2] = 0; }, false,
            (u, v, p) -> 0xFF000000 | mix(mix(0x4E9E3C, 0x8CD05A, noise(p[0] * 5, p[2] * 5, sd + 3)), 0x3A7C34, sm(.86f, 1, u)), null);
        // the rock, a rough point to the bottom
        s.sheet(9, 34, (u, v, p) -> {
            edge.at(u, v, e); float a = v * TAU, q = 1 - u, r = e[0] * ((float) Math.pow(q, .62) * .92f + .08f * q), n = noise(sin(a) * 2.6f + 9, u * 4.5f, cos(a) * 2.6f + sd) - .5f;
            r *= u == 0 ? 1 : 1 + n * .55f * (u < 1 ? 1 : 0); p[0] = r * sin(a) + .10f * u * sin(sd); p[2] = r * cos(a) + .10f * u * cos(sd);
            p[1] = u == 0 ? hill(p[0], p[2], sd, 1) : -.06f - (float) Math.pow(u, 1.25) * (1.05f + .25f * h(no, 7)) + n * .16f * (1 - u);
        }, (u, v, p) -> { p[0] = 0; p[1] = -.25f - u * .6f; p[2] = 0; }, false,
            (u, v, p) -> 0xFF000000 | (u < .12f ? mix(0x5E8A3A, 0x7A5C3C, noise(v * 30, 0, sd)) : mix(mix(0x8A6A4C, 0x5C4C54, u), 0xB49878, noise(v * 17, u * 7, sd + 5) * .7f)), null);
        // trees
        for (int k = 0; k < 9; k++) {
            float a = h(k, 201 + sd) * TAU, r = .18f + .44f * h(k, 202 + sd), x = r * sin(a), z = r * cos(a), y = hill(x, z, sd, .5f) - .01f, big = .20f + .13f * h(k, 203 + sd);
            int leaf = no % 4 == 1 ? mix(0xF08CB8, 0xFFC4DC, h(k, 204)) : no % 4 == 3 ? mix(0xE89040, 0xF8C860, h(k, 204)) : mix(0x2E7C3C, 0x5CB048, h(k, 204));
            s.lathe(1, 5, x, y, z, new float[][]{{0, big * .13f, 0}, {1, big * .09f, big * .9f}}, false, (u, v, p) -> 0xFF6E4C34);
            if (h(k, 205 + sd) < .5f && no % 4 % 2 == 0) for (int j = 0; j < 3; j++) {
                float q = big * (.52f - .12f * j), yy = y + big * (.55f + .42f * j);
                s.lathe(1, 8, x, yy, z, new float[][]{{0, q, 0}, {1, .002f, big * .68f}}, false, (u, v, p) -> 0xFF000000 | mix(leaf, 0x1E5C38, .4f));
            } else for (int j = 0; j < 3; j++) {
                float q = big * (.50f - .08f * j), bx = x + (j == 0 ? 0 : (h(k * 3 + j, 206) - .5f) * big * .8f), bz = z + (j == 0 ? 0 : (h(k * 3 + j, 207) - .5f) * big * .8f), by = y + big * (1.05f + .22f * j);
                s.lathe(5, 8, bx, by, bz, ball(q, .85f), false, (u, v, p) -> 0xFF000000 | mix(leaf, 0xFFFFFF, .12f * h((int) (u * 9), (int) (v * 9) + 208)));
            }
        }
        if (no % 3 == 0) {   // a small house with a red roof
            float x = -.12f, z = .08f, y = hill(x, z, sd, .2f) - .02f, w = .15f, hh = .19f;
            s.sheet(1, 4, (u, v, p) -> { float a = v * TAU + PI / 4; p[0] = x + w * 1.414f * sin(a); p[1] = y + u * hh; p[2] = z + w * 1.414f * cos(a); }, (u, v, p) -> { p[0] = x; p[1] = y + hh / 2; p[2] = z; }, false, (u, v, p) -> 0xFFF4E8D4, null);
            s.sheet(1, 4, (u, v, p) -> { float a = v * TAU + PI / 4, q = 1 - u; p[0] = x + w * 1.85f * q * sin(a); p[1] = y + hh * .96f + u * .13f; p[2] = z + w * 1.85f * q * cos(a); }, (u, v, p) -> { p[0] = x; p[1] = y + hh * .9f; p[2] = z; }, false, (u, v, p) -> 0xFFD0523C, null);
        }
        return s;
    }
    private static float hill(float x, float z, int sd, float u) { return .16f * noise(x * 2.4f + 4, z * 2.4f + 4, sd + 1) * sm(1f, .45f, u) + .035f * noise(x * 7, z * 7, sd + 2) * sm(1.02f, .8f, u); }
    private static float[][] ball(float r, float flat) {
        float[][] p = new float[7][];
        for (int i = 0; i < 7; i++) { float a = i / 6f * PI; p[i] = new float[]{i / 6f, Math.max(.0008f, r * sin(a)), -r * flat * cos(a)}; }
        return p;
    }

    /** Water that falls from the edge of an island and becomes fog. */
    private static void fall(Out o, Light li, double t, int no, float[] m, float x, float y, float z) {
        // it falls on the side you see
        double to = Math.atan2(-(x * m[0] + y * m[1] + z * m[2]), -(x * m[6] + y * m[7] + z * m[8])) + (no % 2 == 0 ? -.62 : .55) + (h(no, 9) - .5) * .3;
        float r = .78f + .30f * noise((float) Math.cos(to) * 1.7f + 5, (float) Math.sin(to) * 1.7f + 5, no * 13), sx = sin(to), sz = cos(to), wide = .085f + .05f * h(no, 10), size = (float) Math.sqrt(m[3] * m[3] + m[4] * m[4] + m[5] * m[5]);
        int rows = 22, cols = 6;
        float[][] p = new float[(rows + 1) * (cols + 1)][3]; int[] c = new int[p.length];
        for (int i = 0; i <= rows; i++) for (int j = 0; j <= cols; j++) {
            float u = i / (float) rows, v = j / (float) cols * 2 - 1, out = r - .05f + .11f * (float) Math.sqrt(u), w = wide * (1 + u * .7f), a = out * sx + v * w * sz, b = out * sz - v * w * sx, d = .012f - u * u * .5f - u * 1.35f;
            float[] q = p[i * (cols + 1) + j];
            q[0] = x + a * m[0] + b * m[6]; q[1] = y + d * size + a * m[1] + b * m[7]; q[2] = z + a * m[2] + b * m[8];
            for (int d3 = 0; d3 < 3; d3++) q[d3] *= .95f;   // in front of the rock
            float line = noise(j * 2.7f + no * 5, (float) (Math.sqrt(u) * 11 - t * 1.6 % 4096), 3);
            c[i * (cols + 1) + j] = li.at(argb((.50f + .5f * line) * (1 - u) * (1 - .35f * Math.abs(v)), mix(0x9CD8F8, 0xFFFFFF, line * 1.3f)), 0, 1, 0, q[0], q[1], q[2]);
        }
        float[] q = new float[12];
        for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) {
            int[] k = {i * (cols + 1) + j, (i + 1) * (cols + 1) + j, (i + 1) * (cols + 1) + j + 1, i * (cols + 1) + j + 1};
            for (int e = 0; e < 4; e++) System.arraycopy(p[k[e]], 0, q, e * 3, 3);
            o.quad(q, c[k[0]], c[k[1]], c[k[2]], c[k[3]], false);
        }
        for (int i = 0; i < 9; i++) {
            float u = (float) ((t * .16 + i / 9.0) % 1), a = (r + .06f) * sx + (h(i, 31) - .5f) * .2f, b = (r + .06f) * sz + (h(i, 32) - .5f) * .2f, d = -.95f - u * .75f;
            o.dot(x + a * m[0] + b * m[6], y + d * size, z + a * m[2] + b * m[8], size * (.10f + .20f * u), argb(.34f * sin(u * PI), 0xF4FBFF));
        }
    }

    /** A flock in the form of a V. */
    private static void birds(Out o, double t, int col, float from, float r, float y, float size) {
        float a0 = from + (float) (t * .035);
        for (int i = 0; i < 11; i++) {
            int k = (i + 1) / 2, sd = i % 2 == 0 ? 1 : -1;
            float a = a0 - k * .050f, rr = r + sd * k * 1.6f, yy = y + 1.2f * sin(t * .4 + i) + k * .3f, x = rr * sin(a), z = rr * cos(a), fl = .75f * sin(t * 6.5 + i * 1.3) + .12f;
            float fx = cos(a), fz = -sin(a), nx = sin(a), nz = cos(a);
            for (int s = -1; s <= 1; s += 2) {
                float w1 = size * .75f, h1 = fl * w1, w2 = size * 1.75f, h2 = h1 * 1.1f - .16f * size, c = size * .15f;
                int c0 = argb(1, mix(0x2A3040, col, .85f)), c1 = argb(1, mix(0x2A3040, col, .60f));
                o.quad(new float[]{x + fx * c, yy, z + fz * c, x + nx * s * w1 + fx * c, yy + h1, z + nz * s * w1 + fz * c, x + nx * s * w1 - fx * c * .6f, yy + h1, z + nz * s * w1 - fz * c * .6f, x - fx * c * 1.5f, yy, z - fz * c * 1.5f}, c0, c1, c1, c0, false);
                o.quad(new float[]{x + nx * s * w1 + fx * c, yy + h1, z + nz * s * w1 + fz * c, x + nx * s * w2 - fx * c * .4f, yy + h2, z + nz * s * w2 - fz * c * .4f, x + nx * s * w2 - fx * c * .5f, yy + h2, z + nz * s * w2 - fz * c * .5f, x + nx * s * w1 - fx * c * .6f, yy + h1, z + nz * s * w1 - fz * c * .6f}, c1, c0, c0, c1, false);
            }
        }
    }

    // ---------------------------------------------------------------- balloons in the evening
    private static final int[][] CLOTH = {{0xE8433C, 0xFFF0D8, 0xF8A83C}, {0x2C6CC8, 0xF8F4EC, 0xF4C444}, {0x7A3CB0, 0xF07CB4, 0xFFD8A0}, {0x1E9C8C, 0xF8F0D0, 0xF07848}, {0xF08C2C, 0x8C2C54, 0xFFE4A8}, {0xE85C8C, 0xFFF4F0, 0x5C4CB4}, {0x3CA45C, 0xFCE46C, 0xF8F8F0}};
    private static final float[][] SKIN = {{0, .10f, -1.02f}, {.10f, .19f, -.90f}, {.25f, .42f, -.62f}, {.42f, .74f, -.20f}, {.56f, .92f, .14f}, {.70f, .95f, .46f}, {.82f, .82f, .74f}, {.92f, .54f, .95f}, {1, .002f, 1.05f}};

    private static void balloons(Out o, double t) {
        Light li = new Light(AZ - .75f, .22f);
        li.amb = .78f; li.dif = .85f; li.rim = .25f; li.shade = 0xC8A8D8; li.sun = 0xFFD8A0; li.haze = 0xF0A48C; li.near = 30; li.far = 125; li.most = .60f; li.t = t;
        // {direction, height, distance, size}
        float[][] b = {{.02f, .50f, 30, 5.6f}, {-.62f, .34f, 44, 5.4f}, {.62f, .28f, 46, 5.2f}, {.34f, .86f, 52, 5.0f}, {1.25f, .52f, 40, 5.4f}, {1.9f, .30f, 58, 5.2f}, {2.5f, .62f, 38, 5.4f}, {3.2f, .36f, 48, 5.2f}, {-2.4f, .50f, 42, 5.4f}, {-1.7f, .27f, 56, 5.2f}, {-1.25f, .66f, 50, 5.0f}, {-.28f, .20f, 74, 5.0f}, {.95f, .16f, 80, 5.0f}, {-.95f, .98f, 60, 5.0f}};
        for (int i = 0; i < b.length; i++) {
            int no = i;
            float a = AZ + b[i][0] + (float) (t * .0040) + .02f * sin(t * .05 + i), r = b[i][2], el = b[i][1], s = b[i][3];
            float x = r * cos(el) * sin(a), y = r * sin(el) + 1.5f * sin(t * .13 + i * 2.3), z = r * cos(el) * cos(a), sway = .035f * sin(t * .5 + i);
            float[] m = turn(i * 1.1f + (float) t * .05f * (i % 2 == 0 ? 1 : -1), sway, .03f * cos(t * .43 + i), s);
            put(o, KEEP.computeIfAbsent("balloon" + i, k -> balloon(no)), m, x, y, z, li, 1);
            // the fire goes on for a moment now and then
            float fire = sm(.55f, .75f, sin(t * .55 + i * 1.7)) * (.8f + .2f * sin(t * 31 + i));
            if (fire > .02f) {
                float fx = x - m[3] * 1.14f, fy = y - m[4] * 1.14f, fz = z - m[5] * 1.14f;
                o.dot(fx * .99f, fy * .99f, fz * .99f, s * .42f, argb(.45f * fire, 0xFFA83C)); o.dot(fx * .985f, fy * .985f + s * .05f, fz * .985f, s * .16f, argb(fire, 0xFFF4C0));
            }
        }
        birds(o, t, 0x54405C, AZ - .25f, 40, 13, 1.3f);
        birds(o, t + 40, 0x54405C, AZ + 2.4f, 46, 20, 1.3f);
        for (int i = 0; i < 8; i++) {   // thin clouds in the evening light
            float a = h(i, 161) * TAU + (float) (t * .003), el = .10f + .30f * h(i, 162), r = 88;
            for (int k = 0; k < 12; k++) {
                float q = h(k, 170 + i) - .5f, c = a + q * .75f, e = el + (h(k, 180 + i) - .5f) * .035f;
                o.dot(r * cos(e) * sin(c), r * sin(e), r * cos(e) * cos(c), (3.4f + 3 * h(k, 190 + i)) * (1.1f - Math.abs(q)), argb(.26f, mix(0xF08C8C, 0xFFE0B8, h(k, 195 + i))));
            }
        }
    }

    private static Solid balloon(int no) {
        int[] c = CLOTH[no % CLOTH.length];
        int kind = no % 4;
        Solid s = new Solid();
        s.cells = true;
        s.lathe(22, 48, 0, 0, 0, SKIN, true, (u, v, p) -> {
            int seg = (int) (v * 24 + .001f) % 24, row = (int) (u * 11);
            float an = v * 24 % 1, seam = Math.min(an, 1 - an);
            int col = kind == 0 ? c[seg % 3] : kind == 1 ? c[(seg / 2 + row) % 2] : kind == 2 ? (u > .48f && u < .66f ? c[1 + seg % 2] : c[0]) : c[(seg + row) % 3];
            if (u > .93f || u < .07f) col = c[0];
            return 0xFF000000 | mix(col, 0x301828, seam < .02f ? .16f : 0);
        });
        s.cells = false;
        // the basket and its ropes
        float y = -1.62f, w = .15f;
        s.sheet(1, 4, (u, v, p) -> { float a = v * TAU + PI / 4, q = w * 1.414f * (.86f + .14f * u); p[0] = q * sin(a); p[1] = y + u * .22f; p[2] = q * cos(a); }, (u, v, p) -> { p[0] = 0; p[1] = y + .11f; p[2] = 0; }, false, (u, v, p) -> 0xFF9A6840, null);
        s.sheet(1, 4, (u, v, p) -> { float a = v * TAU + PI / 4, q = w * 1.55f; p[0] = q * sin(a); p[1] = y + .20f + u * .045f; p[2] = q * cos(a); }, (u, v, p) -> { p[0] = 0; p[1] = y + .22f; p[2] = 0; }, false, (u, v, p) -> 0xFF5C3824, null);
        s.sheet(1, 1, (u, v, p) -> { p[0] = (u * 2 - 1) * w * .86f; p[1] = y; p[2] = (v * 2 - 1) * w * .86f; }, null, false, (u, v, p) -> 0xFF6E4A2E, null);
        for (int k = 0; k < 4; k++) {
            float a = k * PI / 2 + PI / 4;
            for (int d = 0; d < 2; d++) { int dd = d; s.sheet(1, 1, (u, v, p) -> { float q = w * 1.38f + (.17f - w * 1.38f) * u, o = (v - .5f) * .016f; p[0] = q * sin(a) + (dd == 0 ? o : 0); p[1] = y + .24f + u * .47f; p[2] = q * cos(a) + (dd == 1 ? o : 0); }, null, false, (u, v, p) -> 0xFF4A3428, null); }
        }
        return s;
    }

    // ---------------------------------------------------------------- a planet with a ring of rocks
    /** purple = the same planet in front of a purple sky (user 2026-12-31): only the light around it has another colour. */
    private static void planet(Out o, double t, boolean purple) {
        Light li = new Light(AZ + 2.15f, .62f);
        li.amb = .07f; li.dif = 1.35f; li.rim = .55f; li.sun = 0xFFF4E4; li.shade = purple ? 0xA47CE8 : 0x6C8CE0; li.haze = purple ? 0x7C40C8 : 0x3C6CC0; li.near = 1; li.far = 2; li.most = 0; li.t = t;
        float el = .60f, dist = 100, R = 31, x = dist * cos(el) * sin(AZ), y = dist * sin(el), z = dist * cos(el) * cos(AZ);
        for (int i = 6; i >= 1; i--) { o.layer = 0; o.dot(x * 1.6f, y * 1.6f, z * 1.6f, R * 1.6f * (1.10f + i * .16f), argb(.075f, purple ? 0xA85CF4 : 0x4C90E8)); }
        o.layer = 1;
        float tilt = .36f, lean = .30f;
        float[] still = turn(AZ + .5f, tilt, lean, 1);
        double spin = t * TAU / 210;
        put(o, KEEP.computeIfAbsent("planet", k -> globe()), mul(still, (float) spin, R), x, y, z, li, 1);
        // the ring: thin dust and many rocks
        int parts = 120; float[] rad = {1.34f, 1.40f, 1.52f, 1.66f, 1.72f, 1.76f, 1.90f, 2.08f, 2.18f}, al = {0, .34f, .50f, .40f, .04f, .30f, .42f, .22f, 0};
        float[] q = new float[12]; int[] c = new int[4]; float[] p = new float[3];
        for (int i = 0; i + 1 < rad.length; i++) for (int j = 0; j < parts; j++) {
            for (int e = 0; e < 4; e++) {
                int ri = i + (e == 1 || e == 2 ? 1 : 0); double a = (j + (e >= 2 ? 1 : 0)) * TAU / parts;
                ring(still, rad[ri] * R, a, 0, p); float sh = shadow(p, li, R);
                q[e * 3] = x + p[0]; q[e * 3 + 1] = y + p[1]; q[e * 3 + 2] = z + p[2];
                c[e] = argb(al[ri] * (.35f + .65f * sh), mix(0x0C1020, mix(0xD8B48C, 0xF4E4CC, h(ri, 5)), .12f + .88f * sh));
            }
            o.quad(q, c[0], c[1], c[2], c[3], false);
        }
        for (int i = 0; i < 330; i++) {
            boolean big = i < 26;
            float r = (1.38f + .76f * (float) Math.sqrt(h(i, 301))) * R; if (r > 1.68f * R && r < 1.78f * R) r += .1f * R;
            double a = h(i, 302) * TAU - t * TAU / (150 + r * 2.2);
            ring(still, r, a, (h(i, 303) - .5f) * (big ? 2.4f : 1.6f), p);
            float size = big ? .75f + .95f * h(i, 304) : .20f + .34f * h(i, 304);
            int kind = i % 5;
            put(o, KEEP.computeIfAbsent((big ? "rock" : "stone") + kind, k -> rock(kind, big)), turn((float) (t * (.15 + .3 * h(i, 305))) + i, (float) (t * .12 * (h(i, 306) - .3)) + i * 2, i, size), x + p[0], y + p[1], z + p[2], li, .16f + .84f * shadow(p, li, R));
        }
        // a small moon on its way around
        double a = 2.2 + t * TAU / 260; ring(still, 2.62f * R, a, 0, p);
        put(o, KEEP.computeIfAbsent("moon", k -> new Solid().lathe(18, 30, 0, 0, 0, ball(1, 1), true, (u, v, w) -> 0xFF000000 | mix(0x6C7890, 0xDCE4F0, sm(.25f, .75f, noise(w[0] * 3.1f, w[1] * 3.1f, w[2] * 3.1f) * .7f + .3f * noise(w[0] * 9, w[1] * 9, w[2] * 9))))),
            turn((float) t * .02f, .2f, 0, 4.2f), x + p[0], y + p[1], z + p[2], li, .2f + .8f * shadow(p, li, R));
        // a comet every now and then
        double run = t % 17; int nr = (int) (t / 17);
        if (run < 1.8) {
            float k = (float) (run / 1.8), a0 = AZ + (h(nr, 311) - .5f) * 2.6f, e0 = .75f + .4f * h(nr, 312), dir = h(nr, 313) < .5f ? -1 : 1;
            o.layer = 0;
            for (int i = 0; i < 26; i++) {
                float s = k - i * .009f; if (s < 0) break;
                float aa = a0 + dir * s * .8f, e = e0 - s * .45f, w = 1 - i / 26f;
                o.dot(140 * cos(e) * sin(aa), 140 * sin(e), 140 * cos(e) * cos(aa), .4f + 1.1f * w, argb(.8f * w * w * sin(k * PI), mix(purple ? 0xC890FF : 0x78B4FF, 0xFFFFFF, w)));
            }
        }
    }

    private static float[] mul(float[] m, float spin, float size) {   // turns around its own up
        float s = sin(spin), c = cos(spin); float[] o = new float[9];
        for (int i = 0; i < 3; i++) { o[i] = (m[i] * c - m[6 + i] * s) * size; o[3 + i] = m[3 + i] * size; o[6 + i] = (m[i] * s + m[6 + i] * c) * size; }
        return o;
    }
    private static void ring(float[] m, float r, double a, float up, float[] p) { float s = r * sin(a), c = r * cos(a); for (int i = 0; i < 3; i++) p[i] = m[i] * s + m[3 + i] * up + m[6 + i] * c; }
    /** 0 = the planet stands between this place and the sun. */
    private static float shadow(float[] p, Light l, float r) {
        float d = p[0] * l.lx + p[1] * l.ly + p[2] * l.lz; if (d > 0) return 1;
        float x = p[0] - d * l.lx, y = p[1] - d * l.ly, z = p[2] - d * l.lz;
        return sm(.93f, 1.05f, (float) Math.sqrt(x * x + y * y + z * z) / r);
    }
    private static Solid globe() {
        float[][] b = new float[33][];
        for (int i = 0; i < 33; i++) { float a = i / 32f * PI; b[i] = new float[]{i / 32f, Math.max(.0008f, sin(a)), -cos(a)}; }
        int[] band = {0x2C5CB4, 0x5C9CE0, 0xD8ECFC, 0x3C74CC, 0x2A4CA0, 0x74B4EC, 0xF0F4F8, 0x4C88D8, 0x1E3C8C, 0x5C9CE0};
        return new Solid().lathe(84, 132, 0, 0, 0, b, true, (u, v, p) -> {
            float w = noise(p[0] * 2.2f, p[1] * 4, p[2] * 2.2f) - .5f, f = noise(p[0] * 6 + w * 4, p[1] * 17, p[2] * 6) - .5f, k = (p[1] * .5f + .5f) * 9 + w * 1.15f + f * .75f;
            k = Math.max(0, Math.min(8.999f, k)); int i = (int) k; float part = k - i;
            int c = mix(band[i], band[i + 1], sm(.15f, .85f, part));
            float sx = p[0] - .62f, sy = (p[1] + .28f) * 1.8f, storm = p[2] > 0 ? (float) Math.hypot(sx, sy) : 9;
            return 0xFF000000 | mix(c, storm % .06f < .03f ? 0xFFFFFF : 0xA8D4F8, sm(.20f, .12f, storm) * .8f);
        });
    }
    private static Solid rock(int no, boolean big) {
        return new Solid().sheet(big ? 7 : 4, big ? 10 : 6, (u, v, p) -> {
            float a = v * TAU, b = u * PI, x = sin(b) * sin(a), y = -cos(b), z = sin(b) * cos(a), r = .62f + .75f * noise(x * 1.5f + 7, y * 1.5f + 7, z * 1.5f + no * 9);
            p[0] = x * r * 1.2f; p[1] = y * r * .85f; p[2] = z * r;
        }, (u, v, p) -> { p[0] = 0; p[1] = 0; p[2] = 0; }, false, (u, v, p) -> 0xFF000000 | mix(0x8C7460, 0xD4BC9C, noise(p[0] * 4, p[1] * 4, p[2] * 4 + no)), null);
    }

    // ================================================================ small helpers
    private static final float[] SINE = new float[65536];
    static { for (int i = 0; i < SINE.length; i++) SINE[i] = (float) Math.sin(i * Math.PI * 2 / 65536); }
    static float sin(double v) { return SINE[(int) (long) (v * 10430.378350470453) & 65535]; }
    static float cos(double v) { return SINE[(int) (long) (v * 10430.378350470453 + 16384) & 65535]; }
    private static float cl(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static float sm(float a, float b, float v) { v = cl((v - a) / (b - a)); return v * v * (3 - 2 * v); }
    private static int b(float v) { return v < 0 ? 0 : v > 255 ? 255 : (int) (v + .5f); }
    private static int argb(float a, int c) { return b(cl(a) * 255) << 24 | c & 0xFFFFFF; }
    static int mix(int a, int b, float t) {
        t = cl(t); int o = 0;
        for (int s = 16; s >= 0; s -= 8) { int p = a >> s & 255, q = b >> s & 255; o |= (int) (p + (q - p) * t + .5f) << s; }
        return o;
    }
    private static float h(int a, int b) { return hash(a, b, 5); }
    private static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177 + 77; h = (h ^ (h >>> 13)) * 1103515245; h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0xFFFFFF;
    }
    private static float noise(float x, float y, float z) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z); float fx = x - xi, fy = y - yi, fz = z - zi, v = 0;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); fz = fz * fz * (3 - 2 * fz);
        for (int i = 0; i < 8; i++) v += hash(xi + (i & 1), yi + (i >> 1 & 1), zi + (i >> 2)) * ((i & 1) == 0 ? 1 - fx : fx) * ((i & 2) == 0 ? 1 - fy : fy) * ((i & 4) == 0 ? 1 - fz : fz);
        return v;
    }
    /** Bright thin lines of light like on the ground of a pool. */
    private static float ripple(float x, float z, double t) {
        float a = sin(x + 1.3f * sin(z * .7f + t * .6) + t * .5), b = sin(z * 1.1f + 1.4f * sin(x * .8f - t * .5) - t * .4), c = sin((x + z) * .8f + 1.2f * sin((x - z) * .6f + t * .4));
        float v = 1 - Math.abs(a + b + c) / 3; v *= v; return v * v * v;
    }
    private static float curve(float[][] c, float u, int k) {
        for (int i = 0; i + 1 < c.length; i++) if (u <= c[i + 1][0]) {
            float t = (u - c[i][0]) / (c[i + 1][0] - c[i][0]), p0 = c[Math.max(0, i - 1)][k], p1 = c[i][k], p2 = c[i + 1][k], p3 = c[Math.min(c.length - 1, i + 2)][k];
            if (c.length == 2) return p1 + (p2 - p1) * t;
            return p1 + .5f * t * (p2 - p0 + t * (2 * p0 - 5 * p1 + 4 * p2 - p3 + t * (3 * (p1 - p2) + p3 - p0)));   // smooth through all points
        }
        return c[c.length - 1][k];
    }
}
