package de.xletxzx.visuals;

import de.xletxzx.visuals.CosmeticsWings.Pix;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static de.xletxzx.visuals.Cosmetics3D.*;
import static de.xletxzx.visuals.CosmeticsWings.light;
import static de.xletxzx.visuals.CosmeticsWings.mix;

/** The second big set of cosmetics (2026-12-23): wings, shields, weapons, hats, glasses, bandanas, shoulder buddies. All own designs. */
final class CosmeticsMore {
    private CosmeticsMore() {}

    /** Keys of this set - the filter "New" of the page shows them. */
    static final Set<String> NEW = new HashSet<>();

    static void addAll() {
        int n = BUILTIN.size();
        List<Shape> l = BUILTIN;
        part(() -> CosmeticsWings.addAll(l));
        part(() -> shields(l));
        part(() -> weapons(l));
        part(() -> hats(l));
        part(() -> crowns(l));
        part(() -> faces(l));
        part(() -> bandanas(l));
        part(() -> steamBuddies(l));
        part(() -> buddies(l));
        part(() -> CosmeticsBuddies.addAll(l));
        part(() -> bamboo(l));
        part(() -> petals(l));
        part(() -> CosmeticsHats.addAll(l));
        part(() -> CosmeticsNova.addAll(l));
        part(() -> Costumes.addAll(l));
        for (int i = n; i < l.size(); i++) NEW.add(l.get(i).key);
        part(() -> { for (CosmeticsArt.ArtCape a : CosmeticsArt.CAPES) NEW.add("cape:gen:" + a.key()); });
    }
    /** A mistake in one group must never take the other cosmetics away. */
    private static void part(Runnable r) { try { r.run(); } catch (Throwable t) { System.err.println("[XLetxzX] cosmetics: " + t); } }

    private static D shoulder(String key, String name) { return new D(key, name, "shoulder"); }

    // ================================================================ SHIELDS on the back
    private static final float C = 0.5f;
    private static Pix board() { return new Pix(-8, -6, 8, 16, C); }
    private static void both(Pix p, float x, float y, int col, float layer) { p.dot(x, y, col, layer); p.dot(-x - 0.001f, y, col, layer); }
    private static Shape plate(String key, String name, Pix p, boolean glow) {
        D d = new D(key, name, "back").g();
        CosmeticsWings.columns(d, p, 0, 2.3f, 0.9f, glow);
        return lower(d.done(), 3.8f);
    }
    /** Moves a finished shape down: the head would hide the top of a shield. */
    private static Shape lower(Shape s, float by) {
        for (Box b : s.boxes) { b.y0 += by; b.y1 += by; b.py += by; }
        s.bounds();
        return s;
    }
    /** A curl on both sides: starts at (x,y), turns around itself. */
    private static void curl(Pix p, float x, float y, float r, float from, float turns, int col) {
        for (float t = 0; t <= 1; t += 0.01f) {
            double a = Math.toRadians(from) + t * turns * Math.PI * 2; float q = r * (1 - 0.8f * t);
            both(p, x + (float) Math.cos(a) * q, y + (float) Math.sin(a) * q, col, 1);
        }
    }
    private static float n(float x, float y) { double v = Math.sin(Math.floor(x * 2) * 12.99 + Math.floor(y * 2) * 78.23) * 43758.55; return (float) (v - Math.floor(v)); }
    private static Pix tower(int in, int out, int rim) {
        return board().fill(0, (x, y) -> {
            float ax = Math.abs(x);
            if (ax > 5.5f || y < -3.5f || y > 13.5f) return 0;
            if (ax > 5 || y < -3 || y > 13) return rim;
            return light(mix(in, out, Math.min(1, (float) Math.hypot(x / 5.5f, (y - 5) / 8.5f))), 0.92f + 0.16f * n(x, y));
        });
    }
    private static Pix oval(CosmeticsWings.Pix.Shade s) {
        return board().fill(0, (x, y) -> Math.hypot(x / 6.2f, (y - 5) / 7.6f) <= 1 ? s.at(x, y) : 0);
    }
    private static float od(float x, float y) { return (float) Math.hypot(x / 6.2f, (y - 5) / 7.6f); }
    /** Shape of a knight's shield; > 0 = inside, the number is about the distance to the rim. */
    private static float kite(float x, float y) {
        float ax = Math.abs(x);
        if (y < -3.5f || y > 14) return -1;
        float w = y < 4 ? 6.2f : 6.2f * (float) Math.sqrt(Math.max(0, 1 - Math.pow((y - 4) / 10f, 2)));
        if (y < -2.2f) w -= (ax < 1.4f ? 0 : (-2.2f - y) * 0.6f);
        return Math.min(w - ax, y + 3.5f);
    }
    private static boolean star(float x, float y, float cx, float cy, float r) {
        double d = Math.hypot(x - cx, y - cy), a = Math.atan2(x - cx, cy - y), k = Math.PI / 5;
        double m = Math.abs(Math.floorMod((long) Math.floor((a + Math.PI * 2) / k), 2L)), f = ((a + Math.PI * 2) / k) % 1;
        double u = m == 0 ? f : 1 - f;   // 0 at a tip, 1 between two tips
        return d < r * (0.40 / (0.40 + u * 0.62));
    }

    private static void shields(List<Shape> l) {
        // purple star shield
        Pix p = tower(0x18141E, 0x241A30, 0x4A1A78);
        int v = 0x7A2AC0;
        for (float[] q : new float[][]{{2, -2, 5, -2}, {2, -2, 2, 1}, {2, 1, 4, 1}, {4, 1, 4, 5}, {4, 5, 3, 5}, {3, 5, 3, 8}, {3, 8, 4.4f, 8}, {4.4f, 8, 4.4f, 12}, {1, 12, 4.4f, 12}, {1, 10, 1, 12}, {1, 10, 2.4f, 10}}) {
            float len = Math.max(Math.abs(q[2] - q[0]), Math.abs(q[3] - q[1]));
            for (float t = 0; t <= len; t += 0.25f) both(p, q[0] + (q[2] - q[0]) * t / len + 0.2f, q[1] + (q[3] - q[1]) * t / len + 0.2f, v, 1);
        }
        for (float[] s : new float[][]{{4.2f, -1.6f}, {2.2f, 1.2f}, {4.2f, 5.2f}, {2.6f, 8.2f}, {4.4f, 11.4f}, {1.2f, 12.2f}}) {
            both(p, s[0], s[1], 0xFFFFFF, 2); both(p, s[0] + C, s[1], 0xD8B0FF, 2); both(p, s[0] - C, s[1], 0xD8B0FF, 2); both(p, s[0], s[1] + C, 0xD8B0FF, 2); both(p, s[0], s[1] - C, 0xD8B0FF, 2);
        }
        l.add(plate("b_starshield", "Night Star Shield", p, false));
        // ice and gold ornament shields
        l.add(ornate("b_iceshield", "Frost Ornament Shield", 0x86B0CC, 0x5E8CB0, 0xDCEEF8, 0xFFFFFF));
        l.add(ornate("b_goldshield", "Royal Ornament Shield", 0x7A2A18, 0x4A140C, 0xC88A24, 0xF4B43A));
        l.add(ornate("b_jadeshield", "Jade Ornament Shield", 0x1E6A54, 0x0E3E34, 0xC8A850, 0xE8D890));

        // discs: angel, demon, samurai
        Pix a = oval((x, y) -> { float d = od(x, y); return d > 0.93f ? 0xC8C8C8 : d > 0.76f && d < 0.8f ? 0xD2D2D2 : light(0xF4F4F4, 1 - 0.1f * d); });
        for (int i = 0; i < 5; i++) for (float t = 0; t < 1; t += 0.05f) both(a, 0.9f + t * (3.7f - i * 0.45f), 6.6f + i * 0.9f - 2.6f * (float) Math.pow(t, 0.6) * (1 - i * 0.12f), 0xA8AAB2, 1);
        for (float t = 0; t < 6.3f; t += 0.1f) a.dot((float) Math.cos(t) * 2, 0.8f + (float) Math.sin(t) * 0.9f, 0xE0B840, 1);
        a.rect(-0.5f, 3, 0.5f, 10, 0xA8AAB2, 1);
        l.add(plate("b_angeldisc", "Angel Disc", a, false));
        Pix b = oval((x, y) -> { float d = od(x, y); return d > 0.93f ? 0x2A2A30 : n(x, y) > 0.95f ? 0x5A5A64 : 0x08080A; });
        for (float t = 0; t < 1; t += 0.03f) for (float w = 0; w < 1.2f * (1 - t); w += 0.3f) both(b, 1.2f + (float) Math.sin(t * 1.9) * 2.6f + w * 0.5f, 2.6f - t * 4.2f + w, 0xD0D0D8, 1);
        b.fill(1, (x, y) -> { float ax = Math.abs(x); return y > 2.4f && y < 9.6f && ax < 3.1f - Math.max(0, y - 6) * 0.75f ? (y > 4.2f && y < 5.6f && ax > 0.7f && ax < 2.2f && y > 4.2f + (2.2f - ax) * 0.5f ? 0xE02030 : y > 7.4f && y < 8 && ax < 1.4f ? 0x101014 : light(0xB8B8C2, 1.1f - ax * 0.12f)) : 0; });
        l.add(plate("b_demondisc", "Demon Disc", b, false));
        Pix s = oval((x, y) -> { float d = od(x, y); if (d > 0.93f) return 0x14100E; if (d > 0.8f && d < 0.86f) return 0xC8A060; int c = mix(0x1A0A08, 0xE8501E, (float) Math.pow(n(x * 2, 1), 2) * (0.5f + 0.5f * n(x, y))); return n(x, 3) > 0.86f ? 0xE8C83A : c; });
        int red = 0xFF3A1E;
        s.poly(1, (x, y) -> red, -3.2f, 1.2f, 0, -1.2f, 3.2f, 1.2f).poly(1, (x, y) -> red, -1.2f, 1.2f, 1.2f, 1.2f, 1.2f, 3, 2.6f, 4, 1.8f, 7, 2.8f, 11.4f, 0.5f, 11.4f, 0, 8.6f, -0.5f, 11.4f, -2.8f, 11.4f, -1.8f, 7, -2.6f, 4, -1.2f, 3)
            .line(-4.4f, 8.8f, 4.4f, 1.6f, 0.7f, 0.7f, 0xFFB08A, 2).rect(-0.8f, 1.6f, 0.8f, 2.2f, 0x1A0A08, 2);
        l.add(plate("b_samuraidisc", "Samurai Disc", s, false));

        // snake and roses
        Pix k = board().fill(0, (x, y) -> { float d = kite(x, y); return d < 0 ? 0 : d < 1 ? 0x1A1024 : mix(0x5A1018, 0x240A14, Math.min(1, Math.abs(x) / 6)); });
        for (float[] r : new float[][]{{-3.6f, 0.4f, 2.5f}, {3.4f, 0.6f, 2.6f}, {-1.8f, 9.4f, 2.5f}, {2, 10.4f, 1.9f}}) k.fill(1, (x, y) -> {
            double dx = x - r[0], dy = y - r[1], d = Math.hypot(dx, dy) / r[2], an = Math.atan2(dy, dx);
            if (d > 0.9 + 0.12 * Math.sin(an * 5)) return 0;
            return Math.sin(d * 11 + an) > 0.35 ? 0xE09AA8 : d < 0.3 ? 0xD87A90 : 0xF6D0D6;
        });
        for (float t = 0; t <= 1; t += 0.004f) {
            float x = (float) Math.sin(t * 8.4) * 3.6f * (1 - t * 0.25f), y = 1.5f + t * 9.5f - (float) Math.cos(t * 8.4) * 0.9f, w = 0.95f - t * 0.6f;
            for (float q = -w; q <= w; q += 0.25f) k.dot(x + q * 0.4f, y + q, ((int) (t * 60) % 3 == 0) ? 0x6A5018 : 0xD8B040, 2);
        }
        k.disc(0, 1, 1.3f, 0x3A4A18, 3).rect(-0.7f, 0.5f, -0.2f, 1, 0xFFE040, 4).rect(0.4f, 0.5f, 0.9f, 1, 0xFFE040, 4).rect(-1, -4, 1, -2.4f, 0xD8A840, 2).rect(-1, 12.6f, 1, 14.2f, 0xD8A840, 2);
        l.add(plate("b_snakerose", "Snake & Roses Shield", k, false));

        // stars and stripes
        Pix st = board().fill(0, (x, y) -> { float d = kite(x, y); return d < 0 ? 0 : d < 1.1f ? 0xE02828 : d < 2.2f ? 0xF4F4F4 : d < 2.8f ? 0xE02828 : light(0x1E54A8, 0.95f + 0.15f * n(x - y, 0)); });
        st.fill(1, (x, y) -> star(x, y, 0, 4.4f, 4.2f) ? 0xFFFFFF : 0).rect(-1, -4, 1, -2, 0x16336E, 2).rect(-1, 12, 1, 14, 0x16336E, 2);
        l.add(plate("b_starkite", "Stars & Stripes Shield", st, false));
        Pix ro = board().fill(0, (x, y) -> {
            double d = Math.hypot(x, y - 5), an = Math.atan2(y - 5, x);
            if (d > 7) return 0;
            if (d > 6) return Math.sin(an * 8) > 0 ? 0xF4F4F4 : 0x1E3A78;
            return d > 5.4 ? 0xC82838 : d > 4.9 ? 0xF4F4F4 : 0x1A3470;
        }).fill(1, (x, y) -> star(x, y, 0, 5, 4.4f) ? 0xF8F8F8 : 0);
        l.add(plate("b_starround", "Round Star Plate", ro, false));

        // copper rune plate with handles and feet
        int cu = 0xE88C68;
        D r = new D("b_runeplate", "Copper Rune Plate", "back").g();
        Pix rp = board().fill(0, (x, y) -> { float ax = Math.abs(x); return ax > 4.4f || y < -2 || y > 12.5f - ax * 0.5f ? 0 : ax > 3.8f || y < -1.4f ? 0x4A4A50 : light(0x72727A, 0.94f + 0.12f * n(x, y)); });
        rp.fill(1, (x, y) -> { double d = Math.hypot(x, (y - 1.6f) * 0.9); return d < 2.3 && d > 1.2 || Math.abs(x) < 0.55f && y > 3.4f && y < 9.6f || Math.abs(x) < 2.6f && y > 4.4f && y < 5.4f || Math.abs(x) < 1.7f && y > 7 && y < 7.8f || Math.abs(Math.abs(x) - 1.6f) < 0.5f && y > 8.6f && y < 9.6f ? cu : 0; });
        CosmeticsWings.columns(r, rp, 0, 3.4f, 0.8f, false);
        r.b(-4, -1, 2.1f, 4, 11, 3.5f, 0x3A3430);
        r.g().b(-5.6f, 0, 2.4f, -4, 9, 3.4f, 0x2A2624).b(-6, 11, 2.2f, -4, 13.6f, 3.4f, cu).b(-3.4f, 12.4f, 2.4f, -2, 14.4f, 3.4f, cu).b(-5.2f, -4.4f, 2.4f, -4, -0.6f, 3.2f, 0x2A2624).b(-5.3f, -5.4f, 2.3f, -3.9f, -4.4f, 3.3f, cu).mirror();
        l.add(lower(r.done(), 3));

        // golden dragon mantle: a dragon head between four golden arms
        int go = 0xE0A030, gd = 0xB87818, dk = 0x4A1C10, br = 0x7A3020, bl = 0x1A0E0C;
        D m = new D("b_dragonmantle", "Golden Dragon Mantle", "back");
        m.b(-4, -1, 2.1f, 4, 12, 3, dk).b(-3, 1, 3, 3, 10, 3.6f, 0x351208).b(-1.4f, -4, 2.2f, 1.4f, 0, 4, go).b(-0.5f, -4.05f, 2.15f, 0.5f, 0, 4.1f, 0xC02A18);
        m.b(-2, 1, 3.4f, 2, 6, 6.4f, br).b(-1.4f, 5, 3.6f, 1.4f, 9.6f, 6.8f, br).b(-0.4f, 0.8f, 6.3f, 0.4f, 9, 7.2f, 0xD87A60).b(-1.6f, 9, 3.8f, 1.6f, 10.4f, 6.4f, bl);
        m.g().b(-2.6f, 2.2f, 4.4f, -1.9f, 3.2f, 6, 0xFFD24A).b(-3.4f, 0, 3.2f, -2, 2, 5.6f, bl).b(-3.8f, -2.4f, 3.6f, -3, 0.6f, 4.6f, 0xF0E0C0).mirror();
        m.g().b(-9, -0.8f, 2.4f, -1.2f, 0.9f, 4, go).b(-9, 0.9f, 2.5f, -1.2f, 1.5f, 3.9f, gd).rot(-1.2f, 0, 3, 0, 0, -28, 0).mirror();
        m.g().b(-9.4f, 9.4f, 2.4f, -1.2f, 11.2f, 4, go).b(-9.4f, 11.2f, 2.5f, -1.2f, 11.8f, 3.9f, gd).rot(-1.2f, 11.4f, 3, 0, 0, 42, 0).mirror();
        m.g().b(-8.4f, -0.2f, 2.6f, -7, 3.2f, 4, bl).b(-8.1f, -1.6f, 2.8f, -7.2f, 0, 3.7f, bl).b(-8.6f, 4.4f, 2.6f, -7.2f, 7, 4, bl).b(-8.3f, 3, 2.8f, -7.5f, 4.6f, 3.7f, bl).mirror();
        l.add(lower(m.done(), 3.4f));
    }
    private static Shape ornate(String key, String name, int in, int out, int rim, int orn) {
        Pix p = tower(in, out, rim);
        curl(p, 3.4f, -1, 1.5f, 200, 1.1f, orn); curl(p, 3.6f, 2.2f, 1.2f, 90, -1.1f, orn); curl(p, 3.8f, 7.4f, 1.1f, 270, 1.1f, orn); curl(p, 3.3f, 10.6f, 1.6f, 160, -1.2f, orn);
        for (float t = 0; t <= 1; t += 0.01f) {
            both(p, 4.7f - 0.5f * (float) Math.sin(t * 9), -2.4f + t * 15, orn, 1);
            both(p, 1.1f * (float) Math.sin(t * 3.1), -2.6f + t * 3.4f, orn, 1); both(p, 1.1f * (float) Math.sin(t * 3.1), 12.6f - t * 3, orn, 1);
        }
        for (float[] q : new float[][]{{1.8f, -2.4f}, {2.2f, -1.8f}, {1.8f, 12.2f}, {2.3f, 11.6f}, {0.2f, 1.4f}, {0.2f, 9}}) both(p, q[0], q[1], light(orn, 1.1f), 1);
        return plate(key, name, p, false);
    }

