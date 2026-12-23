package de.xletxzx.visuals;

import java.util.Random;

/**
 * Pixel wings: every wing is a small picture (feathers, skin between bones, butterfly pattern ...) that is painted here
 * and then turned into thin 3D columns which bend backwards. All drawn by hand for this mod, except the wings made from the
 * free (CC0) pictures in /xletxzx_wings (see CREDITS.txt there).
 */
final class CosmeticsWings {
    private CosmeticsWings() {}

    // ================================================================ a small picture in model pixels
    /** x goes outwards from the back, y goes DOWN (0 = shoulders). Each pixel has a colour and a height (layer). */
    static final class Pix {
        final int w, h;
        final float x0, y0, cell;
        final int[] px;
        final float[] lay;
        Pix(float x0, float y0, float x1, float y1, float cell) {
            this.x0 = x0; this.y0 = y0; this.cell = cell;
            w = Math.max(1, Math.round((x1 - x0) / cell)); h = Math.max(1, Math.round((y1 - y0) / cell));
            px = new int[w * h]; lay = new float[w * h];
        }
        float cx(int i) { return x0 + (i + 0.5f) * cell; }
        float cy(int j) { return y0 + (j + 0.5f) * cell; }
        void set(int i, int j, int col, float layer) {
            if (i < 0 || j < 0 || i >= w || j >= h) return;
            int k = j * w + i;
            if (px[k] != 0 && lay[k] > layer) return;
            px[k] = (col >>> 24) == 0 ? 0xFF000000 | col : col; lay[k] = layer;
        }
        void dot(float x, float y, int col, float layer) { set((int) Math.floor((x - x0) / cell), (int) Math.floor((y - y0) / cell), col, layer); }

