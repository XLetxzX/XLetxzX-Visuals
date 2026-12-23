import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.stream.IntStream;
import javax.imageio.*;

/**
 * Paints the pictures of Extras > Custom Sky (all own work, plain maths). Not part of the mod, only its pictures are.
 *   java -Xmx900m SkyBake.java <out folder> [sheet]       sheet = only small test pictures
 * Every sky: <n>d.jpg (day), <n>n.jpg (night), <n>t.jpg (small, for the menu), <n>s.bin (which stars are behind clouds), and skies.txt.
 */
public class SkyBake {
    static class Look {
        int z, m, l, h; float cover, scale = 1, wisp, neb, aur, glow, stars; int lit, shade, wispCol, n1, n2, n3, a1, a2, glowCol; double glowAt = 1.2;
        Look sky(int z, int m, int l, int h) { this.z = z; this.m = m; this.l = l; this.h = h; return this; }
        Look cl(int lit, int shade) { this.lit = lit; this.shade = shade; return this; }
        Look wi(float a, int c) { wisp = a; wispCol = c; return this; }
        Look ne(float a, int c1, int c2, int c3) { neb = a; n1 = c1; n2 = c2; n3 = c3; return this; }
        Look au(float a, int c1, int c2) { aur = a; a1 = c1; a2 = c2; return this; }
        Look gl(float a, int c) { glow = a; glowCol = c; return this; }
        Look st(float a) { stars = a; return this; }
    }
    static class Sky { String name; float cover, scale; int seed; Look d, n; }
    static final List<Sky> S = new ArrayList<>();
    static void add(String name, float cover, float scale, Look d, Look n) {
        Sky s = new Sky(); s.name = name; s.cover = cover; s.scale = scale; s.seed = 11 + S.size() * 29; s.d = d; s.n = n; S.add(s);
    }
    static Look L() { return new Look(); }

