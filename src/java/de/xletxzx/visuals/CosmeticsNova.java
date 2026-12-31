package de.xletxzx.visuals;

import de.xletxzx.visuals.CosmeticsWings.Pix;

import java.util.List;

import static de.xletxzx.visuals.CosmeticsWings.light;
import static de.xletxzx.visuals.CosmeticsWings.mix;

/** Cosmetics that go with the scene skies (2026-12-28): shimmering wings, strands of light and looks for your sword. All own designs. */
final class CosmeticsNova {
    private CosmeticsNova() {}

    static void addAll(List<Cosmetics3D.Shape> l) {
        int[] rose = {0xFF9AB4, 0xFFC4CC, 0xFFE6B8, 0xD8F4DC, 0xE8C4FF, 0xFF8AB8, 0xFF9AB4};
        l.add(CosmeticsWings.build("w_prismfeather", "Prism Feather Wings",
            shimmer(CosmeticsWings.birdPix(1.15f, 45, 0xFFFFFF, 0xF4F4F4, 0xE6E6E6, 0xD2D2D2, 0xA8A8A8), 0.075f, rose), 24, 2.6f, false));
        l.add(CosmeticsWings.build("w_prismdragon", "Prism Dragon Wings",
            shimmer(CosmeticsWings.skinPix(1.1f, 0xFFFFFF, 0xD8D8D8, 0xB4B4B4, 0xFFFFFF, 0, 77), 0.06f, 0xF06A92, 0xFF9CB4, 0xFFE0A0, 0xF4FFC0, 0xD0A8F8, 0xF06A92), 26, 2.8f, false));
        l.add(strands("w_lightstrands", "Strands of Light", 0xF4F8FF, 0xAFC4F4));
        l.add(strands("w_soulstrands", "Strands of Fire", 0xFFF2C8, 0xFF8A2C));

        // looks for the sword: smooth models (KnifeMesh), colours: back, ground side, edge, grip, metal
        l.add(knife("k_shadowclaw", "Shadow Claw", KnifeMesh.claw(new KnifeMesh.Look(0x14171E, 0x4C5462, 0xF0F5FC, 0x15161B, 0x3C424E, false, false))));
        l.add(knife("k_glassclaw", "Glass Claw", KnifeMesh.claw(new KnifeMesh.Look(0x70A8D8F4, 0x90D0EEFF, 0xF4FFFFFF, 0xB07CB0D0, 0xC8BCE0F4, true, false))));
        l.add(knife("k_lavaclaw", "Lava Claw", KnifeMesh.claw(new KnifeMesh.Look(0x1C0F0D, 0xD8400C, 0xFFE89A, 0x17100E, 0x5A3222, false, true))));
        l.add(knife("k_glassblade", "Glass Blade", KnifeMesh.blade(new KnifeMesh.Look(0x70A8D8F4, 0x90D0EEFF, 0xF4FFFFFF, 0xB07CB0D0, 0xC8BCE0F4, true, false))));
        l.add(knife("k_voidblade", "Void Blade", KnifeMesh.blade(new KnifeMesh.Look(0x150A26, 0x6A22D0, 0xF0C8FF, 0x141018, 0x3A2A58, false, true))));
        l.add(knife("k_moonscythe", "Moon Scythe", KnifeMesh.scythe(new KnifeMesh.Look(0x171A22, 0x59637A, 0xF2F7FF, 0x1C1E26, 0x4A5164, false, false))));
        // knives with painted blades (user 2026-12-31)
        int black = 0x17181D, steel = 0x59606E;
        l.add(knife("k_karambit_sun", "Karambit Sunset", KnifeMesh.karambit(KnifeMesh.flow(0x7A34E8, 0xE83C9C, 0xFF7A3C, 0xFFD24A), black, steel)));
        l.add(knife("k_karambit_space", "Karambit Galaxy", KnifeMesh.karambit(KnifeMesh.smoke(3, 0.42f, 0x07060F, 0x241060, 0x6A28D8, 0x2C8CF0, 0x0A0A1C), black, steel)));
        l.add(knife("k_karambit_ruby", "Karambit Ruby", KnifeMesh.karambit(KnifeMesh.smoke(17, 0.40f, 0x2A0208, 0x8C0A20, 0xE81E3C, 0xFF6A7C), black, steel)));
        l.add(knife("k_butterfly_sun", "Butterfly Sunset", KnifeMesh.butterfly(KnifeMesh.flow(0xFFD24A, 0xFF7A3C, 0xE83C9C, 0x7A34E8), KnifeMesh.flow(0x7A34E8, 0xE83C9C, 0xFF9A4A), steel)));
        l.add(knife("k_butterfly_space", "Butterfly Galaxy", KnifeMesh.butterfly(KnifeMesh.smoke(8, 0.42f, 0x07060F, 0x241060, 0x6A28D8, 0x2C8CF0, 0x0A0A1C), KnifeMesh.smoke(21, 0.40f, 0x101018, 0x241060, 0x3C1C90), steel)));
        l.add(knife("k_butterfly_ice", "Butterfly Ice", KnifeMesh.butterfly(KnifeMesh.flow(0xE8F8FF, 0x8CD8FF, 0x3C9CF0, 0x1C50C8), KnifeMesh.flow(0x24303E, 0x4C6C8C, 0x2A3A4C), 0x8C9CB0)));
        l.add(knife("k_bayonet", "Bayonet Tiger", KnifeMesh.bayonet(KnifeMesh.stripes(0xF0AC20, 0x3A1C06), 0x1C1814, steel)));
        l.add(knife("k_combat", "Combat Knife Marble", KnifeMesh.combat(KnifeMesh.smoke(29, 0.34f, 0x1838C8, 0x2C7CF0, 0xE82A3C, 0xFFC83C, 0xE82A3C), 0x20261E, 0x3C4048)));
        l.add(knife("k_flip", "Flip Knife Emerald", KnifeMesh.flip(KnifeMesh.smoke(41, 0.42f, 0x03180E, 0x0A6A3C, 0x1CD880, 0x9CFFD0), black, steel)));
        l.add(knife("k_gut", "Gut Knife Crimson", KnifeMesh.gut(KnifeMesh.stripes(0xC81428, 0x200408), 0x1A1214, steel)));
        l.add(knife("k_hunter", "Hunting Knife Night", KnifeMesh.hunter(KnifeMesh.flow(0x10141E, 0x1C2C5C, 0x3C64C8, 0x90B8FF), black, 0x2C303A)));
        l.add(knife("k_bowie", "Bowie Knife Damascus", KnifeMesh.bowie(KnifeMesh.layers(0x4C525E, 0xB8C0CC), 0x6A3A1C, 0xB88A3C)));
        l.add(knife("k_skeleton", "Skeleton Knife Mint", KnifeMesh.skeleton(KnifeMesh.flow(0x4CF0C0, 0x3CB4E8, 0x7A5CF0), 0x3A3E48, 0x20242C)));
    }

