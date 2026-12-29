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
        KnifeMesh m = new KnifeMesh();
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
