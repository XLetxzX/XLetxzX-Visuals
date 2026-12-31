package de.xletxzx.visuals;

import java.util.Random;
import java.util.stream.IntStream;

/**
 * Space behind the loading screen and the start screen (user 2026-12-31: "better, more things, do not remove any more"): fine clouds of colour, many stars,
 * two constellations (one is an X), the same from top to bottom. Taken out again on his wish: a planet with a ring, a golden
 * horizon at the bottom. Moving: twinkling stars, shooting stars, golden dust that rises.
 * Only numbers, nothing of Minecraft in here (so it can be drawn into a picture without the game). Never a white glow - he does
 * not want that. FPS: everything that stands still is one finished picture, only the few moving parts are drawn every time.
 */
final class StarSky {
    private StarSky() {}

    /** Points the picture is bigger on every side, so it can move a little with the mouse. */
    static final int EDGE = 8;
    private static final int LIVE = 40, DUST = 22;
    private static final int GOLD = 0xFFC23C;

    /** star = with four points, otherwise a soft round dot; x / y = its middle. */
    interface Pen { void dot(boolean star, float x, float y, float size, int argb); }

    /** The still part: w x h real pixels (0xFFRRGGBB, row by row), s = pixels per GUI point. */
    static int[] bake(int w, int h, int s) {
        int[] out = new int[w * h];
        // ---- the clouds are worked out for every 6th point only, soft in between
        int q = 3 * s, gw = w / q + 3, gh = h / q + 3;
        float[] cloud = new float[gw * gh], tone = new float[gw * gh];
        float unit = 540f / (h / (float) s);                                   // the same picture in every window size
        IntStream.range(0, gh).parallel().forEach(j -> {
            for (int i = 0; i < gw; i++) {
                float x = i * 3 * unit, y = j * 3 * unit, u = i * q / (float) w, v = j * q / (float) h;
                float wx = fbm(x / 170f, y / 170f, 1, 3) - 0.5f, wy = fbm(x / 170f, y / 170f, 2, 3) - 0.5f;
                float d = (v - band(u)) / 0.36f, b = Math.max(0.42f, (float) Math.exp(-d * d * 1.6f));   // everywhere a little, most along the band
                float c = fbm(x / 150f + wx * 1.9f, y / 150f + wy * 1.9f, 3, 5), lane = fbm(x / 95f + wy * 2.2f, y / 95f + wx * 2.2f, 4, 4);
                int k = j * gw + i;
                cloud[k] = b * clamp((c - 0.30f) * 2.1f) * (1 - 0.65f * clamp((lane - 0.52f) * 4.5f));
                tone[k] = clamp((fbm(x / 230f, y / 230f, 5, 2) - 0.28f) * 2.2f);
            }
        });
        IntStream.range(0, h).parallel().forEach(y -> {
            float fy = y / (float) q, v = y / (float) h;
            int iy = (int) fy;
            float ty = fy - iy;
            for (int x = 0; x < w; x++) {
                float fx = x / (float) q, u = x / (float) w;
                int ix = (int) fx, k = iy * gw + ix;
                float tx = fx - ix, c = at(cloud, k, gw, tx, ty), t = at(tone, k, gw, tx, ty);
                c *= 0.55f + 0.45f * calm(u, v);
                // dark night blue, the clouds go from blue over violet to a warm gold where they are thick
                float cr = 6 + 3 * v + c * (14 + 34 * t) + c * c * 26, cg = 6 + 2 * v + c * (17 + 6 * t) + c * c * 15, cb = 11 + 3 * v + c * (44 - 8 * t) - c * c * 6;
                float grain = (hash(x, y, 9) & 255) / 255f;                              // hides the steps between so dark colours
                out[y * w + x] = 0xFF000000 | b8(cr + grain) << 16 | b8(cg + grain) << 8 | b8(cb + grain);
            }
        });

        // ---- stars: one in every field of a grid (no empty holes), fine dust where the clouds are
        Random r = new Random(1512);
        int cell = 27 * s;
        for (int gy = 0; gy < h; gy += cell) for (int gx = 0; gx < w; gx += cell) {
            float x = gx + cell * r.nextFloat(), y = gy + cell * r.nextFloat(), a = 0.20f + 0.45f * r.nextFloat() * r.nextFloat();
            int kind = r.nextInt(22), c = tint(r);
            a *= calm(x / w, y / h);
            if (kind == 0) { ball(out, w, h, x, y, 0.95f * s, c, Math.min(1, a + 0.45f)); ball(out, w, h, x, y, 2.6f * s, c, a * 0.22f); }
            else ball(out, w, h, x, y, (kind < 7 ? 0.62f : 0.42f) * s, c, kind < 7 ? a + 0.18f : a);
        }
        for (int i = (int) (w * (float) h / (s * s) / 420); i > 0; i--) {
            float x = r.nextFloat() * (w - 1), y = r.nextFloat() * (h - 1), here = cloud[(int) (y / q) * gw + (int) (x / q)], a = 0.10f + 0.28f * r.nextFloat();
            int c = tint(r);
            if (r.nextFloat() < here * 1.6f) ball(out, w, h, x, y, 0.36f * s, c, a * calm(x / w, y / h));
        }

        // ---- two constellations: thin lines from star to star. The first one is an X
        float z = h / 540f;
        figure(out, w, h, s, w * 0.055f, h * 0.075f, z, new float[]{0, 4, 34, 36, 70, 74, 66, 0, 8, 70}, new int[]{0, 1, 1, 2, 3, 1, 1, 4});
        figure(out, w, h, s, w * 0.80f, h * 0.60f, z, new float[]{0, 26, 30, 8, 62, 20, 88, 0, 118, 22, 104, 52, 70, 48}, new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 2});