    /** Mother-of-pearl: the brightness of the picture stays, the colour runs over it in soft waves. */
    private static Pix shimmer(Pix p, float wave, int... cols) {
        for (int j = 0; j < p.h; j++) for (int i = 0; i < p.w; i++) {
            int k = j * p.w + i, c = p.px[k];
            if (c == 0) continue;
            float x = p.cx(i), y = p.cy(j), f = x * wave + y * wave * 0.7f + 0.10f * (float) Math.sin(x * 0.7f - y * 0.9f) + 3;
            f = (f - (float) Math.floor(f)) * (cols.length - 1);
            int a = Math.min(cols.length - 2, (int) f), v = Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255));
            p.px[k] = 0xFF000000 | light(mix(cols[a], cols[a + 1], f - a), 0.42f + 0.62f * v / 255f);
        }
        return p;
    }

    /** Thin bent strands that shine, each with a small light at its end. */
    private static Cosmetics3D.Shape strands(String key, String name, int core, int soft) {
        Pix p = new Pix(0.5f, -17, 21, 19, 0.45f);
        float[][] end = {{6, -15.5f, 1.1f}, {11, -13.5f, 0.9f}, {16, -9.5f, 1.3f}, {13, -4.5f, 0.8f}, {19, -1.5f, 1.5f}, {15.5f, 3.5f, 0.9f}, {17.5f, 9, 1.2f}, {11, 9.5f, 0.8f}, {11.5f, 15.5f, 1.2f}, {5, 14.5f, 0.9f}};
        for (int n = 0; n < end.length; n++) {
            float ex = end[n][0], ey = end[n][1], bx = ex * 0.55f, by = 2 + (ey - 2) * 0.18f - (ey < 2 ? 1.5f : -1.5f), lx = 0.8f, ly = 2;
            for (int i = 1; i <= 12; i++) {   // a bow from the back to the light
                float u = i / 12f, v = 1 - u, x = v * v * 0.8f + 2 * u * v * bx + u * u * ex, y = v * v * 2 + 2 * u * v * by + u * u * ey;
                p.line(lx, ly, x, y, 0.95f - 0.4f * u, 0.9f - 0.4f * u, mix(core, soft, u * 0.8f), 0);
                lx = x; ly = y;
            }
            p.disc(ex, ey, end[n][2], soft, 1).disc(ex, ey, end[n][2] * 0.62f, core, 2);
        }
        return CosmeticsWings.build(key, name, p, 24, 2.2f, true);
    }

    private static Cosmetics3D.Shape knife(String key, String name, KnifeMesh m) {
        Cosmetics3D.Shape s = new Cosmetics3D.Shape(key, name, "weapon");
        s.mesh = m; s.glass = m.glass; s.bounds();
        return s;
    }
}
