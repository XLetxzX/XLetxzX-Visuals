package de.xletxzx.visuals;

import java.util.List;
import java.util.Map;

import static de.xletxzx.visuals.Cosmetics3D.*;
import static de.xletxzx.visuals.CosmeticsMore.hat;
import static de.xletxzx.visuals.CosmeticsMore.wrap;
import static de.xletxzx.visuals.CosmeticsWings.light;
import static de.xletxzx.visuals.CosmeticsWings.mix;

/** Hats from 2026-12-24: neon horns, wire bird, sun ring, flower wreaths and six knitted beanies. All own designs. */
final class CosmeticsHats {
    private CosmeticsHats() {}

    /** A flat blossom on one side of the head: side 0 front, 1 left (+x), 2 back, 3 right; a = place along this side. */
    private static void blossom(D d, int side, float a, float y, float r, float s, int petal, int petal2, int mid) {
        float[][] q = {{-0.5f, -1, 0.5f, 1, 0.3f}, {-1, -0.5f, 1, 0.5f, 0.32f}, {-0.8f, -0.8f, 0.8f, 0.8f, 0.22f}, {-0.42f, -0.42f, 0.42f, 0.42f, 0.5f}};
        for (int i = 0; i < 4; i++) {
            float a0 = a + q[i][0] * s, a1 = a + q[i][2] * s, y0 = y + q[i][1] * s, y1 = y + q[i][3] * s;
            on(d, side, a0, y0, a1, y1, r - 0.2f, r + q[i][4], i == 3 ? mid : i == 2 ? petal2 : petal);
        }
    }
    /** A box on one side of the head: a0..a1 along the side, r0..r1 away from the middle. */
    private static void on(D d, int side, float a0, float y0, float a1, float y1, float r0, float r1, int col) {
        switch (side) {
            case 0: d.b(a0, y0, -r1, a1, y1, -r0, col); break;
            case 1: d.b(r0, y0, a0, r1, y1, a1, col); break;
            case 2: d.b(-a1, y0, r0, -a0, y1, r1, col); break;
            default: d.b(-r1, y0, -a1, -r0, y1, -a0, col); break;
        }
    }
    /** Green twigs around the head with blossoms on every side. */
    private static Shape wreath(String key, String name, int petal, int petal2, int mid) {
        D d = hat(key, name); float r = 4.75f;
        for (int side = 0; side < 4; side++) for (int i = 0; i < 6; i++) {
            float a = -r + i * 1.6f, y = -8.1f + 0.45f * (float) Math.sin(i * 1.9 + side);
            on(d, side, a, y, a + 1.75f, y + 0.95f, r - 0.45f, r + 0.4f, i % 2 == 0 ? 0x3E8A34 : 0x55A644);
            if (i % 2 == 1) { float ly = y + (i == 3 ? 0.9f : -0.6f); on(d, side, a + 0.3f, ly, a + 1.1f, ly + 0.7f, r + 0.1f, r + 0.6f, 0x6CC050); }   // a leaf that stands out
        }
        for (int side = 0; side < 4; side++) for (int i = 0; i < 3; i++) blossom(d, side, -3.6f + i * 3.3f, -7.7f + (i == 1 ? 0.35f : -0.25f), r + 0.35f, i == 1 ? 1.35f : 1.15f, petal, petal2, mid);
        return d.done();
    }
    /** Knitted hat: body with a rounded top and a thick brim with ribs. */
    private static D knit(String key, String name, float top, int body, int crown, int brim, int rib) {
        D d = hat(key, name);
        d.b(-4.6f, top + 0.7f, -4.6f, 4.6f, -7, 4.6f, body).b(-4.1f, top, -4.1f, 4.1f, top + 0.7f, 4.1f, crown);
        d.b(-5.2f, -7.4f, -5.2f, 5.2f, -5.5f, 5.2f, brim).b(-5, -7.65f, -5, 5, -7.4f, 5, light(brim, 1.1f)).b(-5, -5.5f, -5, 5, -5.3f, 5, light(brim, 0.8f));
        wrap(d, 5.2f, -7.4f, 0.65f, 3, (i, r) -> i % 4 == 0 ? rib : i % 4 == 1 ? light(brim, 0.94f) : i % 4 == 3 ? light(brim, 1.07f) : 0);
        return d;
    }
    /** A fluffy ball with rounded corners. */
    private static void pom(D d, float x, float y, float z, float r, int c1, int c2) {
        float s = r * 0.65f, m = r * 0.84f, h = r * 0.5f;
        d.b(x - r, y - s, z - s, x + r, y + s, z + s, c1).b(x - s, y - r, z - s, x + s, y + r, z + s, c2).b(x - s, y - s, z - r, x + s, y + s, z + r, c1).b(x - m, y - m, z - h, x + m, y + m, z + h, c2).b(x - h, y - m, z - m, x + h, y + m, z + m, c1);
    }
    /** A picture on the flat top of a hat: every character is one pixel, looked up in the colours. */
    private static void topPic(D d, float y, float half, String[] px, Map<Character, Integer> col) {
        int n = px.length; float c = 2 * half / n;
        for (int j = 0; j < n; j++) for (int i = 0; i < n; ) {
            char k = px[j].charAt(i); int e = i + 1; while (e < n && px[j].charAt(e) == k) e++;
            if (col.containsKey(k)) d.b(-half + i * c, y - 0.09f, -half + j * c, -half + e * c, y, -half + (j + 1) * c, col.get(k));
            i = e;
        }
    }
    private static Shape neon(String key, String name, int dark, int bright) {
        D d = hat(key, name).g();
        // rough black rock on the side of the head
        int[] ro = {0x23262A, 0x2C3034, 0x1B1D21, 0x34383C};
        d.b(-6, -8.6f, -2.2f, -4, -4.4f, 2.2f, ro[0]).b(-5.4f, -9.6f, -1.7f, -2.8f, -8, 1.7f, ro[1]).b(-6.6f, -7.8f, -1.6f, -5.6f, -5, 1.6f, ro[2]).b(-5.8f, -8, -2.9f, -4.2f, -5.8f, -1.8f, ro[3]).b(-5.7f, -7.4f, 1.8f, -4.2f, -5, 2.9f, ro[1])
            .b(-5.6f, -4.6f, -1.2f, -4.1f, -3.6f, 1.4f, ro[2]).b(-6.3f, -9, -0.6f, -5, -8.2f, 1.4f, ro[3]);
        d.glow().b(-6.7f, -6.9f, -0.5f, -6.55f, -5.9f, 0.5f, dark).glowEnd().mirror();
        // the tube: dark at the rock, bright at the end
        d.g().glow();
        for (int i = 0; i < 6; i++) { float y = -9.4f - i * 1.25f; int c = mix(dark, bright, i / 5f); d.b(-6.25f, y - 1.25f, -0.85f, -3.95f, y, 0.85f, light(c, 0.94f)).b(-5.95f, y - 1.25f, -1.15f, -4.25f, y, 1.15f, c); }
        d.b(-5.75f, -17, -0.7f, -4.45f, -16.9f, 0.7f, light(bright, 0.7f)).glowEnd().rot(-5.1f, -9, 0, 0, 0, -24, 0).mirror();
        return d.done();
    }

