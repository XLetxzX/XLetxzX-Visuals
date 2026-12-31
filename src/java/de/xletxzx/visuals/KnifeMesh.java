package de.xletxzx.visuals;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Smooth 3D models for Cosmetics > Weapons (2026-12-29): really round and bent, not made of small boxes. A form is pushed along
 * a curve: the blade with its ground edge, the handle with places for the fingers, the ring. Item pixels, x right, y DOWN,
 * z = thickness; (0,0,0) is the middle of the grip, so the hand always holds it at the right place.
 * No Minecraft classes in here (the menu pictures and the preview tool use it too).
 */
final class KnifeMesh {
    /** 4 corners per side: place, direction it looks at, colour, place on an own picture. */
    float[] pos = new float[4608], nrm = new float[4608], uv = new float[3072];
    int[] col = new int[1536];
    boolean[] glow = new boolean[384];
    int n;   // number of sides
    /** true = short claw knife (ring up, blade down), false = held like a sword (blade up). */
    boolean claw;
    /** The middle of the finger ring: it spins around this point. */
    float ringX, ringY;
    boolean glass;
    /** How it moves (KnifeMoves.BLADE ...). */
    int moves;
    /** Butterfly knife: the sides [foldA, foldB) are the loose handle, [foldB, foldC) the blade; they turn around pinA / pinB. */
    int foldA, foldB, foldC;
    float pinAX, pinAY, pinBX, pinBY;
    boolean fold() { return foldC > 0; }
    private boolean shine;

    // ================================================================ building
    private void corner(int q, int i, float[] p, float nx, float ny, float nz, int c, float u, float v) {
        int k = (q * 4 + i) * 3;
        pos[k] = p[0]; pos[k + 1] = p[1]; pos[k + 2] = p[2]; nrm[k] = nx; nrm[k + 1] = ny; nrm[k + 2] = nz;
        col[q * 4 + i] = c >>> 24 == 0 ? 0xFF000000 | c : c;
        uv[(q * 4 + i) * 2] = u; uv[(q * 4 + i) * 2 + 1] = v;
    }
    private int side() {
        if (n >= glow.length) {
            glow = java.util.Arrays.copyOf(glow, n * 2); col = java.util.Arrays.copyOf(col, n * 8);
            pos = java.util.Arrays.copyOf(pos, n * 24); nrm = java.util.Arrays.copyOf(nrm, n * 24); uv = java.util.Arrays.copyOf(uv, n * 16);
        }
        glow[n] = shine;
        return n++;
    }

    /** The form at place u (0..1) of the curve: a = across the curve, b = thickness, colours at the start and the end of every edge. */
    private interface Form { void at(float u, float[] a, float[] b, int[] c0, int[] c1); }
    private interface Curve { void at(float u, float[] xy); }