    // ================================================================ WEAPONS on the back
    private static Shape weapon(String key, String name, Pix p, float turn, boolean glow) {
        D d = new D(key, name, "back").g();
        CosmeticsWings.columns(d, p, 0, 2.4f, 0.8f, glow);
        return d.rot(0, 5, 2.8f, 0, 0, turn, 0).done();
    }
    private static Pix tall() { return new Pix(-6, -14, 6, 20, C); }
    private static void weapons(List<Shape> l) {
        int wood = 0x9A5C3C, br = 0xD8A03A, iv = 0xF4ECD8;
        Pix s = tall().fill(0, (x, y) -> y < 8 && y > -13 && x > -1.2f && x < 1.9f - (Math.floorMod((int) Math.floor(y / 2.5f), 4) == 1 ? 0.8f : 0) - Math.max(0, -11 - y) * 1.2f ? (n(x, y) > 0.9f ? 0xD8C8A4 : iv) : 0);
        s.rect(-1.9f, -13, -0.5f, 8, wood, 1).rect(-1.9f, -8, -0.5f, -7, 0x5AA088, 2).rect(-1.9f, -2, -0.5f, -1, 0x5AA088, 2).rect(0.2f, -2, 0.8f, 7, 0xE8B848, 1);
        s.gear(-2.6f, 8, 2.9f, 9, br, 1.4f).gear(-3.4f, 12.2f, 2, 8, br, 1.2f).rect(-3, 7.6f, 3.4f, 9.6f, wood, 2).rect(-3, 8.2f, 3.4f, 8.8f, 0x5AA088, 2.3f).rect(-0.8f, 9.6f, 0.8f, 15, 0x4A3A2A, 1.6f).rect(-1.4f, 14.6f, 1.4f, 17.4f, br, 2).rect(-0.6f, 15.4f, 0.6f, 16.6f, 0x2A2018, 2.4f);
        l.add(weapon("b_steamsword", "Steampunk Sword", s, 40, false));

        Pix h = tall().rect(-0.7f, -6, 0.7f, 15, 0x4A4636, 1).rect(-1, 3, 1, 4.4f, br, 2).rect(-1, -5, 1, -3.6f, br, 2).rect(-1.4f, 14.4f, 1.4f, 17.4f, br, 2).rect(-0.6f, 15.2f, 0.6f, 16.4f, 0x2A2018, 2.4f);
        h.gear(-3.4f, -5.4f, 2.2f, 8, br, 1.2f).gear(3.4f, -5.4f, 2.2f, 8, br, 1.2f).rect(-5.8f, -11.6f, 5.8f, -6.4f, iv, 2).rect(-5.8f, -7.4f, 5.8f, -6.4f, 0xD8C8A4, 2.1f).rect(-2, -12.4f, 2, -5.6f, wood, 3).rect(-0.7f, -12.4f, 0.7f, -5.6f, 0x5AA088, 3.3f);
        for (int i = 0; i < 6; i++) h.rect(-5.6f + i * 2, -13.6f, -4.6f + i * 2, -11.6f, i == 2 || i == 3 ? wood : br, 2);
        l.add(weapon("b_steamhammer", "Steampunk Hammer", h, 40, false));

        Pix j = tall().fill(0, (x, y) -> {
            if (y > 7 || y < -13.6f) return 0;
            float w = 1.5f + (y < -6 ? 1.5f - Math.max(0, -10.4f - y) * 0.95f : 0) + (Math.floorMod((int) Math.floor(y / 1.5f), 3) == 0 ? 0.4f : -0.2f);
            if (Math.abs(x) > w) return 0;
            return Math.abs(x - 0.3f) < 0.3f && y > -9 ? 0x12302C : x < 0 ? 0x2AA494 : 0x48E0C0;
        });
        int co = 0xE8886A;
        j.line(-3.6f, 6, 0, 8.4f, 1, 1.4f, 0x3A3430, 1).line(3.6f, 6, 0, 8.4f, 1, 1.4f, 0x3A3430, 1).disc(-3.8f, 5.8f, 1, co, 2).disc(3.8f, 5.8f, 1, co, 2).disc(0, 8.4f, 1.3f, co, 2).rect(-0.6f, 9, 0.6f, 15, 0x3A3430, 1).rect(-1.1f, 14.6f, 1.1f, 16.8f, co, 2);
        l.add(weapon("b_jadeblade", "Jade Greatsword", j, 40, false));

        Pix k = tall();
        for (float y = -13; y < 8; y += 0.25f) { float b = (float) Math.pow((8 - y) / 21f, 2) * 2.2f; k.dot(b - 0.6f, y, 0x8A90A0, 0); k.dot(b - 0.1f, y, 0xE8ECF4, 0); k.dot(b + 0.4f, y, 0xFFFFFF, 0); }
        k.disc(0, 8.4f, 1.7f, 0xD8A840, 1).rect(-0.6f, 9, 0.7f, 16, 0x1A1A22, 1);
        for (float y = 9.6f; y < 15.6f; y += 1.5f) k.rect(-0.3f, y, 0.4f, y + 0.7f, 0xC81E2E, 2);
        l.add(weapon("b_katana", "Katana", k, 38, false));

        Pix e = tall().fill(0, (x, y) -> y < 7 && y > -13 && Math.abs(x) < 1.5f - Math.max(0, -10 - y) * 0.45f ? (Math.abs(x) < 0.55f ? 0xFFFFFF : 0x4AC8FF) : 0);
        e.rect(-2, 7, 2, 8.4f, 0x4A4E5A, 1).rect(-0.8f, 8.4f, 0.8f, 15, 0x2A2D36, 1).rect(-0.8f, 10, 0.8f, 10.6f, 0x4AC8FF, 1.3f).rect(-0.8f, 12.4f, 0.8f, 13, 0x4AC8FF, 1.3f);
        l.add(weapon("b_energyblade", "Energy Blade", e, 40, true));

        Pix a = tall().rect(-0.6f, -11, 0.6f, 16, 0x6A4426, 0).rect(-0.9f, 13, 0.9f, 16.4f, 0x8A8E98, 1);
        a.fill(1, (x, y) -> { double d1 = Math.hypot(x - 1, y + 7), d2 = Math.hypot(x + 3.6f, y + 7); return x < -0.4f && d1 < 5.6 && Math.abs(y + 7) < 4.8f && d2 > 0 ? (d1 > 4.7 ? 0xF0F4FA : light(0x8A92A0, 1.05f - 0.05f * n(x, y))) : x >= 0.4f && x < 3.4f && Math.abs(y + 7) < 1.8f - (x - 0.4f) * 0.55f ? 0x9AA2B0 : 0; }).rect(-1.1f, -9, 1.1f, -5, 0xC8902A, 2);
        l.add(weapon("b_battleaxe", "Viking Battle Axe", a, 38, false));
    }