    static void addAll(List<Shape> l) {
        l.add(neon("h_neonpink", "Neon Horns Pink", 0xA81C78, 0xFF8AD8));
        l.add(neon("h_neonblue", "Neon Horns Blue", 0x6A4AF0, 0xA8BCFF));

        // a silly bird made of wire that stands on the head and nods
        D w = hat("h_wirebird", "Silly Wire Bird");
        int wi = 0xB8BCC4, ws = 0xF6F6F6, re = 0xC81414, bl = 0x1A2AE8;
        w.g().b(-1.9f, -8.7f, -2.6f, -0.7f, -8, 1.2f, re).b(-1.6f, -14, -0.3f, -1, -8.7f, 0.3f, ws).b(-1.7f, -14.4f, -0.4f, -0.9f, -14, 0.4f, light(ws, 0.85f)).mirror();
        for (float y : new float[]{-15.6f, -12.6f}) for (float x : new float[]{-1.5f, 1.3f}) w.b(x, y, -1.8f, x + 0.2f, y + 0.2f, 2.2f, wi);
        for (float z : new float[]{-1.8f, 0.2f, 2}) {
            for (float x : new float[]{-1.5f, 1.3f}) w.b(x, -15.6f, z, x + 0.2f, -12.4f, z + 0.2f, wi);
            for (float y : new float[]{-15.6f, -12.6f}) w.b(-1.5f, y, z, 1.5f, y + 0.2f, z + 0.2f, light(wi, 0.88f));
        }
        w.g().b(-0.35f, -18.6f, -2.5f, 0.35f, -15, -1.8f, wi).b(-1, -18.9f, -3.1f, 1, -18.1f, -1.2f, 0xE02020);
        pom(w, 0, -20.4f, -2.4f, 2.1f, bl, light(bl, 1.2f));
        w.b(-0.35f, -20.6f, -7, 0.35f, -19.9f, -4.3f, re).b(-0.25f, -19.9f, -6.2f, 0.25f, -19.5f, -4.3f, 0x8A0C0C);
        for (int s = -1; s <= 1; s += 2) w.b(s * 1.05f - 0.45f, -21.4f, -4.6f, s * 1.05f + 0.45f, -20.5f, -4.2f, 0xFFFFFF).b(s * 0.95f - 0.17f, -21.1f, -4.7f, s * 0.95f + 0.17f, -20.75f, -4.6f, 0x101010);
        w.rot(0, -15, -1.8f, 14, 0, 0, A_NODDY);
        l.add(w.done());

        // a flat ring of light with four small rays, turns slowly
        D s = hat("h_sunring", "Sun Ring"); int y1 = 0xFFE22E, y2 = 0xFFD21A;
        s.g().glow().b(-3, -12.4f, -4.6f, 3, -11.4f, -3.4f, y1).b(-3, -12.4f, 3.4f, 3, -11.4f, 4.6f, y1).b(-4.6f, -12.4f, -3, -3.4f, -11.4f, 3, y2).b(3.4f, -12.4f, -3, 4.6f, -11.4f, 3, y2);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) s.b(a * 2.6f, -12.4f, b * 2.6f, a * 4, -11.4f, b * 4, light(y2, 0.97f));
        for (int a = -1; a <= 1; a += 2) s.b(-0.6f, -12.2f, a * 5.8f, 0.6f, -11.6f, a * 6.8f, y1).b(a * 5.8f, -12.2f, -0.6f, a * 6.8f, -11.6f, 0.6f, y1);
        l.add(s.glowEnd().rot(0, -12, 0, 0, 0, 0, A_SPIN_REV).done());