    /** Pushes a form with m corners along a curve. round = soft light over the edges, caps = closed at both ends. */
    private void push(int steps, int m, boolean round, boolean caps, Curve cv, Form form) {
        float[][][] p = new float[steps + 1][m][3], nn = new float[steps + 1][m][];
        int[][] c0 = new int[steps + 1][m], c1 = new int[steps + 1][m];
        float[] a = new float[m], b = new float[m], x0 = new float[2], x1 = new float[2], x = new float[2];
        float[][] tan = new float[steps + 1][2];
        for (int i = 0; i <= steps; i++) {
            float u = i / (float) steps, e = 0.002f;
            cv.at(u, x); cv.at(u - e, x0); cv.at(u + e, x1);
            float tx = x1[0] - x0[0], ty = x1[1] - x0[1], l = (float) Math.sqrt(Math.max(1e-12f, tx * tx + ty * ty)); tx /= l; ty /= l;
            tan[i][0] = tx; tan[i][1] = ty;
            float mx = ty, my = -tx;
            form.at(u, a, b, c0[i], c1[i]);
            float ca = 0, cb = 0; for (int j = 0; j < m; j++) { ca += a[j] / m; cb += b[j] / m; }
            for (int j = 0; j < m; j++) {
                p[i][j][0] = x[0] + mx * a[j]; p[i][j][1] = x[1] + my * a[j]; p[i][j][2] = b[j];
                int k = (j + 1) % m;
                float da = a[k] - a[j], db = b[k] - b[j], na = db, nb = -da, q = (float) Math.sqrt(na * na + nb * nb);
                if (q < 1e-5f) { na = (a[j] + a[k]) / 2 - ca; nb = (b[j] + b[k]) / 2 - cb; q = (float) Math.sqrt(Math.max(1e-9f, na * na + nb * nb)); }
                if (na * ((a[j] + a[k]) / 2 - ca) + nb * ((b[j] + b[k]) / 2 - cb) < 0) q = -q;
                na /= q; nb /= q;
                nn[i][j] = new float[]{mx * na, my * na, nb};
            }
        }
        for (int i = 0; i < steps; i++) for (int j = 0; j < m; j++) {
            int k = (j + 1) % m, h = (j + m - 1) % m, s = side();
            float u0 = i / (float) steps, u1 = (i + 1) / (float) steps, v0 = j / (float) m, v1 = (j + 1) / (float) m;
            float[][] nq = {nn[i][j], nn[i][j], nn[i + 1][j], nn[i + 1][j]};
            if (round) nq = new float[][]{mid(nn[i][h], nn[i][j]), mid(nn[i][j], nn[i][k]), mid(nn[i + 1][j], nn[i + 1][k]), mid(nn[i + 1][h], nn[i + 1][j])};
            corner(s, 0, p[i][j], nq[0][0], nq[0][1], nq[0][2], c0[i][j], u0, v0);
            corner(s, 1, p[i][k], nq[1][0], nq[1][1], nq[1][2], c1[i][j], u0, v1);
            corner(s, 2, p[i + 1][k], nq[2][0], nq[2][1], nq[2][2], c1[i + 1][j], u1, v1);
            corner(s, 3, p[i + 1][j], nq[3][0], nq[3][1], nq[3][2], c0[i + 1][j], u1, v0);
        }
        if (caps) for (int e = 0; e < 2; e++) {
            int i = e * steps; float sg = e == 0 ? -1 : 1;
            for (int j = 1; j + 1 < m; j += 2) {
                int s = side(), k = Math.min(m - 1, j + 2);
                int[] q = {0, j, j + 1, k};
                for (int w = 0; w < 4; w++) corner(s, w, p[i][q[w]], tan[i][0] * sg, tan[i][1] * sg, 0, c0[i][q[w]], 0.5f, 0.5f);
            }
        }
    }
    private static float[] mid(float[] a, float[] b) {
        float x = a[0] + b[0], y = a[1] + b[1], z = a[2] + b[2], l = (float) Math.sqrt(Math.max(1e-9f, x * x + y * y + z * z));
        return new float[]{x / l, y / l, z / l};
    }
    private static Curve bezier(float... q) {
        return (u, o) -> { float v = 1 - u; for (int i = 0; i < 2; i++) o[i] = v * v * v * q[i] + 3 * v * v * u * q[2 + i] + 3 * v * u * u * q[4 + i] + u * u * u * q[6 + i]; };
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int o = 0;
        for (int s = 24; s >= 0; s -= 8) { int x = a >>> s & 255, y = b >>> s & 255; o |= Math.round(x + (y - x) * t) << s; }
        return o;
    }
    private static int full(int c) { return c >>> 24 == 0 ? c | 0xFF000000 : c; }
    private static int lit(int c, float k) {
        c = full(c); int o = c & 0xFF000000;
        for (int s = 16; s >= 0; s -= 8) o |= Math.min(255, Math.round((c >> s & 255) * k)) << s;
        return o;
    }

    /** Colours of a knife: dark flat side, start of the ground part, sharp edge, grip, metal parts. */
    record Look(int flat, int ground, int edge, int grip, int metal, boolean glass, boolean hot) {
        Look { flat = full(flat); ground = full(ground); edge = full(edge); grip = full(grip); metal = full(metal); }
    }

    /** Round grip: half as wide as w, half as thick as t; bumps = places for the fingers on the inner side. */
    private void grip(Curve cv, Look l, float w, float t, int fingers, int steps) {
        push(steps, 12, true, true, cv, (u, a, b, c0, c1) -> {
            float f = fingers == 0 ? 0 : (float) Math.pow(Math.abs(Math.sin(u * Math.PI * fingers)), 0.7), end = 1 - 0.18f * (float) Math.pow(Math.abs(u * 2 - 1), 4);
            for (int j = 0; j < 12; j++) {
                double g = Math.PI * 2 * (j + 0.5) / 12, c = Math.cos(g), s = Math.sin(g);
                a[j] = w * end * (float) (Math.signum(c) * Math.pow(Math.abs(c), 0.8)); b[j] = t * end * (float) (Math.signum(s) * Math.pow(Math.abs(s), 0.8));
                float k = 0;
                if (a[j] < 0 && fingers > 0) { a[j] *= 1.12f - 0.34f * f; k = 1 - f; }
                int row = Math.round(u * steps) & 1;
                c0[j] = c1[j] = lit(l.grip, 1 + 0.9f * k + (fingers == 0 ? row * 0.7f : row * 0.28f));
            }
        });
    }