    /** A long bamboo pole across the back: round-looking stem, light rings, every piece a little different. */
    private static void bamboo(List<Shape> l) {
        D d = new D("b_bamboo", "Bamboo Staff", "back").g();
        float z = 3.35f, len = 4.1f; int[] g = {0x5E9A1E, 0x6AAA24, 0x578F1A, 0x64A220, 0x5C961C, 0x6CAE28, 0x589018};
        for (int i = 0; i < 7; i++) {
            float y = -10 + i * len, e = y + len; int c = g[i];
            // two crossed boxes = a stem with rounded edges
            d.b(-0.95f, y, z - 0.6f, 0.95f, e, z + 0.6f, light(c, 0.86f)).b(-0.6f, y, z - 0.95f, 0.6f, e, z + 0.95f, c);
            // light and dark lines along the stem, a few darker spots
            d.b(-0.35f, y + 0.5f, z + 0.95f, 0.05f, e - 0.5f, z + 1, light(c, 1.3f)).b(0.35f, y + 0.5f, z + 0.95f, 0.6f, e - 0.5f, z + 0.99f, light(c, 0.8f));
            float s = y + 1 + 1.7f * n(i * 3.1f, 7);
            d.b(-0.1f, s, z + 0.95f, 0.35f, s + 0.7f, z + 1.01f, light(c, 0.72f)).b(-0.6f, s + 0.6f, z + 0.95f, -0.35f, s + 1.6f, z + 1.01f, light(c, 1.16f));
            // the ring at the end of the piece
            if (i < 6) d.b(-1.2f, e - 0.32f, z - 0.75f, 1.2f, e + 0.2f, z + 0.75f, 0xA8D850).b(-0.75f, e - 0.32f, z - 1.2f, 0.75f, e + 0.2f, z + 1.2f, 0xB8E460)
                .b(-1.05f, e + 0.2f, z - 0.68f, 1.05f, e + 0.45f, z + 0.68f, light(c, 0.66f)).b(-0.68f, e + 0.2f, z - 1.05f, 0.68f, e + 0.45f, z + 1.05f, light(c, 0.7f));
        }
        // cut ends: light rim, hollow inside
        for (float y : new float[]{-10.35f, 18.7f}) d.b(-1.1f, y, z - 0.7f, 1.1f, y + 0.35f, z + 0.7f, 0xC8E890).b(-0.7f, y, z - 1.1f, 0.7f, y + 0.35f, z + 1.1f, 0xC8E890);
        d.b(-0.55f, -10.4f, z - 0.55f, 0.55f, -10.35f, z + 0.55f, 0x3E5A18).b(-0.55f, 19.05f, z - 0.55f, 0.55f, 19.1f, z + 0.55f, 0x3E5A18);
        l.add(d.rot(0, 5, z, 0, 0, -36, 0).done());
    }

    /** Aura "Petal Swirl": two ribbons of petals wind around you, a ring of petals turns at the head, a fine ring on the ground. */
    private static void petals(List<Shape> l) {
        D d = new D("a_petalswirl", "Petal Swirl", "aura");
        int[] pink = {0xFF3D7E, 0xFF6FA5, 0xFFF2F7, 0xF0286A, 0xFFA6C8};
        for (int lane = 0; lane < 2; lane++) for (int i = 0; i < 17; i++) {
            float k = 1 - i / 17f;   // big at the front, small and faint at the end
            petal(d, lane, -i * 0.15f, 0.62f + 0.95f * k, (int) (70 + 175 * k) << 24 | pink[(i + lane * 2) % 5]);
        }
        for (int i = 0; i < 10; i++) petal(d, 2, (float) (Math.PI * 2 * i / 10), 1.2f, 0xF0000000 | (i % 3 == 2 ? 0xFFF2F7 : i % 3 == 1 ? 0xFF7FB0 : 0xE8306E));
        d.circle(9.2f, 23.7f, 44, 0.32f, 0x80FF8AB8, A_SPIN_REV);
        l.add(d.done());
    }
    /** One petal: wide in the middle, a point at the front, a short end. */
    private static void petal(D d, int lane, float ph, float s, int argb) {
        float[] o = new float[6];
        CosmeticsAnim.petal(lane, ph, 0, o);
        float x = o[0], y = o[1], z = o[2], h = 0.11f;
        d.g().ba(x - 0.75f * s, y - h, z - 0.62f * s, x + 0.45f * s, y + h, z + 0.62f * s, argb).ba(x + 0.45f * s, y - h, z - 0.4f * s, x + 0.95f * s, y + h, z + 0.4f * s, argb)
            .ba(x + 0.95f * s, y - h, z - 0.17f * s, x + 1.4f * s, y + h, z + 0.17f * s, argb).ba(x - 1.1f * s, y - h, z - 0.32f * s, x - 0.75f * s, y + h, z + 0.32f * s, argb)
            .rot(x, y, z, o[3], o[4], o[5], A_PETAL);
        for (int i = d.mark; i < d.s.boxes.size(); i++) { Box b = d.s.boxes.get(i); b.lane = lane; b.ph = ph; }
    }