        l.add(wreath("h_lotuswreath", "Lotus Wreath", 0xF8C4D8, 0xFFF2F6, 0xF0B43C));
        l.add(wreath("h_sunwreath", "Sunflower Wreath", 0xFFDC28, 0xF6B81C, 0x3E2614));

        // cranberry: white and blue knit, red top with a star, white ball
        int cr = 0xB4123E;
        D c = knit("h_cranberry", "Cranberry Beanie", -11.6f, 0xF0F4FA, cr, 0xC41C46, 0x961034);
        wrap(c, 4.6f, -10.9f, 0.575f, 6, (i, r) -> r == 0 ? cr : r == 5 ? 0x3A62B4 : ((i + r) % 8 < 2 || (i - r + 16) % 8 < 2) && r > 1 ? 0x3A62B4 : (i * 3 + r * 5) % 11 == 0 ? 0xC8D4EC : 0);
        topPic(c, -11.6f, 3.6f, new String[]{"...bb...", ".bbwwbb.", ".bwwwwb.", "bwwrrwwb", "bwwrrwwb", ".bwwwwb.", ".bbwwbb.", "...bb..."}, Map.of('b', 0x3A62B4, 'w', 0xF0F4FA, 'r', cr));
        pom(c, 0, -12.9f, 0, 1.5f, 0xFFFFFF, 0xE4EAF2);
        l.add(c.done());