    /** The blade: the curve is its back, the edge lies w pixels beside it (sign = side). point = from here on it gets thinner. */
    private void blade(Curve cv, Look l, float w, float t, float sign, float point, int steps) {
        for (int pass = 0; pass < 2; pass++) {
            final int ps = pass;
            shine = l.hot && pass == 1;
            push(steps, 8, false, true, cv, (u, a, b, c0, c1) -> {
                float q = Math.max(0, (u - point) / (1 - point)), wide = w * (0.86f + 0.14f * Math.min(1, u * 5)) * (float) Math.pow(Math.max(0, 1 - q * q), 0.75) + 0.02f, th = t * (1 - 0.8f * q * q);
                float ridge = 0.46f, line = 0.54f, x = -sign * wide;
                float[] ax = {0, ridge, line, 1}, bx = {0.62f, 1, 0.98f, 0.05f};
                for (int j = 0; j < 8; j++) { int k = j < 4 ? j : 7 - j; a[j] = x * ax[k]; b[j] = (j < 4 ? 1 : -1) * th / 2 * bx[k] * (ps == 1 ? 1.03f : 1); }
                int tip = mix(l.flat, l.edge, (q - 0.55f) * 1.5f), back = lit(l.flat, 1.5f), ground = mix(l.ground, l.edge, 0.55f * q);
                int[] s = {mix(back, tip, 0.5f), lit(l.ground, 1.25f), ground, l.edge, ground, lit(l.ground, 1.25f), tip, back};
                int[] e = {tip, lit(l.ground, 1.25f), l.edge, l.edge, l.edge, lit(l.ground, 1.25f), mix(back, tip, 0.5f), back};
                e[2] = l.edge; s[4] = l.edge; e[4] = ground;
                for (int j = 0; j < 8; j++) {
                    c0[j] = s[j]; c1[j] = e[j];
                    if (ps == 1 && (j == 0 || j > 5)) { a[j] *= 0.98f; }
                }
            });
            if (!l.hot) break;
            // glowing: only the ground part shines, the dark back is lit like everything else
            int keep = first;
            for (int i = first; i < n; i++) {
                int j = (i - first) % 8; boolean body = i - first < steps * 8, bright = j >= 1 && j <= 5;
                if (body && bright == (pass == 1)) copy(i, keep++);
            }
            n = keep; first = n;
        }
        shine = false;
    }
    private int first;   // where the blade starts in the list
    private void copy(int from, int to) {
        if (from == to) return;
        System.arraycopy(pos, from * 12, pos, to * 12, 12); System.arraycopy(nrm, from * 12, nrm, to * 12, 12);
        System.arraycopy(uv, from * 8, uv, to * 8, 8); System.arraycopy(col, from * 4, col, to * 4, 4); glow[to] = glow[from];
    }

    private void ring(float x, float y, float r, float thick, float deep, int c) {
        push(28, 8, true, false, (u, o) -> { double g = u * Math.PI * 2; o[0] = x + (float) Math.cos(g) * r; o[1] = y + (float) Math.sin(g) * r; }, (u, a, b, c0, c1) -> {
            for (int j = 0; j < 8; j++) { double g = Math.PI * 2 * (j + 0.5) / 8; a[j] = thick * (float) Math.cos(g); b[j] = deep * (float) Math.sin(g); c0[j] = c1[j] = lit(c, a[j] > 0 ? 1.35f : 0.8f); }
        });
    }
    /** Short thick piece between two points (guard, end of a sword handle). */
    private void block(float x0, float y0, float x1, float y1, float w, float t, int c) {
        push(4, 8, true, true, (u, o) -> { o[0] = x0 + (x1 - x0) * u; o[1] = y0 + (y1 - y0) * u; }, (u, a, b, c0, c1) -> {
            float k = 0.86f + 0.14f * (float) Math.sin(u * Math.PI);
            for (int j = 0; j < 8; j++) { double g = Math.PI * 2 * (j + 0.5) / 8; a[j] = w * k * (float) Math.cos(g); b[j] = t * k * (float) Math.sin(g); c0[j] = c1[j] = lit(c, 0.9f + 0.4f * (float) Math.sin(u * Math.PI)); }
        });
    }
    /** Small round screws on both sides of the grip. */
    private void screw(float x, float y, float r, float z, int c) {
        for (int e = -1; e <= 1; e += 2) for (int k = 0; k < 4; k++) {
            int s = side();
            for (int i = 0; i < 4; i++) {
                double g = Math.PI / 4 * (k * 2 + (i == 0 ? 0 : i - 1)); float rr = i == 0 ? 0 : r;
                corner(s, i, new float[]{x + rr * (float) Math.cos(g), y + rr * (float) Math.sin(g), z * e}, 0, 0, e, lit(c, i == 0 ? 1.5f : 0.9f), 0.5f, 0.5f);
            }
        }
    }