    // ================================================================ HATS
    static D hat(String key, String name) { return new D(key, name, "hat"); }
    /** Pixel ring around the head: the pattern gets the place around (0..n) and the row. */
    interface Around { int at(int i, int row); }
    static void wrap(D d, float r, float y0, float cell, int rows, Around f) {
        int n = Math.round(2 * r / cell); float c = 2 * r / n;
        for (int side = 0; side < 4; side++) for (int row = 0; row < rows; row++) {
            int i = 0;
            while (i < n) {
                int col = f.at(side * n + i, row), e = i + 1;
                while (e < n && f.at(side * n + e, row) == col) e++;
                if (col != 0) {
                    float a0 = -r + i * c, a1 = -r + e * c, y = y0 + row * cell, q = 0.09f;
                    // the pattern runs around: front, left, back, right
                    if (side == 0) d.b(a0, y, -r - q, a1, y + cell, -r, col);
                    else if (side == 1) d.b(r, y, a0, r + q, y + cell, a1, col);
                    else if (side == 2) d.b(-a1, y, r, -a0, y + cell, r + q, col);
                    else d.b(-r - q, y, -a1, -r, y + cell, -a0, col);
                }
                i = e;
            }
        }
    }
    private static void hats(List<Shape> l) {
        // rice hat: wide steps with a woven pattern
        D h = hat("h_ricehat", "Samurai Rice Hat");
        int[] w = {0x1A1810, 0x7A8A2A, 0xB83A1C, 0xE8641E, 0x2A3418};
        for (int i = 0; i < 11; i++) {
            float r = 8.4f - i * 0.78f, y = -7.4f - i * 0.62f; int ii = i;
            h.b(-r, y - 0.62f, -r, r, y, r, i == 0 ? 0x14120C : 0x2A2816);
            wrap(h, r, y - 0.62f, 0.62f, 1, (a, row) -> { int k = Math.floorMod(a * 7 + ii * 5, 11); return k < 3 ? w[1] : k == 5 ? w[3] : k == 7 || a % 13 < 2 ? w[2] : 0; });
        }
        h.b(-0.5f, -14.9f, -0.5f, 0.5f, -14.2f, 0.5f, 0xD8B040).g().b(-4.4f, -7.4f, -1, -4.2f, 0.4f, -0.8f, 0x3A3A34).mirror();
        l.add(h.done());
        D sh = hat("h_strawhat", "Straw Rice Hat");
        for (int i = 0; i < 11; i++) { float r = 8.4f - i * 0.78f, y = -7.4f - i * 0.6f; sh.b(-r, y - 0.6f, -r, r, y, r, i % 2 == 0 ? 0xE0C078 : 0xCDA85C); }
        sh.b(-3.3f, -11.9f, -3.3f, 3.3f, -11.2f, 3.3f, 0xB8302A).g().b(-4.4f, -7.4f, -1, -4.2f, 0.4f, -0.8f, 0xB8302A).mirror();
        l.add(sh.done());

        // round festival cap: red and gold
        D f = hat("h_festcap", "Lucky Festival Cap");
        f.b(-4.9f, -8.6f, -4.9f, 4.9f, -7, 4.9f, 0x1E0A08).b(-5.1f, -9.8f, -5.1f, 5.1f, -8.4f, 5.1f, 0xB81010);
        float[][] st = {{4.6f, -10.8f}, {4.2f, -11.8f}, {3.4f, -12.7f}, {2.2f, -13.4f}};
        for (float[] q : st) f.b(-q[0], q[1], -q[0], q[0], q[1] + 1, q[0], 0xE02010);
        for (float[] q : st) { f.b(-1, q[1], -q[0] - 0.08f, 1, q[1] + 1, q[0] + 0.08f, 0xFFA81E).b(-q[0] - 0.08f, q[1], -1, q[0] + 0.08f, q[1] + 1, 1, 0xFFA81E); }
        wrap(f, 5.1f, -9.5f, 0.6f, 1, (a, r) -> a % 5 == 2 ? 0xFFC83A : 0);
        f.b(-0.6f, -14.4f, -0.6f, 0.6f, -13.4f, 0.6f, 0x14100E);
        l.add(f.done());

        // lion dance hats
        int re = 0xC02A2A, rd = 0x7A1414, go = 0xE8C040, gd = 0xB08820;
        D li = hat("h_lionsmall", "Lion Dance Hat");
        li.b(-4.6f, -9.4f, -4.6f, 4.6f, -7.6f, 4.6f, gd).b(-2.2f, -13, -5.4f, 2.2f, -7.4f, 2, go).b(-1.4f, -13.4f, -4.6f, 1.4f, -12.8f, 1, 0xF4DC70);
        for (int i = 0; i < 4; i++) li.b(-1.8f + i, -12.6f, -5.5f, -1.3f + i, -7.6f, -5.4f, i % 2 == 0 ? gd : 0xF4DC70);
        li.g().b(-6.2f, -12.4f, -4.4f, -2.4f, -8.6f, 0.4f, re).b(-6.3f, -11.4f, -4.5f, -2.3f, -10.8f, 0.5f, rd).b(-5, -11.6f, -4.7f, -3.6f, -9.8f, -4.4f, 0xFFFFFF).b(-4.7f, -11.1f, -4.85f, -3.9f, -10.2f, -4.7f, 0x14100E).mirror();
        li.g().b(-7.6f, -10.6f, 0.6f, -4.6f, -6.4f, 3.6f, go).b(-7.75f, -9.6f, 1.2f, -7.5f, -7.2f, 3, re).rot(-5, -9, 2, 0, 0, 22, A_EAR_L).mirror();
        li.g().b(-0.9f, -17, -1, -0.5f, -13, -0.6f, 0xD83A3A).b(0.6f, -16.4f, -1, 1, -13, -0.6f, 0xD83A3A).rot(0, -13, -0.8f, 0, 0, 10, 0);
        l.add(li.done());
        D lb = hat("h_lionbig", "Great Lion Head");
        lb.b(-5.4f, -13.6f, -5, 5.4f, -7.8f, 5.4f, go).b(-5.6f, -13.8f, -1.6f, 5.6f, -7.6f, 1.6f, gd).b(-1.8f, -14.8f, -5.8f, 1.8f, -9.4f, 5, 0xF4DC70).b(-1, -15, -5.95f, 1, -9.6f, -5.7f, re);
        lb.g().b(-7.8f, -15.4f, -5.6f, -2.6f, -11, -0.6f, re).b(-7.9f, -13.8f, -5.7f, -2.5f, -13, -0.5f, rd).b(-6.6f, -14.6f, -5.95f, -4, -11.8f, -5.6f, 0xFFFFFF).b(-6, -13.9f, -6.1f, -4.6f, -12.4f, -5.9f, 0x14100E)
            .b(-7, -8.4f, -5.4f, -4.5f, 0.2f, 5.4f, go).b(-7.1f, -6.6f, -4.4f, -6.9f, -1.6f, 4.4f, re).b(-6.8f, 0.2f, -5, -4.6f, 1.4f, 5, 0xF6F0E0)
            .b(-4.6f, -7.8f, -5.5f, -3.9f, -5.2f, -5, gd).b(-3.2f, -7.8f, -5.5f, -2.5f, -6.2f, -5, re).b(-1.8f, -7.8f, -5.5f, -1.1f, -6.6f, -5, gd).mirror();
        lb.g().b(-10, -14.4f, -0.6f, -7.2f, -9.4f, 3, go).b(-10.2f, -13.2f, 0.2f, -9.8f, -10.4f, 2.2f, re).rot(-7.4f, -12, 1, 0, 0, 18, A_EAR_L).mirror();
        lb.g().b(-1.2f, -20, -1.4f, -0.7f, -14.6f, -0.9f, 0xD83A3A).b(0.8f, -19.4f, -1.4f, 1.3f, -14.6f, -0.9f, 0xD83A3A).rot(0, -14.6f, -1, 0, 0, 12, 0);
        lb.b(-4.6f, -9.4f, 5.2f, 4.6f, 1, 6.2f, re).b(-3.4f, -8, 6.2f, 3.4f, -0.4f, 6.5f, go);
        l.add(lb.done());

        // dragon around the head with blossoms
        D dr = hat("h_dragonscarf", "Dragon & Blossoms");
        int s1 = 0xA8201A, s2 = 0xE0A030;
        for (int i = 0; i < 30; i++) {
            float t = i / 29f; double an = -2.4 + t * 6.6; float r = 5.3f, x = (float) Math.sin(an) * r, z = -(float) Math.cos(an) * r, y = -0.6f - t * 7.4f, q = 0.95f - (t < 0.15f ? 0.5f - t * 3 : 0);
            dr.b(x - q, y - q, z - q, x + q, y + q, z + q, i % 3 == 1 ? 0xC02A20 : s1).b(x - q * 0.5f, y - q - 0.5f, z - q * 0.5f, x + q * 0.5f, y - q, z + q * 0.5f, s2);
        }
        dr.g().b(-1.5f, -9.8f, -8, 1.5f, -7.4f, -4.6f, s1).b(-1.1f, -8.8f, -9.6f, 1.1f, -7.4f, -8, 0xC02A20).b(-1.6f, -7.4f, -7.6f, 1.6f, -6.9f, -4.8f, s2).b(-1.3f, -11.4f, -5.4f, -0.8f, -9.6f, -4.9f, s2).b(0.8f, -11.4f, -5.4f, 1.3f, -9.6f, -4.9f, s2)
            .b(-1.55f, -9.2f, -7.4f, -1.45f, -8.5f, -6.7f, 0xFFE84A).b(1.45f, -9.2f, -7.4f, 1.55f, -8.5f, -6.7f, 0xFFE84A).rot(4.4f, -8, -2, 0, 40, 0, 0);
        for (float[] q : new float[][]{{-6, -2.4f, 1}, {-5.8f, -0.4f, -2}, {5.9f, -4.4f, 2.4f}, {5.6f, -6.4f, 0.4f}, {-5.2f, -3.6f, 3.6f}}) flower(dr, q[0], q[1], q[2], 1.5f, 0xF8C0D4, 0xE8709A);
        l.add(dr.done());

        // steampunk top hat with gear and feather
        D tp = hat("h_steamhat", "Steampunk Top Hat");
        tp.b(-6.4f, -8.5f, -6.4f, 6.4f, -7.8f, 6.4f, 0x141414).b(-4.4f, -14.2f, -4.4f, 4.4f, -8.4f, 4.4f, 0x1C1C1E).b(-4.6f, -14.8f, -4.6f, 4.6f, -14, 4.6f, 0x121214).b(-4.55f, -9.8f, -4.55f, 4.55f, -8.5f, 4.55f, 0x5A3824).b(-4.6f, -9.4f, -4.6f, 4.6f, -9, 4.6f, 0x7A5030);
        for (int i = 0; i < 8; i++) { double an = i * Math.PI / 4; float cx = -4.2f + (float) Math.cos(an) * 1.35f, cy = -9.6f + (float) Math.sin(an) * 1.35f; tp.b(cx - 0.42f, cy - 0.42f, -5.3f, cx + 0.42f, cy + 0.42f, -4.7f, 0xD8A03A); }
        tp.b(-4.8f, -10.2f, -5.4f, -3.6f, -9, -4.6f, 0x5AA088);
        tp.g(); for (int i = 0; i < 8; i++) tp.b(-5.2f - i * 0.25f, -11 - i * 0.95f, -3.6f + i * 0.2f, -4.7f - i * 0.18f, -10 - i * 0.95f, -1.6f - i * 0.05f + (float) Math.sin(i * 0.5) * 1.1f, i % 2 == 0 ? 0xF4EAD2 : 0xD8C8A4);
        tp.rot(-4.8f, -10, -3, 0, 0, -14, 0);
        l.add(tp.done());

        // stars and stripes top hat
        D us = hat("h_starhat", "Stars & Stripes Hat");
        us.b(-6, -8.6f, -6, 6, -7.9f, 6, 0xD02028).b(-6.2f, -8.9f, -3, -5.6f, -8.2f, 3, 0xD02028).b(5.6f, -8.9f, -3, 6.2f, -8.2f, 3, 0xD02028).b(-4, -17, -4, 4, -8.5f, 4, 0xF4F4F4);
        wrap(us, 4, -17, 1, 6, (a, r) -> Math.floorMod(a, 4) < 2 ? 0xD02028 : 0);
        us.b(-4.2f, -10.8f, -4.2f, 4.2f, -8.6f, 4.2f, 0x1E2E8C); wrap(us, 4.2f, -10.2f, 0.4f, 2, (a, r) -> a % 5 == 2 || r == 1 && (a % 5 == 1 || a % 5 == 3) ? 0xFFFFFF : 0);
        l.add(us.done());

        // plague doctor hat, elf hat, wizard crystal, halo cap
        D pl = hat("h_crowhat", "Crow Hunter Hat");
        pl.b(-7, -8.5f, -7, 7, -7.8f, 7, 0x14151C).b(-4.5f, -11.4f, -4.5f, 4.5f, -8.4f, 4.5f, 0x1C1E28).b(-3.4f, -13.4f, -3.4f, 3.6f, -11.2f, 3.4f, 0x181A22).b(-2, -14.8f, -1.4f, 2.6f, -13.2f, 2.6f, 0x14151C)
            .b(-4.6f, -9.6f, -4.6f, 4.6f, -8.5f, 4.6f, 0x3A2A20).b(-1.2f, -10, -5, 1.2f, -8.2f, -4.5f, 0xF0A020).b(-0.6f, -9.5f, -5.1f, 0.6f, -8.7f, -4.9f, 0x14151C);
        l.add(pl.done());
        D el = hat("h_elf", "Christmas Elf Hat");
        el.b(-4.7f, -9, -4.7f, 4.7f, -7.2f, 4.7f, 0xF4F4F4).b(-4.3f, -11, -4.3f, 4.3f, -9, 4.3f, 0x1E9A3C).b(-3.2f, -13, -3, 3.4f, -11, 3.4f, 0x23AA44).b(-1.8f, -14.8f, -1.6f, 3, -13, 2.4f, 0x1E9A3C).b(0.4f, -16, -0.8f, 4.4f, -14.4f, 1.6f, 0x23AA44)
            .b(-4.4f, -10.4f, -4.4f, 4.4f, -9.6f, 4.4f, 0xD02A2A).glow().b(4, -15.8f, -0.4f, 5.6f, -14.2f, 1.2f, 0xFFE04A).glowEnd().g().b(-5.4f, -5.6f, -1, -4.1f, -3.4f, 0.4f, 0xE8B894).b(-6.4f, -6.6f, -0.7f, -5.2f, -4.8f, 0.1f, 0xE8B894).mirror();
        l.add(el.done());
        D ge = hat("h_gearcrown", "Gear Crown");
        ge.ring(4.7f, -9.6f, -7.8f, 0.6f, 0xB87A2C).ring(4.8f, -8.9f, -8.4f, 0.7f, 0x5AA088);
        for (int i = 0; i < 12; i++) { double an = i * Math.PI / 6; float x = (float) Math.sin(an) * 4.7f, z = (float) Math.cos(an) * 4.7f; ge.b(x - 0.6f, -11.4f - i % 2 * 1.2f, z - 0.6f, x + 0.6f, -9.4f, z + 0.6f, i % 2 == 0 ? 0xD8A03A : 0xE8C060); }
        l.add(ge.done());
    }
    private static void flower(D d, float x, float y, float z, float s, int col, int mid) {
        d.g(); for (int i = 0; i < 4; i++) { double a = i * Math.PI / 2 + 0.4; float px = (float) Math.cos(a) * s * 0.6f, py = (float) Math.sin(a) * s * 0.6f; d.b(x + px - s / 2, y + py - s / 2, z - s * 0.4f, x + px + s / 2, y + py + s / 2, z + s * 0.4f, i % 2 == 0 ? col : light(col, 0.92f)); }
        d.b(x - s * 0.35f, y - s * 0.35f, z - s * 0.55f, x + s * 0.35f, y + s * 0.35f, z + s * 0.55f, mid);
    }

