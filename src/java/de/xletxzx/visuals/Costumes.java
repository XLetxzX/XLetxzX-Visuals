package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Cosmetics > Costumes (2026-12-28): a robot, a frog and a penguin you can wear over your skin. Painted here, all own designs. */
final class Costumes {
    private Costumes() {}

    /** The parts that stick out of the head (the clothes themselves are a picture over the skin). */
    static void addAll(List<Cosmetics3D.Shape> l) {
        l.add(new Cosmetics3D.D("co_robot", "Robot", "costume").b(-0.4f, -12.5f, -0.4f, 0.4f, -8.5f, 0.4f, 0x8E98A6).glow().b(-1.1f, -14.5f, -1.1f, 1.1f, -12.4f, 1.1f, 0xFF5A5A).glowEnd()
            .g().b(4.4f, -6, -1.6f, 6, -2.6f, 1.6f, 0x7C8694).b(6, -5, -0.7f, 6.7f, -3.6f, 0.7f, 0x3CD8FF).mirror().done());
        l.add(new Cosmetics3D.D("co_frog", "Frog", "costume").g().b(1.2f, -11.4f, -4.7f, 4.6f, -8.2f, -1.2f, 0x57B04A).b(1.7f, -10.9f, -5.05f, 4.1f, -8.6f, -4.7f, 0xFFFFFF).b(2.3f, -10.5f, -5.2f, 3.5f, -9, -5, 0x14180F).mirror().done());
        l.add(new Cosmetics3D.D("co_penguin", "Penguin", "costume").b(-1.5f, -4, -6.6f, 1.5f, -2.9f, -4.4f, 0xFFB02E).b(-1.2f, -2.9f, -6, 1.2f, -2.2f, -4.4f, 0xE88A1A).done());
    }

    static String worn() { return !PremiumThings.can() ? "" : Config.get().cos.slot.getOrDefault("costume", "").replace("gen:", ""); }

    private static final Map<String, Identifier> MADE = new HashMap<>();

