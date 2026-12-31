import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/**
 * Paints the big scene skies of Extras > Custom Sky (planets, black hole, silk ... all own work, plain maths). They look the
 * same by day and night, so every one is a single picture: <n>p.jpg, plus <n>t.jpg (menu) and <n>s.bin (free sky for the stars).
 *   javac -d out SkyBake.java SceneBake.java ; java -Xmx900m -cp out SceneBake <out folder> [sheet]
 */
public class SceneBake {
    interface Paint { void at(float[] c, float x, float y, float z); }   // c = colour 0..255, c[3] = how much free sky (stars)
    record Scene(String name, int horizon, float stars, Paint art) {}
    static final int FIRST = 25;   // number of the first scene in skies.txt

    static float h(int a, int b) { return SkyBake.hash(a, b, 7, 91); }
    static float fbm(float x, float y, float z, int s, int o) { return SkyBake.fbm(x, y, z, s, o); }
    static float cl(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static float sm(float a, float b, float v) { return SkyBake.smooth(a, b, v); }
    static int mix(int a, int b, float t) { return SkyBake.mix(a, b, t); }
    static void set(float[] c, int col) { c[0] = col >> 16 & 255; c[1] = col >> 8 & 255; c[2] = col & 255; }
    static void over(float[] c, int col, float a) { SkyBake.over(c, col, a); }
    static void add(float[] c, int col, float a) { if (a > 0) { c[0] += (col >> 16 & 255) * a; c[1] += (col >> 8 & 255) * a; c[2] += (col & 255) * a; } }
    static float exp(float v) { return (float) Math.exp(v); }
    static float sin(double v) { return (float) Math.sin(v); }
    static int ramp(float t, int... p) { t = cl(t) * (p.length - 1); int i = Math.min(p.length - 2, (int) t); return mix(p[i], p[i + 1], t - i); }

    /** A place in the sky: direction (turned by az, el above the horizon) and the flat coordinates around it. */
    static final class Spot {
        final float ox, oy, oz, rx, rz, ux, uy, uz;
        Spot(float az, float el) {
            float ce = (float) Math.cos(el), se = (float) Math.sin(el), sa = (float) Math.sin(az), ca = (float) Math.cos(az);
            ox = ce * sa; oy = se; oz = ce * ca; rx = ca; rz = -sa; ux = -se * sa; uy = ce; uz = -se * ca;
        }
        float t(float x, float y, float z) { return x * ox + y * oy + z * oz; }
        float px(float x, float y, float z) { return x * rx + z * rz; }
        float py(float x, float y, float z) { return x * ux + y * uy + z * uz; }
    }
    static final float AZ = 1.0f, EL = .56f;
    static final Spot MAIN = new Spot(AZ, EL);

    // ------------------------------------------------------------ silk: wide bands of cloth that turn around themselves
    static void silk(float[] c, float x, float y, float z, boolean colour) {
        for (int k = 0; k < 8; k++) {
            float a = h(k, 1) * 6.28f, e = .15f + h(k, 2) * 1.1f, tw = h(k, 3) * 6.28f;
            Spot s = new Spot(a, e); float t = s.t(x, y, z); if (t < -.25f) continue;
            float p = s.px(x, y, z), q = s.py(x, y, z), ct = (float) Math.cos(tw), st = (float) Math.sin(tw), u = p * ct + q * st, v = -p * st + q * ct;
            v -= .20f * sin(u * 2.3f + k) + .09f * sin(u * 4.1f + k * 2.1f);
            float turn = u * (1.5f + h(k, 5) * 1.4f) + h(k, 6) * 6.28f, wide = (.055f + .19f * h(k, 7)) * (.10f + .90f * Math.abs((float) Math.cos(turn))) , w = v / wide;
            if (Math.abs(w) > 1.04f) continue;
            float edge = sm(1.04f, .97f, Math.abs(w)), slope = sin(turn) * .7f + w * .6f;
            float fold = .5f + .5f * sin(w * 2.4f + turn * 1.3f + k), thread = fbm(w * 26 + k * 7, u * 1.3f, k * 3.3f, 300 + k, 3);
            float light = cl(.10f + .62f * fold * fold + .40f * (float) Math.pow(cl(1 - Math.abs(slope - .25f)), 6)) * (.62f + .72f * thread), rim = sm(.90f, 1f, Math.abs(w));
            light = cl(light + .45f * rim); float far = sm(-.25f, .1f, t), al = edge * (.55f + .40f * light) * far;
            if (!colour) over(c, ramp(light, 0x08080A, 0x3A3B40, 0x9A9CA4, 0xFFFFFF), al);
            else {
                float hue = (k * .137f + u * .34f + w * .10f) % 1f; int col = java.awt.Color.HSBtoRGB(hue < 0 ? hue + 1 : hue, .92f, 1f) & 0xFFFFFF;
                over(c, mix(mix(0x020204, col, cl(light * 1.5f)), 0xFFFFFF, cl(light - .72f) * 1.4f), al);
            }
            c[3] *= 1 - al;
        }
    }

    // ------------------------------------------------------------ planets
    static void giant(float[] c, float x, float y, float z) {
        float n = fbm(x * 1.6f, y * 5, z * 1.6f, 401, 5), m = fbm(x * 1.2f + 5, y * 1.8f, z * 1.2f, 402, 4);
        set(c, mix(0x0A0818, 0x3C3058, cl(n * 1.5f - .35f))); add(c, 0x7A5A8C, .35f * sm(.5f, .8f, m)); c[3] = 1 - .8f * sm(.45f, .7f, m);
        float t = MAIN.t(x, y, z), p = MAIN.px(x, y, z), q = MAIN.py(x, y, z), R = .52f;
        if (t <= 0) return;
        float r = (float) Math.hypot(p, q) / R; add(c, 0x54C8D8, .34f * exp(-Math.abs(r - 1) * 22) * (r > 1 ? 1 : 0));
        if (r >= 1.004f) return;
        float nz = (float) Math.sqrt(Math.max(0, 1 - r * r)), nx = p / R, ny = q / R, ti = .42f, la = ny * (float) Math.cos(ti) - nx * (float) Math.sin(ti), lo = nx * (float) Math.cos(ti) + ny * (float) Math.sin(ti);
        float w1 = fbm(lo * 2.2f, la * 5, nz * 2.2f, 411, 5) - .5f, w2 = fbm(lo * 4.5f + w1 * 4, la * 12 + w1 * 7, nz * 4.5f, 412, 5) - .5f;
        float b = la * 4.2f + w1 * 1.25f + w2 * .42f, f = b - (float) Math.floor(b);
        int col = ramp(f, 0xE8B090, 0xFFF2E4, 0xD8784C, 0xB4563C, 0x3E3680, 0x6458A8, 0xF4D8C8, 0xE8B090); col = mix(col, 0xFFFFFF, cl(w2 * 1.7f));
        float sx = lo - .30f, sy = (la + .30f) * 1.9f, storm = (float) Math.hypot(sx, sy); col = mix(col, ramp((storm * 9) % 1, 0xFFF4EA, 0xC86A48, 0xF0C0A0, 0xFFF4EA), sm(.21f, .15f, storm) * .9f);
        float li = cl(-nx * .52f + ny * .50f + nz * .72f), a = sm(1.004f, .996f, r); set2(c, col, .05f + 1.05f * li, a); add(c, 0x58D0E0, .38f * (float) Math.pow(r, 14) * cl(li + .25f)); c[3] *= 1 - a;
    }
    static void set2(float[] c, int col, float li, float a) { for (int k = 0; k < 3; k++) { float v = (col >> 16 - k * 8 & 255) * li; c[k] += (v - c[k]) * a; } }

    static void lava(float[] c, float x, float y, float z) {
        float th = (float) Math.acos(Math.max(-1, Math.min(1, MAIN.t(x, y, z)))), p = MAIN.px(x, y, z), q = MAIN.py(x, y, z), ph = (float) Math.atan2(q, p);
        float ring = fbm(th * 13, (float) Math.cos(ph) * .8f, (float) Math.sin(ph) * .8f, 421, 5), glow = exp(-Math.max(0, th - .55f) * 1.7f);
        set(c, mix(0x0A0404, 0x8A4420, cl(ring * 1.7f - .45f) * (.35f + .65f * glow))); add(c, 0xFF7A2C, .42f * exp(-Math.max(0, th - .55f) * 7)); c[3] = 0;
        for (int k = 0; k < 26; k++) {   // rocks that fly around it
            Spot s = new Spot(AZ + (h(k, 11) - .5f) * 3.6f, .06f + h(k, 12) * 1.1f); if (s.t(x, y, z) < .9f) continue;
            float a = s.px(x, y, z), b = s.py(x, y, z), R = .012f + .045f * h(k, 13) * h(k, 14), d = (float) Math.hypot(a, b) / R * (1 + .55f * (fbm(a / R * 1.4f + k, b / R * 1.4f, k, 431, 3) - .5f));
            if (d < 1.05f) over(c, mix(0x120A08, 0x8A4A2C, cl((b - a * .4f) / R * .5f + .25f)), sm(1.05f, .95f, d));
        }
        float R = (float) Math.sin(.56f), r = (float) Math.hypot(p, q) / R; if (MAIN.t(x, y, z) <= 0 || r >= 1.004f) return;
        float nz = (float) Math.sqrt(Math.max(0, 1 - r * r)), nx = p / R, ny = q / R, wx = fbm(nx * 2.2f, ny * 2.2f, nz * 2.2f, 441, 4) - .5f, wy = fbm(nx * 2.2f + 9, ny * 2.2f, nz * 2.2f, 442, 4) - .5f;
        float a = fbm(nx * 2.1f + wx * 1.6f, ny * 2.1f + wy * 1.6f, nz * 2.1f, 443, 6), b = fbm(nx * 5 + wy * 2.4f, ny * 5 + wx * 2.4f, nz * 5, 444, 5), big = 1 - Math.abs(a - .5f) * 2, fine = 1 - Math.abs(b - .5f) * 2;
        float crack = (float) Math.pow(cl(big), 13) + .55f * (float) Math.pow(cl(fine), 17) * sm(.32f, .6f, a), sea = sm(.57f, .70f, fbm(nx * 1.1f + 3, ny * 1.1f + wx * .6f, nz * 1.1f, 445, 4)) * (.45f + .8f * b);
        float hot = cl(crack * 1.1f + sea), al = sm(1.004f, .996f, r); int rock = mix(0x0C0808, 0x382A26, cl(b * 1.5f - .3f) * cl(.35f + nz * .8f));
        over(c, rock, al); over(c, ramp(hot, 0x2A0804, 0xC42C08, 0xFF7A18, 0xFFD05A, 0xFFF8D0), al * sm(.05f, .32f, hot)); add(c, 0xFF6A20, .55f * (float) Math.pow(r, 9) * al);
    }

    static void hole(float[] c, float x, float y, float z) {
        float t = MAIN.t(x, y, z), p = MAIN.px(x, y, z), q = MAIN.py(x, y, z), th = (float) Math.acos(Math.max(-1, Math.min(1, t))), ph = (float) Math.atan2(q, p);
        // everything runs around the hole: long threads, further out they open like a spiral
        float turn = ph + th * 1.5f, ca = (float) Math.cos(turn), sa = (float) Math.sin(turn), wob = fbm(ca * 1.1f, sa * 1.1f, th * 2, 451, 3) - .5f;
        float n1 = fbm(ca * .9f, sa * .9f, th * 15 + wob * 5, 452, 5), n2 = fbm(ca * .7f + 4, sa * .7f, th * 44 + wob * 9, 453, 4), s = cl((n1 * .62f + n2 * .38f) * 2.7f - .88f), near = exp(-Math.max(0, th - .40f) * 1.25f);
        set(c, 0x04010A); add(c, ramp(s, 0x0A0218, 0x4A10A0, 0x9A34F0, 0xE8B4FF), (.18f + .95f * near) * s + .05f);
        add(c, 0x7A28E0, .40f * exp(-Math.max(0, th - .36f) * 4.5f)); c[3] = cl(1 - s * 2) * sm(.8f, 1.6f, th);
        float r = th / .335f;
        add(c, 0xF8E8FF, .95f * exp(-Math.abs(r - 1.10f) * 15) * (.55f + .75f * n2)); add(c, 0xB060FF, .75f * exp(-Math.abs(r - 1.22f) * 6) * (.4f + .9f * n1));
        over(c, 0x000000, sm(1.05f, 1.0f, r));
        // the disc in front of it
        float ti = -.16f, a = p * (float) Math.cos(ti) + q * (float) Math.sin(ti), b = -p * (float) Math.sin(ti) + q * (float) Math.cos(ti);
        if (t > 0) {
            float d = (float) Math.hypot(a, (b + .055f) * 5.6f), front = b < -.055f ? 1 : sm(.99f, 1.2f, r), th2 = fbm(d * 30, a * 1.2f, .5f, 455, 4), band = sm(.30f, .40f, d) * exp(-Math.max(0, d - .42f) * 3.4f);
            float v = band * front * cl(th2 * 2.4f - .55f); over(c, ramp(cl(v * 1.25f), 0x2A0858, 0xA040F8, 0xF0C8FF, 0xFFFFFF), cl(v * 1.5f));
        }
        for (int k = 0; k < 14; k++) { Spot o = new Spot(AZ + (h(k, 21) - .5f) * 2.4f, .1f + h(k, 22) * 1.1f); float R = .004f + .009f * h(k, 23), dd = (float) Math.hypot(o.px(x, y, z), o.py(x, y, z)); if (o.t(x, y, z) > 0) over(c, 0x06020C, sm(R * 1.2f, R * .8f, dd)); }
    }

    // ------------------------------------------------------------ jellyfish
    static final float[][] JELLY = {{AZ - .06f, .60f, .25f}, {AZ + .62f, .98f, .13f}, {AZ - .72f, .86f, .10f}, {AZ + 1.05f, .42f, .09f}, {AZ + 2.2f, .70f, .20f}, {AZ + 3.2f, .92f, .12f}, {AZ - 1.9f, .60f, .22f}, {AZ - 1.2f, .36f, .07f}, {AZ + 3.9f, .45f, .10f}};
    static void jelly(float[] c, float x, float y, float z) {
        float n = fbm(x * 1.6f, y * 1.6f, z * 1.6f, 461, 6), m = fbm(x * 2.6f + 4, y * 2.6f + n, z * 2.6f, 462, 5);
        set(c, ramp(cl(y * 1.05f), 0x8A30C8, 0x4A1C9C, 0x161250, 0x080824)); add(c, 0x3C5CFF, .75f * sm(.46f, .74f, n)); add(c, 0xB83CE8, .50f * sm(.50f, .78f, m)); c[3] = 1 - .6f * sm(.46f, .74f, n);
        for (int k = 0; k < JELLY.length; k++) {
            Spot s = new Spot(JELLY[k][0], JELLY[k][1]); if (s.t(x, y, z) < .3f) continue;
            float R = JELLY[k][2], lean = (h(k, 31) - .5f) * .5f, a = s.px(x, y, z) / R, b = s.py(x, y, z) / R, u = a - b * lean, v = b;
            if (Math.abs(u) > 1.8f || v > 1.5f || v < -3.4f) continue;
            float fall = v < 0 ? -v : 0, thr = 0;
            for (int i = 0; i < 26 && v < .12f; i++) {   // long thin threads under the bell
                float x0 = (i / 25f * 2 - 1) * .93f, len = 1.1f + 1.9f * h(i + k * 40, 33), px = x0 * (1 - .10f * fall) + .10f * fall * sin(fall * 2.4f + i * 1.7f + k) + .03f * sin(fall * 9 + i * 3);
                thr += exp(-Math.abs(u - px) * 62) * sm(len, len * .25f, fall) * (.5f + .5f * h(i, 35));
            }
            add(c, 0xFFC4F0, .62f * Math.min(1.3f, thr));
            for (int i = 0; i < 5 && v < .3f; i++) {     // soft arms in the middle
                float px = (i - 2) * .13f + .13f * sin(fall * 2.1f + i * 2 + k), wd = .10f * (1 - .25f * fall) + .03f * sin(fall * 13 + i * 5), arm = sm(wd, wd * .3f, Math.abs(u - px)) * sm(2.1f, .3f, fall);
                add(c, mix(0xFF70C0, 0xFFE8FF, fbm(u * 9, v * 5, k, 470 + i, 3)), .42f * arm * (.5f + .8f * fbm(u * 14, v * 9, i, 480, 3)));
            }
            float ry = v > 0 ? v / .92f : v / .16f, d = (float) Math.hypot(u, ry);   // the bell: round above, flat below
            if (d < 1.02f) {
                float in = sm(1.02f, .97f, d), rim = (float) Math.pow(d, 7), top = cl(v), str = .5f + .5f * sin(u / (.35f + .65f * (float) Math.sqrt(Math.max(.01f, 1 - top * top))) * 22);
                over(c, ramp(top, 0xFF9AD8, 0xF070C0, 0xD87CF0), in * (.34f + .22f * (1 - top))); add(c, 0xFFE4F8, in * (.55f * rim + .16f * str * (1 - top) + .55f * exp(-(u * u * 9 + (v - .30f) * (v - .30f) * 14)))); c[3] *= 1 - in;
            }
            add(c, 0xE060E0, .22f * exp(-(float) Math.hypot(u, v * .8f) * 1.7f));
        }
    }

    // ------------------------------------------------------------ fire bird and moon
    static final List<float[]> BIRD = new ArrayList<>();   // x0,y0, bend x,y, x1,y1, width, heat
    static void stroke(float x0, float y0, float bx, float by, float x1, float y1, float w, float heat) { BIRD.add(new float[]{x0, y0, bx, by, x1, y1, w, heat}); }
    static {
        stroke(-.02f, -.20f, .02f, 0, .03f, .20f, .075f, .95f); stroke(.03f, .18f, .05f, .30f, .11f, .33f, .040f, 1); stroke(.11f, .33f, .15f, .33f, .19f, .29f, .014f, .8f);
        for (int i = 0; i < 4; i++) stroke(.09f, .34f, .04f - i * .02f, .42f, -.02f - i * .035f, .43f - i * .03f, .010f, .75f);
        for (int s = -1; s < 2; s += 2) {   // both wings: an arm and three rows of feathers
            float ex = s * .30f, ey = .34f, hx = s * .62f, hy = .52f; stroke(s * .03f, .12f, s * .14f, .32f, ex, ey, .040f, .95f); stroke(ex, ey, s * .46f, .38f, hx, hy, .030f, .9f);
            for (int i = 0; i < 15; i++) { float u = i / 14f, bx = u < .5f ? s * .03f + (ex - s * .03f) * u * 2 : ex + (hx - ex) * (u * 2 - 1), by = u < .5f ? .12f + (ey - .12f) * u * 2 : ey + (hy - ey) * (u * 2 - 1);
                float an = -1.9f + 1.75f * u * u, len = .24f + .36f * u, tx = bx + s * (float) Math.cos(an) * len, ty = by + (float) Math.sin(an) * len; stroke(bx, by, (bx + tx) / 2 + s * .04f, (by + ty) / 2 + .05f, tx, ty, .026f, .72f - .25f * u); stroke(bx, by, (bx + tx) / 2 + s * .02f, (by + ty) / 2 + .04f, bx + (tx - bx) * .55f, by + (ty - by) * .55f, .024f, .95f); }
        }
        for (int i = 0; i < 9; i++) { float u = i / 8f * 2 - 1; stroke(-.02f, -.18f, -.03f + u * .10f, -.46f, -.10f + u * .34f + .05f * sin(i * 2.4f), -.80f - .24f * h(i, 41), .024f, .8f); }
    }
    static void bird(float[] c, float x, float y, float z) {
        float n = fbm(x * 1.5f, y * 1.5f, z * 1.5f, 491, 5); set(c, ramp(cl(y * 1.1f), 0x2A3458, 0x121A38, 0x070B1E)); add(c, 0x34508C, .45f * sm(.48f, .78f, n)); c[3] = 1;
        Spot mo = new Spot(AZ + .22f, .36f); float p = mo.px(x, y, z), q = mo.py(x, y, z), R = .27f, r = (float) Math.hypot(p, q) / R;
        if (mo.t(x, y, z) > 0) {
            add(c, 0xD0A0A8, .30f * exp(-Math.max(0, r - 1) * 5));
            if (r < 1.005f) {
                float nz = (float) Math.sqrt(Math.max(0, 1 - r * r)), nx = p / R, ny = q / R, sea = fbm(nx * 2 + 3, ny * 2, nz * 2, 495, 6), f = fbm(nx * 9, ny * 9, nz * 9, 496, 4), cr = 0;
                for (int k = 0; k < 40; k++) { float cx = (h(k, 51) * 2 - 1) * .92f, cy = (h(k, 52) * 2 - 1) * .92f, rr = .03f + .13f * h(k, 53) * h(k, 54), d = (float) Math.hypot(nx - cx, ny - cy) / rr; if (d < 1.5f) cr += (exp(-(d - 1) * (d - 1) * 30) * .5f - .45f * sm(1, .6f, d)) * (((nx - cx) * .6f - (ny - cy)) / rr * .3f + .7f); }
                int col = mix(0xE8C4BC, 0x9A6A70, sm(.42f, .62f, sea)); float a = sm(1.005f, .992f, r); set2(c, col, cl(-nx * .42f + ny * .55f + nz * .75f) * (.82f + .36f * f) + .20f * cr + .04f, a); c[3] *= 1 - a;
            }
        }
        Spot s = new Spot(AZ - .20f, .80f); if (s.t(x, y, z) < .2f) return;
        float a = s.px(x, y, z) / .44f, b = s.py(x, y, z) / .44f; if (Math.abs(a) > 1.35f || b > 1.2f || b < -1.4f) return;
        a += .035f * (fbm(a * 6, b * 6, 3, 497, 3) - .5f); b += .035f * (fbm(a * 6 + 9, b * 6, 3, 498, 3) - .5f); float hot = 0, body = 0, glow = 0;
        for (float[] k : BIRD) {
            float best = 9, at = 0, lx = k[0], ly = k[1]; for (int i = 1; i <= 7; i++) { float u = i / 7f, v = 1 - u, sx = v * v * k[0] + 2 * u * v * k[2] + u * u * k[4], sy = v * v * k[1] + 2 * u * v * k[3] + u * u * k[5], dx = sx - lx, dy = sy - ly, g = cl(((a - lx) * dx + (b - ly) * dy) / Math.max(1e-6f, dx * dx + dy * dy)), w = (i - 1 + g) / 7f, wd = k[6] * (1 - .8f * w * w), d = (float) Math.hypot(a - lx - dx * g, b - ly - dy * g) / wd; if (d < best) { best = d; at = w; } lx = sx; ly = sy; }
            float v = sm(1.15f, .35f, best); if (v > 0) { body = Math.max(body, v); hot = Math.max(hot, v * k[7] * (1 - .45f * at)); } glow += exp(-best * .9f) * .16f;
        }
        float fl = fbm(a * 11, b * 11, 2, 499, 4); add(c, 0xFF6A14, Math.min(.75f, glow * .55f)); over(c, ramp(cl(hot * (.62f + .75f * fl)), 0x9A1C04, 0xF05A0C, 0xFFA428, 0xFFE07A, 0xFFFFF0), cl(body * 1.2f)); c[3] *= 1 - body;
    }

    // ------------------------------------------------------------ storm and eclipse
    static void storm(float[] c, float x, float y, float z) {
        float e = Math.max(y, 0), q = 1 / (e + .32f), n = fbm(x * q * .8f, 1.3f, z * q * .8f, 511, 6), m = fbm(x * q * 1.9f + n, 3.1f + n, z * q * 1.9f, 512, 6);
        set(c, ramp(cl(n * .8f + m * .75f - .28f), 0x05060A, 0x181A22, 0x3E424E, 0x8A909E)); c[3] = 0; float az = (float) Math.atan2(x, z), el = (float) Math.asin(Math.max(-1, Math.min(1, y)));
        for (int k = 0; k < 7; k++) {
            float at = k == 0 ? AZ + .16f : k == 1 ? AZ - .52f : h(k, 61) * 6.28f, top = 1.25f - .3f * h(k, 62), pw = (k < 2 ? 1 : .5f + .5f * h(k, 63)) * sm(1.12f, .72f, el), da = az - at; da -= 6.2832f * Math.round(da / 6.2832f); float cs = (float) Math.cos(el);
            if (Math.abs(da) > 1.2f || el < -.05f) continue;
            for (int g = 0; g < 5; g++) {   // the bolt and four arms
                float from = g == 0 ? top : top - .16f - .19f * g + .06f * h(k, 70 + g), lean = g == 0 ? .10f * (h(k, 64) - .5f) : (g % 2 == 0 ? .85f : -.85f) * (.5f + .7f * h(k + g, 65)), len = g == 0 ? 2 : .34f + .22f * h(k, 80 + g), dn = from - el; if (dn < 0 || dn > len) continue;
                if (from > 1.2f) from = 1.2f; float path = bolt(el, k) + (g == 0 ? 0 : lean * dn + .5f * (bolt(el * 1.6f + g * 3, k + 20) - bolt(from * 1.6f + g * 3, k + 20))), d = Math.abs(da - path) * Math.max(.25f, cs), th = (g == 0 ? .0052f : .0026f) * (g == 0 ? 1 : 1 - .7f * dn / len);
                add(c, 0xF4F8FF, pw * 1.3f * sm(th * 1.7f, th * .5f, d)); add(c, 0xA8B8E8, pw * (g == 0 ? .55f : .22f) * exp(-d * (g == 0 ? 17 : 34)) * (.5f + n)); if (g == 0) add(c, 0x9098B0, pw * .34f * exp(-d * 3.4f) * (.4f + 1.1f * m));
            }
        }
    }
    static float bolt(float el, int k) { return .34f * (fbm(el * 3.1f, k * 7.7f, 1, 521, 3) - .5f) + .13f * (fbm(el * 12, k * 7.7f, 5, 522, 3) - .5f) + .045f * (fbm(el * 42, k * 7.7f, 9, 523, 2) - .5f); }

    static void eclipse(float[] c, float x, float y, float z) {
        float t = MAIN.t(x, y, z), th = (float) Math.acos(Math.max(-1, Math.min(1, t))), ph = (float) Math.atan2(MAIN.py(x, y, z), MAIN.px(x, y, z)), ca = (float) Math.cos(ph), sa = (float) Math.sin(ph);
        set(c, ramp(cl(y * 1.25f), 0xF0A078, 0x9A6484, 0x3C3E78, 0x161C4C, 0x090C28)); c[3] = sm(.15f, .5f, y);
        float d = Math.max(0, th - .20f), r1 = fbm(ca * 5.5f, sa * 5.5f, th * .5f, 531, 4), r2 = fbm(ca * 19, sa * 19, th * .8f, 532, 3), rays = cl(r1 * 1.5f - .30f) * .7f + cl(r2 * 2 - .72f) * .65f;
        add(c, 0xC8D4FF, .95f * exp(-d * 2.5f) * rays); add(c, 0xFFFFFF, 1.15f * exp(-d * 13) * (.65f + .6f * r1)); add(c, 0x8C9CF0, .34f * exp(-d * 2.2f)); add(c, 0xFFFFFF, 1.4f * exp(-d * 85)); c[3] *= cl(d * 2.4f);
        over(c, 0x020308, sm(.206f, .198f, th));
    }

    static final Scene[] ALL = {
        new Scene("Silk Night", 0x0C0C10, .5f, (c, x, y, z) -> { set(c, 0x020203); c[3] = 1; silk(c, x, y, z, false); }),
        new Scene("Neon Silk", 0x08060C, .5f, (c, x, y, z) -> { set(c, 0x020203); c[3] = 1; silk(c, x, y, z, true); }),
        new Scene("Giant Planet", 0x2E2648, .9f, SceneBake::giant), new Scene("Lava Planet", 0x4A2414, 0, SceneBake::lava),
        new Scene("Jellyfish Night", 0x7A2CB8, 1, SceneBake::jelly), new Scene("Fire Bird", 0x242E50, 1, SceneBake::bird), new Scene("White Storm", 0x22242C, 0, SceneBake::storm), new Scene("Eclipse", 0xD89080, .8f, SceneBake::eclipse), new Scene("Black Hole", 0x2A0C58, .7f, SceneBake::hole),
        new Scene("Living Aurora", 0x0C3A44, .9f, SceneBake::polar), new Scene("Spiral Galaxy", 0x2A2060, 1f, SceneBake::spiral), new Scene("Cyberspace", 0x0A0618, 0f, SceneBake::cyber),
        new Scene("Whale Ocean", 0x0C5C88, 0f, SceneBake::water), new Scene("Sky Islands", 0xC4E4F8, 0f, SceneBake::day), new Scene("Balloon Sunset", 0xF0A078, .25f, SceneBake::evening), new Scene("Ringed Planet", 0x182450, 1f, SceneBake::deep),
        new Scene("Purple Planet", 0x3A1A68, 1f, SceneBake::violet)};

    // ------------------------------------------------------------ behind the 3D things (Sky3D in the mod draws them)
    static void water(float[] c, float x, float y, float z) {
        float up = cl(y), n = fbm(x * 1.3f, y * 2.2f, z * 1.3f, 521, 5), sun = Math.max(0, x * (float) (Math.sin(1.5) * Math.cos(1.15)) + y * (float) Math.sin(1.15) + z * (float) (Math.cos(1.5) * Math.cos(1.15)));
        set(c, ramp((float) Math.pow(up, .8), 0x0B5480, 0x0F6E9E, 0x1C94C0, 0x3CB8D8, 0x5CD0E4)); add(c, 0x0A3C5C, .55f * (n - .5f)); add(c, 0xA8F0FF, .16f * (float) Math.pow(sun, 5) + .42f * (float) Math.pow(sun, 28)); c[3] = 0;
    }
    static void puffs(float[] c, float x, float y, float z, int seed, int lit, int dark, float low, float high, float amount) {
        if (y < -.02f) return; float f = 1 / (y + .16f), u = x * f * 1.25f, v = z * f * 1.25f, a = fbm(u, seed * .37f, v, seed, 6), b = fbm(u + .16f, seed * .37f, v + .10f, seed, 5), d = sm(low, high, a);
        over(c, mix(dark, lit, cl(.62f + (a - b) * 4.5f)), d * amount * sm(-.02f, .10f, y));
    }
    static void day(float[] c, float x, float y, float z) {
        float up = cl(y), sun = Math.max(0, x * (float) (Math.sin(1.9) * Math.cos(.75)) + y * (float) Math.sin(.75) + z * (float) (Math.cos(1.9) * Math.cos(.75)));
        set(c, ramp((float) Math.pow(up, .72), 0xD8EEFA, 0x9CD0F6, 0x5CA8EC, 0x3484DC, 0x2468C4)); add(c, 0xFFF0C8, .20f * (float) Math.pow(sun, 8) + .8f * sm(.9985f, .9993f, sun) + .35f * (float) Math.pow(sun, 260)); c[3] = 0;
        puffs(c, x, y, z, 531, 0xFFFFFF, 0xB4CCEC, .52f, .70f, .88f);
    }
    static void evening(float[] c, float x, float y, float z) {
        float up = cl(y), az = .25f, sun = Math.max(0, x * (float) (Math.sin(az) * Math.cos(.16)) + y * (float) Math.sin(.16) + z * (float) (Math.cos(az) * Math.cos(.16)));
        set(c, ramp((float) Math.pow(up, .66), 0xFFC07C, 0xFC9470, 0xDC6C84, 0x90509C, 0x4C3C88, 0x2A2A68)); add(c, 0xFFB04C, .42f * (float) Math.pow(sun, 6)); c[3] = sm(.45f, .8f, y);
        puffs(c, x, y * 1.05f, z, 541, 0xFFC49C, 0x8C4C80, .50f, .70f, .80f); add(c, 0xFFE8B0, .9f * sm(.9975f, .9986f, sun) + .45f * (float) Math.pow(sun, 130)); if (up > .4f) c[3] *= .8f;
    }
    static void deep(float[] c, float x, float y, float z) {
        float n = fbm(x * 1.5f, y * 1.8f, z * 1.5f, 551, 6), m = fbm(x * 2.6f + 7, y * 2.6f, z * 2.6f, 552, 6), k = fbm(x * 1.1f + 3, y * 1.4f, z * 1.1f, 553, 5), up = cl(y);
        set(c, ramp((float) Math.sqrt(up), 0x1A2858, 0x101A40, 0x0A102C, 0x060A1E)); add(c, 0x1C78A8, .55f * sm(.46f, .82f, n)); add(c, 0xC87848, .34f * sm(.52f, .84f, m) * sm(.40f, .70f, k)); add(c, 0x7848C0, .30f * sm(.50f, .85f, k)); over(c, 0x04060F, .45f * sm(.52f, .75f, fbm(x * 2.1f, y * 2.4f, z * 2.1f, 554, 6)));
        c[3] = 1 - .4f * sm(.55f, .85f, n);
    }

    /** Behind the purple planet: thick violet and pink clouds of dust, darker lanes in between. */
    static void violet(float[] c, float x, float y, float z) {
        float n = fbm(x * 1.5f + 11, y * 1.8f, z * 1.5f, 561, 6), m = fbm(x * 2.6f + 7, y * 2.6f + 5, z * 2.6f, 562, 6), k = fbm(x * 1.1f + 3, y * 1.4f, z * 1.1f + 9, 563, 5), up = cl(y);
        set(c, ramp((float) Math.sqrt(up), 0x3E1C70, 0x2C1256, 0x1C0A3E, 0x10062A)); add(c, 0x8A3CF0, .62f * sm(.42f, .82f, n)); add(c, 0xE05CC8, .40f * sm(.50f, .84f, m) * sm(.38f, .70f, k)); add(c, 0x5038D8, .34f * sm(.50f, .85f, k)); over(c, 0x0A0418, .45f * sm(.52f, .75f, fbm(x * 2.1f, y * 2.4f + 4, z * 2.1f, 564, 6)));
        c[3] = 1 - .4f * sm(.55f, .85f, n);
    }

    // ------------------------------------------------------------ the still part of the moving skies (the rest: SkyLive in the mod)
    static void polar(float[] c, float x, float y, float z) {
        float n = fbm(x * 1.4f, y * 3.2f, z * 1.4f, 501, 5), up = cl(y);
        set(c, ramp((float) Math.sqrt(up), 0x0E4450, 0x0A2C40, 0x061A2C, 0x040C18)); add(c, 0x1C8C88, .30f * exp(-up * 5) + .16f * sm(.45f, .8f, n) * (1 - up)); c[3] = 1 - .5f * sm(.5f, .8f, n);
    }
    static void spiral(float[] c, float x, float y, float z) {
        float n = fbm(x * 1.5f, y * 1.9f, z * 1.5f, 511, 6), m = fbm(x * 3 + 7, y * 3, z * 3, 512, 5), up = cl(y);
        set(c, ramp((float) Math.sqrt(up), 0x34286C, 0x221C54, 0x14123A, 0x0C0A28)); add(c, 0x6A4CE0, .42f * sm(.42f, .85f, n)); add(c, 0x3C7CE8, .22f * sm(.50f, .85f, m)); c[3] = 1 - .45f * sm(.55f, .85f, n);
    }
    /** The small picture in the menu also shows what moves in the game. */
    static Scene thumb(Scene s) {
        if (s.name.equals("Spiral Galaxy")) return new Scene(s.name, s.horizon, s.stars, (c, x, y, z) -> {
            spiral(c, x, y, z); Spot g = new Spot(AZ, .65f); float t = g.t(x, y, z); if (t <= 0) return;
            float u = g.px(x, y, z) / t / .64f, v = g.py(x, y, z) / t / .64f, r = (float) Math.hypot(u, v); if (r >= 1) return;
            double a = Math.atan2(v, u) - 3.1 * Math.log(r + .07); float core = exp(-r * r * 60), arm = (float) Math.pow(.5 + .5 * Math.cos(2 * a), 2.6), l = (arm * (float) Math.pow(1 - r, 1.15) * 1.25f + .2f * (1 - r) * (1 - r)) * Math.min(1, (1 - r) * 6) + core * 1.2f;
            add(c, mix(mix(0x5A48D8, 0xD8C0FF, cl(l * 1.1f)), 0xFFFFFF, cl(core * 1.5f + Math.max(0, l - .75f))), cl(l));
        });
        if (s.name.equals("Living Aurora")) return new Scene(s.name, s.horizon, s.stars, (c, x, y, z) -> {
            polar(c, x, y, z); float az = (float) Math.atan2(x, z), el = (float) Math.asin(y);
            for (int k = 0; k < 3; k++) {
                float low = .20f + .20f * k + .10f * sin(az * 2.1f + k * 1.7f) + .04f * sin(az * 6 + k), h = (el - low) / (.34f + .1f * sin(az * 3 + k)); if (h < 0 || h > 1) continue;
                add(c, mix(k == 1 ? 0x30E8E0 : 0x2CF0A8, 0x5A6CF0, h), sm(0, .10f, h) * (1 - h) * (.45f + .35f * sin(az * 34 + 3 * sin(az * 5 + k))) * .95f);
            }
        });
        return s;
    }
    static void cyber(float[] c, float x, float y, float z) {
        set(c, 0x030208); c[3] = 0; float h = Math.abs(y) + 1e-3f, far = exp(-Math.max(0, .9f / h - 1) * .16f);
        float u = x / h * 2.4f, v = z / h * 2.4f, w = (float) Math.sqrt(x * x + z * z) / (h * h) * .0030f + .012f;   // a big net above you
        float a = Math.abs(u - Math.round(u)), b = Math.abs(v - Math.round(v)), l = Math.max(cl(1 - a / (w * 2.4f)), cl(1 - b / (w * 2.4f)));
        add(c, mix(0xB8A8FF, 0x5A3CFF, cl(.5f / h - .4f)), l * far * .85f); add(c, 0x4A1C8C, .55f * exp(-h * 9)); add(c, 0xC05CF0, .30f * exp(-h * 40));
    }

    static void point(Scene s, float[] c, float x, float y, float z) {
        c[3] = 1; s.art.at(c, x, y, z); over(c, s.horizon, .92f * sm(.05f, -.10f, y));   // the land melts into it
        for (int k = 0; k < 3; k++) if (c[k] > 200) c[k] = 200 + 55 * (1 - exp(-(c[k] - 200) / 70));   // no hard white
    }
    static BufferedImage map(Scene s, int w, int h) {
        int[] px = new int[w * h];
        IntStream.range(0, h).parallel().forEach(j -> { float[] c = new float[4]; double lat = SkyBake.lat(j, h); float y = (float) Math.sin(lat), r = (float) Math.cos(lat);
            for (int i = 0; i < w; i++) { double a = (i + .5) / w * Math.PI * 2; point(s, c, r * (float) Math.sin(a), y, r * (float) Math.cos(a)); px[j * w + i] = SkyBake.pack(c, i, j); } });
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); o.setRGB(0, 0, w, h, px, 0, w); return o;
    }
    static BufferedImage view(Scene s, int w, int h, float yaw, float pitch, float fov) {
        int[] px = new int[w * h]; float f = (float) Math.tan(Math.toRadians(fov / 2)), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch), cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        IntStream.range(0, h).parallel().forEach(j -> { float[] c = new float[4], sum = new float[3]; for (int i = 0; i < w; i++) { sum[0] = sum[1] = sum[2] = 0;
            for (int a = 0; a < 4; a++) { float u = ((i + .25f + .5f * (a & 1)) / w * 2 - 1) * f, v = (1 - (j + .25f + .5f * (a >> 1)) / h * 2) * f * h / w, y = v * cp + sp, z = cp - v * sp, n = 1 / (float) Math.sqrt(u * u + y * y + z * z);
                point(s, c, (u * cy + z * sy) * n, y * n, (z * cy - u * sy) * n); for (int k = 0; k < 3; k++) sum[k] += c[k] / 4; }
            px[j * w + i] = SkyBake.pack(sum, i, j); } });
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); o.setRGB(0, 0, w, h, px, 0, w); return o;
    }

    public static void main(String[] a) throws Exception {
        long t0 = System.nanoTime(); File out = new File(a[0]); out.mkdirs();
        if (a.length > 1) {
            int w = 420, h = 260; BufferedImage o = new BufferedImage(w * 3 + 8, (h + 4) * ((ALL.length + 2) / 3), BufferedImage.TYPE_INT_RGB);
            for (int k = 0; k < ALL.length; k++) o.setRGB(k % 3 * (w + 4), k / 3 * (h + 4), w, h, view(thumb(ALL[k]), w, h, AZ, .50f, 95).getRGB(0, 0, w, h, null, 0, w), 0, w);
            ImageIO.write(o, "png", new File(out, "scenes.png")); System.out.println("sheet " + (System.nanoTime() - t0) / 1000000 + " ms"); return;
        }
        Set<String> only = new HashSet<>(Arrays.asList(System.getProperty("only", "").split(",")));
        for (int k = 0; k < ALL.length; k++) {
            Scene s = ALL[k]; int n = FIRST + k; System.out.println("LINE " + s.name + "|" + String.format("%06X|%06X", s.horizon, s.horizon) + "|" + s.stars + "|" + s.stars);
            if (!only.contains("") && !only.contains("" + n)) continue;
            SkyBake.jpg(map(s, 4096, 1280), new File(out, n + "p.jpg"), Float.parseFloat(System.getProperty("q", ".72"))); SkyBake.jpg(view(thumb(s), 320, 180, AZ, .50f, 95), new File(out, n + "t.jpg"), .85f);
            byte[] st = new byte[SkyBake.STARS]; float[] c = new float[4]; for (int i = 0; i < st.length; i++) { float[] v = SkyBake.star(i); point(s, c, v[0], v[1], v[2]); st[i] = (byte) (int) (255 * sm(.03f, .3f, v[1]) * cl(c[3])); }
            try (var o = new FileOutputStream(new File(out, n + "s.bin"))) { o.write(st); }
            System.out.println(n + " " + s.name + " " + new File(out, n + "p.jpg").length() / 1024 + " KB " + (System.nanoTime() - t0) / 1000000 + " ms");
        }
    }
}