        return out;
    }

    /** Stars at xy (pairs, points of a 540 high window) and lines between them (pairs of numbers). */
    private static void figure(int[] out, int w, int h, int s, float x0, float y0, float z, float[] xy, int[] lines) {
        for (int i = 0; i < lines.length; i += 2) {
            float ax = x0 + xy[lines[i] * 2] * z, ay = y0 + xy[lines[i] * 2 + 1] * z, bx = x0 + xy[lines[i + 1] * 2] * z, by = y0 + xy[lines[i + 1] * 2 + 1] * z;
            float len = (float) Math.hypot(bx - ax, by - ay), gap = 4.5f * s, half = Math.max(0.5f, 0.22f * s);
            int xa = (int) Math.min(ax, bx) - 2, xb = (int) Math.max(ax, bx) + 2, ya = (int) Math.min(ay, by) - 2, yb = (int) Math.max(ay, by) + 2;
            for (int y = ya; y <= yb; y++) for (int x = xa; x <= xb; x++) {
                float px = x + 0.5f - ax, py = y + 0.5f - ay, along = (px * (bx - ax) + py * (by - ay)) / len, side = Math.abs(px * (by - ay) - py * (bx - ax)) / len;
                float a = clamp(half + 0.5f - side) * clamp((along - gap) / s) * clamp((len - gap - along) / s);
                if (a > 0) mix(out, w, h, x, y, 0xE8C27A, a * 0.26f);
            }
        }
        for (int i = 0; i < xy.length; i += 2) {
            float x = x0 + xy[i] * z, y = y0 + xy[i + 1] * z;
            ball(out, w, h, x, y, 2.8f * s, GOLD, 0.16f);
            ball(out, w, h, x, y, (i % 4 == 0 ? 1.0f : 0.8f) * s, 0xFFEFD0, 0.9f);
        }
    }

    /** The moving part, w x h in GUI points; sx / sy = how far it is moved by the mouse, a = 0..1. */
    static void live(Pen p, float w, float h, float sx, float sy, long now, float a) {
        Random r = new Random(77);
        for (int i = 0; i < LIVE; i++) {
            // every one has its own strip of the width, so they never stand together
            float x = (i + r.nextFloat()) / LIVE * w, y = (i * 13 % LIVE + r.nextFloat()) / LIVE * h, big = r.nextFloat(), size = 3f + 5f * big * big;
            double speed = 0.5 + r.nextFloat() * 0.8, from = r.nextFloat() * 6.28;
            int col = tint(r);
            float t = (float) (0.5 + 0.5 * Math.sin(now / 1000.0 * speed + from));
            float light = (0.18f + 0.74f * t * t) * a * calm(x / w, y / h);
            p.dot(true, x + sx, y + sy, size * (0.75f + 0.25f * t), argb(col, light));
        }
        // golden dust rises slowly, everywhere
        for (int i = 0; i < DUST; i++) {
            float u = 0.08f + 0.84f * r.nextFloat(), life = 9f + 8f * r.nextFloat(), from = r.nextFloat(), way = h * (0.14f + 0.20f * r.nextFloat()), size = 1.4f + 1.8f * r.nextFloat();
            float t = (float) ((now / 1000.0 / life + from) % 1.0), x = u * w + 7 * (float) Math.sin(t * 5 + i), y = h * (0.12f + 0.98f * r.nextFloat()) - way * t;
            p.dot(false, x + sx, y + sy, size, argb(0xFFCB62, (float) Math.sin(Math.PI * t) * 0.62f * a * (0.4f + 0.6f * calm(u, y / h))));
        }
        // a shooting star every 6 seconds, always somewhere else
        long round = now / 6000, in = now % 6000;
        if (in >= 950) return;
        Random q = new Random(round * 7919L + 5);
        for (int i = 0; i < 3; i++) q.nextInt();
        boolean left = q.nextBoolean();
        float t = in / 950f, go = 1 - (1 - t) * (1 - t), show = (float) Math.sin(Math.PI * t) * a;
        float ang = 0.30f + q.nextFloat() * 0.25f, way = w * 0.30f, dx = (float) Math.cos(ang) * (left ? 1 : -1), dy = (float) Math.sin(ang);
        float x0 = left ? w * (0.02f + 0.38f * q.nextFloat()) : w * (0.60f + 0.38f * q.nextFloat()), y0 = h * (0.03f + 0.30f * q.nextFloat());
        float hx = x0 + dx * way * go, hy = y0 + dy * way * go, tail = Math.min(way * go, 90f);
        for (int i = 60; i >= 0; i--) {
            float k = i / 60f, l = (1 - k) * (1 - k);
            p.dot(false, hx - dx * tail * k, hy - dy * tail * k, 1.2f + 2.2f * (1 - k), argb(k < 0.25f ? 0xFFFFFF : 0xFFE2A0, 0.60f * l * show));
        }
        p.dot(true, hx, hy, 8f, argb(0xFFFFFF, 0.9f * show));
    }

    private static float band(float u) { return 0.80f - 0.62f * u + 0.06f * (float) Math.sin(u * 6); }
    /** 1 = normal, calmer behind the title and the buttons (middle of the window), soft at the edge. */
    private static float calm(float u, float v) {
        float dx = (u - 0.5f) / 0.32f, dy = (v - 0.42f) / 0.42f, d = Math.min(1f, (dx * dx + dy * dy) * 0.9f);
        return 0.35f + 0.65f * d * d;
    }

    // ---------------- small helpers
    private static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static float soft(float t) { return t * t * (3 - 2 * t); }
    private static int b8(float v) { return v <= 0 ? 0 : v >= 255 ? 255 : (int) v; }
    private static int hash(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 1274126177;
        n = (n ^ n >>> 13) * 1274126177;
        return n ^ n >>> 16;
    }
    /** Soft noise 0..1 in several sizes. */
    private static float fbm(float x, float y, int seed, int layers) {
        float sum = 0, all = 0, a = 1;
        for (int i = 0; i < layers; i++) {
            int ix = (int) Math.floor(x), iy = (int) Math.floor(y), sd = seed * 31 + i;
            float tx = soft(x - ix), ty = soft(y - iy);
            float p = val(ix, iy, sd), q = val(ix + 1, iy, sd), u = val(ix, iy + 1, sd), v = val(ix + 1, iy + 1, sd);
            float m = p + (q - p) * tx, n = u + (v - u) * tx;
            sum += (m + (n - m) * ty) * a; all += a;
            a *= 0.5f;
            float nx = x * 1.62f + y * 1.22f + 17.3f;      // turned a little every time: no straight edges in the clouds
            y = y * 1.62f - x * 1.22f + 9.1f; x = nx;
        }
        return sum / all;
    }
    private static float val(int x, int y, int seed) { return (hash(x, y, seed) & 0xFFFF) / 65535f; }
    private static float at(float[] f, int k, int gw, float tx, float ty) {
        float a = f[k] + (f[k + 1] - f[k]) * tx, b = f[k + gw] + (f[k + gw + 1] - f[k + gw]) * tx;
        return a + (b - a) * ty;
    }
    /** White, a cold one or a golden one. */
    private static int tint(Random r) { int k = r.nextInt(10); return k < 5 ? 0xFFFFFF : k < 8 ? 0xC9DAFF : 0xFFD98A; }
    private static int argb(int rgb, float a) { return Math.max(0, Math.min(255, Math.round(a * 255))) << 24 | rgb; }

    /** A round star with a soft edge, x / y = its middle in real pixels. */
    private static void ball(int[] out, int w, int h, float x, float y, float rad, int rgb, float a) {
        boolean glow = rad > 3f && a < 0.3f;
        for (int j = (int) (y - rad) - 1; j <= y + rad + 1; j++) for (int i = (int) (x - rad) - 1; i <= x + rad + 1; i++) {
            float d = (float) Math.hypot(i + 0.5f - x, j + 0.5f - y), c = glow ? clamp(1 - d / rad) : clamp(rad - d + 0.5f);
            if (c > 0) mix(out, w, h, i, j, rgb, a * c);
        }
    }

    private static void mix(int[] out, int w, int h, int x, int y, int rgb, float a) {
        if (x < 0 || y < 0 || x >= w || y >= h) return;
        int o = out[y * w + x], c = 0xFF;
        for (int sh = 16; sh >= 0; sh -= 8) { int v = o >> sh & 255; c = c << 8 | Math.round(v + ((rgb >> sh & 255) - v) * a); }
        out[y * w + x] = c;
    }
}