    static {
        add("Clear Blue", 0f, 1, L().sky(0x0F57C8, 0x2F83E8, 0x6DB6F6, 0xB4DDFB), L().sky(0x030817, 0x08142F, 0x10274E, 0x21426F).ne(.22f, 0x5C7FC4, 0xA9B9E6, 0x3A4C92).st(.9f));
        add("Fluffy Clouds", .46f, 1, L().sky(0x1565D8, 0x3A92F0, 0x7CC1FA, 0xBEE3FD).cl(0xFFFFFF, 0x9DBDE6), L().sky(0x040A1C, 0x0A1938, 0x15305C, 0x2A4F80).cl(0x5F7FB4, 0x14264A).ne(.3f, 0x5C7FC4, 0xA9B9E6, 0x3A4C92).st(.8f));
        add("Anime Sky", .56f, 1.45f, L().sky(0x0048C4, 0x1478EC, 0x4FB2FB, 0x9FDCFF).cl(0xFFFFFF, 0x7FB2EE), L().sky(0x02081E, 0x081A44, 0x123A74, 0x2460A0).cl(0x6C96D4, 0x122C5C).ne(.4f, 0x4C8CE8, 0xB4D4FF, 0x3450B4).st(1f));
        add("Tropical", .36f, .8f, L().sky(0x0077C8, 0x12A5DC, 0x58D2E6, 0xB0F0EA).cl(0xFFFFFF, 0x8CD0DE), L().sky(0x02121E, 0x052638, 0x0C4458, 0x1C6A78).cl(0x4E98A4, 0x0E3644).ne(.3f, 0x3CA8C8, 0xA4E8F0, 0x2A6CA0).st(.85f));
        add("Pink Clouds", .50f, 1.1f, L().sky(0x5A8CEC, 0x9AA6F2, 0xF0AEDC, 0xFFCDDC).cl(0xFFF0F4, 0xE07CB4), L().sky(0x10082A, 0x26124E, 0x4E2370, 0x84408C).cl(0xC070B4, 0x3A1A5A).ne(.3f, 0xA05CD0, 0xF09AD8, 0x5B3BB0).st(.75f));
        add("Cotton Candy", .54f, .85f, L().sky(0x3FA4FA, 0x7CC4FF, 0xC9C2FB, 0xFFBFE4).cl(0xFFFFFF, 0xF59AD2), L().sky(0x0A1036, 0x1A2462, 0x424094, 0x8A5AB4).cl(0xA486DA, 0x2C2A6C).ne(.35f, 0x5C8CF0, 0xF49CE0, 0x5044B8).st(.8f));
        add("Peach", .42f, 1.15f, L().sky(0x6FA0E8, 0xB4B6E8, 0xFFC2A8, 0xFFDDB8).cl(0xFFF6EA, 0xF09A88), L().sky(0x0E0C24, 0x241A40, 0x54304E, 0x94565A).cl(0xB07878, 0x34203E).ne(.3f, 0xA06CA8, 0xF0B8A8, 0x54408C).st(.75f));
        add("Rose", .30f, 1.2f, L().sky(0xC04C94, 0xE272AC, 0xF9A2C0, 0xFFD0D4).cl(0xFFF0F0, 0xDC6C9C).wi(.35f, 0xFFE0E8), L().sky(0x1A0418, 0x360A30, 0x64184C, 0x9C3468).cl(0xBC5C88, 0x401034).ne(.5f, 0xC04C98, 0xFFA0C8, 0x7030A0).st(.8f));
        add("Sunset", .44f, 1.1f, L().sky(0x2A3C88, 0x7C4C9C, 0xF26E5C, 0xFFB858).cl(0xFFC884, 0x84386C).gl(.8f, 0xFFE8A0), L().sky(0x080A20, 0x1A143C, 0x42224E, 0x8C4450).cl(0x8C4C64, 0x201436).ne(.3f, 0x6A5AB4, 0xD49AB4, 0x3A3484).gl(.4f, 0xE07C50).st(.75f));
        add("Golden Hour", .34f, 1.2f, L().sky(0x3C80CC, 0x92B4D4, 0xFAC878, 0xFFE09C).cl(0xFFF4D4, 0xDC9450).gl(.7f, 0xFFF6CC), L().sky(0x0A0C1C, 0x1A1A32, 0x3E2E40, 0x805844).cl(0x94705C, 0x261E2C).ne(.25f, 0xB08A5C, 0xF0D49C, 0x5A5480).gl(.35f, 0xD89C58).st(.85f));
        add("Crimson", .40f, 1.2f, L().sky(0x3A0A2C, 0x8C1838, 0xE2443C, 0xFF9458).cl(0xFFAC7C, 0x6A1430).gl(.7f, 0xFFD080), L().sky(0x0A0208, 0x220612, 0x500E1E, 0x8C2826).cl(0x94383C, 0x1E0612).ne(.5f, 0xB02C48, 0xFF9070, 0x601C60).st(.8f));
        add("Purple Dream", .32f, 1.1f, L().sky(0x4A28C0, 0x7848E4, 0xAE80F6, 0xDDB8FC).cl(0xFBEEFF, 0x8C58DC), L().sky(0x0A0322, 0x1A0A48, 0x371A7C, 0x643AB4).cl(0x8458D0, 0x200C4C).ne(.8f, 0x8A4BE8, 0xE08CFF, 0x4632C0).st(.9f));
        add("Lavender", 0f, 1, L().sky(0x7C7CE8, 0x9E98F2, 0xC6B6F8, 0xEAD2FA).wi(.45f, 0xFFF4FF), L().sky(0x0C0A28, 0x1C1848, 0x3A3078, 0x685AAC).ne(.5f, 0x7C70E0, 0xD8B8FF, 0x4848B0).st(.9f));
        add("Ice Mint", .30f, 1, L().sky(0x18A0B4, 0x4CC8CC, 0x94E8D8, 0xD0FAEC).cl(0xFFFFFF, 0x84CED0), L().sky(0x021418, 0x062830, 0x0E4850, 0x207880).cl(0x4CA0A4, 0x0C343C).ne(.3f, 0x3CA8A8, 0xB4F4E4, 0x2A6CA0).st(.9f));
        add("Emerald", .34f, 1.1f, L().sky(0x04704C, 0x149C6C, 0x5CCC94, 0xBCF0C4).cl(0xF4FFF4, 0x5CB08C), L().sky(0x01100C, 0x04241A, 0x0A4632, 0x1A7452).cl(0x3C9C74, 0x08301F).ne(.35f, 0x2CB07C, 0xA4F4CC, 0x1C6C8C).st(.85f));
        add("Northern Lights", 0f, 1, L().sky(0x0E5C90, 0x2090A8, 0x64C8C0, 0xB8F0DC).au(.45f, 0xA0FFDC, 0xC0F0FF), L().sky(0x02081A, 0x05162E, 0x0A2C44, 0x144C60).ne(.15f, 0x3A7A9C, 0x8CD0D8, 0x24508C).au(1.25f, 0x30FF9C, 0x9A50FF).st(.9f));
        add("Pink Aurora", 0f, 1, L().sky(0x3C48B4, 0x7060D0, 0xB088E8, 0xF0B8EC).au(.45f, 0xFFC0F0, 0xC0D0FF), L().sky(0x06051C, 0x100C36, 0x261858, 0x4A2C80).ne(.2f, 0x6A4CC0, 0xE090E0, 0x3040A0).au(1.2f, 0xFF50B8, 0x5070FF).st(.9f));
        add("Galaxy", 0f, 1, L().sky(0x1C1470, 0x3C2CA4, 0x7850CC, 0xB888E4).ne(1f, 0x8070FF, 0xFFB0F0, 0x40B0FF).st(.6f), L().sky(0x03020C, 0x07061C, 0x0E0B30, 0x1C1644).ne(1.45f, 0x5A4CF0, 0xFF8CD0, 0x2A8CE0).st(1f));
        add("Nebula", 0f, 1, L().sky(0x0C3C70, 0x1C6C9C, 0x50A4BC, 0xA8D4D0).ne(1f, 0x30E0D0, 0xFFC8A0, 0x4070FF).st(.6f), L().sky(0x01060C, 0x03101C, 0x072030, 0x103848).ne(1.45f, 0x18B0A8, 0xFFA060, 0x2C50D8).st(1f));
        add("Midnight", .26f, 1.2f, L().sky(0x0A1E54, 0x1A4088, 0x3C70B8, 0x84B4E0).cl(0xDCEAFC, 0x4870AC).st(.2f), L().sky(0x010208, 0x030714, 0x071228, 0x102444).cl(0x34507C, 0x081226).ne(.6f, 0x4A66B0, 0xB4C4EE, 0x263A7E).st(1f));
        // 2026-12-23 (user): five more really beautiful ones (always add at the end, the number of a sky is saved in the settings)
        add("Vaporwave", .40f, 1.35f, L().sky(0x24148C, 0x7A2CD0, 0xFF5CB0, 0xFFC06A).cl(0xFFD0E8, 0x7A3CC8).gl(.9f, 0xFFF0A0).st(.35f), L().sky(0x07031E, 0x1E0A52, 0x6A1C80, 0xD0407C).cl(0xF070C0, 0x2C1064).ne(.6f, 0x6A40F0, 0xFF70D0, 0x2080F0).gl(.5f, 0xFF9060).st(.9f));
        add("Blue Hour", .44f, 1.3f, L().sky(0x123A9C, 0x2F66CC, 0x9A90DC, 0xFFB490).cl(0xFFD2C4, 0x4C5CB4).gl(.75f, 0xFFE0A8), L().sky(0x020718, 0x081640, 0x1E2E78, 0x6A4C90).cl(0x8C80C8, 0x101C50).ne(.5f, 0x4A6CE0, 0xC8B8FF, 0x2C48B0).gl(.35f, 0xE09090).st(1f));
        add("Heaven", .60f, 1.6f, L().sky(0x4C9CF0, 0x8CC4F8, 0xFFE6C0, 0xFFF4DC).cl(0xFFFFFF, 0xF0C08C).gl(.9f, 0xFFFFF0), L().sky(0x0C1030, 0x222858, 0x6C5870, 0xC09478).cl(0xE8C8A0, 0x3A3460).ne(.5f, 0xB08CD0, 0xFFE0B0, 0x5868C0).gl(.5f, 0xFFD890).st(.95f));
        add("Sakura Galaxy", .36f, 1.2f, L().sky(0x5C3CC0, 0xA468E0, 0xFF9CD4, 0xFFD6E4).cl(0xFFFFFF, 0xE888C8).ne(.8f, 0xFF90E0, 0xFFE8FF, 0x80A0FF).st(.5f), L().sky(0x08031C, 0x1C0A40, 0x4C1A68, 0x98407C).cl(0xF090C8, 0x301050).ne(1.3f, 0xD050D0, 0xFFB0E0, 0x5060F0).st(1f));
        add("Aurora Ocean", .30f, 1.1f, L().sky(0x0468B0, 0x149CC8, 0x60DCD0, 0xC8FFE4).cl(0xFFFFFF, 0x68C4D0).au(.5f, 0xB0FFE0, 0xC0E0FF), L().sky(0x010818, 0x042038, 0x085068, 0x148C88).cl(0x48B0A8, 0x062C40).ne(.4f, 0x2090C0, 0x90F0E0, 0x3050C0).au(1.2f, 0x30FFC0, 0x4080FF).st(1f));
    }