    // ================================================================ the models
    /** Claw knife: a ring for the finger, a bent grip and a blade like a bird's claw. */
    static KnifeMesh claw(Look l) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.CLAW;
        m.claw = true; m.glass = l.glass; m.ringX = -1.35f; m.ringY = -5.15f;
        m.ring(m.ringX, m.ringY, 1.38f, 0.42f, 0.55f, l.metal);
        m.grip(bezier(-0.65f, -3.95f, 0.55f, -2.2f, 0.75f, 0.2f, 0.25f, 2.55f), l, 1.0f, 0.74f, 3, 30);
        m.screw(0.12f, -2.1f, 0.30f, 0.77f, lit(l.metal, 1.6f)); m.screw(0.28f, 1.3f, 0.30f, 0.77f, lit(l.metal, 1.6f));
        m.block(0.27f, 2.35f, 0.05f, 3.15f, 1.32f, 0.86f, l.metal);
        m.first = m.n;
        m.blade(bezier(1.05f, 2.95f, 2.15f, 7.3f, -0.2f, 11.2f, -6.6f, 11.9f), l, 2.35f, 0.62f, 1, 0.38f, 40);
        return m;
    }
    /** Long, slightly bent blade. */
    static KnifeMesh blade(Look l) {
        KnifeMesh m = new KnifeMesh();
        m.glass = l.glass; m.ringY = 0;
        m.block(0, 4.1f, 0, 3.4f, 0.92f, 0.78f, l.metal);
        m.grip(bezier(0, 3.5f, 0.05f, 1.6f, 0.05f, -0.6f, 0, -2.5f), l, 0.76f, 0.62f, 0, 26);
        m.block(0, -2.4f, 0, -3.0f, 1.75f, 1.15f, l.metal);
        m.first = m.n;
        m.blade(bezier(0.85f, -2.8f, 0.35f, -8.5f, 0.75f, -14f, 3.1f, -19.2f), l, 1.75f, 0.56f, -1, 0.72f, 40);
        return m;
    }
    static KnifeMesh scythe(Look l) {
        KnifeMesh m = new KnifeMesh();
        m.glass = l.glass;
        m.block(0.4f, 9.4f, 0.4f, 8.4f, 0.7f, 0.7f, l.metal);
        m.grip(bezier(0.4f, 8.6f, -0.5f, 2.5f, 0.6f, -4.5f, 0.1f, -11f), l, 0.52f, 0.52f, 0, 40);
        m.block(0.15f, -10.2f, 0, -12.2f, 0.95f, 0.85f, l.metal);
        m.first = m.n;
        m.blade(bezier(0.9f, -11.6f, -2.8f, -15.6f, -9.4f, -14.2f, -12.4f, -6.6f), l, 2.7f, 0.62f, -1, 0.35f, 44);
        return m;
    }

    // ================================================================ knives with a painted blade (user 2026-12-31: like in Counter-Strike; all own shapes and colours)
    private interface Line { float at(float u); }
    /** Colour at place u along and v across the blade (0 = back, 1 = edge), x / y = place in item pixels. */
    interface Paint { int at(float u, float v, float x, float y); }

    /** A line through points u0, x0, u1, x1 ...; soft = without corners. */
    private static Line line(boolean soft, float... q) {
        return u -> {
            int i = 0; while (i + 4 < q.length && u > q[i + 2]) i += 2;
            float t = Math.max(0, Math.min(1, (u - q[i]) / Math.max(1e-5f, q[i + 2] - q[i])));
            if (!soft) return q[i + 1] + (q[i + 3] - q[i + 1]) * t;
            float d = q[i + 2] - q[i], m0 = i == 0 ? (q[i + 3] - q[i + 1]) / d : (q[i + 3] - q[i - 1]) / (q[i + 2] - q[i - 2]), m1 = i + 4 >= q.length ? (q[i + 3] - q[i + 1]) / d : (q[i + 5] - q[i + 1]) / (q[i + 4] - q[i]);
            float t2 = t * t, t3 = t2 * t;
            return (2 * t3 - 3 * t2 + 1) * q[i + 1] + (t3 - 2 * t2 + t) * d * m0 + (-2 * t3 + 3 * t2) * q[i + 3] + (t3 - t2) * d * m1;
        };
    }
    private static Curve straight(float x, float y0, float y1) { return (u, o) -> { o[0] = x; o[1] = y0 + (y1 - y0) * u; }; }

    /** A blade between two lines beside the curve: back and edge (positive = right when it goes up). grind = where the sharp part starts (0..1). */
    private void steel(Curve cv, Line back, Line edge, float grind, float t, float point, int steps, Paint paint) {
        final float[] v = {0, 0.07f, grind * 0.5f, grind, grind + 0.03f, 0.5f + grind / 2, 1};
        final int k = v.length, m = k * 2;
        final float[] xy = new float[2];
        push(steps, m, false, true, cv, (u, a, b, c0, c1) -> {
            float q = Math.max(0, (u - point) / (1 - point)), th = t / 2 * (1 - 0.75f * q * q), p0 = back.at(u), p1 = edge.at(u);
            cv.at(u, xy);
            for (int j = 0; j < m; j++) {
                int w = j < k ? j : m - 1 - j; float s = v[w];
                a[j] = -(p0 + (p1 - p0) * s);
                b[j] = (j < k ? 1 : -1) * th * (w == 0 ? 0.55f : w <= 3 ? 1 : Math.max(0.05f, 1 - (s - grind) / (1 - grind)));
            }
            for (int j = 0; j < m; j++) for (int e = 0; e < 2; e++) {
                int c = (j + e) % m, w = c < k ? c : m - 1 - c, o = e == 0 ? (j + 1) % m : j, wo = o < k ? o : m - 1 - o; float s = v[w];
                int col = full(paint.at(u, s, xy[0] + p0 + (p1 - p0) * s, xy[1]));
                boolean ground = Math.max(w, wo) >= 4 && Math.min(w, wo) >= 3;
                float gloss = 0.5f + 0.5f * (float) Math.sin((u * 2.1f + s * 0.5f) * 6.283f);   // soft light that runs across the steel
                col = lit(col, 0.86f + 0.34f * gloss * gloss);
                if (ground) col = mix(col, 0xFFF2F6FF, w == k - 1 ? 0.92f : 0.20f + 0.22f * (s - grind) / (1 - grind));
                else if (w <= 1 && wo <= 1) col = mix(lit(col, 1.25f), 0xFFE8EEF8, 0.16f);
                if (e == 0) c0[j] = col; else c1[j] = col;
            }
        });
    }
    /** A flat handle with soft corners between two lines. */
    private void slab(Curve cv, Line right, Line left, float t, int steps, Paint paint) {
        final float[] xy = new float[2];
        push(steps, 12, true, true, cv, (u, a, b, c0, c1) -> {
            float r = right.at(u), l = left.at(u), mid = (r + l) / 2, half = (r - l) / 2, end = 1 - 0.22f * (float) Math.pow(Math.abs(u * 2 - 1), 8);
            cv.at(u, xy);
            for (int j = 0; j < 12; j++) {
                double g = Math.PI * 2 * (j + 0.5) / 12, c = Math.cos(g), s = Math.sin(g);
                float x = mid + half * end * (float) (Math.signum(c) * Math.pow(Math.abs(c), 0.5));
                a[j] = -x; b[j] = t / 2 * end * (float) (Math.signum(s) * Math.pow(Math.abs(s), 0.5));
                c0[j] = c1[j] = full(paint.at(u, Math.abs(b[j]) / t * 2, xy[0] + x, xy[1]));
            }
        });
    }
    private static Paint plain(int c) { return (u, v, x, y) -> lit(c, 0.8f + 0.45f * v); }
    /** Fine grooves across the handle so that it does not slip. */
    private static Paint grooves(int c, float often) { return (u, v, x, y) -> lit(c, (0.8f + 0.4f * v) * (Math.sin(y * often) > 0.2 ? 1.55f : 0.85f)); }

    // ---- the colours of the blades
    private static float hash(int x, int y) { int h = x * 374761393 + y * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65535f; }
    private static float noise(float x, float y) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y); float fx = x - ix, fy = y - iy; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        float a = hash(ix, iy), b = hash(ix + 1, iy), c = hash(ix, iy + 1), d = hash(ix + 1, iy + 1);
        return a + (b - a) * fx + (c + (d - c) * fx - a - (b - a) * fx) * fy;
    }
    private static float cloud(float x, float y) { return noise(x, y) * 0.62f + noise(x * 2.1f + 9, y * 2.1f + 4) * 0.38f; }
    private static int ramp(float t, int... c) { t = Math.max(0, Math.min(0.9999f, t)) * (c.length - 1); int i = (int) t; return mix(full(c[i]), full(c[i + 1]), t - i); }

    /** One colour runs into the next from the handle to the tip. */
    static Paint flow(int... c) { return (u, v, x, y) -> ramp(u * 1.04f - 0.05f + 0.16f * (v - 0.5f) + 0.10f * (cloud(x * 0.5f, y * 0.4f) - 0.5f), c); }
    /** Smoke and clouds in the steel. */
    static Paint smoke(int seed, float size, int... c) { return (u, v, x, y) -> ramp((cloud(x * size + seed, y * size * 0.8f + seed) - 0.5f) * 1.9f + 0.5f, c); }
    static Paint stripes(int bright, int dark) { return (u, v, x, y) -> { float s = (float) Math.sin(y * 2.3f + x * 0.9f + cloud(x * 0.9f, y * 0.7f) * 5.5f); return mix(full(dark), full(bright), s * 1.6f + 0.62f); }; }
    /** Many thin layers of steel. */
    static Paint layers(int a, int b) { return (u, v, x, y) -> mix(full(a), full(b), 0.5f + 0.5f * (float) Math.sin(cloud(x * 0.55f + 3, y * 0.42f) * 26)); }

    // ---- the shapes
    /** Claw with a ring for the finger. */
    static KnifeMesh karambit(Paint p, int grip, int metal) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.CLAW;
        m.claw = true; m.ringX = -1.35f; m.ringY = -5.15f;
        m.ring(m.ringX, m.ringY, 1.42f, 0.46f, 0.50f, metal);
        Curve g = bezier(-0.65f, -3.95f, 0.55f, -2.2f, 0.75f, 0.2f, 0.25f, 2.75f);
        m.slab(g, u -> 0.98f + 0.10f * (float) Math.cos(u * 18.8f), u -> -0.98f, 0.86f, 34, plain(metal));   // the steel in the middle
        m.slab(g, u -> 0.78f + 0.12f * (float) Math.cos(u * 18.8f), u -> -0.80f, 1.30f, 34, grooves(grip, 5.2f));
        m.screw(0.02f, -2.3f, 0.27f, 0.67f, lit(metal, 1.8f)); m.screw(0.45f, -0.2f, 0.27f, 0.67f, lit(metal, 1.8f)); m.screw(0.32f, 1.9f, 0.27f, 0.67f, lit(metal, 1.8f));
        m.steel(bezier(0.2f, 2.6f, 1.5f, 7.0f, -0.9f, 11.3f, -7.0f, 11.9f), line(true, 0, -1.10f, 0.3f, -0.95f, 0.7f, -0.62f, 1, 0), line(true, 0, 1.05f, 0.12f, 1.45f, 0.4f, 1.55f, 0.75f, 0.98f, 1, 0.02f), 0.46f, 0.58f, 0.45f, 52, p);
        return m;
    }
    /** Two handles with holes that open around the blade. */
    static KnifeMesh butterfly(Paint p, Paint handle, int metal) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.BUTTERFLY;
        m.pinAX = 0.62f; m.pinAY = -2.75f; m.pinBX = -0.62f; m.pinBY = -2.75f;
        m.handle(-1, handle, metal);
        m.foldA = m.n;
        m.handle(1, handle, metal);
        m.block(0.95f, 6.95f, -0.75f, 7.15f, 0.20f, 0.24f, metal);   // the latch
        m.foldB = m.n;
        m.slab(straight(0, -2.2f, -3.9f), line(true, 0, 0.95f, 0.5f, 0.75f, 1, 0.86f), line(true, 0, -0.95f, 0.5f, -0.75f, 1, -0.86f), 0.46f, 6, plain(metal));
        m.steel(straight(0, -3.7f, -12.9f), line(true, 0, 0.86f, 0.3f, 0.98f, 0.58f, 0.95f, 0.8f, 0.42f, 1, -0.38f), line(true, 0, -0.90f, 0.06f, -1.12f, 0.45f, -1.24f, 0.78f, -1.10f, 0.93f, -0.72f, 1, -0.40f), 0.50f, 0.46f, 0.6f, 52, p);
        m.foldC = m.n;
        return m;
    }
    private void handle(int side, Paint paint, int metal) {
        float x = side * 0.76f;
        slab((u, o) -> { o[0] = x + side * 0.16f * (float) Math.sin(u * 3.14f); o[1] = -3.05f + 10.1f * u; }, u -> 0.56f, u -> -0.56f, 0.92f, 26, paint);
        for (int i = 0; i < 5; i++) screw(x + side * 0.15f * (float) Math.sin((i + 1) / 6f * 3.14f), -1.2f + i * 1.66f, 0.31f, 0.475f, 0x0B0C10);
        screw(side * 0.62f, -2.72f, 0.26f, 0.48f, lit(metal, 1.9f));
    }
    /** Straight army blade with a ring at the guard. */
    static KnifeMesh bayonet(Paint p, int grip, int metal) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.ARMY;
        m.slab(straight(0, 4.4f, 3.3f), u -> 0.86f, u -> -0.86f, 1.12f, 6, plain(metal));
        m.slab(straight(0, 3.4f, -2.5f), line(true, 0, 0.80f, 0.5f, 0.92f, 1, 0.78f), line(true, 0, -0.80f, 0.5f, -0.92f, 1, -0.78f), 1.22f, 30, grooves(grip, 4.4f));
        m.slab(straight(0.35f, -2.35f, -3.05f), u -> 1.55f, u -> -1.75f, 1.10f, 5, plain(metal));
        m.ring(2.45f, -2.72f, 0.72f, 0.24f, 0.42f, metal);
        m.steel(straight(0, -2.9f, -16.4f), line(true, 0, 0.80f, 0.5f, 0.82f, 0.68f, 0.72f, 0.84f, 0.20f, 1, -0.32f), line(true, 0, -0.95f, 0.6f, -1.0f, 0.84f, -0.86f, 0.95f, -0.56f, 1, -0.34f), 0.50f, 0.50f, 0.65f, 48, p);
        return m;
    }
    /** Wide blade with teeth on its back. */
    static KnifeMesh combat(Paint p, int grip, int metal) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.ARMY;
        m.slab(straight(0, 4.6f, 3.5f), u -> 0.98f, u -> -0.98f, 1.24f, 6, plain(metal));
        m.slab(straight(0, 3.7f, -2.5f), line(true, 0, 0.90f, 0.5f, 1.04f, 1, 0.88f), line(true, 0, -0.90f, 0.5f, -1.04f, 1, -0.88f), 1.36f, 40, grooves(grip, 6.8f));
        m.slab((u, o) -> { o[0] = 0.1f; o[1] = -2.4f - 0.75f * u; }, u -> 2.0f, u -> -1.95f, 1.15f, 5, plain(metal));
        m.ring(2.5f, -2.78f, 0.66f, 0.22f, 0.42f, metal);
        Line b = line(true, 0, 1.12f, 0.6f, 1.18f, 0.74f, 0.98f, 0.88f, 0.34f, 1, -0.42f);
        m.steel(straight(0, -2.9f, -16.6f), u -> b.at(u) - (u > 0.07f && u < 0.47f ? 0.34f * (((u - 0.07f) * 22.5f) % 1) : 0), line(true, 0, -1.10f, 0.1f, -1.34f, 0.6f, -1.38f, 0.84f, -1.12f, 0.95f, -0.74f, 1, -0.44f), 0.50f, 0.56f, 0.65f, 92, p);
        m.screw(0.12f, -12.6f, 0.26f, 0.285f, 0x0B0C10);
        return m;
    }
    /** Folding knife whose tip bends upwards. */
    static KnifeMesh flip(Paint p, int grip, int metal) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.FLIP;
        Curve g = bezier(0.35f, 4.5f, -0.15f, 2.4f, 0.1f, -0.4f, 0, -2.4f);
        m.slab(g, line(true, 0, 0.70f, 0.4f, 0.92f, 1, 0.98f), line(true, 0, -0.62f, 0.35f, -1.02f, 0.7f, -0.84f, 1, -1.05f), 0.84f, 30, plain(metal));
        m.slab(g, line(true, 0, 0.50f, 0.4f, 0.74f, 0.8f, 0.76f, 1, 0.20f), line(true, 0, -0.44f, 0.35f, -0.84f, 0.7f, -0.66f, 1, -0.10f), 1.16f, 30, grooves(grip, 3.1f));
        m.screw(0.15f, 3.1f, 0.24f, 0.60f, lit(metal, 1.8f)); m.screw(0.0f, -1.95f, 0.36f, 0.50f, lit(metal, 1.9f));
        m.pinBX = 0; m.pinBY = -1.95f; m.foldA = m.foldB = m.n;   // no loose handle, only the blade turns
        m.steel(straight(0, -2.3f, -14.0f), line(true, 0, 0.88f, 0.16f, 1.02f, 0.45f, 0.80f, 0.75f, 0.92f, 1, 1.62f), line(true, 0, -0.90f, 0.08f, -1.18f, 0.40f, -1.42f, 0.68f, -1.08f, 0.87f, 0.10f, 1, 1.58f), 0.48f, 0.48f, 0.6f, 50, p);
        m.screw(0.45f, -4.1f, 0.24f, 0.32f, lit(metal, 1.6f));
        m.foldC = m.n;
        return m;
    }
    /** Short wide blade with a hook on its back. */
    static KnifeMesh gut(Paint p, int grip, int metal) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.GUT;
        Curve g = bezier(0.45f, 4.4f, -0.1f, 2.4f, 0.1f, -0.4f, 0, -2.6f);
        m.slab(g, line(true, 0, 0.86f, 0.4f, 0.90f, 1, 1.02f), line(true, 0, -0.95f, 0.2f, -0.78f, 0.5f, -1.05f, 0.8f, -0.74f, 1, -1.22f), 0.80f, 34, plain(metal));
        m.slab(g, line(true, 0, 0.66f, 0.4f, 0.72f, 1, 0.80f), line(true, 0, -0.74f, 0.2f, -0.60f, 0.5f, -0.86f, 0.8f, -0.56f, 1, -0.90f), 1.24f, 34, grooves(grip, 3.6f));
        m.screw(0.2f, 3.0f, 0.24f, 0.64f, lit(metal, 1.8f)); m.screw(0.0f, 0.2f, 0.24f, 0.64f, lit(metal, 1.8f)); m.screw(0.0f, -1.8f, 0.24f, 0.64f, lit(metal, 1.8f));
        m.steel(straight(0, -2.5f, -13.2f), line(false, 0, 0.98f, 0.50f, 1.12f, 0.56f, 1.02f, 0.585f, 0.30f, 0.63f, 0.02f, 0.70f, 0.02f, 0.735f, 0.30f, 0.76f, 0.82f, 0.79f, 0.84f, 0.90f, 0.42f, 1, -0.28f), line(true, 0, -1.10f, 0.08f, -1.40f, 0.5f, -1.52f, 0.78f, -1.22f, 0.93f, -0.74f, 1, -0.32f), 0.52f, 0.50f, 0.7f, 76, p);
        return m;
    }
    /** Long blade with a corner at the tip. */
    static KnifeMesh hunter(Paint p, int grip, int metal) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.TOSS;
        Curve g = bezier(0.55f, 4.6f, 0.0f, 2.6f, 0.15f, -0.4f, 0, -2.6f);
        m.slab(g, line(true, 0, 0.78f, 0.5f, 0.92f, 1, 0.96f), u -> -0.92f + 0.20f * (float) Math.cos(u * 25), 0.98f, 40, plain(metal));
        m.slab(g, line(true, 0, 0.56f, 0.5f, 0.74f, 1, 0.76f), u -> -0.72f + 0.18f * (float) Math.cos(u * 25), 1.30f, 40, grooves(grip, 7.4f));
        m.block(0, -2.4f, 0, -3.0f, 1.42f, 0.72f, metal);
        m.steel(straight(0, -2.8f, -16.0f), line(false, 0, 0.92f, 0.10f, 0.92f, 0.105f, 0.70f, 0.13f, 0.70f, 0.135f, 0.92f, 0.16f, 0.92f, 0.165f, 0.70f, 0.19f, 0.70f, 0.195f, 0.92f, 0.60f, 1.0f, 1, 0.70f), line(false, 0, -0.95f, 0.05f, -1.16f, 0.5f, -1.24f, 0.80f, -1.12f, 1, 0.66f), 0.50f, 0.54f, 0.75f, 80, p);
        return m;
    }
    /** Big blade, wooden handle, bent guard. */
    static KnifeMesh bowie(Paint p, int grip, int metal) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.TOSS;
        m.slab(straight(0, 4.7f, 3.7f), u -> 0.96f, u -> -0.96f, 1.16f, 6, plain(metal));
        m.slab(straight(0, 3.9f, -2.5f), line(true, 0, 0.92f, 0.45f, 0.78f, 1, 0.86f), line(true, 0, -0.92f, 0.45f, -0.78f, 0.7f, -0.98f, 1, -0.82f), 1.26f, 30, (u, v, x, y) -> lit(grip, (0.8f + 0.4f * v) * (0.82f + 0.5f * noise(x * 3.2f, y * 0.5f))));
        m.screw(0, 2.6f, 0.26f, 0.65f, lit(metal, 1.3f)); m.screw(0, -1.2f, 0.26f, 0.65f, lit(metal, 1.3f));
        m.push(18, 8, true, true, (u, o) -> { o[0] = 2.3f - 4.6f * u; o[1] = -2.75f + 0.55f * (float) Math.sin((u - 0.5f) * 5.2f); }, (u, a, b, c0, c1) -> { for (int j = 0; j < 8; j++) { double q = Math.PI * 2 * (j + 0.5) / 8; a[j] = 0.36f * (float) Math.cos(q); b[j] = 0.62f * (float) Math.sin(q); c0[j] = c1[j] = lit(metal, 1.05f + 0.3f * (float) Math.cos(q)); } });
        m.steel(straight(0, -2.9f, -17.8f), line(true, 0, 1.12f, 0.35f, 1.24f, 0.62f, 1.22f, 0.76f, 0.58f, 0.9f, 0.10f, 1, -0.20f), line(true, 0, -1.10f, 0.05f, -1.40f, 0.5f, -1.56f, 0.8f, -1.36f, 0.94f, -0.78f, 1, -0.24f), 0.50f, 0.58f, 0.65f, 56, p);
        return m;
    }
    /** Handle that is only a frame, with a ring at its end. */
    static KnifeMesh skeleton(Paint p, int metal, int cord) {
        KnifeMesh m = new KnifeMesh(); m.moves = KnifeMoves.RING;
        m.ringY = 4.55f;
        m.ring(0, 4.55f, 1.30f, 0.40f, 0.42f, metal);
        for (int e = -1; e <= 1; e += 2) { int w = e; m.slab((u, o) -> { o[0] = w * (0.62f + 0.12f * (float) Math.sin(u * 3.14f)); o[1] = 3.6f - 6.1f * u; }, u -> 0.30f, u -> -0.30f, 0.70f, 20, plain(metal)); }
        m.block(-0.5f, 0.55f, 0.5f, 0.55f, 0.34f, 0.30f, metal); m.block(-0.5f, 3.25f, 0.5f, 3.25f, 0.40f, 0.33f, metal);
        m.slab(straight(0, 0.1f, -1.9f), u -> 1.08f, u -> -1.08f, 1.0f, 26, grooves(cord, 12));
        m.slab(straight(0, -1.9f, -3.1f), line(true, 0, 0.86f, 1, 0.96f), line(true, 0, -0.86f, 0.6f, -1.30f, 1, -1.06f), 0.62f, 8, plain(metal));
        m.steel(straight(0, -3.0f, -13.8f), line(true, 0, 0.94f, 0.4f, 1.02f, 0.7f, 0.72f, 1, -0.26f), line(true, 0, -1.04f, 0.4f, -1.30f, 0.75f, -1.10f, 0.92f, -0.70f, 1, -0.30f), 0.48f, 0.50f, 0.6f, 46, p);
        return m;
    }

    // ================================================================ in the hand
    /** Where the middle of the grip is and how it is turned: {place, turn} in the space of the hand. left = the exact mirror picture. */
    static void hold(boolean claw, boolean first, boolean left, Vector3f at, Quaternionf turn) {
        Matrix3f r = new Matrix3f();
        if (!claw && first) {
            at.set(0.4f, 0.2f, -0.4f);   // blade up, a bit away from you, its side turned to you
            r.rotateY((float) Math.toRadians(-36)).rotateX((float) Math.toRadians(-24)).rotateZ((float) Math.toRadians(12)).rotateX((float) Math.PI);
        } else if (!claw) {
            at.set(0, -2.7f, 1.8f);      // the place where Minecraft holds a sword
            r.rotateY((float) Math.toRadians(-90)).rotateZ((float) Math.toRadians(10)).rotateX((float) Math.PI);
        } else if (first) {
            at.set(0.2f, 1.7f, 0);       // blade up, it bends to the middle of the screen and away from you
            r.rotateY((float) Math.toRadians(-36)).rotateX((float) Math.toRadians(-16)).rotateZ((float) Math.toRadians(8));
        } else {
            at.set(0, 0.95f, 1.5f);   // the ring lies at the arm, the blade comes out below the hand and bends forward
            r.set(new Vector3f(0, -1, 0), new Vector3f(0, 0, -1), new Vector3f(1, 0, 0));
        }
        if (left) { at.x = -at.x; r.m00 = -r.m00; r.m10 = -r.m10; r.m21 = -r.m21; r.m22 = -r.m22; }
        turn.setFromNormalized(r);
    }
}