        // cabin: cream with dark signs and a red line, ear flaps
        int cm = 0xF0DEC6, dk = 0x32424E, rd = 0xA81C34;
        D a = knit("h_cabin", "Cabin Beanie", -12, cm, 0xE6D0B4, 0x44525E, 0x303C46);
        wrap(a, 4.6f, -11.3f, 0.575f, 6, (i, r) -> r == 5 ? rd : r > 0 && (Math.abs(i % 8 - 4) == Math.abs(r - 2) || i % 8 == 0 && r < 4) ? dk : r == 3 && i % 8 == 4 ? rd : 0);
        topPic(a, -12, 3.6f, new String[]{"-.d..d.-", ".d.dd.d.", "d.d..d.d", ".d.rr.d.", ".d.rr.d.", "d.d..d.d", ".d.dd.d.", "-.d..d.-"}, Map.of('d', dk, 'r', rd));
        a.b(-1, -13, -1, 1, -12, 1, 0xDEC4A6).b(-0.6f, -13.5f, -0.6f, 0.6f, -13, 0.6f, cm);
        a.g().b(-5.2f, -5.5f, -1.8f, -4.4f, -2, 1.8f, cm).b(-5.3f, -4.6f, -0.8f, -5.2f, -3, 0.8f, rd).b(-5.05f, -2, -1.1f, -4.5f, -1.1f, 1.1f, 0xDEC4A6).b(-4.9f, -1.1f, -0.3f, -4.6f, 1.2f, 0.3f, dk).rot(-4.8f, -5.5f, 0, 0, 0, 0, A_SWAY).mirror();
        l.add(a.done());

        // fjord: dark blue with a white pattern
        int fb = 0x2A4470, fw = 0xF2EEE2;
        D f = knit("h_fjord", "Fjord Beanie", -11.8f, fb, 0x31507F, 0x2E5486, 0x1E3A62);
        String[] nord = {"wwwwwwww", ".w.ww.w.", "w.w..w.w", ".w.ww.w.", "w.w..w.w", "wwwwwwww"};
        wrap(f, 4.6f, -11.1f, 0.575f, 6, (i, r) -> nord[r].charAt(i % 8) == 'w' ? fw : 0);
        topPic(f, -11.8f, 3.7f, new String[]{"wwwwwwww", "w......w", "w.wwww.w", "w.w..w.w", "w.w..w.w", "w.ww.w.w", "w......w", "wwwwwwww"}, Map.of('w', fw));
        l.add(f.done());

        // evergreen: green with berries, light brim, big ball and two small ones on strings
        D e = knit("h_evergreen", "Evergreen Beanie", -12.6f, 0x3E7436, 0x5C9048, 0xF2E6DC, 0xDDB8B0);
        wrap(e, 4.6f, -11.9f, 0.575f, 8, (i, r) -> r == 4 ? i % 4 == 1 ? 0xB01440 : i % 4 == 3 ? 0xF6EEE4 : 0x2E5A2A : r == 5 ? i % 4 == 3 ? 0xB01440 : i % 4 == 1 ? 0xF6EEE4 : 0x2E5A2A : r == 3 || r == 6 ? 0x5C9048 : i % 3 == r % 3 ? 0x4C8440 : 0);
        for (int i = 0; i < 4; i++) e.b(-3.6f + i * 2, -12.7f, -4, -2.7f + i * 2, -12.6f, 4, 0x4C8440);
        pom(e, 0, -14.2f, 0, 2, 0xF4E8DE, 0xE4C6BC);
        e.g().b(-5.1f, -5.4f, -0.15f, -4.8f, -1.4f, 0.15f, 0xD8C4B8); pom(e, -4.95f, -0.5f, 0, 1.15f, 0xF4E8DE, 0xE4C6BC); e.rot(-4.95f, -5.4f, 0, 0, 0, 0, A_SWAY).mirror();
        l.add(e.done());