    /** The picture for the player model, null = nothing worn or an unknown costume. */
    static Identifier texture(String key, boolean slim) {
        if (key.isEmpty()) return null;
        String k = key + (slim ? "_s" : "_w");
        if (MADE.containsKey(k)) return MADE.get(k);
        int[] px = pixels(key, slim);
        Identifier id = null;
        if (px != null) {
            NativeImage img = new NativeImage(64, 64, false);
            for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) img.setPixel(x, y, px[y * 64 + x]);
            id = Identifier.fromNamespaceAndPath("xletxzx_visuals", "cosmetics/" + k);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "xletxzx costume", img));
        }
        MADE.put(k, id);
        return id;
    }

    private static final Map<String, int[]> PX = new HashMap<>();
    static int[] pixels(String key, boolean slim) { int[] p = PX.get(key + slim); if (p == null && (p = paint(key, slim)) != null) PX.put(key + slim, p); return p; }

    /** For the picture on the card: the same with width and height in front. */
    static int[] card(String key, boolean slim) {
        int[] o = PX.get("card" + key + slim), p = pixels(key, slim);
        if (o != null || p == null) return o;
        o = new int[2 + p.length]; o[0] = o[1] = 64; System.arraycopy(p, 0, o, 2, p.length);
        PX.put("card" + key + slim, o);
        return o;
    }

    private interface Dot { int at(int x, int y); }
    private static final int HEAD = 0, BODY = 1, ARM = 2, LEG = 3, RIGHT = 0, FRONT = 1, LEFT = 2, BACK = 3, TOP = 4, BOTTOM = 5;
    /** Both layers of the skin: {u, v} of every box; arms and legs are there twice. */
    private static final int[][] AT = {{0, 0, 32, 0}, {16, 16, 16, 32}, {40, 16, 40, 32, 32, 48, 48, 48}, {0, 16, 0, 32, 16, 48, 0, 48}};

    private static void put(int[] px, boolean slim, int part, int side, Dot d) {
        int w = part < 2 ? 8 : part == ARM && slim ? 3 : 4, h = part == HEAD ? 8 : 12, t = part == HEAD ? 8 : 4;
        int x0 = side == RIGHT ? 0 : side == FRONT || side == TOP ? t : side == BACK ? t + w + t : t + w, y0 = side >= TOP ? 0 : t, pw = side == RIGHT || side == LEFT ? t : w, ph = side >= TOP ? t : h;
        for (int k = 0; k < AT[part].length; k += 2) for (int y = 0; y < ph; y++) for (int x = 0; x < pw; x++)
            px[(AT[part][k + 1] + y0 + y) * 64 + AT[part][k] + x0 + x] = 0xFF000000 | d.at(x, y);
    }
    private static void all(int[] px, boolean slim, int part, Dot d) { for (int s = 0; s < 6; s++) put(px, slim, part, s, d); }

    private static int light(int c, float k) { return BoxPen.shade(0xFF000000 | c, k) & 0xFFFFFF; }
    /** A little life in the cloth: lighter at the top, darker at the bottom, soft spots. */
    private static int cloth(int c, int x, int y, int h) { return light(c, 1.06f - 0.16f * y / h + 0.05f * (((x * 7 + y * 13 + x * y) & 3) - 1.5f) / 1.5f); }

    private static int[] paint(String key, boolean slim) {
        int[] px = new int[64 * 64];
        switch (key) {
            case "co_frog": {
                int g = 0x57B04A, be = 0xD6EBA6;
                for (int p = HEAD; p <= LEG; p++) { int h = p == HEAD ? 8 : 12; all(px, slim, p, (x, y) -> cloth(g, x, y, h)); }
                put(px, slim, HEAD, FRONT, (x, y) -> y == 5 && x > 0 && x < 7 || y == 4 && (x == 0 || x == 7) ? 0x2C5E26 : y > 5 ? cloth(be, x, y, 8) : y == 3 && (x == 3 || x == 4) ? 0x3E8436 : (x == 1 || x == 6) && y == 4 ? 0xF59AA0 : cloth(g, x, y, 8));
                put(px, slim, BODY, FRONT, (x, y) -> x > 0 && x < 7 && y > 0 && y < 11 ? cloth(be, x, y, 12) : cloth(g, x, y, 12));
                put(px, slim, BODY, BACK, (x, y) -> (x + y * 3) % 7 == 0 ? 0x3E8436 : cloth(g, x, y, 12));
                for (int s = 0; s < 4; s++) { put(px, slim, ARM, s, (x, y) -> y > 9 ? cloth(0x9ED36A, x, y, 12) : cloth(g, x, y, 12)); put(px, slim, LEG, s, (x, y) -> y > 9 ? cloth(0x9ED36A, x, y, 12) : cloth(g, x, y, 12)); }
                return px;
            }
            case "co_penguin": {
                int n = 0x27304F, wh = 0xF4F6FA, or = 0xFFA82A, red = 0xD8323C;
                for (int p = HEAD; p <= LEG; p++) { int h = p == HEAD ? 8 : 12; all(px, slim, p, (x, y) -> cloth(n, x, y, h)); }
                put(px, slim, HEAD, FRONT, (x, y) -> y > 1 && x > 0 && x < 7 && !(y == 2 && (x == 3 || x == 4)) ? ((x == 2 || x == 5) && (y == 3 || y == 4) ? (y == 3 ? 0x3A4260 : 0x10131E) : y == 5 && (x == 1 || x == 6) ? 0xFFC4C4 : cloth(wh, x, y, 8)) : cloth(n, x, y, 8));
                put(px, slim, BODY, FRONT, (x, y) -> x > 0 && x < 7 && y > 1 ? cloth(wh, x, y, 12) : cloth(n, x, y, 12));
                for (int s = 0; s < 4; s++) {   // the scarf goes once around, its end hangs in front
                    int side = s; Dot under = side == FRONT ? (x, y) -> (x == 5 || x == 6) && y > 1 && y < 6 ? (y == 5 && x == 5 ? wh : light(red, 0.92f)) : x > 0 && x < 7 && y > 1 ? cloth(wh, x, y, 12) : cloth(n, x, y, 12) : (x, y) -> cloth(n, x, y, 12);
                    put(px, slim, BODY, side, (x, y) -> y < 2 ? light(red, y == 0 ? 1.08f : 0.85f + 0.08f * (x & 1)) : under.at(x, y));
                    put(px, slim, LEG, side, (x, y) -> y > 9 ? cloth(or, x, y, 12) : side == FRONT && y < 6 ? cloth(wh, x, y, 12) : cloth(n, x, y, 12));
                }
                put(px, slim, LEG, BOTTOM, (x, y) -> or);
                return px;
            }
            case "co_robot": {
                int m = 0xCBD2DA, dk = 0x7C8694;
                for (int p = HEAD; p <= LEG; p++) { int h = p == HEAD ? 8 : 12; all(px, slim, p, (x, y) -> y == h - 1 || y == 0 && h == 12 ? dk : cloth(m, x, y, h)); }
                put(px, slim, HEAD, FRONT, (x, y) -> y > 1 && y < 6 && x > 0 && x < 7 ? ((x == 2 || x == 5) && (y == 3 || y == 4) ? 0x4CE4FF : 0x141A26) : y == 6 && x > 1 && x < 6 ? ((x & 1) == 0 ? 0x4A5464 : 0x98A2B0) : cloth(m, x, y, 8));
                put(px, slim, BODY, FRONT, (x, y) -> x > 1 && x < 6 && y > 2 && y < 7 ? (x == 2 || x == 5 || y == 3 || y == 6 ? 0x3A4454 : 0x3CD8FF) : y == 8 && x > 1 && x < 6 ? (x == 2 ? 0xFF5A5A : x == 3 ? 0xFFD23D : x == 4 ? 0x3DDC84 : 0x5A6474) : y == 0 || y == 11 ? dk : cloth(m, x, y, 12));
                put(px, slim, BODY, BACK, (x, y) -> x > 1 && x < 6 && y > 2 && y < 9 ? ((y & 1) == 0 ? 0x4A5464 : 0x98A2B0) : cloth(m, x, y, 12));
                for (int s = 0; s < 4; s++) { put(px, slim, ARM, s, (x, y) -> y == 5 || y == 6 ? 0x4A5464 : y > 9 ? cloth(dk, x, y, 12) : cloth(m, x, y, 12)); put(px, slim, LEG, s, (x, y) -> y == 5 || y == 6 ? 0x4A5464 : y > 9 ? cloth(dk, x, y, 12) : cloth(m, x, y, 12)); }
                return px;
            }
            default: return null;
        }
    }
}