    // ------------------------------------------------------------ noise
    static float hash(int x, int y, int z, int s) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177 + s * 144665; h = (h ^ (h >>> 13)) * 1103515245; h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0xFFFFFF;
    }
    static float noise(float x, float y, float z, int s, int per) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z); float fx = x - xi, fy = y - yi, fz = z - zi;
        fx = fx * fx * fx * (fx * (fx * 6 - 15) + 10); fy = fy * fy * fy * (fy * (fy * 6 - 15) + 10); fz = fz * fz * fz * (fz * (fz * 6 - 15) + 10);
        int x1 = xi + 1, y1 = yi + 1, z1 = zi + 1;
        if (per > 0) { xi = Math.floorMod(xi, per); x1 = Math.floorMod(x1, per); yi = Math.floorMod(yi, per); y1 = Math.floorMod(y1, per); zi = Math.floorMod(zi, per); z1 = Math.floorMod(z1, per); }
        float a = lerp(lerp(hash(xi, yi, zi, s), hash(x1, yi, zi, s), fx), lerp(hash(xi, y1, zi, s), hash(x1, y1, zi, s), fx), fy);
        float b = lerp(lerp(hash(xi, yi, z1, s), hash(x1, yi, z1, s), fx), lerp(hash(xi, y1, z1, s), hash(x1, y1, z1, s), fx), fy);
        return lerp(a, b, fz);
    }
    static float worley(float x, float y, float z, int s, int per) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z); float best = 9;
        for (int i = -1; i < 2; i++) for (int j = -1; j < 2; j++) for (int k = -1; k < 2; k++) {
            int a = Math.floorMod(xi + i, per), b = Math.floorMod(yi + j, per), c = Math.floorMod(zi + k, per);
            float dx = xi + i + hash(a, b, c, s) - x, dy = yi + j + hash(a, b, c, s + 1) - y, dz = zi + k + hash(a, b, c, s + 2) - z;
            best = Math.min(best, dx * dx + dy * dy + dz * dz);
        }
        return 1 - Math.min(1, (float) Math.sqrt(best));
    }
    static float fbm(float x, float y, float z, int s, int oct) {
        float sum = 0, amp = .5f, all = 0;
        for (int i = 0; i < oct; i++) { sum += noise(x, y, z, s + i * 17, 0) * amp; all += amp; amp *= .5f; float nx = x * 1.62f + z * 1.2f + 3.1f, nz = z * 1.62f - x * 1.2f + 7.7f; x = nx; z = nz; y = y * 2.02f + 1.3f; }
        return sum / all;
    }
    static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static float smooth(float a, float b, float v) { v = clamp((v - a) / (b - a)); return v * v * (3 - 2 * v); }
    static int mix(int a, int b, float t) { t = clamp(t); return (int) lerp(a >> 16 & 255, b >> 16 & 255, t) << 16 | (int) lerp(a >> 8 & 255, b >> 8 & 255, t) << 8 | (int) lerp(a & 255, b & 255, t); }
    static void over(float[] c, int col, float a) { a = clamp(a); c[0] += ((col >> 16 & 255) - c[0]) * a; c[1] += ((col >> 8 & 255) - c[1]) * a; c[2] += ((col & 255) - c[2]) * a; }
    static void light(float[] c, int col, float a) { c[0] += (255 - c[0]) * (col >> 16 & 255) / 255f * a; c[1] += (255 - c[1]) * (col >> 8 & 255) / 255f * a; c[2] += (255 - c[2]) * (col & 255) / 255f * a; }

    // ------------------------------------------------------------ clouds: a real layer of cloud, light goes through it
    static final int N = 128; static float[] VA = new float[N * N * N], VB = new float[N * N * N];
    static void volumes() {
        IntStream.range(0, N).parallel().forEach(k -> { for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            float x = i / (float) N, y = j / (float) N, z = k / (float) N;
            float p = noise(x * 4, y * 4, z * 4, 3, 4) * .55f + noise(x * 8, y * 8, z * 8, 5, 8) * .30f + noise(x * 16, y * 16, z * 16, 7, 16) * .15f;
            float w = worley(x * 6, y * 6, z * 6, 20, 6) * .60f + worley(x * 12, y * 12, z * 12, 30, 12) * .28f + worley(x * 24, y * 24, z * 24, 40, 24) * .12f;
            VA[(k * N + j) * N + i] = p * .5f + w * .62f;                                 // round heaps
            VB[(k * N + j) * N + i] = worley(x * 8, y * 8, z * 8, 50, 8) * .6f + worley(x * 16, y * 16, z * 16, 60, 16) * .28f + worley(x * 32, y * 32, z * 32, 70, 32) * .12f;
        } });
    }
    static float tex(float[] v, float x, float y, float z) {
        x = (x - (float) Math.floor(x)) * N; y = (y - (float) Math.floor(y)) * N; z = (z - (float) Math.floor(z)) * N;
        int i = (int) x, j = (int) y, k = (int) z; float fx = x - i, fy = y - j, fz = z - k; i &= N - 1; j &= N - 1; k &= N - 1;
        int i1 = i + 1 & N - 1, j1 = (j + 1 & N - 1) * N, k1 = (k + 1 & N - 1) * N * N; j *= N; k *= N * N;
        return lerp(lerp(lerp(v[k + j + i], v[k + j + i1], fx), lerp(v[k + j1 + i], v[k + j1 + i1], fx), fy), lerp(lerp(v[k1 + j + i], v[k1 + j + i1], fx), lerp(v[k1 + j1 + i], v[k1 + j1 + i1], fx), fy), fz);
    }
    static final float R = 70, T = .75f;
    /** detail: 0 = only the rough shape, 1 = with small heaps, more = also very fine edges (1 + how strong). */
    static float dens(Sky s, float x, float alt, float z, float detail) {
        float hf = (alt - 1) / (T * s.scale); if (hf <= 0 || hf >= 1) return 0;
        float f = .30f / s.scale, ox = s.seed * .137f, oz = s.seed * .071f;
        float big = tex(VA, x * f * .23f + oz, .31f + s.seed * .01f, z * f * .23f + ox);                 // where there are clouds at all
        float cov = s.cover + (big - .52f) * 1.5f - .9f * smooth(1.5f, .75f, (float) Math.sqrt(x * x + z * z));   // free sky right above you
        if (cov < -.45f) return 0;                                                                        // can never become a cloud
        float prof = smooth(0, .10f, hf) * (1 - smooth(.25f, 1f, hf) * .75f);                              // flat below, round above
        float d = tex(VA, x * f + ox, alt * f, z * f + oz) * prof - (.86f - cov * .62f);
        if (detail <= 0) { d /= .16f; return d < 0 ? 0 : d > 1 ? 1 : d; }
        if (d < -.12f) return 0;
        // small heaps on the big ones: they move the edge itself, so it stays clear and does not get foggy
        d += (tex(VB, x * f * 2.3f, alt * f * 2.3f, z * f * 2.3f) - .56f) * .30f;
        if (detail > 1 && d > -.06f && d < .20f) d += ((tex(VB, x * f * 6.1f + .3f, alt * f * 6.1f, z * f * 6.1f) - .56f) * .15f + (tex(VB, x * f * 15.7f + .7f, alt * f * 15.7f, z * f * 15.7f) - .56f) * .06f) * (detail - 1);
        d /= .075f; if (d > 1) d = 1;
        return d < 0 ? 0 : d;
    }
    /** out[0] = how much cloud, out[1] = how bright it is. */
    static void cloud(Sky s, float dx, float dy, float dz, float jit, float[] out) {
        out[0] = out[1] = 0; if (dy < .012f || s.cover <= 0) return;
        float top = 1 + T * s.scale, b = R * dy, t0 = -b + (float) Math.sqrt(b * b + 2 * R + 1), t1 = -b + (float) Math.sqrt(b * b + 2 * R * top + top * top);
        int n = 100; float st = (t1 - t0) / n, tr = 1, li = 0, sig = 9f / s.scale;
        for (int i = 0; i < n && tr > .015f; i++) {
            float t = t0 + (i + jit) * st, x = dx * t, z = dz * t, alt = (float) Math.sqrt((R + dy * t) * (R + dy * t) + x * x + z * z) - R;
            float d = dens(s, x, alt, z, 1 + smooth(9, 3, t)); if (d <= 0) continue;
            float od = 0, q = .035f * s.scale, at = 0;
            for (int k = 0; k < 6; k++) { at += q; od += dens(s, x + .50f * at, alt + .76f * at, z + .41f * at, k < 3 ? 1 : 0) * q; q *= 1.5f; }
            float hf = (alt - 1) / (T * s.scale), sun = (float) (Math.exp(-od * sig * .85f) * .72 + Math.exp(-od * sig * .2f) * .28);
            float a = 1 - (float) Math.exp(-d * sig * Math.min(st, .16f * s.scale) * 1.25f), lum = sun * .80f + (.06f + .22f * hf);
            li += tr * a * lum; tr *= 1 - a;
        }
        float a = 1 - tr; if (a > .001f) { out[1] = clamp(li / a); out[0] = smooth(.05f, .82f, a) * smooth(.012f, .085f, dy); }   // clear edges
    }

    // ------------------------------------------------------------ one point
    /** cl = cloud here (amount, light). */
    static void point(Sky sk, Look l, float x, float y, float z, float[] cl, float[] c) {
        float e = Math.abs(y); boolean down = y < 0;
        c[0] = c[1] = c[2] = 0; over(c, l.h, 1); over(c, l.l, smooth(-.02f, .22f, e)); over(c, l.m, smooth(.10f, .55f, e)); if (!down) over(c, l.z, smooth(.38f, 1, e));
        if (l.glow > 0) { float d = x * (float) Math.sin(l.glowAt) + z * (float) Math.cos(l.glowAt); over(c, l.glowCol, l.glow * (float) (Math.exp(-(1 - d) * 3.4) * Math.exp(-e * 5.5))); }
        int s = sk.seed;
        if (l.neb > 0) {
            float ny = Math.max(y, -.3f), across = x * .62f + ny * .38f - z * .68f, wx = fbm(x * 1.7f, ny * 1.7f, z * 1.7f, s + 5, 4) - .5f, wy = fbm(x * 1.9f + 7, ny * 1.9f, z * 1.9f, s + 6, 4) - .5f;
            float band = (float) Math.exp(-Math.pow((across + wx * .5f) / .42f, 2)), n = fbm(x * 2.6f + wx * 2.6f, ny * 2.6f + wy * 1.8f, z * 2.6f - wx * 2.2f, s + 9, 7);
            float dust = fbm(x * 4.2f - wx * 3f, ny * 4.2f + wy * 3f, z * 4.2f, s + 13, 6), hue = fbm(x * 1.3f + wy, ny * 1.3f, z * 1.3f, s + 21, 3), fade = smooth(-.02f, .28f, y);
            float core = band * smooth(.34f, .68f, n), dark = 1 - .8f * smooth(.50f, .64f, dust) * band;
            light(c, mix(l.n3, l.n1, smooth(.38f, .60f, hue)), l.neb * fade * (.20f * band + .62f * core) * dark);
            light(c, l.n2, l.neb * fade * .70f * core * smooth(.50f, .76f, n) * dark);
        }
        if (l.aur > 0 && y > .02f) {
            float az = (float) Math.atan2(x, z), sx = (float) Math.sin(az), sz = (float) Math.cos(az);
            for (int k = 0; k < 3; k++) {
                float curve = .14f + .15f * k + .40f * (fbm(sx * 1.7f + k * 9, k * 4.7f, sz * 1.7f, s + 31 + k, 4) - .5f), up = y - curve, len = .24f + .10f * k;
                float edge = smooth(-.05f, .035f, up), tail = up > 0 ? (float) Math.exp(-up / len * 1.6f) : 1;
                float rays = .55f + .45f * smooth(.2f, .8f, fbm(sx * 11 + k * 5, .5f + up * .8f, sz * 11, s + 47 + k, 3)), where = smooth(.34f, .60f, fbm(sx * 1.1f + 5 * k, 2.2f, sz * 1.1f, s + 61 + k, 2));
                light(c, mix(l.a1, l.a2, smooth(.05f, len * 1.2f, up)), l.aur * (.60f - .13f * k) * edge * tail * rays * where);
            }
        }
        if (l.wisp > 0 && y > 0) {
            float q = 1 / (y + .25f), px = x * q, pz = z * q, w = fbm(px * .6f, 1.5f, pz * .6f, s + 71, 3) - .5f, n = fbm(px * .6f + w * 2, 4.2f, pz * 2f + w * 1.4f, s + 75, 5);
            over(c, l.wispCol, l.wisp * smooth(.46f, .82f, n) * smooth(.08f, .40f, y));
        }
        if (cl[0] > 0) { int col = mix(l.shade, l.lit, smooth(.10f, .86f, cl[1])); col = mix(col, l.h, smooth(.30f, .03f, e) * .55f); over(c, col, cl[0] * (down ? .80f : 1)); }
        over(c, l.h, .75f * smooth(.07f, -.01f, e));
    }
    static int b(float v) { return v < 0 ? 0 : v > 255 ? 255 : (int) v; }
    static int pack(float[] c, int i, int j) { float g = (hash(i, j, 1, 5) + hash(i, j, 2, 9) - 1) * .8f + .5f; return b(c[0] + g) << 16 | b(c[1] + g) << 8 | b(c[2] + g); }

    /** The upper half of the sky gets 4/5 of the rows (it is what you look at), the lower half the rest. SkyDraw.ballPoint does the same. */
    static double lat(int j, int h) { double v = (j + .5) / h; return v < .8 ? Math.PI / 2 * (1 - v / .8) : -Math.PI / 2 * (v - .8) / .2; }

    /** Clouds of the upper half as a map: {amount, light} per pixel; the lower half shows them turned (like looking down on clouds). */
    static float[] clouds(Sky s, int w, int h) {
        int up = h * 4 / 5; float[] o = new float[w * up * 2]; if (s.cover <= 0) return o;
        IntStream.range(0, up).parallel().forEach(j -> { float[] q = new float[2]; double lat = lat(j, h); float y = (float) Math.sin(lat), r = (float) Math.cos(lat);
            for (int i = 0; i < w; i++) { double a = (i + .5) / w * Math.PI * 2; cloud(s, r * (float) Math.sin(a), y, r * (float) Math.cos(a), .35f + .3f * hash(i, j, 8, 3), q); o[(j * w + i) * 2] = q[0]; o[(j * w + i) * 2 + 1] = q[1]; } });
        return o;
    }
    static BufferedImage map(Sky s, Look l, float[] cl, int w, int h) {
        int[] px = new int[w * h];
        int up = h * 4 / 5; IntStream.range(0, h).parallel().forEach(j -> { float[] c = new float[3], q = new float[2]; double lat = lat(j, h); float y = (float) Math.sin(lat), r = (float) Math.cos(lat);
            int cj = j < up ? j : Math.max(0, up - 1 - (j - up) * 4), off = j < up ? 0 : w * 3 / 8;
            for (int i = 0; i < w; i++) { double a = (i + .5) / w * Math.PI * 2; int k = (cj * w + (i + off) % w) * 2; q[0] = cl[k]; q[1] = cl[k + 1]; point(s, l, r * (float) Math.sin(a), y, r * (float) Math.cos(a), q, c); px[j * w + i] = pack(c, i, j); } });
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); o.setRGB(0, 0, w, h, px, 0, w); return o;
    }
    /** A look like through a window. */
    static BufferedImage view(Sky s, Look l, int w, int h, float yaw, float pitch, float fov) {
        int[] px = new int[w * h]; float f = (float) Math.tan(Math.toRadians(fov / 2)), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch), cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        IntStream.range(0, h).parallel().forEach(j -> { float[] c = new float[3], sum = new float[3], q = new float[2]; for (int i = 0; i < w; i++) { sum[0] = sum[1] = sum[2] = 0;
            for (int a = 0; a < 4; a++) { float u = ((i + .25f + .5f * (a & 1)) / w * 2 - 1) * f, v = (1 - (j + .25f + .5f * (a >> 1)) / h * 2) * f * h / w, y = v * cp + sp, z = cp - v * sp, n = 1 / (float) Math.sqrt(u * u + y * y + z * z);
                float dx = (u * cy + z * sy) * n, dy = y * n, dz = (z * cy - u * sy) * n; cloud(s, dx, dy, dz, .5f, q); point(s, l, dx, dy, dz, q, c); for (int k = 0; k < 3; k++) sum[k] += c[k] / 4; }
            px[j * w + i] = pack(sum, i, j); } });
        if (l.stars > 0) for (int k = 0; k < STARS * l.stars; k++) { float[] st = star(k); float x = st[0] * cy - st[2] * sy, z0 = st[0] * sy + st[2] * cy, z = z0 * cp + st[1] * sp, y = st[1] * cp - z0 * sp; if (z < .05f || st[1] < .03f) continue;
            float[] q = new float[2]; cloud(s, st[0], st[1], st[2], .5f, q); float X = (x / z / f + 1) / 2 * w, Y = (1 - y / z / f * w / h) / 2 * h, rad = Math.max(.6f, st[3] / fov * w * .55f), a = st[4] * smooth(.03f, .3f, st[1]) * clamp(1 - q[0] * 1.6f);
            for (int j = (int) (Y - rad * 2); j <= Y + rad * 2; j++) for (int i = (int) (X - rad * 2); i <= X + rad * 2; i++) { if (i < 0 || j < 0 || i >= w || j >= h) continue; float d = (float) Math.hypot(i + .5f - X, j + .5f - Y) / rad, m = a * clamp(1.35f - d); if (m > 0) px[j * w + i] = mix(px[j * w + i], (int) st[5], m); } }
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); o.setRGB(0, 0, w, h, px, 0, w); return o;
    }

    // the same stars as in the mod (SkyArt.star)
    static final int STARS = 1500;
    static float[] star(int i) {
        float y = hash(i, 1, 3, 77) * 1.08f - .08f, a = hash(i, 2, 3, 77) * (float) (Math.PI * 2), r = (float) Math.sqrt(Math.max(0, 1 - y * y)), m = hash(i, 4, 3, 77), t = hash(i, 5, 3, 77); m = m * m * m * m;
        int col = t < .55f ? 0xFFFFFF : t < .75f ? 0xCFE0FF : t < .9f ? 0xFFF0D2 : 0xFFD9E8;
        return new float[]{r * (float) Math.sin(a), y, r * (float) Math.cos(a), .17f + .42f * m, .4f + .6f * Math.max(m, hash(i, 6, 3, 77) * .75f), col};
    }
    static void jpg(BufferedImage b, File f, float q) throws Exception {
        ImageWriter w = ImageIO.getImageWritersByFormatName("jpg").next(); ImageWriteParam p = w.getDefaultWriteParam(); p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(q);
        f.delete(); try (var o = ImageIO.createImageOutputStream(f)) { w.setOutput(o); w.write(null, new IIOImage(b, null, null), p); } w.dispose();
    }
    static float yaw(Sky s) { return s.d.neb > .5f ? 4.0f : 1.0f + s.seed * .37f; }

    public static void main(String[] a) throws Exception {
        long t0 = System.nanoTime(); File out = new File(a[0]); out.mkdirs(); volumes(); System.out.println("volumes " + (System.nanoTime() - t0) / 1000000 + " ms");
        if (a.length > 1) {
            int w = 400, h = 210, per = 5; for (int part = 0; part < 2; part++) { BufferedImage o = new BufferedImage(w * 4 + 12, (h + 4) * per, BufferedImage.TYPE_INT_RGB);
                for (int k = 0; k < 10; k++) for (int n = 0; n < 2; n++) { Sky s = S.get(part * 10 + k); int c = k * 2 + n; o.setRGB(c % 4 * (w + 4), c / 4 * (h + 4), w, h, view(s, n == 0 ? s.d : s.n, w, h, yaw(s), .36f, 95).getRGB(0, 0, w, h, null, 0, w), 0, w); }
                ImageIO.write(o, "png", new File(out, "sheet" + part + ".png")); }
            System.out.println("sheets " + (System.nanoTime() - t0) / 1000000 + " ms"); return;
        }
        StringBuilder txt = new StringBuilder(); int W = 4096, H = 1280; Set<String> only = new HashSet<>(Arrays.asList(System.getProperty("only", "").split(",")));
        for (int i = 0; i < S.size(); i++) { Sky s = S.get(i); txt.append(s.name).append('|').append(String.format("%06X|%06X", mix(s.d.h, s.d.l, .15f), mix(s.n.h, s.n.l, .15f))).append('|').append(s.d.stars).append('|').append(s.n.stars).append('\n');
            if (!only.contains("") && !only.contains("" + i)) continue; float[] cl = clouds(s, W, H);
            jpg(map(s, s.d, cl, W, H), new File(out, i + "d.jpg"), .93f); jpg(map(s, s.n, cl, W, H), new File(out, i + "n.jpg"), .94f); jpg(view(s, s.d, 320, 180, yaw(s), .36f, 90), new File(out, i + "t.jpg"), .93f);
            byte[] st = new byte[STARS]; float[] q = new float[2]; for (int k = 0; k < STARS; k++) { float[] v = star(k); cloud(s, v[0], v[1], v[2], .5f, q); st[k] = (byte) (int) (255 * smooth(.03f, .3f, v[1]) * clamp(1 - q[0] * 1.6f)); }
            try (var o = new FileOutputStream(new File(out, i + "s.bin"))) { o.write(st); }
            System.out.println(i + " " + s.name + " " + (System.nanoTime() - t0) / 1000000 + " ms"); }
        try (var o = new FileOutputStream(new File(out, "skies.txt"))) { o.write(txt.toString().getBytes("UTF-8")); }
    }
}