        // bear with ears, eyes and red cheeks on the front
        int be = 0xA8785A, bd = 0x8C6048;
        D b = knit("h_bearhat", "Bear Ear Beanie", -11.4f, be, 0xB4866A, 0xEEE2C4, 0xD8C8A2);
        wrap(b, 4.6f, -10.7f, 0.92f, 4, (i, r) -> r > 0 && i % 5 == 2 && i > 9 ? bd : 0);
        b.g().b(-4.4f, -13.2f, -1.4f, -2, -11, 0.2f, be).b(-4, -12.8f, -1.55f, -2.4f, -11.4f, -1.4f, 0xE0A0B0).b(-3.9f, -13.6f, -1.2f, -2.5f, -13.2f, 0, light(be, 1.08f)).rot(-3.2f, -11.4f, -0.6f, 0, 0, 0, A_EAR_L).mirror();
        b.g().b(-3.3f, -9.6f, -4.75f, -2.5f, -7.7f, -4.6f, 0x17130F).b(-3.2f, -9.5f, -4.8f, -2.9f, -9, -4.75f, 0xFFFFFF).b(-4.5f, -8.5f, -4.72f, -3.4f, -7.7f, -4.6f, 0xF090A4).mirror();
        b.b(-1.6f, -8.9f, -5.35f, 1.6f, -6.9f, -4.6f, 0xEEDCC0).b(-0.8f, -9, -5.5f, 0.8f, -8, -5.3f, 0x4A2C20).b(-0.2f, -8, -5.45f, 0.2f, -7.3f, -5.3f, 0x4A2C20);
        l.add(b.done());

        // penguin: white face, beak, little wings that flap a bit
        int pb = 0x48669E, pd = 0x39548A;
        D p = knit("h_penguinhat", "Penguin Knit Beanie", -11.6f, pb, 0x5274AE, 0x5CB4EC, 0x3C92D2);
        wrap(p, 4.6f, -10.9f, 0.92f, 4, (i, r) -> r > 0 && (i + r) % 6 == 0 && i > 9 ? pd : 0);
        p.b(-1.9f, -12, -1.9f, 1.9f, -11.6f, 1.9f, 0xF4F6FA).b(-1.4f, -12.3f, -1.4f, 1.4f, -12, 1.4f, 0xFFFFFF);
        p.g().b(-3.9f, -10.3f, -4.72f, -0.9f, -7.4f, -4.6f, 0xF6F6F8).b(-1.3f, -9.2f, -4.71f, 0, -7.4f, -4.6f, 0xF6F6F8).b(-2.9f, -9.9f, -4.82f, -2, -8.1f, -4.7f, 0x15151C).b(-2.8f, -9.8f, -4.88f, -2.45f, -9.3f, -4.8f, 0xFFFFFF).b(-3.9f, -8.4f, -4.8f, -2.9f, -7.7f, -4.7f, 0xF2A0AC).mirror();
        p.b(-0.9f, -8.8f, -5.9f, 0.9f, -8, -4.6f, 0xF6A62C).b(-0.6f, -8, -5.5f, 0.6f, -7.6f, -4.6f, 0xD8841C);
        p.g().b(-5.4f, -9.8f, -1.3f, -4.6f, -7.8f, 1.5f, pd).b(-5.5f, -7.8f, -0.8f, -4.7f, -5.8f, 1.2f, pd).b(-5.45f, -5.8f, -0.3f, -4.75f, -4.6f, 0.8f, light(pd, 0.9f)).rot(-4.8f, -9.8f, 0, 0, 0, 24, A_SWAY).mirror();
        l.add(p.done());
    }
}