    // ---------------------------------------------------------------- crystal rose crowns
    private static void crowns(List<Shape> l) {
        l.add(crown("h_crownblue", "Crystal Crown Blue", 0x1A56B0, 0x8CC8F8, new int[]{0x0A2A50, 0x1A6AC0, 0x18B8E0, 0x8ACCF0, 0x5A6470}, 0x58C8F0));
        l.add(crown("h_crownrainbow", "Crystal Crown Rainbow", 0xF0E060, 0xFFF8B0, new int[]{0x2A1460, 0x44A858, 0xE04A8A, 0x7040B8, 0x58B8F0}, 0xF070C8));
        l.add(crown("h_crownwhite", "Crystal Crown Pearl", 0xE4F0F0, 0xFFFFFF, new int[]{0xF4F6FA, 0xD8C8E8, 0xB0D8E4, 0xFFFFFF, 0xC8B8E0}, 0xC8B4F0));
        l.add(crown("h_crowngold", "Crystal Crown Gold", 0xF0DC40, 0xFFF4A0, new int[]{0x1A1408, 0xE0A020, 0xF8D840, 0x8A5A10, 0xFFFFFF}, 0xC8A818));
        l.add(crown("h_crownred", "Crystal Crown Ruby", 0x8A1428, 0xE04A60, new int[]{0x14080C, 0x4A1420, 0x2A2226, 0xA02438, 0x5A4A50}, 0x6A4A50));
        l.add(crown("h_crownmint", "Crystal Crown Mint", 0x58D8B0, 0xD0FFF0, new int[]{0x0E4A40, 0x2AA888, 0x8CF0D0, 0xF0FFF8, 0x4AC0E0}, 0xB0FFE0));
    }
    private static Shape crown(String key, String name, int rose, int core, int[] sh, int gem) {
        D d = hat(key, name);
        d.ring(4.5f, -8.6f, -7.9f, 0.5f, light(sh[0], 0.8f));
        // roses at the front corners
        d.g().b(-5.6f, -11, -5.6f, -2.9f, -8.3f, -3, rose).b(-5.2f, -10.6f, -5.85f, -3.3f, -8.7f, -5.6f, light(rose, 0.7f)).b(-4.75f, -10.15f, -6, -3.75f, -9.15f, -5.8f, core).rot(-4.2f, -9.6f, -4.3f, 0, 0, 12, 0).mirror();
        d.g().b(-5.9f, -10.6f, -5, -2.6f, -8.7f, -3.4f, light(rose, 0.85f)).rot(-4.2f, -9.6f, -4.3f, 0, 0, 57, 0).mirror();
        // gems between them
        for (float[] q : new float[][]{{1.7f, -9.2f, 0.85f}, {1.9f, -11, 0.6f}, {3.2f, -12, 0.7f}, {5.8f, -12, 0.65f}}) d.g().b(-q[0] - q[2], q[1] - q[2], -4.9f, -q[0] + q[2], q[1] + q[2], -4.3f, q[0] > 3 ? sh[1] : gem).rot(-q[0], q[1], -4.6f, 0, 0, 45, 0).mirror();
        d.g().b(-0.5f, -9, -4.95f, 0.5f, -8, -4.4f, light(gem, 1.2f)).rot(0, -8.5f, -4.6f, 0, 0, 45, 0);
        // shards on both sides, they grow upwards and to the back
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < 16; i++) {
            float z = -2.6f + (i % 8) * 0.95f, len = 4.4f + (i % 8) * 0.75f + r.nextFloat() * 1.6f, w = 0.5f + r.nextFloat() * 0.35f, y = -3 - (i / 8) * 3 + r.nextFloat() * 1.4f;
            int c = sh[(i * 3 + i / 5) % sh.length];
            d.g().b(-5.2f - w, y - len, z - w, -5.2f + w * 0.6f, y, z + w, c).b(-5.15f - w * 0.6f, y - len - 1, z - w * 0.6f, -5.2f + w * 0.3f, y - len, z + w * 0.6f, light(c, 1.25f)).rot(-5, y, z, -14 - i % 8 * 3, 0, -10 - i / 8 * 14 - r.nextFloat() * 8, 0).mirror();
        }
        for (int i = 0; i < 5; i++) { float x = -3.2f + i * 1.6f, h = 3.2f + (2 - Math.abs(i - 2)) * 1.3f; int c = sh[(i + 1) % sh.length]; d.g().b(x - 0.6f, -8 - h, 4, x + 0.6f, -7.6f, 5, c).rot(x, -8, 4.5f, -14, 0, (i - 2) * 9, 0); }
        return d.done();
    }

    // ================================================================ GLASSES and BEARDS
    private static D face(String key, String name) { return new D(key, name, "face"); }
    private static void faces(List<Shape> l) {
        int br = 0xD8A848, dk = 0x4A3420;
        l.add(face("f_goggles", "Steampunk Goggles").g().b(-3.8f, -5.6f, -5.6f, -0.6f, -2.4f, -4.1f, br).b(-3.3f, -5.1f, -5.75f, -1.1f, -2.9f, -5.5f, 0xA8DCD0).b(-3.1f, -4.9f, -5.85f, -2.3f, -4.1f, -5.7f, 0xE8FFF8).b(-4, -5.2f, -5.2f, -3.8f, -2.8f, -4.4f, 0x9A7028).mirror()
            .b(-0.7f, -4.5f, -5, 0.7f, -3.6f, -4.3f, dk).b(-4.35f, -4.9f, -4.3f, 4.35f, -3.3f, 4.35f, dk).b(4.3f, -4.7f, -1.6f, 4.8f, -3.5f, 1.4f, br).done());
        l.add(face("f_curlbeard", "Curled Mustache").b(-1.6f, -2.7f, -4.6f, 1.6f, -1.8f, -4.15f, 0x3A2A14).g().b(-3.4f, -2.4f, -4.6f, -1.4f, -1.5f, -4.15f, 0x3A2A14).b(-4.8f, -2, -4.55f, -3.2f, -1.2f, -4.2f, 0x4A3820).b(-5.4f, -3, -4.55f, -4.6f, -1.5f, -4.2f, 0x4A3820).b(-5, -3.4f, -4.5f, -4.3f, -2.9f, -4.2f, 0x5A4628).b(-1.2f, -2.75f, -4.65f, -0.3f, -2.3f, -4.6f, 0x6A5430).mirror().done());
        D us = face("f_starshades", "Stars & Stripes Shades").g().b(-4.3f, -5.6f, -4.7f, -0.3f, -2.8f, -4.25f, 0xF0F0F0).b(-3.8f, -5, -4.8f, -0.8f, -3.3f, -4.6f, 0x101014).b(-3.4f, -4.9f, -4.85f, -2.6f, -4, -4.78f, 0x5A5A64).mirror();
        us.b(-0.4f, -4.8f, -4.7f, 0.4f, -4.2f, -4.3f, 0xF0F0F0).b(-4.35f, -5.65f, -4.75f, -0.3f, -5.05f, -4.7f, 0x1E2E8C).b(-4.35f, -5.1f, -4.75f, -3.85f, -2.8f, -4.7f, 0x1E2E8C);
        for (int i = 0; i < 4; i++) us.b(0.6f + i, -5.65f, -4.75f, 1.1f + i, -5.05f, -4.7f, 0xD02028).b(0.6f + i, -3.25f, -4.75f, 1.1f + i, -2.75f, -4.7f, 0xD02028).b(-4.1f + i, -5.45f, -4.8f, -3.85f + i, -5.2f, -4.74f, 0xFFFFFF);
        us.b(-4.45f, -5.4f, -4.3f, -4.15f, -4.7f, 1, 0x1E2E8C).b(4.15f, -5.4f, -4.3f, 4.45f, -4.7f, 1, 0xD02028);
        l.add(us.done());
        l.add(face("f_visor", "Cyber Visor").b(-4.5f, -5.6f, -4.8f, 4.5f, -2.8f, -4.2f, 0x16181F).glow().b(-4.1f, -4.9f, -4.9f, 4.1f, -3.5f, -4.7f, 0x3AF0E0).b(-4.1f, -4.5f, -4.95f, 1.4f, -4.2f, -4.85f, 0xE8FFFF).glowEnd().g().b(-4.6f, -5.2f, -4.4f, -4.1f, -3.2f, 2, 0x262A34).mirror().done());
        l.add(face("f_goldshades", "Gold Rim Shades").g().b(-3.9f, -5.3f, -4.6f, -0.6f, -2.6f, -4.25f, 0xE8B83A).b(-3.5f, -4.9f, -4.7f, -1, -3, -4.5f, 0x3A1E50).b(-3.2f, -4.7f, -4.75f, -2.5f, -4.1f, -4.68f, 0xB080E0).b(-4.4f, -5, -4.3f, -4.15f, -4.6f, 0.6f, 0xE8B83A).mirror().b(-0.7f, -4.7f, -4.55f, 0.7f, -4.3f, -4.3f, 0xE8B83A).done());
        l.add(face("f_foxmask", "Festival Fox Mask").b(-4.2f, -7.4f, -4.7f, 4.2f, -1.4f, -4.15f, 0xF8F6F0).b(-1.6f, -3.6f, -5.6f, 1.6f, -1.2f, -4.6f, 0xF8F6F0).b(-0.5f, -3.7f, -5.7f, 0.5f, -3, -5.5f, 0x1A1418).b(-0.4f, -7.2f, -4.8f, 0.4f, -5.6f, -4.65f, 0xD02A34)
            .g().b(-4.2f, -9.6f, -4.7f, -1.8f, -7.4f, -4.2f, 0xF8F6F0).b(-3.7f, -9, -4.8f, -2.4f, -7.4f, -4.65f, 0xD02A34).b(-3.2f, -5, -4.8f, -1, -4.3f, -4.65f, 0x1A1418).b(-3.6f, -5.5f, -4.8f, -1.4f, -5.1f, -4.65f, 0xD02A34).b(-4, -3.4f, -4.8f, -2, -3.1f, -4.65f, 0xD02A34).b(-3.8f, -2.7f, -4.8f, -2.2f, -2.4f, -4.65f, 0xD02A34).mirror().done());
        l.add(face("f_santabeard", "Santa Beard").b(-4.3f, -3, -4.8f, 4.3f, -0.6f, -4, 0xF8F8FA).b(-3.6f, -0.6f, -4.9f, 3.6f, 1.6f, -3.8f, 0xEFF2F6).b(-2.4f, 1.6f, -4.8f, 2.4f, 3.2f, -3.9f, 0xF8F8FA).b(-1.2f, -2, -4.95f, 1.2f, -1.4f, -4.75f, 0xC86A60).g().b(-3, -2.9f, -5.3f, -0.1f, -2, -4.7f, 0xFFFFFF).b(-4.5f, -5, -4.1f, -4.1f, -1, 0, 0xEFF2F6).mirror().done());
    }

    // ================================================================ BANDANAS
    private static Shape band(String key, String name, int base, int trim, int tail, Around f) {
        D d = new D(key, name, "bandana").ring(BR, -7.8f, -5.2f, 0.5f, base);
        wrap(d, BR, -7.8f, 0.52f, 5, f);
        if (trim != 0) d.ring(BR + 0.06f, -7.82f, -7.5f, 0.56f, trim).ring(BR + 0.06f, -5.5f, -5.18f, 0.56f, trim);
        d.b(-0.8f, -7.5f, BR - 0.1f, 0.8f, -5.5f, BR + 0.8f, base);
        d.g().b(-1.8f, -6.2f, BR + 0.1f, -0.4f, -1.8f, BR + 0.5f, tail).rot(-0.8f, -6.4f, BR + 0.3f, 14, 0, 14, A_WAG).g().b(0.4f, -6.2f, BR + 0.2f, 1.8f, -2.6f, BR + 0.6f, tail).rot(0.8f, -6.4f, BR + 0.3f, 18, 0, -16, A_WAG);
        return d.done();
    }
    private static void bandanas(List<Shape> l) {
        l.add(band("n_stars", "Stars & Stripes Bandana", 0xF4F4F4, 0, 0x1E2E8C, (a, r) -> { int k = Math.floorMod(a - 5, 68); return k < 8 ? ((k + r) % 2 == 0 ? 0xFFFFFF : 0x1E2E8C) : k % 4 < 2 ? 0xD02028 : 0; }));
        l.add(band("n_ramen", "Ramen Chef Bandana", 0xE8762A, 0xC85A18, 0xD8602A, (a, r) -> { int k = a % 17; return k >= 5 && k <= 11 && r >= 1 && r <= 3 ? (k == 5 || k == 11 || r == 2 && k % 2 == 0 ? 0xB83A1C : 0xF8D8A0) : (a * 5 + r * 3) % 13 == 0 ? 0xF8C060 : 0; }));
        l.add(band("n_dragon", "Dragon Scale Bandana", 0x14603C, 0xD8A840, 0x14603C, (a, r) -> (a + (r % 2) * 2) % 4 == 0 ? 0x4AD890 : (a + (r % 2) * 2) % 4 == 1 ? 0x24985C : 0));
        l.add(band("n_sakura", "Sakura Bandana", 0xF8E0E8, 0xE8709A, 0xF4B8CC, (a, r) -> { int k = a % 8, x = Math.abs(k - 3) + Math.abs(r - 2); return x == 0 ? 0xFFE060 : x == 1 ? 0xF07AA8 : 0; }));
        l.add(band("n_checker", "Racing Bandana", 0xF4F4F4, 0x14141A, 0x14141A, (a, r) -> (a / 2 + r) % 2 == 0 ? 0x14141A : 0));
        l.add(band("n_xmas", "Christmas Sweater Bandana", 0xB8202A, 0xF4F4F4, 0x1E8A3C, (a, r) -> { int k = a % 9; return r == 0 || r == 4 ? (a % 2 == 0 ? 0xF4F4F4 : 0) : k == 4 || Math.abs(k - 4) == r - 1 ? 0x2AAA4A : k == 0 && r == 2 ? 0xF4F4F4 : 0; }));
        l.add(band("n_circuit", "Circuit Bandana", 0x101820, 0x2AF0C0, 0x101820, (a, r) -> r == 2 && a % 7 != 0 || a % 7 == 3 && r < 3 || a % 7 == 6 && r > 1 ? 0x2AF0C0 : 0));
        l.add(band("n_leopard", "Leopard Bandana", 0xE8B460, 0x2A1A10, 0xE8B460, (a, r) -> { int k = (a * 7 + r * 11) % 10; return k == 0 || k == 3 ? 0x3A2416 : k == 7 ? 0xB87830 : 0; }));
    }

    // ================================================================ STEAMPUNK BUDDIES
    private static void steamBuddies(List<Shape> l) {
        int co = 0xC07848, cd = 0x8A4E2C, dk = 0x3E2618, br = 0xE0A838, gr = 0x7AC8A8, cr = 0xF0E4C8;
        // beetle
        D b = shoulder("s_steambeetle", "Clockwork Beetle").floaty();
        b.b(-2, -4.4f, -1, 2, -1.4f, 3.4f, co).b(-1.6f, -5, -0.4f, 1.6f, -4.4f, 3, cd).b(-1.2f, -4, 3.4f, 1.2f, -2, 4.6f, dk);
        for (int i = 0; i < 3; i++) b.b(-2.1f, -3.8f, -0.2f + i * 1.2f, 2.1f, -2, 0.3f + i * 1.2f, br);
        b.g(); gearZ(b, 0, -5.6f, 1.6f, 1.5f, br);
        b.g().b(1.4f, -6, 0.4f, 1.8f, -4.2f, 3.8f, dk).b(1.6f, -6.2f, 0.8f, 4.8f, -5.9f, 3, cr).rot(1.4f, -5, 1.6f, 0, 0, -12, A_WING_L).mirror();
        for (int i = 0; i < 3; i++) b.g().b(1.6f, -1.8f, -0.4f + i * 1.4f, 2, 0, 0 + i * 1.4f, dk).b(1.8f, -0.4f, -0.5f + i * 1.4f, 2.5f, 0.5f, 0.1f + i * 1.4f, 0x9A9488).rot(1.8f, -1.6f, i * 1.4f, 0, 0, -22, 0).mirror();
        b.head(0, -3, -1).b(-1.5f, -4.4f, -3, 1.5f, -1.6f, -1, co).b(-1, -2.4f, -3.6f, 1, -1.6f, -3, gr).g().b(-1.7f, -3.8f, -3.2f, -0.7f, -2.8f, -2.4f, 0xFFE080).b(-1.3f, -5.6f, -3, -1, -4.3f, -2.7f, gr).b(-1.8f, -6.2f, -4.4f, -1.1f, -5.5f, -2.7f, gr).mirror().headEnd();
        l.add(b.done());
        // fish with propeller
        D f = shoulder("s_steamfish", "Clockwork Fish").floaty();
        f.b(-1.3f, -4.6f, -2, 1.3f, -1.8f, 2, co).b(-1, -4.3f, 2, 1, -2.1f, 3.8f, cd).b(-1.4f, -3.4f, -1.8f, 1.4f, -2.9f, 3, br).b(-1, -2, -1.8f, 1, -1.4f, 1.6f, cr);
        f.g().b(-0.25f, -6.4f, -0.4f, 0.25f, -4.6f, 1.8f, co).b(-0.25f, -5.6f, 1.8f, 0.25f, -4.6f, 2.8f, cd).anim(0).g().b(1.3f, -2.8f, -0.4f, 3, -2.5f, 1.2f, cr).rot(1.3f, -2.7f, 0, 0, 0, 14, A_WING_L).mirror();
        f.g(); gearX(f, 0, -1, 0.4f, 1.3f, br); f.g().b(-0.3f, -5, 4, 0.3f, -1.4f, 4.4f, br).b(-1.8f, -3.5f, 4, 1.8f, -2.9f, 4.4f, br).rot(0, -3.2f, 4.2f, 0, 0, 45, 0).b(-0.3f, -3.5f, 3.6f, 0.3f, -2.9f, 4.6f, dk);
        f.head(0, -3.2f, -2).b(-1.2f, -4.4f, -3.8f, 1.2f, -2, -2, co).b(-1, -3, -4.8f, 1, -2, -3.8f, cd).b(-0.9f, -3, -4.85f, 0.9f, -2.7f, -4.7f, 0xF4F0E0).g().b(-1.45f, -4.2f, -3.4f, -1.1f, -3.2f, -2.4f, 0xFFE080).b(-1.5f, -3.9f, -3.1f, -1.42f, -3.5f, -2.7f, dk).mirror().headEnd();
        l.add(f.done());
        // fox bat
        D x = shoulder("s_steambat", "Clockwork Bat").floaty();
        x.b(-1.2f, -4.2f, -0.8f, 1.2f, -1, 1.2f, co).b(-0.8f, -3.6f, -0.95f, 0.8f, -1.6f, -0.8f, cr).b(-1.3f, -2.6f, -0.9f, 1.3f, -2.2f, 1.3f, br).g().b(-0.3f, -1.4f, 1, 0.3f, -0.8f, 3, cd).rot(0, -1, 1, 0, 0, 0, A_TAIL);
        x.g().b(1.2f, -4, 0, 5.4f, -3.5f, 0.5f, cd).b(1.2f, -3.5f, 0.1f, 5, -2.2f, 0.4f, cr).b(1.2f, -2.2f, 0.1f, 3.8f, -1.2f, 0.4f, 0xE0CCA4).b(5, -3.6f, 0.05f, 5.8f, -2, 0.45f, gr).rot(1.2f, -3.6f, 0.2f, 0, 0, 6, A_WING_L).mirror();
        x.head(0, -4.2f, 0).b(-1.6f, -7, -1.7f, 1.6f, -4.2f, 1.1f, co).b(-0.8f, -5.4f, -3, 0.8f, -4.3f, -1.7f, cr).b(-0.3f, -5.5f, -3.1f, 0.3f, -5, -2.9f, dk).b(-1.7f, -7.2f, -1.2f, 1.7f, -6.7f, 0.6f, br)
            .g().b(-1.7f, -10, -0.5f, -0.6f, -7, 0.1f, co).b(-1.4f, -9.4f, -0.6f, -0.9f, -7, -0.5f, cr).rot(-1.1f, -7, 0, 0, 0, -10, A_EAR_L).mirror().glow().eyes2(0.85f, -5.9f, -1.7f, 0.6f, 0xFFD860).glowEnd().headEnd();
        l.add(x.done());
        // clockwork owl
        D o = shoulder("s_steamowl", "Clockwork Owl");
        o.b(-1.8f, -4.4f, -1.4f, 1.8f, 0, 1.6f, co).b(-1.2f, -3.8f, -1.5f, 1.2f, -0.6f, -1.4f, dk).g(); gearX2(o, 0, -2.2f, -1.6f, 1.05f, br);
        o.g().b(1.8f, -4, -1, 2.2f, -0.8f, 1.4f, cd).rot(1.8f, -3.8f, 0, 0, 0, 0, A_WING_L).mirror().g().b(-1.2f, -0.2f, -1.9f, -0.4f, 0.2f, -1.2f, br).mirror();
        o.head(0, -4.4f, 0).b(-2, -7.4f, -1.7f, 2, -4.4f, 1.6f, co).b(-2.1f, -7.5f, -0.4f, 2.1f, -7, 0.4f, br).g().b(-1.9f, -7, -2, -0.1f, -5.2f, -1.7f, br).b(-2, -8.8f, -0.6f, -1.3f, -7.4f, 0.2f, cd).mirror().b(-0.35f, -5.6f, -2.4f, 0.35f, -4.7f, -1.7f, gr).glow().eyes2(1, -6.1f, -2, 0.9f, 0x8CFFD8).glowEnd().headEnd();
        l.add(o.done());
    }
    private static void gearZ(D d, float x, float y, float z, float r, int col) { for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; float cz = z + (float) Math.cos(a) * r, cy = y + (float) Math.sin(a) * r; d.b(x - 0.2f, cy - 0.42f, cz - 0.42f, x + 0.2f, cy + 0.42f, cz + 0.42f, col); } }
    private static void gearX(D d, float x, float y, float z, float r, int col) { gearZ(d, x, y, z, r, col); }
    private static void gearX2(D d, float x, float y, float z, float r, int col) { for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; float cx = x + (float) Math.cos(a) * r, cy = y + (float) Math.sin(a) * r; d.b(cx - 0.3f, cy - 0.3f, z - 0.12f, cx + 0.3f, cy + 0.3f, z + 0.12f, col); } }

    // ================================================================ OTHER BUDDIES
    private static void buddies(List<Shape> l) {
        // crow with hat
        int k = 0x1A1C28, k2 = 0x262A3A;
        l.add(shoulder("s_crow", "Crow Doctor").b(-1.4f, -4, -1.4f, 1.4f, -1.2f, 2, k).b(-1, -3.4f, 2, 1, -2, 3.8f, k2).b(-0.7f, -3, 3.8f, 0.7f, -2.2f, 5, k)
            .g().b(-1, -1.2f, 0, -0.6f, 0, 0.4f, 0x3A3E4C).b(-1.2f, -0.2f, -0.8f, -0.4f, 0, 0.4f, 0x3A3E4C).mirror().g().b(1.4f, -3.8f, -1, 1.8f, -1.6f, 2.6f, k2).b(1.45f, -2.6f, 2.6f, 1.75f, -1.8f, 3.6f, k).rot(1.4f, -3.6f, 0, 0, 0, -14, A_WING_L).mirror()
            .head(0, -4, -0.6f).b(-1.3f, -6.4f, -2, 1.3f, -3.8f, 0.4f, k).b(-0.5f, -5.4f, -3.8f, 0.5f, -4.6f, -2, 0x4A4E5E).b(-0.4f, -5, -4.4f, 0.4f, -4.4f, -3.6f, 0x3A3E4C)
                .b(-2.4f, -6.9f, -3, 2.4f, -6.4f, 1.6f, 0x101118).b(-1.4f, -8.2f, -1.9f, 1.4f, -6.8f, 0.6f, 0x16171F).b(-0.8f, -9, -1.2f, 1, -8.1f, 0.4f, 0x101118).b(-0.6f, -7.5f, -2.1f, 0.6f, -6.8f, -1.9f, 0xF0A020)
                .glow().eyes2(0.85f, -5.3f, -2, 0.5f, 0xFF2A2A).glowEnd().headEnd().done());
        // mini UFO with alien
        D u = shoulder("s_ufo", "Mini UFO").floaty();
        u.b(-3.4f, -3.4f, -2, 3.4f, -2.6f, 2, 0xB8C0CC).b(-2, -3.4f, -3.4f, 2, -2.6f, 3.4f, 0xB8C0CC).b(-2.8f, -3.45f, -2.8f, 2.8f, -2.55f, 2.8f, 0xA0A8B6).b(-1.8f, -2.6f, -1.8f, 1.8f, -2, 1.8f, 0x6A7280);
        u.glow(); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; float x = (float) Math.cos(a) * 2.9f, z = (float) Math.sin(a) * 2.9f; u.g().b(x - 0.35f, -2.55f, z - 0.35f, x + 0.35f, -2.2f, z + 0.35f, i % 2 == 0 ? 0xFFE04A : 0x4AF0A0).anim(A_PULSE); }
        u.g().b(-0.9f, -2, -0.9f, 0.9f, -1.6f, 0.9f, 0x8CFFC8).anim(A_PULSE).glowEnd();
        u.b(-0.8f, -5.6f, -0.8f, 0.8f, -4, 0.6f, 0x6AD84A).b(-0.4f, -4, -0.4f, 0.4f, -3.4f, 0.4f, 0x58C03A).g().b(-0.7f, -5.2f, -0.9f, -0.1f, -4.5f, -0.8f, 0x101414).mirror();
        u.ba(-1.8f, -6, -1.8f, 1.8f, -3.4f, 1.8f, 0x509AE8FF).ba(-1.2f, -6.5f, -1.2f, 1.2f, -6, 1.2f, 0x509AE8FF); u.s.glass = true;
        l.add(u.done());
        // easter egg
        D e = shoulder("s_egg", "Easter Egg");
        float[][] er = {{1.3f, 0}, {1.9f, -0.7f}, {2.3f, -1.5f}, {2.5f, -2.5f}, {2.4f, -3.5f}, {2.1f, -4.4f}, {1.6f, -5.2f}, {0.9f, -5.8f}};
        int[] ec = {0xFF9AC8, 0xFFE36A, 0x7ACBFF, 0xFFFFFF, 0xB48CFF, 0x8CF0A8, 0xFF9AC8, 0xFFE36A};
        for (int i = 0; i < 7; i++) { float r = er[i][0]; e.b(-r, er[i + 1][1], -r, r, er[i][1], r, ec[i]); if (i == 3 || i == 1) for (int q = 0; q < 3; q++) { float a = -r + 0.4f + q * (r - 0.4f) * 0.85f; e.b(a, er[i + 1][1] + 0.2f, -r - 0.08f, a + 0.6f, er[i][1] - 0.2f, r + 0.08f, 0xFF5AA0).b(-r - 0.08f, er[i + 1][1] + 0.2f, a, r + 0.08f, er[i][1] - 0.2f, a + 0.6f, 0xFF5AA0); } }
        e.g().b(-1.7f, -8.6f, -0.3f, -0.7f, -5.4f, 0.3f, 0xFFFFFF).b(-1.45f, -8, -0.4f, -0.95f, -5.8f, -0.3f, 0xFFB0C8).rot(-1.2f, -5.6f, 0, 0, 0, -10, A_EAR_L).mirror().eyes2(0.8f, -3, -2.52f, 0.6f, 0x2A1A2A).b(-0.25f, -2.4f, -2.65f, 0.25f, -2.1f, -2.5f, 0xFF7AA0);
        l.add(e.done());
        // kitten, puppy, duck, little fox, baby elephant
        l.add(cat("s_gingerkitten", "Ginger Kitten", 0xF0A050, 0xC87830, 0xFFF4E0, 0x3A8A4A));
        l.add(cat("s_greykitten", "Grey Kitten", 0x9AA0AC, 0x6A707C, 0xF4F6FA, 0x3A7AC8));
        int pb = 0xD8A468, pd = 0x8A5830, pwh = 0xFFF6EA;
        l.add(shoulder("s_puppy", "Puppy").b(-1.4f, -3.4f, -1, 1.4f, 0, 2, pb).b(-0.9f, -3, -1.1f, 0.9f, -0.6f, -1, pwh).g().b(-1.3f, -1.6f, -1.7f, -0.4f, 0, -0.8f, pb).b(-1.35f, -0.5f, -1.75f, -0.35f, 0.02f, -0.75f, pwh).mirror()
            .g().b(-0.35f, -1.6f, 2, 0.35f, -0.9f, 3.8f, pd).rot(0, -1.2f, 2, -28, 0, 0, A_TAIL).b(-1.5f, -3.7f, -1.15f, 1.5f, -3.1f, 1.4f, 0xD02A34).b(-0.35f, -3.2f, -1.4f, 0.35f, -2.5f, -1.1f, 0xFFD23D)
            .head(0, -3.6f, -0.3f).b(-1.8f, -6.8f, -2, 1.8f, -3.6f, 0.8f, pb).b(-0.9f, -5, -3, 0.9f, -3.7f, -2, pwh).b(-0.4f, -5.05f, -3.1f, 0.4f, -4.5f, -2.9f, 0x1A1210).b(-0.3f, -3.9f, -2.9f, 0.3f, -3.1f, -2.5f, 0xF08090).b(0.3f, -6.6f, -2.05f, 1.6f, -5, -1.95f, pd)
                .g().b(-2.5f, -6.6f, -1.3f, -1.7f, -3.9f, 0.1f, pd).rot(-1.8f, -6.4f, -0.6f, 0, 0, 8, A_EAR_L).mirror().eyes2(0.95f, -5.5f, -2.05f, 0.65f, 0x1A1210).headEnd().done());
        int dg = 0x1E7A50, dw = 0xE8E4DA, dbr = 0x7A5A40, dy = 0xF0B428;
        l.add(shoulder("s_mallard", "Duck").b(-1.7f, -3, -1.4f, 1.7f, -0.3f, 2.6f, dw).b(-1.3f, -2.9f, -1.5f, 1.3f, -1, -1.4f, dbr).b(-0.8f, -3.4f, 2.4f, 0.8f, -2, 3.4f, 0x2A2A30).g().b(-1.1f, -0.3f, -1.4f, -0.2f, 0, -0.1f, 0xF08A1E).mirror()
            .g().b(1.7f, -2.7f, -0.8f, 2.1f, -0.9f, 2.2f, 0xB8B2A4).b(2, -1.7f, 0.6f, 2.15f, -1.1f, 1.8f, 0x3A6AD8).rot(1.7f, -2.5f, 0, 0, 0, 0, A_WING_L).mirror()
            .head(0, -3, -0.7f).b(-0.9f, -4.4f, -1.5f, 0.9f, -2.8f, 0.2f, 0xF8F8F4).b(-1.3f, -6.8f, -2, 1.3f, -4.2f, 0.5f, dg).b(-0.8f, -5.5f, -3.4f, 0.8f, -4.8f, -2, dy).b(-0.7f, -4.8f, -3.2f, 0.7f, -4.5f, -2, 0xD89818).eyes2(0.75f, -5.9f, -2, 0.5f, 0x101010).headEnd().done());
        int fo = 0xF07A24, fw = 0xFFF8F0, fk = 0x2A1A16;
        l.add(shoulder("s_littlefox", "Little Fox").b(-1.4f, -3.2f, -1, 1.4f, 0, 2, fo).b(-0.9f, -2.9f, -1.1f, 0.9f, -0.6f, -1, fw).g().b(-1.2f, -1.4f, -1.6f, -0.4f, 0, -0.8f, fk).mirror()
            .g().b(-0.9f, -1.9f, 2, 0.9f, -0.2f, 4.6f, fo).b(-1.05f, -2.1f, 3, 1.05f, 0, 5, fo).b(-0.8f, -1.8f, 5, 0.8f, -0.3f, 6.2f, fw).rot(0, -1, 2, -22, 0, 0, A_TAIL)
            .head(0, -3.2f, -0.4f).b(-1.8f, -6.2f, -2, 1.8f, -3.2f, 0.7f, fo).b(-0.7f, -4.4f, -3.4f, 0.7f, -3.4f, -2, fw).b(-0.3f, -4.5f, -3.5f, 0.3f, -4, -3.3f, fk).g().b(-1.85f, -4.6f, -2.05f, -0.7f, -3.2f, -1.4f, fw).b(-1.8f, -8, -0.8f, -0.6f, -6.2f, 0, fo).b(-1.5f, -7.6f, -0.9f, -0.9f, -6.3f, -0.8f, fk).mirror()
                .eyes2(0.9f, -5.1f, -2.02f, 0.6f, fk).headEnd().done());
        int el = 0xA8B4C8, ep = 0xF4B4C4;
        l.add(shoulder("s_elephant", "Baby Elephant").b(-1.9f, -4, -1, 1.9f, -0.9f, 2.6f, el).g().b(-1.8f, -1, -0.9f, -0.6f, 0, 0.3f, el).b(-1.8f, -1, 1.4f, -0.6f, 0, 2.5f, el).b(-1.7f, -0.35f, -1, -0.7f, 0, -0.85f, 0xF4F0E8).mirror().g().b(-0.2f, -3, 2.6f, 0.2f, -1.4f, 3, 0x8A96AA).rot(0, -3, 2.6f, 14, 0, 0, A_TAIL)
            .head(0, -3.4f, -0.8f).b(-1.8f, -6.6f, -3, 1.8f, -3.4f, -0.2f, el).b(-0.6f, -5, -4, 0.6f, -3.2f, -3, el).b(-0.5f, -3.6f, -4.4f, 0.5f, -1.8f, -3.5f, 0x9AA6BA).b(-0.45f, -2.4f, -5.2f, 0.45f, -1.6f, -4.2f, el)
                .g().b(-4.4f, -7, -1.4f, -1.7f, -3.8f, -0.9f, el).b(-4, -6.6f, -1.5f, -2, -4.2f, -1.4f, ep).rot(-1.8f, -5.6f, -1.2f, 0, 12, 0, A_EAR_L).mirror().b(-0.6f, -7.2f, -1.8f, 0.6f, -6.6f, -1, 0x7A86A0).eyes2(1.15f, -5.4f, -3, 0.6f, 0x1A1E2A).headEnd().done());
        // chibi gamer cat girl
        int hr = 0x9AE8E4, hp = 0xC070C8, sk = 0xF8E4DC, blk = 0x1E1C26;
        l.add(shoulder("s_gamerchibi", "Gamer Chibi").b(-1.2f, -2.4f, -0.8f, 1.2f, 0, 0.9f, blk).b(-1.25f, -1.6f, -0.85f, 1.25f, -1.1f, 0.95f, 0xF0F0F4).g().b(-1.8f, -2.2f, -0.5f, -1.2f, -0.6f, 0.4f, 0xF0F0F4).mirror()
            .head(0, -2.4f, 0).b(-2.2f, -6.8f, -2, 2.2f, -2.4f, 2, sk).b(-2.4f, -7.2f, -1.2f, 2.4f, -2, 2.4f, hr).b(-2.4f, -7.3f, -2.25f, 2.4f, -5.8f, -1.2f, hp).b(-2.45f, -5.8f, -2.2f, -1.7f, -3, -1.2f, hr).b(1.7f, -5.8f, -2.2f, 2.45f, -3, -1.2f, blk)
                .b(-2.7f, -7.7f, -0.6f, 2.7f, -7.2f, 0.5f, blk).g().b(-3, -5.8f, -1, -2.3f, -3.8f, 0.9f, 0xF0F0F4).b(-3.15f, -5.4f, -0.6f, -2.95f, -4.2f, 0.5f, 0x3AE0F0).b(-2.2f, -9.3f, -0.4f, -0.9f, -7.6f, 0.3f, blk).b(-1.9f, -8.8f, -0.5f, -1.2f, -7.7f, -0.35f, 0xF070C0).mirror()
                .eyes2(0.95f, -4.4f, -2, 0.85f, 0xD03AE0).b(-0.3f, -3.3f, -2.08f, 0.3f, -3.1f, -2, 0xE08A9A).headEnd().done());
        // winter
        l.add(shoulder("s_snowman", "Snowman").b(-1.9f, -2.8f, -1.9f, 1.9f, 0, 1.9f, 0xF6FAFF).g().b(-3.6f, -3.6f, -0.2f, -1.4f, -3.2f, 0.2f, 0x6A4426).rot(-1.6f, -3.2f, 0, 0, 0, 20, A_WING_L).mirror().b(-1.5f, -4.8f, -1.5f, 1.5f, -2.8f, 1.5f, 0xEAF2FA).b(-1.6f, -5.1f, -1.6f, 1.6f, -4.6f, 1.6f, 0x2AA04A).b(0.5f, -4.8f, -1.8f, 1.2f, -3.2f, -1.5f, 0x2AA04A).b(-0.2f, -2.1f, -2, 0.2f, -1.7f, -1.9f, 0x1A1A1A).b(-0.2f, -1.1f, -2, 0.2f, -0.7f, -1.9f, 0x1A1A1A)
            .head(0, -5, 0).b(-1.4f, -7.6f, -1.4f, 1.4f, -5, 1.4f, 0xF6FAFF).b(-0.25f, -6.5f, -2.8f, 0.25f, -6, -1.4f, 0xFF8A1E).b(-2, -8, -2, 2, -7.6f, 2, 0x16161C).b(-1.3f, -9.8f, -1.3f, 1.3f, -8, 1.3f, 0x16161C).b(-1.35f, -8.5f, -1.35f, 1.35f, -8, 1.35f, 0xD02A34).eyes2(0.6f, -6.9f, -1.4f, 0.4f, 0x101010).headEnd().done());
        int gi = 0xB8703A;
        l.add(shoulder("s_gingerbread", "Gingerbread Man").b(-1.5f, -4, -0.7f, 1.5f, -1.2f, 0.7f, gi).g().b(-1.5f, -1.4f, -0.7f, -0.3f, 0, 0.7f, gi).b(-1.6f, -0.6f, -0.8f, -0.2f, -0.3f, 0.8f, 0xFFF8F0).b(-3, -3.8f, -0.7f, -1.4f, -2.6f, 0.7f, gi).b(-2.7f, -3.85f, -0.8f, -2.4f, -2.55f, 0.8f, 0xFFF8F0).mirror().b(-0.3f, -3.5f, -0.9f, 0.3f, -2.9f, -0.7f, 0xE03040).b(-0.3f, -2.3f, -0.9f, 0.3f, -1.7f, -0.7f, 0x2AA04A)
            .head(0, -4, 0).b(-1.7f, -7, -0.8f, 1.7f, -4, 0.8f, gi).b(-1.4f, -7.3f, -0.7f, 1.4f, -7, 0.7f, gi).b(-0.9f, -5, -0.95f, 0.9f, -4.7f, -0.8f, 0xFFF8F0).g().b(-1.2f, -5.3f, -0.95f, -0.8f, -4.9f, -0.8f, 0xFFF8F0).mirror().eyes2(0.7f, -5.9f, -0.8f, 0.45f, 0x2A1408).headEnd().done());
        int rb = 0x9A6238, rl = 0xE8D0B0;
        l.add(shoulder("s_reindeer", "Reindeer").b(-1.3f, -3.6f, -1, 1.3f, -1.4f, 2.4f, rb).b(-0.9f, -3.3f, -1.1f, 0.9f, -1.8f, -1, rl).g().b(-1.2f, -1.5f, -0.9f, -0.5f, 0, -0.2f, rb).b(-1.2f, -1.5f, 1.6f, -0.5f, 0, 2.3f, rb).b(-1.25f, -0.4f, -0.95f, -0.45f, 0.02f, -0.15f, 0x3A2416).b(-1.25f, -0.4f, 1.55f, -0.45f, 0.02f, 2.35f, 0x3A2416).mirror().b(-0.5f, -3.6f, 2.4f, 0.5f, -2.6f, 3, rl).b(-1.4f, -3.9f, -1.1f, 1.4f, -3.4f, 0, 0xD02A34)
            .head(0, -3.6f, -0.6f).b(-1.4f, -6.6f, -2.2f, 1.4f, -3.8f, 0.2f, rb).b(-0.9f, -5.2f, -3.4f, 0.9f, -3.9f, -2.2f, rl).glow().b(-0.5f, -5.6f, -3.8f, 0.5f, -4.7f, -3.2f, 0xFF2A2A).glowEnd()
                .g().b(-2.4f, -6.4f, -0.9f, -1.3f, -5.7f, -0.4f, rb).b(-1.1f, -9, -0.9f, -0.7f, -6.5f, -0.5f, 0xD8BC90).b(-2.2f, -8.4f, -0.9f, -1, -8, -0.5f, 0xD8BC90).b(-2.3f, -9.6f, -0.9f, -1.9f, -8, -0.5f, 0xD8BC90).mirror().eyes2(0.85f, -5.7f, -2.2f, 0.5f, 0x1A100A).headEnd().done());
        // more friends
        int dn = 0x5AB848, ds = 0xF0A030;
        l.add(shoulder("s_dino", "Mini Dino").b(-1.4f, -4, -1, 1.4f, 0, 1.8f, dn).b(-1, -3.4f, -1.1f, 1, -0.4f, -1, 0xD8F0A8).g().b(-1.5f, -0.8f, -1.6f, -0.4f, 0, 0, dn).b(-1.7f, -2.8f, -1.6f, -1.1f, -2, -0.8f, dn).mirror().g().b(-0.8f, -1.4f, 1.8f, 0.8f, -0.2f, 3.6f, dn).b(-0.5f, -1.2f, 3.6f, 0.5f, -0.3f, 5.2f, dn).b(-0.2f, -2, 2, 0.2f, -1.4f, 3, ds).rot(0, -0.8f, 1.8f, 0, 0, 0, A_TAIL).b(-0.2f, -3.6f, 1.8f, 0.2f, -2.4f, 2.4f, ds)
            .head(0, -4, -0.2f).b(-1.7f, -7.2f, -2.2f, 1.7f, -4, 0.8f, dn).b(-1.3f, -5.6f, -3.6f, 1.3f, -4.1f, -2.2f, dn).b(-1.2f, -4.2f, -3.5f, 1.2f, -3.9f, -2.2f, 0xD8F0A8).g().b(-0.8f, -5.4f, -3.7f, -0.4f, -5, -3.6f, 0x2A6A20).mirror().b(-0.2f, -8, -1.4f, 0.2f, -7.2f, -0.5f, ds).b(-0.2f, -7.8f, 0, 0.2f, -6.2f, 1.4f, ds).eyes2(1, -6.2f, -2.2f, 0.7f, 0x101810).headEnd().done());
        int ax = 0xF8A8C8, ay = 0xE05A90;
        l.add(shoulder("s_pinksalamander", "Pink Salamander").b(-1.2f, -1.9f, -1, 1.2f, -0.2f, 3, ax).g().b(-1.8f, -0.6f, -0.8f, -1, 0, 0, ax).b(-1.8f, -0.6f, 2, -1, 0, 2.8f, ax).mirror().g().b(-0.3f, -2.2f, 3, 0.3f, -0.3f, 6, ax).b(-0.15f, -2.7f, 3, 0.15f, -2.2f, 5.6f, ay).rot(0, -1, 3, 0, 0, 0, A_TAIL)
            .head(0, -1.6f, -1).b(-1.9f, -3.6f, -3.6f, 1.9f, -0.6f, -0.9f, ax).g().b(-3.4f, -4.6f, -1.6f, -1.8f, -4, -1.2f, ay).b(-3.8f, -3, -1.6f, -1.8f, -2.4f, -1.2f, ay).b(-3.4f, -1.5f, -1.6f, -1.8f, -0.9f, -1.2f, ay).rot(-1.8f, -2.6f, -1.4f, 0, 14, 0, A_EAR_L).mirror().g().b(-1.7f, -1.9f, -3.65f, -1.1f, -1.6f, -3.6f, 0xFF7AA8).mirror().b(-0.5f, -1.7f, -3.65f, 0.5f, -1.5f, -3.6f, 0xA03A60).eyes2(1.2f, -2.5f, -3.6f, 0.5f, 0x1A1018).headEnd().done());
        l.add(shoulder("s_snail", "Snail").b(-0.9f, -1.2f, -2.4f, 0.9f, 0, 3, 0xE8D090).b(-1.1f, -4, -0.6f, 1.1f, -1, 2.4f, 0xC05A3A).b(-1.2f, -3.4f, 0, 1.2f, -1.6f, 1.8f, 0xF0A070).b(-1.3f, -2.9f, 0.5f, 1.3f, -2.1f, 1.3f, 0xC05A3A).head(0, -1, -2).b(-0.9f, -2.6f, -3.4f, 0.9f, 0, -2, 0xE8D090).g().b(-0.7f, -4.4f, -3, -0.4f, -2.6f, -2.7f, 0xE8D090).b(-0.9f, -4.9f, -3.2f, -0.2f, -4.2f, -2.5f, 0x1A1410).anim(A_EAR_L).mirror().b(-0.4f, -1.1f, -3.45f, 0.4f, -0.9f, -3.4f, 0xA06A50).headEnd().done());
        l.add(shoulder("s_starling", "Little Star").floaty().glow().head(0, -3.4f, 0).b(-1.6f, -4.8f, -0.7f, 1.6f, -2, 0.7f, 0xFFE04A).b(-0.8f, -6.6f, -0.6f, 0.8f, -4.8f, 0.6f, 0xFFD020).b(-0.35f, -7.4f, -0.4f, 0.35f, -6.6f, 0.4f, 0xFFF0A0).g().b(-3.2f, -4.8f, -0.6f, -1.6f, -3.6f, 0.6f, 0xFFD020).b(-1.9f, -2.2f, -0.6f, -0.6f, -0.6f, 0.6f, 0xFFD020).mirror().glowEnd().g().b(-1.3f, -3.2f, -0.78f, -0.8f, -2.9f, -0.7f, 0xFF8AA0).mirror().b(-0.3f, -3, -0.78f, 0.3f, -2.8f, -0.7f, 0x6A3A10).eyes2(0.65f, -3.8f, -0.7f, 0.5f, 0x2A1A08).headEnd().done());
        int sl = 0xD8E4F0;
        l.add(shoulder("s_seal", "Baby Seal").b(-1.7f, -2.4f, -1.4f, 1.7f, 0, 2.4f, sl).b(-1.1f, -1.8f, 2.4f, 1.1f, -0.1f, 4.2f, sl).g().b(-2.8f, -0.5f, -0.8f, -1.5f, 0, 0.6f, 0xC0D0E0).mirror().g().b(-1.8f, -0.8f, 4, 1.8f, -0.3f, 5.6f, 0xC0D0E0).rot(0, -0.6f, 4, 0, 0, 0, A_TAIL)
            .head(0, -2, -0.6f).b(-1.7f, -5, -2.4f, 1.7f, -2, 0.6f, 0xE8F2FA).b(-0.9f, -3.5f, -3, 0.9f, -2.3f, -2.4f, 0xFFFFFF).b(-0.35f, -3.6f, -3.1f, 0.35f, -3.1f, -2.95f, 0x1A1E28).g().b(-2, -2.9f, -2.7f, -0.9f, -2.75f, -2.6f, 0x8A98AA).mirror().eyes2(1, -4, -2.4f, 0.8f, 0x101420).headEnd().done());
        l.add(shoulder("s_cactusbuddy", "Cactus Buddy").b(-1.6f, -1.6f, -1.6f, 1.6f, 0, 1.6f, 0xC86A3A).b(-1.8f, -2, -1.8f, 1.8f, -1.5f, 1.8f, 0xD87A48).head(0, -2, 0).b(-1.2f, -6.6f, -1.2f, 1.2f, -1.9f, 1.2f, 0x4AA848).b(-1.25f, -6.6f, -0.3f, 1.25f, -2, 0.3f, 0x3A8E3A).g().b(-2.6f, -4.6f, -0.5f, -1.2f, -3.8f, 0.5f, 0x4AA848).b(-2.7f, -5.8f, -0.5f, -1.9f, -3.8f, 0.5f, 0x4AA848).mirror()
            .b(-0.8f, -7.4f, -0.8f, 0.8f, -6.6f, 0.8f, 0xFF7AB0).b(-0.35f, -7.6f, -0.35f, 0.35f, -7.3f, 0.35f, 0xFFE04A).b(-0.3f, -4, -1.28f, 0.3f, -3.8f, -1.2f, 0x1A3A18).eyes2(0.6f, -4.8f, -1.2f, 0.45f, 0x101810).headEnd().done());
    }
    private static Shape cat(String key, String name, int c, int d, int w, int eye) {
        return shoulder(key, name).b(-1.3f, -3.3f, -1, 1.3f, 0, 2.2f, c).b(-0.8f, -2.9f, -1.08f, 0.8f, -0.8f, -1, w).b(-1.35f, -3.35f, 0.2f, 1.35f, -1.6f, 0.7f, d).b(-1.35f, -3.35f, 1.3f, 1.35f, -1.6f, 1.8f, d).g().b(-1.2f, -0.5f, -1.6f, -0.4f, 0, -0.7f, w).mirror()
            .g().b(-0.3f, -1, 2.2f, 0.3f, -0.4f, 4, c).b(-0.3f, -3.4f, 3.5f, 0.3f, -0.4f, 4.1f, c).b(-0.32f, -4, 3.45f, 0.32f, -3.4f, 4.15f, w).rot(0, -0.7f, 2.2f, 0, 0, 0, A_TAIL)
            .head(0, -3.3f, -0.3f).b(-1.9f, -6.4f, -2, 1.9f, -3.3f, 0.9f, c).b(-0.8f, -4.5f, -2.25f, 0.8f, -3.4f, -2, w).b(-0.25f, -4.5f, -2.32f, 0.25f, -4.15f, -2.2f, 0xFF8AB0).b(-0.25f, -6.45f, -2.05f, 0.25f, -5.6f, -1.95f, d)
                .g().b(-1.9f, -7.6f, -0.6f, -0.8f, -6.4f, 0.2f, c).b(-1.65f, -7.3f, -0.68f, -1.05f, -6.5f, -0.6f, 0xFF9AC0).rot(-1.35f, -6.4f, -0.2f, 0, 0, 0, A_EAR_L).mirror().g().b(-1.3f, -6.45f, -2.05f, -0.8f, -5.9f, -1.95f, d).b(-2.7f, -4, -2.1f, -0.9f, -3.9f, -2.02f, 0xFFFFFF).mirror()
                .eyes2(0.95f, -5.1f, -2, 0.75f, eye).g().b(-1.1f, -5.35f, -2.14f, -0.8f, -4.85f, -2.1f, 0x0A0A0A).anim(A_BLINK).mirror().headEnd().done();
    }
}