        interface Shade { int at(float x, float y); }   // 0 = nothing there
        Pix fill(float layer, Shade s) {
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) { int c = s.at(cx(i), cy(j)); if (c != 0) set(i, j, c, layer); }
            return this;
        }
        Pix line(float ax, float ay, float bx, float by, float t0, float t1, int col, float layer) {
            float dx = bx - ax, dy = by - ay, l2 = Math.max(1e-4f, dx * dx + dy * dy);
            return fill(layer, (x, y) -> {
                float u = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / l2));
                float ex = ax + dx * u - x, ey = ay + dy * u - y, th = (t0 + (t1 - t0) * u) / 2;
                float d2 = ex * ex + ey * ey;
                return d2 > th * th ? 0 : ey > th * 0.35f ? light(col, 1.14f) : ey < -th * 0.35f ? light(col, 0.82f) : col;
            });
        }
        Pix rect(float ax, float ay, float bx, float by, int col, float layer) { return fill(layer, (x, y) -> x >= ax && x < bx && y >= ay && y < by ? col : 0); }
        Pix disc(float mx, float my, float r, int col, float layer) { return fill(layer, (x, y) -> (x - mx) * (x - mx) + (y - my) * (y - my) <= r * r ? col : 0); }
        /** A gear: ring with teeth and a hole. */
        Pix gear(float mx, float my, float r, int teeth, int col, float layer) {
            return fill(layer, (x, y) -> {
                double d = Math.hypot(x - mx, y - my), a = Math.atan2(y - my, x - mx);
                double out = r * (Math.sin(a * teeth) > 0 ? 1.0 : 0.8);
                if (d > out || d < r * 0.38) return 0;
                return d > r * 0.72 ? light(col, 0.85f) : d < r * 0.5 ? light(col, 1.15f) : col;
            });
        }
        /** A filled polygon (points x,y,x,y ...). */
        Pix poly(float layer, Shade s, float... p) {
            return fill(layer, (x, y) -> {
                boolean in = false;
                for (int a = 0, b = p.length - 2; a < p.length; b = a, a += 2)
                    if ((p[a + 1] > y) != (p[b + 1] > y) && x < (p[b] - p[a]) * (y - p[a + 1]) / (p[b + 1] - p[a + 1]) + p[a]) in = !in;
                return in ? s.at(x, y) : 0;
            });
        }
        /** Falls apart: more and more holes between the two heights, a few loose pixels around. Only the lowest layer. */
        Pix dissolve(float from, float to, long seed) {
            Random r = new Random(seed);
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                int k = j * w + i;
                float t = (cy(j) - from) / (to - from), z = r.nextFloat();
                if (px[k] == 0 || lay[k] > 0.5f || t <= 0) continue;
                if (z < Math.min(0.72f, t * 0.85f)) px[k] = 0;
            }
            return this;
        }
        Pix outline(int col) {
            int[] o = px.clone();
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                if (o[j * w + i] == 0) continue;
                boolean e = i == w - 1 || j == 0 || j == h - 1 || o[j * w + i + 1] == 0 || o[(j - 1) * w + i] == 0 || o[(j + 1) * w + i] == 0 || (i > 0 && o[j * w + i - 1] == 0);
                if (e) px[j * w + i] = 0xFF000000 | col;
            }
            return this;
        }
        /** Other colours: the brightness of every pixel picks a colour from dark to light. */
        Pix ramp(int... cols) {
            for (int k = 0; k < px.length; k++) {
                if (px[k] == 0) continue;
                int c = px[k], m = Math.max((c >> 16) & 255, Math.max((c >> 8) & 255, c & 255));
                float f = m / 255f * (cols.length - 1);
                int a = Math.min(cols.length - 2, (int) f);
                px[k] = 0xFF000000 | mix(cols[a], cols[a + 1], f - a);
            }
            return this;
        }
    }

    // ================================================================ colours
    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) r |= Math.round(((a >>> s) & 255) + (((b >>> s) & 255) - ((a >>> s) & 255)) * t) << s;
        return r;
    }
    static int light(int c, float k) {
        int r = c & 0xFF000000;
        for (int s = 16; s >= 0; s -= 8) r |= Math.min(255, Math.round(((c >> s) & 255) * k)) << s;
        return r;
    }
    private static float step(float t, int n) { return Math.round(t * n) / (float) n; }
    private static int a(int rgb, int alpha) { return (alpha << 24) | (rgb & 0xFFFFFF); }
    private static float noise(float x, float y) { double v = Math.sin(x * 12.9898 + y * 78.233) * 43758.5453; return (float) (v - Math.floor(v)); }

    // ================================================================ building stones
    /** One feather: from (ox,oy) in direction ang (0 = outwards, 90 = down, -90 = up). */
    static void feather(Pix p, float ox, float oy, float ang, float len, float wid, int base, int tip, float layer) {
        float ca = (float) Math.cos(Math.toRadians(ang)), sa = (float) Math.sin(Math.toRadians(ang));
        p.fill(layer, (x, y) -> {
            float dx = x - ox, dy = y - oy, t = (dx * ca + dy * sa) / len;
            if (t < 0 || t > 1) return 0;
            float pr = t > 0.72f ? (float) Math.sqrt(Math.max(0, 1 - Math.pow((t - 0.72f) / 0.28f, 2))) : 0.8f + 0.28f * t;
            float s = (-dx * sa + dy * ca) / (wid / 2 * Math.max(0.05f, pr));
            if (Math.abs(s) > 1) return 0;
            int c = mix(base, tip, step(t, 6));
            return s > 0.55f ? light(c, 0.76f) : s < -0.6f ? light(c, 1.1f) : c;
        });
    }

    /** n feathers next to each other along the way (ax,ay) - (bx,by), directions a0..a1, lengths l0..l1. */
    static void fan(Pix p, float ax, float ay, float bx, float by, int n, float a0, float a1, float l0, float l1, float wid, int base, int tip, float layer) {
        for (int i = 0; i < n; i++) {
            float u = n == 1 ? 0 : i / (float) (n - 1);
            feather(p, ax + (bx - ax) * u, ay + (by - ay) * u, a0 + (a1 - a0) * u, l0 + (l1 - l0) * u, wid, base, tip, layer);
        }
    }

    // ================================================================ picture -> 3D
    /** Turns the picture into thin columns on both sides of the back. bend = how much the outside goes back, glow = always bright. */
    static Cosmetics3D.Shape build(String key, String name, Pix p, float angle, float bend, boolean glow) {
        Cosmetics3D.D d = new Cosmetics3D.D(key, name, "wings").g();
        columns(d, p, bend, 2.35f, 0.34f, glow);
        return d.rot(1, 2, 2.6f, 0, -angle, 0, Cosmetics3D.A_FLAP_L).mirror().done();
    }

    static void columns(Cosmetics3D.D d, Pix p, float bend, float zBase, float thick, boolean glow) {
        for (int i = 0; i < p.w; i++) {
            float x = p.x0 + i * p.cell, xm = Math.max(0, x);
            float z = zBase + bend * xm * xm / 100f, xn = Math.max(0, x + p.cell), next = bend * (xn * xn - xm * xm) / 100f;
            int j = 0;
            while (j < p.h) {
                int k = j * p.w + i, c = p.px[k];
                if (c == 0) { j++; continue; }
                float l = p.lay[k];
                int e = j + 1;
                while (e < p.h && p.px[e * p.w + i] == c && p.lay[e * p.w + i] == l) e++;
                float th = thick / 2 + l * 0.13f;
                boolean see = (c >>> 24) < 250;
                Cosmetics3D.Box b = new Cosmetics3D.Box();
                b.x0 = x; b.x1 = x + p.cell; b.y0 = p.y0 + j * p.cell; b.y1 = p.y0 + e * p.cell;
                b.s1 = next;
                b.z0 = z + thick / 2 - th; b.z1 = z + thick / 2 + th; b.col = c; b.glow = glow;
                // faces between two pixels are never seen
                if (j > 0 && p.px[(j - 1) * p.w + i] != 0 && (see || p.lay[(j - 1) * p.w + i] >= l)) b.hide |= 16;
                if (e < p.h && p.px[e * p.w + i] != 0 && (see || p.lay[e * p.w + i] >= l)) b.hide |= 32;
                boolean lf = i > 0, rf = i < p.w - 1;
                for (int q = j; q < e; q++) {
                    if (lf && (p.px[q * p.w + i - 1] == 0 || !see && p.lay[q * p.w + i - 1] < l)) lf = false;
                    if (rf && (p.px[q * p.w + i + 1] == 0 || !see && p.lay[q * p.w + i + 1] < l)) rf = false;
                }
                if (lf) b.hide |= 4;
                if (rf) b.hide |= 8;
                b.pu = new float[]{i / (float) p.w, j / (float) p.h, (i + 1) / (float) p.w, e / (float) p.h};
                if (see) d.s.glass = true;
                d.s.boxes.add(b);
                j = e;
            }
        }
    }

    // ================================================================ kinds of wings
    private static final float C = 0.62f;

    /** Bird wing: bone, three rows of feathers. up = how much it is raised, size 1 = normal. */
    static Cosmetics3D.Shape bird(String key, String name, float size, float up, int bone, int top, int mid, int low, int tip) {
        return build(key, name, birdPix(size, up, bone, top, mid, low, tip), 24, 2.4f, false);
    }
    static Pix birdPix(float s, float up, int bone, int top, int mid, int low, int tip) {
        Pix p = new Pix(0.5f, -17, 21, 19, C);
        float wx = 7.2f * s, wy = -5.4f * s - up * 0.1f, rx = 0.8f, ry = 2.6f;
        fan(p, rx + 0.4f, ry, wx, wy, 6, 92, 74 - up * 0.3f, 7.5f * s, 10.5f * s, 2.5f * s, low, tip, 0);
        fan(p, wx, wy + 0.4f, wx + 1.2f, wy - 0.6f, 8, 72 - up * 0.4f, -26 - up * 0.5f, 12.5f * s, 9.5f * s, 2.6f * s, low, tip, 0.1f);
        fan(p, rx + 0.4f, ry - 0.2f, wx, wy, 6, 90, 72 - up * 0.3f, 4.6f * s, 6.2f * s, 2.3f * s, mid, light(mid, 0.93f), 1);
        fan(p, wx, wy + 0.2f, wx + 1, wy - 0.4f, 6, 70 - up * 0.4f, -20 - up * 0.5f, 7 * s, 5.4f * s, 2.4f * s, mid, light(mid, 0.93f), 1.1f);
        fan(p, rx + 0.4f, ry - 0.4f, wx, wy, 7, 88, 66 - up * 0.3f, 2.5f * s, 3.4f * s, 1.9f * s, top, light(top, 0.94f), 2);
        fan(p, wx, wy, wx + 0.8f, wy - 0.3f, 5, 60 - up * 0.4f, -14 - up * 0.5f, 3.7f * s, 3 * s, 2 * s, top, light(top, 0.94f), 2.1f);
        p.line(rx, ry, wx, wy, 1.5f * s, 1.5f * s, bone, 3);
        return p;
    }

    /** Skin between long bones (dragon, bat ...): claw on top, torn = pixels fall off at the bottom. */
    static Cosmetics3D.Shape skin(String key, String name, float s, int bone, int in, int out, int claw, float torn, boolean glow) {
        return build(key, name, skinPix(s, bone, in, out, claw, torn, key.hashCode()), 26, 2.6f, glow);
    }
    static Pix skinPix(float s, int bone, int in, int out, int claw, float torn, long seed) {
        Pix p = new Pix(0.5f, -15, 20, 17, C);
        float wx = 6.4f * s, wy = -6.2f * s;
        float[][] tip = {{17.5f * s, -3.5f * s}, {16.2f * s, 5.5f * s}, {11.6f * s, 11 * s}, {6 * s, 12.2f * s}, {1.2f, 8.4f * s}};
        for (int f = 0; f < tip.length - 1; f++) {
            float[] t0 = tip[f], t1 = tip[f + 1];
            for (float u = 0; u <= 1; u += 0.012f) {
                float ex = t0[0] + (t1[0] - t0[0]) * u, ey = t0[1] + (t1[1] - t0[1]) * u, bow = 1 - 0.95f * u * (1 - u);
                for (float r = 0; r <= 1; r += 0.018f) {
                    float x = wx + (ex - wx) * r * bow, y = wy + (ey - wy) * r * bow;
                    float edge = Math.min(u, 1 - u);
                    int c = mix(in, out, step(r, 6));
                    if (edge < 0.16f) c = light(c, 0.8f);
                    else if (noise((float) Math.floor(x / C), (float) Math.floor(y / C)) > 0.82f) c = light(c, 1.12f);
                    p.dot(x, y, c, 0);
                }
            }
        }
        p.poly(0, (x, y) -> mix(in, out, 0.2f), 0.8f, 2.4f, wx, wy, 1.2f, 8.4f * s);
        if (torn > 0) p.dissolve(12 * s - torn * 14, 14 * s, seed);
        for (int f = 0; f < tip.length - 1; f++) p.line(wx, wy, tip[f][0], tip[f][1], 1.25f * s, 0.7f, bone, f == 0 ? 2 : 1);
        p.line(0.8f, 2.6f, wx, wy, 1.9f * s, 1.7f * s, bone, 3);
        p.line(wx, wy, wx - 0.6f, wy - 2.2f * s, 1.5f * s, 1.1f, light(bone, 1.15f), 3.2f).line(wx - 0.6f, wy - 2.2f * s, wx + 1.2f, wy - 4.2f * s, 1.1f, 0.65f, claw, 3.4f);
        for (int f = 0; f < 4; f++) p.dot(tip[f][0], tip[f][1], claw, 2.5f);
        return p;
    }

    interface Pattern { int at(float ang, float r, float edge); }   // ang 0..1 inside the lobe, r 0..1 from the body, edge = distance to the rim in pixels

    /** Two lobes (butterfly, fairy, dragonfly): upper and lower wing with a pattern each. */
    static Cosmetics3D.Shape lobes(String key, String name, float upLen, float upAng, float upWid, float loLen, float loAng, float loWid, Pattern up, Pattern lo, boolean glow) {
        Pix p = new Pix(0.5f, -16, 20, 18, C);
        lobe(p, 0.6f, 2.6f, loAng, loWid, loLen, lo, 0);
        lobe(p, 0.6f, 1.6f, upAng, upWid, upLen, up, 0.6f);
        return build(key, name, p, 22, 1.2f, glow);
    }
    static void lobe(Pix p, float ox, float oy, float mid, float wid, float len, Pattern pt, float layer) {
        p.fill(layer, (x, y) -> {
            float dx = x - ox, dy = y - oy, r = (float) Math.hypot(dx, dy);
            float an = (float) Math.toDegrees(Math.atan2(dy, dx)), u = (an - mid) / wid + 0.5f;
            if (u <= 0 || u >= 1) return 0;
            float max = len * (float) Math.pow(Math.sin(Math.PI * u), 0.42);
            if (r > max) return 0;
            float side = r * (float) Math.sin(Math.toRadians(Math.min(u, 1 - u) * wid));
            return pt.at(u, r / max, Math.min(max - r, side + 0.35f));
        });
    }
    /** Butterfly pattern: dark rim with light spots, veins, colours from the body to the outside. */
    static Pattern fly(int rim, int spot, int veins, int... cols) {
        return (u, r, e) -> {
            if (e < 0.9f) return rim;
            if (e < 2.1f && r > 0.72f) return (Math.floor(u * 9) % 2 == 0) ? spot : rim;
            float v = u * veins;
            if (r > 0.3f && Math.abs(v - Math.round(v)) * r < 0.075f) return rim;
            float f = r * (cols.length - 0.01f);
            return cols[Math.min(cols.length - 1, (int) f)];
        };
    }
    static Pattern glassy(int col, int vein, int alpha) {
        return (u, r, e) -> {
            if (e < 0.75f) return a(vein, 235);
            float v = u * 5;
            if (r > 0.18f && Math.abs(v - Math.round(v)) * r < 0.06f) return a(vein, 220);
            return a(mix(col, 0xFFFFFF, step(r, 4) * 0.5f), alpha);
        };
    }

    /** Four separate wings with scales and a strong front edge (angel / fallen angel). */
    static Cosmetics3D.Shape four(String key, String name, int edge, int base, int tip) {
        Pix p = new Pix(0.5f, -17, 19, 17, C);
        Pix.Shade sc = (x, y) -> {
            int row = (int) Math.floor((y + 40) / (C * 3)), i = (int) Math.floor((x + (row % 2) * C * 2) / C), j = (int) Math.floor((y + 40) / C) % 3;
            int m = Math.floorMod(i, 4);
            int c = mix(base, tip, step(Math.min(1, (float) Math.hypot(x, y - 1) / 15f), 5));
            return j == 2 && m != 1 && m != 2 ? light(c, 0.72f) : j == 2 ? light(c, 0.86f) : c;
        };
        p.poly(0, sc, 1.2f, 0.4f, 2.6f, -7, 7.2f, -15, 9.4f, -11.5f, 10.4f, -7, 9.6f, -3.6f, 7, -1, 3.6f, 1.2f);
        fan(p, 5.2f, -11, 8.6f, -4.4f, 5, -24, 26, 6.4f, 4.6f, 2.3f, base, tip, 0.1f);
        p.line(1, 1, 2.8f, -7, 1.5f, 1.5f, edge, 2).line(2.8f, -7, 7.4f, -15.2f, 1.5f, 0.8f, edge, 2);
        p.poly(0, sc, 1.2f, 3.4f, 7.6f, 3, 13.6f, 7, 12, 10.6f, 8.6f, 12.8f, 4.6f, 12, 1.6f, 9);
        fan(p, 12, 7.6f, 3.4f, 9, 6, 40, 92, 4.6f, 4.8f, 2.4f, base, tip, 0.1f);
        p.line(1, 3.2f, 7.6f, 2.6f, 1.5f, 1.5f, edge, 2).line(7.6f, 2.6f, 15, 7.6f, 1.5f, 0.8f, edge, 2);
        return build(key, name, p, 22, 2, false);
    }

    /** Loose blades like a fan (crystal, energy, metal). */
    static Cosmetics3D.Shape blades(String key, String name, int n, float a0, float a1, float l0, float l1, float wid, int in, int out, int rim, int alpha, boolean glow) {
        Pix p = new Pix(0.5f, -17, 21, 18, C);
        for (int i = 0; i < n; i++) {
            float u = i / (float) (n - 1), an = (float) Math.toRadians(a0 + (a1 - a0) * u), len = l0 + (l1 - l0) * u, ca = (float) Math.cos(an), sa = (float) Math.sin(an);
            p.fill(i % 2 * 0.4f, (x, y) -> {
                float dx = x - 1, dy = y - 1.6f, t = ((dx * ca + dy * sa) - 2.4f) / len, s = (-dx * sa + dy * ca);
                if (t < 0 || t > 1) return 0;
                float hw = wid / 2 * (t < 0.62f ? 0.35f + t * 1.05f : (1 - t) / 0.38f);
                if (Math.abs(s) > hw) return 0;
                return hw - Math.abs(s) < 0.55f ? a(rim, 255) : a(mix(in, out, step(t, 5)), s < 0 ? alpha : Math.max(40, alpha - 30));
            });
        }
        p.disc(1.6f, 1.8f, 1.7f, a(rim, 255), 1);
        return build(key, name, p, 22, 1.6f, glow);
    }

    // ================================================================ from the free pictures
    private static java.awt.image.BufferedImage res(String n) {
        try (java.io.InputStream in = CosmeticsWings.class.getResourceAsStream("/xletxzx_wings/" + n)) { return in == null ? null : javax.imageio.ImageIO.read(in); }
        catch (Throwable t) { return null; }
    }
    /** Cuts x0..x1, y0..y1 out of a picture; x0 is the side at the back. top = height of the upper edge. */
    private static Pix cut(java.awt.image.BufferedImage im, int x0, int y0, int x1, int y1, float cell, float top) {
        Pix p = new Pix(0.6f, top, 0.6f + (x1 - x0 + 1) * cell, top + (y1 - y0 + 1) * cell, cell);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) { int c = im.getRGB(x, y); if ((c >>> 24) > 100) p.set(x - x0, y - y0, 0xFF000000 | c, 0); }
        return p;
    }

    static void addAll(java.util.List<Cosmetics3D.Shape> l) {
        // ---- like in the pictures of the user (own designs)
        l.add(skin("w_frostdragon", "Frost Dragon Wings", 1, 0x8FB4CC, 0xDDF2FF, 0x9CC8E4, 0xF4FCFF, 0.62f, false));
        l.add(skin("w_voiddragon", "Void Dragon Wings", 0.95f, 0x241630, 0xE58CFF, 0x4A1C72, 0xE8DCF4, 0.6f, false));
        l.add(skin("w_emberdragon", "Ember Dragon Wings", 1, 0x6E2410, 0xFFE9A0, 0xC8641C, 0x3A1408, 0.62f, false));
        l.add(four("w_seraph", "Seraph Wings", 0xF6F6F2, 0xFFFFFF, 0xD6D8DE));
        l.add(four("w_fallen", "Fallen Angel Wings", 0x0A0A0C, 0x6A6A72, 0x2C2C32));
        l.add(steam());
        l.add(lobes("w_prism", "Prism Butterfly", 18, -40, 82, 13.5f, 48, 88, fly(0x1C1238, 0xE88CF0, 7, 0xF4E070, 0xF4E070, 0xF09AC0, 0x9A7CF0, 0x58C8E8, 0xE070D0),
            fly(0x1C1238, 0x8CF0B0, 6, 0xF0A0A0, 0xF4E070, 0x70E0C0, 0x7098F0, 0xC070E0), false));

        // ---- birds
        l.add(bird("w_archangel", "Archangel Wings", 1.12f, 40, 0xFFF4D0, 0xFFFFFF, 0xFFF6DC, 0xF4E4B0, 0xE8C860));
        l.add(bird("w_swan", "Swan Wings", 1, 10, 0xFFFFFF, 0xFFFFFF, 0xF2F6FC, 0xE2EAF6, 0xC8D6EA));
        l.add(bird("w_eagle", "Eagle Wings", 1.1f, 25, 0x6A4422, 0x8A5C30, 0x6E4626, 0x4C301A, 0x2A1A10));
        l.add(bird("w_owl", "Owl Wings", 0.95f, 5, 0xC8A878, 0xD8BC90, 0xA8845A, 0x7E5E3E, 0xE4D4B4));
        l.add(bird("w_macaw", "Macaw Wings", 1, 20, 0xC81E1E, 0xE8302A, 0xF4C82A, 0x2A8AE0, 0x1A3EA0));
        l.add(bird("w_bluejay", "Blue Jay Wings", 0.95f, 15, 0x3C78D0, 0x5AA0F0, 0x3A7AD8, 0x22509C, 0xF0F6FF));
        l.add(bird("w_flamingo", "Flamingo Wings", 1, 20, 0xF47AA0, 0xFFA8C4, 0xF87CA4, 0xE8507E, 0x3A2430));
        l.add(bird("w_crow", "Crow Wings", 1.05f, 20, 0x14141C, 0x2A2C3A, 0x20222E, 0x161824, 0x3A4468));
        l.add(bird("w_blood", "Blood Raven Wings", 1.05f, 30, 0x24080C, 0x3A0C12, 0x6A1018, 0xA01420, 0xE83038));
        l.add(bird("w_aurora", "Aurora Wings", 1.05f, 30, 0x3AF0B0, 0x7CF8D0, 0x40D8E0, 0x5A7CF0, 0xB060F0));
        l.add(bird("w_sunset", "Sunset Wings", 1.05f, 25, 0xFFE07A, 0xFFD060, 0xFF9A4A, 0xF0587A, 0x7A3AA8));
        l.add(bird("w_mint", "Mint Wings", 1, 15, 0xE8FFF4, 0xDCFFF0, 0xB0F4D8, 0x80E0BC, 0x48B898));
        l.add(bird("w_sakura", "Sakura Wings", 1, 25, 0xFFF0F6, 0xFFF4F8, 0xFFD4E4, 0xFFB0CC, 0xF07AA8));
        l.add(bird("w_toxic", "Toxic Wings", 1, 25, 0x1C2A14, 0x2C4418, 0x4A7A1C, 0x7CC824, 0xD8FF5A));
        l.add(bird("w_royal", "Royal Wings", 1.1f, 35, 0xE8C040, 0xFFE27A, 0x6A3AC8, 0x4A22A0, 0xFFD65A));
        l.add(bird("w_tinyangel", "Tiny Angel Wings", 0.6f, 20, 0xFFFFFF, 0xFFFFFF, 0xFFF4FA, 0xF0E4F4, 0xE0C8E8));
        l.add(peacock());
        l.add(halfHalf());

        // ---- skin wings
        l.add(skin("w_nether", "Nether Dragon Wings", 1.08f, 0x2A0C0C, 0xFF7A2A, 0x8C1414, 0xFFC04A, 0, false));
        l.add(skin("w_emerald", "Emerald Dragon Wings", 1.08f, 0x145C34, 0x7CF0A0, 0x1E9850, 0xF4E4A0, 0, false));
        l.add(skin("w_sapphire", "Sapphire Dragon Wings", 1.08f, 0x16306E, 0x7CC8FF, 0x2458C0, 0xE8F4FF, 0, false));
        l.add(skin("w_golddragon", "Golden Dragon Wings", 1.08f, 0xA87414, 0xFFF0A0, 0xE0A828, 0xFFFFFF, 0, false));
        l.add(skin("w_pumpkin", "Pumpkin Bat Wings", 0.85f, 0x1E1420, 0xFFA030, 0xD85C10, 0x7CE040, 0, false));
        l.add(skin("w_vampire", "Vampire Wings", 0.95f, 0x101014, 0xA01024, 0x2A0A12, 0xE8E8F0, 0, false));
        l.add(skin("w_ghost", "Ghost Wings", 1, 0xBFD8E8, 0xF4FCFF, 0x8CC4DC, 0xFFFFFF, 0.8f, true));
        l.add(skin("w_ender", "Ender Wings", 1.1f, 0x18181C, 0x6A6472, 0x34303C, 0xE079FA, 0, false));
        l.add(bones());

        // ---- insects and fairies
        l.add(lobes("w_monarch", "Monarch Wings", 17, -38, 84, 12.5f, 48, 90, fly(0x1A1210, 0xFFFFFF, 6, 0xF88A20, 0xF07814, 0xE86810), fly(0x1A1210, 0xFFFFFF, 5, 0xFFA030, 0xF08018), false));
        l.add(lobes("w_morpho", "Blue Morpho Wings", 17, -38, 84, 12.5f, 48, 90, fly(0x0C1020, 0xBFE8FF, 6, 0x2A6CF0, 0x3A8CFF, 0x6AC0FF), fly(0x0C1020, 0xBFE8FF, 5, 0x2A6CF0, 0x4AA0FF), false));
        l.add(luna());
        l.add(lobes("w_rosefly", "Rose Butterfly", 16, -38, 84, 12, 48, 90, fly(0x7A1A48, 0xFFFFFF, 6, 0xFFC8DC, 0xFF9AC0, 0xF0609A), fly(0x7A1A48, 0xFFFFFF, 5, 0xFFC8DC, 0xFF80B0), false));
        l.add(lobes("w_nightfly", "Night Butterfly", 17, -38, 84, 12.5f, 48, 90, fly(0x0A0814, 0x9A6CFF, 6, 0x3A1E6A, 0x2A164E, 0x1C1036), fly(0x0A0814, 0x5AE0FF, 5, 0x3A1E6A, 0x1C1036), false));
        l.add(lobes("w_dragonfly", "Dragonfly Wings", 19, -20, 26, 17.5f, 14, 28, glassy(0x8CE8F0, 0x2A8C9A, 110), glassy(0xA0F0D0, 0x2A8C9A, 110), false));
        l.add(lobes("w_pixie", "Pixie Wings", 17, -48, 58, 12, 36, 60, glassy(0xFFB0F0, 0xE060C0, 120), glassy(0xB0C8FF, 0x8080E8, 120), true));
        l.add(lobes("w_forest", "Forest Fairy Wings", 17, -44, 62, 12.5f, 40, 64, glassy(0xB8F88C, 0x4A9A2A, 130), glassy(0xE8F88C, 0x4A9A2A, 130), true));
        l.add(lobes("w_frostfairy", "Frost Fairy Wings", 17, -46, 60, 12, 38, 60, glassy(0xD8F4FF, 0x9AD0F4, 130), glassy(0xE8FCFF, 0x9AD0F4, 130), true));

        // ---- blades, crystals, tech
        l.add(blades("w_amethyst", "Amethyst Wings", 6, -62, 58, 15, 10, 4, 0x7A3AD0, 0xE0B0FF, 0xF0D8FF, 200, false));
        l.add(blades("w_diamond", "Diamond Wings", 6, -62, 58, 15, 10, 4, 0x2AA8B8, 0xB0FFF8, 0xE8FFFF, 200, false));
        l.add(blades("w_neonblue", "Neon Blades Blue", 5, -52, 44, 16, 11, 2.6f, 0x0A2A6A, 0x3AB8FF, 0x8CF0FF, 170, true));
        l.add(blades("w_neonred", "Neon Blades Red", 5, -52, 44, 16, 11, 2.6f, 0x5A0A1A, 0xFF3A4A, 0xFFB0A0, 170, true));
        l.add(blades("w_neonpink", "Neon Blades Pink", 5, -52, 44, 16, 11, 2.6f, 0x5A0A5A, 0xFF4AE0, 0xFFC0FF, 170, true));
        l.add(blades("w_holo", "Hologram Wings", 7, -60, 60, 14.5f, 11, 3.2f, 0x3AF0C0, 0x8CFFE8, 0xD8FFF8, 90, true));
        l.add(blades("w_steel", "Steel Blade Wings", 7, -58, 56, 15, 10.5f, 2.9f, 0x6A727E, 0xC8D0DC, 0xF0F4FA, 255, false));
        l.add(leaf());
        l.add(flame("w_inferno", "Inferno Wings", 0xFFF4A0, 0xFFB020, 0xF0501A, 0xA01810));
        l.add(flame("w_soulfire", "Soul Fire Wings", 0xE8FFFF, 0x6AF0F0, 0x1EA8C8, 0x0E4A78));
        l.add(candy());
        l.add(snow());
        l.add(hearts());
        l.add(cloud());

        free(l);
    }

    // ---------------------------------------------------------------- single ones
    private static Cosmetics3D.Shape steam() {
        Pix p = new Pix(0.5f, -12, 21, 12, C);
        int wood = 0x8A5432, br = 0xD8A03A;
        fan(p, 6.5f, -3.6f, 17, -4.4f, 5, 112, 26, 7.6f, 6, 3.4f, 0xF6EEDC, 0xD8CCB0, 0);
        fan(p, 6.5f, -3.4f, 15, -4.2f, 4, 112, 36, 4, 3.4f, 2.8f, 0xFFFAF0, 0xE8DCC4, 1);
        p.gear(7, -5, 4.3f, 10, br, 1.6f);
        p.line(6.5f, -4.4f, 19.4f, -5.2f, 1.9f, 1.3f, wood, 2.4f).line(0.9f, 3.4f, 6.8f, -4, 1.8f, 1.8f, wood, 2.4f);
        for (float x : new float[]{10, 14, 18}) p.rect(x, -6.2f, x + 0.8f, -3.6f, br, 2.8f);
        p.rect(5.4f, -6.2f, 8.6f, -2.9f, 0x4A3222, 3).rect(6.2f, -5.4f, 7.8f, -3.7f, 0x6AD8B0, 3.3f);
        p.rect(0.6f, 2, 3, 5, 0x5A4030, 3).rect(1.2f, 2.7f, 2.4f, 4.2f, 0x5AA088, 3.3f);
        return build("w_steam", "Steampunk Wings", p, 18, 1.5f, false);
    }
    private static Cosmetics3D.Shape peacock() {
        Pix p = new Pix(0.5f, -18, 20, 17, C);
        for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 8 - ring; i++) {
            float an = -78 + i * (ring == 0 ? 20 : 22) + ring * 8, len = ring == 0 ? 15.5f : 10.5f;
            feather(p, 1, 2, an, len, 3, 0x1E7A5A, 0x2AC87A, ring);
            float r = len - 1.9f, ex = 1 + (float) Math.cos(Math.toRadians(an)) * r, ey = 2 + (float) Math.sin(Math.toRadians(an)) * r;
            p.disc(ex, ey, 1.6f, 0xE8C040, ring + 0.3f).disc(ex, ey, 1.15f, 0x2AB0E0, ring + 0.5f).disc(ex, ey, 0.62f, 0x1A2A8C, ring + 0.7f);
        }
        p.disc(1.8f, 2, 2.2f, 0x1A5AC0, 3);
        return build("w_peacock", "Peacock Wings", p, 18, 1.4f, false);
    }
    /** One side angel, the other side demon. */
    private static Cosmetics3D.Shape halfHalf() {
        Cosmetics3D.Shape a = bird("w_halfhalf", "Half Angel, Half Demon", 1.02f, 25, 0xFFFFFF, 0xFFFFFF, 0xF2F4FA, 0xE2E6F0, 0xC8D0E0);
        Cosmetics3D.Shape b = skin("w_halfb", "", 1.02f, 0x1A0A0C, 0xC81E2A, 0x4A0C14, 0xF0E0D0, 0, false);
        a.boxes.removeIf(x -> x.anim != Cosmetics3D.A_FLAP_L);
        for (Cosmetics3D.Box x : b.boxes) if (x.anim == Cosmetics3D.A_FLAP_R) a.boxes.add(x);
        a.bounds();
        return a;
    }
    private static Cosmetics3D.Shape bones() {
        Pix p = new Pix(0.5f, -15, 20, 17, C);
        int w = 0xEDE6D2;
        float[][] t = {{18, -5}, {17, 4}, {12.5f, 10.5f}, {7, 12.5f}};
        for (int i = 0; i < t.length; i++) {
            float mx = 6.4f + (t[i][0] - 6.4f) * 0.52f, my = -6.2f + (t[i][1] + 6.2f) * 0.44f - 0.8f;
            p.line(6.4f, -6.2f, mx, my, 1.1f, 1, w, 1).line(mx, my, t[i][0], t[i][1], 1, 0.7f, light(w, 0.9f), 1).disc(mx, my, 0.95f, 0xFFFFFF, 1.6f);
        }
        p.line(0.9f, 2.6f, 6.4f, -6.2f, 1.5f, 1.5f, w, 2).disc(6.4f, -6.2f, 1.4f, 0xFFFFFF, 2.5f).line(6.4f, -6.4f, 7.6f, -10.4f, 1.1f, 0.6f, 0xCFC4A8, 2.6f);
        return build("w_bones", "Skeleton Wings", p, 24, 2.4f, false);
    }
    private static Cosmetics3D.Shape luna() {
        Pix p = new Pix(0.5f, -16, 20, 20, C);
        lobe(p, 0.6f, 2.8f, 62, 74, 11, fly(0x6A9A5A, 0xF4FFE0, 4, 0xD8F8B8, 0xB8ECA0), 0);
        p.line(5, 11, 7.4f, 15.5f, 3, 1.7f, 0xB8ECA0, 0).line(7.4f, 15.5f, 6.6f, 19.6f, 1.7f, 1, 0x8CC87A, 0);
        lobe(p, 0.6f, 1.6f, -34, 78, 17.5f, fly(0x8A5A78, 0xD8F8B8, 5, 0xE8FFD0, 0xC8F4AC, 0xB0E498), 0.6f);
        p.disc(9.4f, -4.6f, 1.35f, 0xE8B040, 1).disc(9.4f, -4.6f, 0.75f, 0x4A2A50, 1.3f).disc(5.4f, 8, 1.1f, 0xE8B040, 1).disc(5.4f, 8, 0.6f, 0x4A2A50, 1.3f);
        return build("w_luna", "Luna Moth Wings", p, 22, 1.2f, false);
    }
    private static Cosmetics3D.Shape leaf() {
        Pix p = new Pix(0.5f, -16, 20, 16, C);
        int[] g = {0x3E8E2E, 0x5AB03C, 0x2F7426, 0x74C64A};
        for (int i = 0; i < 7; i++) {
            float an = -66 + i * 21, len = 15 - Math.abs(i - 2) * 1.3f, ca = (float) Math.cos(Math.toRadians(an)), sa = (float) Math.sin(Math.toRadians(an));
            int c = g[i % 4];
            p.fill(i % 2 * 0.6f, (x, y) -> {
                float dx = x - 1, dy = y - 1.8f, t = (dx * ca + dy * sa) / len, s = -dx * sa + dy * ca;
                if (t < 0.08f || t > 1) return 0;
                float hw = 2.7f * (float) Math.sin(Math.PI * Math.pow(t, 0.8));
                if (Math.abs(s) > hw) return 0;
                if (Math.abs(s) < 0.34f) return light(c, 1.5f);
                float v = t * len - Math.abs(s) * 0.9f;
                return v - Math.floor(v / 2) * 2 < 0.55f ? light(c, 1.2f) : hw - Math.abs(s) < 0.5f ? light(c, 0.78f) : c;
            });
        }
        p.line(0.8f, 3.4f, 5, -4, 1.3f, 0.8f, 0x6A4426, 2);
        for (float[] b : new float[][]{{5.6f, -5}, {8.6f, 1.5f}, {4.6f, 6}}) p.disc(b[0], b[1], 0.95f, 0xE8343A, 2);
        return build("w_leaf", "Jungle Leaf Wings", p, 22, 1.8f, false);
    }
    private static Cosmetics3D.Shape flame(String key, String name, int c0, int c1, int c2, int c3) {
        Pix p = new Pix(0.5f, -17, 20, 16, C);
        int[] c = {c0, c1, c2, c3};
        for (int i = 0; i < 9; i++) {
            float an = -80 + i * 18.5f, len = (i % 2 == 0 ? 16 : 11.5f) - i * 0.35f;
            for (int k = 3; k >= 0; k--) {
                float l = len * (0.4f + k * 0.2f), w = 1.3f + k * 0.95f;
                double ra = Math.toRadians(an);
                for (float t = 0; t <= 1; t += 0.03f) {
                    float bend = (float) Math.sin(t * 5 + i) * 0.7f * t, r = 0.6f + t * l;
                    float px = 1 + (float) (Math.cos(ra) * r - Math.sin(ra) * bend), py = 2 + (float) (Math.sin(ra) * r + Math.cos(ra) * bend);
                    float hw = w / 2 * (float) Math.pow(1 - t, 0.7) + 0.2f;
                    for (float q = -hw; q <= hw; q += 0.3f) p.dot(px - (float) Math.sin(ra) * q, py + (float) Math.cos(ra) * q, c[k], (3 - k) * 0.5f);
                }
            }
        }
        return build(key, name, p, 24, 2, true);
    }
    private static Cosmetics3D.Shape candy() {
        Pix p = new Pix(0.5f, -16, 20, 14, C);
        Pix.Shade st = (x, y) -> Math.floorMod((int) Math.floor((x + y) / 1.5f), 2) == 0 ? 0xF4F4F4 : 0xE02430;
        for (int i = 0; i < 5; i++) {
            double an = Math.toRadians(-56 + i * 26); float len = 15.5f - i * 1.5f;
            for (float t = 0; t <= 1; t += 0.01f) {
                float cx = 1 + (float) Math.cos(an) * len * t, cy = 2 + (float) Math.sin(an) * len * t;
                if (t > 0.86f) cy += (t - 0.86f) * 18;
                for (float dx = -0.8f; dx <= 0.8f; dx += 0.4f) for (float dy = -0.8f; dy <= 0.8f; dy += 0.4f) p.dot(cx + dx, cy + dy, st.at(cx + dx + i, cy + dy), i % 2);
            }
        }
        p.disc(2.2f, 2, 2.1f, 0x1E9A44, 2.5f).disc(2.2f, 2, 0.95f, 0xFFD23D, 3);
        return build("w_candy", "Candy Cane Wings", p, 22, 1.8f, false);
    }
    private static Cosmetics3D.Shape snow() {
        Pix p = new Pix(0.5f, -15, 20, 15, C);
        float ox = 8.6f, oy = -1.2f;
        for (int i = 0; i < 8; i++) {
            double an = Math.PI * i / 4 + 0.2; float ca = (float) Math.cos(an), sa = (float) Math.sin(an), l = i % 2 == 0 ? 11 : 7.6f;
            p.line(ox, oy, ox + ca * l, oy + sa * l, 1.1f, 0.8f, 0xE8F8FF, 1);
            for (float t : new float[]{0.45f, 0.72f}) for (int s = -1; s <= 1; s += 2) {
                double bn = an + s * 0.9; float bl = l * 0.3f;
                p.line(ox + ca * l * t, oy + sa * l * t, ox + ca * l * t + (float) Math.cos(bn) * bl, oy + sa * l * t + (float) Math.sin(bn) * bl, 0.85f, 0.7f, 0xA8DCF8, 0);
            }
        }
        p.disc(ox, oy, 2, 0x7AC4F0, 2).disc(ox, oy, 1, 0xFFFFFF, 2.4f).line(0.8f, 2.8f, ox, oy, 1.2f, 1.2f, 0xCDEEFF, 0.5f);
        return build("w_snow", "Snowflake Wings", p, 20, 1.4f, true);
    }
    private static Cosmetics3D.Shape hearts() {
        Pix p = new Pix(0.5f, -14, 20, 14, C);
        float[][] h = {{9.6f, -5, 5.6f}, {14.6f, 3.4f, 3.6f}, {6.4f, 5.6f, 3.8f}, {2.4f, 0.6f, 2.2f}};
        int[] c = {0xF0304A, 0xFF7AA8, 0xFF4A78, 0xFFC0D4};
        for (int i = 0; i < 4; i++) {
            float[] q = h[i]; int col = c[i];
            p.fill(i * 0.5f, (x, y) -> {
                double u = (x - q[0]) / q[2] * 1.2, v = -(y - q[1]) / q[2] * 1.2 + 0.1, k = u * u + v * v - 1;
                if (k * k * k - u * u * v * v * v > 0) return 0;
                return u < -0.25 && v > 0.35 && u * u + v * v < 0.75 ? light(col, 1.4f) | 0x202020 : v < -0.35 ? light(col, 0.82f) : col;
            });
        }
        return build("w_hearts", "Heart Wings", p, 20, 1.6f, false);
    }
    private static Cosmetics3D.Shape cloud() {
        Pix p = new Pix(0.5f, -14, 20, 14, C);
        float[][] q = {{3.2f, 1.5f, 3.4f}, {7.4f, -2.6f, 4.6f}, {12.2f, -5.6f, 4.4f}, {16.4f, -7.6f, 2.8f}, {11, 1, 4.2f}, {15, -1.6f, 3.4f}, {6.4f, 4.6f, 3.4f}};
        p.fill(0, (x, y) -> {
            for (float[] c : q) if (Math.hypot(x - c[0], y - c[1]) < c[2]) return Math.hypot(x - c[0] + 0.8f, y - c[1] + 1.1f) < c[2] * 0.75f ? 0xFFFFFF : y > c[1] + c[2] * 0.45f ? 0xC4D4EA : 0xE8F0FA;
            return 0;
        });
        for (float[] s : new float[][]{{9.4f, -3}, {14, -4.6f}, {5, 2.4f}}) p.disc(s[0], s[1], 0.9f, 0xFFE27A, 1);
        return build("w_cloud", "Cloud Wings", p, 20, 1.6f, false);
    }

    /** Wings from free pictures of OpenGameArt (CC0 - no rights reserved). */
    private static void free(java.util.List<Cosmetics3D.Shape> l) {
        java.awt.image.BufferedImage f = res("feather.png"), b = res("butterflies.png");
        if (f != null) {
            l.add(build("w_f_white", "Pixel Angel Wings", wing(f), 24, 2, false));
            l.add(build("w_f_gold", "Pixel Golden Wings", wing(f).ramp(0x3A2408, 0x8A5A10, 0xE0A828, 0xFFF0A0), 24, 2, false));
            l.add(build("w_f_dark", "Pixel Dark Wings", wing(f).ramp(0x000000, 0x1A1420, 0x3A3048, 0x6A5A86), 24, 2, false));
            l.add(build("w_f_red", "Pixel Crimson Wings", wing(f).ramp(0x1A0406, 0x6A0C14, 0xC82430, 0xFF8A80), 24, 2, false));
            l.add(build("w_f_blue", "Pixel Sky Wings", wing(f).ramp(0x0A1830, 0x1E4C9A, 0x4AA0F0, 0xD0F0FF), 24, 2, false));
            l.add(build("w_f_pink", "Pixel Candy Wings", wing(f).ramp(0x4A1038, 0xB03A84, 0xFF8AC8, 0xFFE8F8), 24, 2, false));
        }
        if (b != null) {
            String[] n = {"Swallowtail Wings", "Copper Butterfly", "Ruby Butterfly", "Zebra Butterfly", "Pixel Monarch", "Birdwing Butterfly", "Pixel Morpho", "Lime Butterfly", "Violet Butterfly"};
            int[][] r = {{5, 5, 31, 28}, {36, 13, 54, 26}, {56, 14, 74, 27}, {75, 3, 107, 22}, {115, 3, 153, 33}, {4, 33, 34, 55}, {40, 31, 78, 58}, {85, 38, 109, 57}, {119, 37, 145, 59}};
            for (int i = 0; i < n.length; i++) {
                int mid = (r[i][0] + r[i][2] + 1) / 2, hh = r[i][3] - r[i][1] + 1, ww = r[i][2] - mid;
                float cell = Math.min(1.15f, 13.5f / ww);
                Pix p = cut(b, mid + 1, r[i][1], r[i][2], r[i][3], cell, 1.5f - hh * cell * 0.52f);
                feelers(p);
                l.add(build("w_b" + i, n[i], p, 22, 1.4f, false));
            }
        }
    }
    private static Pix wing(java.awt.image.BufferedImage f) { return cut(f, 0, 0, 31, 31, 0.6f, -14); }
    /** Takes away the feelers: single dark pixels next to the body above the wing. */
    private static void feelers(Pix p) {
        for (int i = 0; i < Math.min(7, p.w); i++) for (int j = 0; j < p.h / 2; j++) {
            int k = j * p.w + i, c = p.px[k];
            if (c == 0) continue;
            int run = 0;
            while (j + run < p.h && p.px[k + run * p.w] != 0) run++;
            if (run <= 3) { for (int q = 0; q < run; q++) p.px[k + q * p.w] = 0; j += run; } else break;
        }
    }
}
