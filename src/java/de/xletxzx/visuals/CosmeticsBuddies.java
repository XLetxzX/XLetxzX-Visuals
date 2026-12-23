package de.xletxzx.visuals;

import java.util.ArrayList;
import java.util.List;

import static de.xletxzx.visuals.Cosmetics3D.*;
import static de.xletxzx.visuals.CosmeticsWings.light;

/**
 * The third set of shoulder buddies (2026-12-23): dragons, wyverns, mini figures with your own skin, bee, capybara, raven, ghost ...
 * All own designs. The origin is the buddy's feet, it looks to -z, y goes down.
 */
final class CosmeticsBuddies {
    private CosmeticsBuddies() {}

    private static D n(String key, String name) { return new D(key, name, "shoulder"); }

    static void addAll(List<Shape> l) {
        // ---------------------------------------------------------------- dragons
        l.add(drake("s_shadowdrake", "Shadow Drake", 0x24242C, 0x3A3A46, 0x4A4A58, 0xFFFFFF, 0x9A7CFF));
        l.add(wyvern("s_nightwyvern", "Night Wyvern", 0x1C1C22, 0x3A3A44, 0x26262E, 0xE8E8F0, 0xB07CFF));
        l.add(wyvern("s_ashwyvern", "Ash Wyvern", 0x26262C, 0xE8E8EC, 0xA8A8B2, 0xFFFFFF, 0xC8D0FF));
        l.add(wyvern("s_frostwyvern", "Frost Wyvern", 0x2A6AC0, 0x8CE0F0, 0x5AB8D8, 0xE8FFFF, 0x5AD0FF));
        l.add(wyvern("s_crimsonwyvern", "Crimson Wyvern", 0x201014, 0xC02A34, 0x7A1420, 0xFF5A4A, 0xFF4A4A));
        l.add(serpent());
        // ---------------------------------------------------------------- your own skin as a little figure
        l.add(mini("s_minime", "Mini Me", 0, 0x9AE0FF));
        l.add(mini("s_minisanta", "Santa Mini Me", 1, 0xFF8A8A));
        l.add(mini("s_minireaper", "Reaper Mini Me", 2, 0xA07CFF));
        l.add(mini("s_minicupid", "Cupid Mini Me", 3, 0xFF9AD0));
        // ---------------------------------------------------------------- animals
        int by = 0xF4B81E, bb = 0x4A2A18;
        D b = n("s_bumblebee", "Bumble Bee").floaty().b(-1.9f, -4.6f, -2.2f, 1.9f, -1, 2.6f, by).b(-1.95f, -4.65f, -0.4f, 1.95f, -0.95f, 0.5f, bb).b(-1.95f, -4.65f, 1.3f, 1.95f, -0.95f, 2.1f, bb).b(-0.25f, -3, 2.6f, 0.25f, -2.5f, 3.4f, 0x2A1810);
        b.g().b(-1.96f, -3.9f, -2.26f, -0.7f, -2.4f, -1.5f, 0x20242C).b(-1.98f, -3.9f, -2.3f, -1.3f, -3.3f, -2, 0x7AE0E8).b(-1.7f, -2.1f, -2.28f, -1.1f, -1.7f, -2.2f, 0xFF9A8A).b(-1.3f, -1, -1.4f, -0.9f, -0.2f, -1, bb).b(-1.3f, -1, 0.4f, -0.9f, -0.2f, 0.8f, bb).mirror();
        b.g().b(-1, -6, -2.6f, -0.7f, -4.6f, -2.3f, bb).b(-1.2f, -6.6f, -3.2f, -0.5f, -5.9f, -2.5f, 0x2A1810).rot(-0.8f, -4.6f, -2.2f, 12, 0, -8, A_EAR_L).mirror();
        b.g().ba(0.6f, -4.9f, -0.6f, 4.4f, -4.7f, 1.6f, 0xB0E8F8FF).rot(0.6f, -4.8f, 0.4f, 0, -16, -22, A_FLUT_L).mirror(); b.s.glass = true;
        l.add(b.halo(0xFFD84A).done());

        int cp = 0xB0784A, cd = 0x7A4C2E;
        l.add(n("s_capybara", "Capybara").b(-1.7f, -3.8f, -0.8f, 1.7f, -0.9f, 3.6f, cp).b(-1.75f, -3.85f, 0.4f, 1.75f, -2.4f, 1, light(cp, 0.9f)).b(-1.75f, -3.85f, 2, 1.75f, -2.4f, 2.6f, light(cp, 0.9f)).g().b(-1.5f, -1, -0.6f, -0.6f, 0, 0.3f, cd).b(-1.5f, -1, 2.5f, -0.6f, 0, 3.4f, cd).mirror()
            .head(0, -3.4f, -0.6f).b(-1.5f, -5.6f, -3.6f, 1.5f, -2.8f, -0.4f, cp).b(-1.55f, -5.1f, -4.4f, 1.55f, -2.7f, -3, cd).b(-1, -4.9f, -4.5f, 1, -3.9f, -4.3f, 0x4A3028).b(-0.4f, -2.7f, -4.2f, 0.4f, -2.2f, -4, 0xFFFFFF)
                .g().b(-1.5f, -6.4f, -1.2f, -0.8f, -5.5f, -0.7f, cd).rot(-1.1f, -5.6f, -1, 0, 0, -8, A_EAR_L).mirror().g().b(-1.56f, -4.9f, -2.6f, -1.45f, -4.5f, -1.8f, 0x1A1210).anim(A_BLINK).mirror()
                .b(-0.8f, -7.1f, -2.6f, 0.8f, -5.6f, -1, 0xFF9A2A).b(-0.15f, -7.5f, -1.9f, 0.15f, -7, -1.6f, 0x4A7A2A).b(0.1f, -7.4f, -1.9f, 0.9f, -7.2f, -1.4f, 0x5AB040).headEnd().halo(0x8CF0B8).done());

        int fc = 0xD8D4CC, fs = 0x9A948C;
        D f = n("s_chonkcat", "Chonky Cat").b(-2.4f, -4.4f, -1.6f, 2.4f, 0, 2.2f, fc).b(-1.7f, -3.8f, -1.9f, 1.7f, -0.3f, -1.6f, 0xF4F0E8);
        for (int i = 0; i < 3; i++) f.b(-2.45f, -3.9f + i * 1.3f, -0.6f, 2.45f, -3.4f + i * 1.3f, 2.25f, fs);
        f.g().b(-1.9f, -0.9f, -2.7f, -0.7f, 0, -1.6f, fc).b(-1.6f, -0.7f, -2.8f, -1, -0.2f, -2.7f, 0xFF9AB4).b(-2.9f, -3.6f, -1.9f, -2.1f, -1.8f, -1, fc).mirror();
        f.g().b(-0.4f, -0.9f, 2.2f, 0.4f, -0.1f, 4.6f, fc).b(-0.42f, -0.95f, 3, 0.42f, -0.05f, 3.5f, fs).b(-0.42f, -0.95f, 4, 0.42f, -0.05f, 4.65f, fs).rot(0, -0.5f, 2.2f, 0, 0, 0, A_TAIL);
        f.head(0, -4.4f, -0.2f).b(-2.1f, -7.5f, -2, 2.1f, -4.3f, 1.2f, fc).b(-0.3f, -7.55f, -2.05f, 0.3f, -6.6f, 0, fs).b(-0.7f, -5.4f, -2.3f, 0.7f, -4.5f, -2, 0xFFFFFF).b(-0.25f, -5.5f, -2.36f, 0.25f, -5.15f, -2.2f, 0xFF8AA8)
            .g().b(-2.1f, -8.6f, -0.6f, -1, -7.4f, 0.2f, 0x3A3632).b(-1.8f, -8.3f, -0.7f, -1.3f, -7.5f, -0.6f, 0xFF9AB4).rot(-1.5f, -7.5f, -0.2f, 0, 0, -6, A_EAR_L).mirror().g().b(-3, -5.3f, -1.9f, -1.7f, -5.1f, -1.8f, 0xFFFFFF).b(-2.15f, -6.4f, -1.4f, -1.9f, -6, 0.6f, fs).b(-1.9f, -6.9f, -2.12f, -0.35f, -5.7f, -2, 0x24222A).b(-1.6f, -6.6f, -2.16f, -0.7f, -6, -2.1f, 0xFFFFFF).mirror()
            .g().b(-1.2f, -6.5f, -2.2f, -0.8f, -6, -2.14f, 0x101014).anim(A_BLINK).mirror().b(-0.4f, -6.5f, -2.1f, 0.4f, -6.2f, -2, 0x24222A).headEnd();
        l.add(f.halo(0xD8E4FF).done());

        int cy = 0xF4E07A, cg = 0xC8C4B4;
        l.add(n("s_cockatiel", "Cool Cockatiel").b(-1.3f, -3.6f, -1.1f, 1.3f, -0.8f, 1.8f, cg).b(-0.9f, -3.3f, -1.2f, 0.9f, -1.2f, -1.1f, 0xE8E4D0).b(-0.6f, -1.8f, 1.8f, 0.6f, -1, 4, 0xA8A498).g().b(-0.9f, -0.8f, -0.5f, -0.4f, 0, 0, 0x5A4A48).b(-1, -0.2f, -1.1f, -0.3f, 0, 0, 0x5A4A48).mirror()
            .g().b(1.3f, -3.4f, -0.7f, 1.7f, -1.2f, 2.4f, 0xE8E4D8).b(1.35f, -2, 0.4f, 1.75f, -1.1f, 2.8f, 0x9A9688).rot(1.3f, -3.3f, 0, 0, 0, -4, A_WING_L).mirror()
            .head(0, -3.4f, -0.4f).b(-1.4f, -6.2f, -1.8f, 1.4f, -3.4f, 0.8f, cy).b(-0.4f, -5.1f, -2.7f, 0.4f, -4, -1.8f, 0x5A5458).b(-0.3f, -4.2f, -2.6f, 0.3f, -3.7f, -2, 0x4A4448).g().b(-1.45f, -4.8f, -1.2f, -1.3f, -3.9f, -0.3f, 0xFF7A3A).b(-1.5f, -5.6f, -2, -0.3f, -4.8f, -1.8f, 0x14141A).b(-1.52f, -5.5f, -2, -1.35f, -5.3f, 0, 0x14141A).mirror().b(-0.4f, -5.5f, -2, 0.4f, -5.3f, -1.8f, 0x14141A)
                .g().b(-0.25f, -7.6f, -0.9f, 0.25f, -6.1f, -0.3f, cy).b(-0.25f, -8.2f, -0.2f, 0.25f, -6.1f, 0.4f, light(cy, 1.1f)).rot(0, -6.2f, -0.3f, -18, 0, 0, A_NODDY).headEnd().halo(0xFFF09A).done());

        // cursed duo: a green kid with a chicken on the head
        int zg = 0x6A9A4A, zt = 0x2AA8A8;
        l.add(n("s_cursedduo", "Cursed Duo").b(-1, -2.6f, -0.6f, 1, -1, 0.7f, zt).g().b(-1, -1.1f, -0.6f, -0.05f, 0, 0.6f, 0x3A4A9A).mirror().g().b(0.9f, -2.5f, -2.4f, 1.7f, -1.7f, 0.2f, zg).b(0.88f, -2.55f, -0.8f, 1.72f, -1.65f, 0.3f, zt).rot(1.2f, -2.1f, 0, 0, 0, 0, A_ARM_L).mirror()
            .head(0, -2.6f, 0).b(-1.6f, -5.4f, -1.5f, 1.6f, -2.5f, 1.5f, zg).b(-1.7f, -5.8f, -1.6f, 1.7f, -5, 1.6f, 0x2A3A20).b(-0.5f, -3.4f, -1.56f, 0.5f, -3.1f, -1.5f, 0x2A4020).eyes2(0.75f, -4.2f, -1.5f, 0.55f, 0x141814)
                .b(-1, -8, -0.9f, 1, -6.2f, 1.5f, 0xF4F4F0).g().b(-0.7f, -6.3f, -0.1f, -0.4f, -5.7f, 0.2f, 0xF0A020).mirror().g().b(1, -7.8f, -0.5f, 1.3f, -6.6f, 1.2f, 0xE0E0DC).rot(1, -7.7f, 0, 0, 0, -6, A_WING_L).mirror()
                .b(-0.7f, -9.8f, -1.6f, 0.7f, -7.6f, -0.4f, 0xFFFFFF).b(-0.6f, -9.1f, -2.3f, 0.6f, -8.5f, -1.6f, 0xF0A020).b(-0.3f, -8.5f, -2, 0.3f, -7.9f, -1.6f, 0xD02A2A).eyes2(0.5f, -9.3f, -1.6f, 0.35f, 0x101010).headEnd().halo(0xFF8A7A).done());

        l.add(bunny("s_chocobunny", "Choco Bunny", 0xD8C0A8, 0x7A5238, 0xF4E8DC, false, 0xD0A8FF));
        l.add(bunny("s_bowbunny", "Bow Bunny", 0xFFFFFF, 0xF4B4D8, 0xFFFFFF, true, 0xFF9AD8));

        // winged cat with red eyes
        int vk = 0x1A181C;
        D v = n("s_vampcat", "Vampire Cat").b(-1.2f, -3.6f, -0.9f, 1.2f, 0, 2, vk).g().b(-1.1f, -2, -1.7f, -0.4f, 0, -0.8f, 0x242026).b(-1.15f, -0.3f, -1.95f, -0.35f, 0, -1.6f, 0xE8E8F0).mirror().g().b(-0.3f, -1, 2, 0.3f, -0.4f, 3.8f, vk).b(-0.3f, -3.6f, 3.4f, 0.3f, -0.4f, 4, vk).rot(0, -0.7f, 2, 0, 0, 0, A_TAIL);
        wing(v, -3, 0.9f, 3.8f, 2.8f, 0x2A0C14, 0x7A1424, A_BEAT_L);
        l.add(v.head(0, -3.5f, -0.3f).b(-1.8f, -6.4f, -2, 1.8f, -3.3f, 0.9f, vk).b(-0.8f, -4.5f, -2.3f, 0.8f, -3.5f, -2, 0x2C282E).b(-0.25f, -4.6f, -2.36f, 0.25f, -4.25f, -2.2f, 0xC05A6A).g().b(-1.8f, -8, -0.6f, -0.7f, -6.3f, 0.2f, vk).b(-1.5f, -7.5f, -0.7f, -1, -6.4f, -0.6f, 0x7A1424).rot(-1.3f, -6.4f, -0.2f, 0, 0, -6, A_EAR_L).mirror()
            .g().b(-0.6f, -3.5f, -2.25f, -0.35f, -2.9f, -2.05f, 0xFFFFFF).b(-3, -4.2f, -2.1f, -1, -4.1f, -2, 0x8A8690).mirror().glow().eyes2(0.95f, -5.2f, -2, 0.75f, 0xFF2A2A).glowEnd().headEnd().halo(0xFF4A5A).done());

        // raven that carries a clock
        l.add(raven("s_clockraven", "Clock Raven", true, 0x3AF07A, 0x7A8CFF));
        l.add(raven("s_littleraven", "Little Raven", false, 0xFFFFFF, 0x6AC8E8));

        int ow = 0xF0F2F4, og = 0xB8BEC6;
        D o = n("s_snowowl", "Snow Owl").floaty().b(-1.4f, -4.4f, -1, 1.4f, -0.6f, 1.2f, ow);
        for (int i = 0; i < 6; i++) o.b(-1.3f + (i % 2) * 1.3f, -4 + i * 0.55f, -1.05f, -0.1f + (i % 2) * 1.3f, -3.5f + i * 0.55f, -1, og);
        o.g().b(-1.1f, -0.7f, -0.8f, -0.4f, 0, 0, og).mirror().b(-0.8f, -1, 1.2f, 0.8f, -0.3f, 2.4f, og);
        wing(o, -3.9f, 0, 4.4f, 2.7f, 0xD0D4DA, 0xE8ECF0, A_BEAT_L);
        l.add(o.head(0, -4.4f, 0).b(-1.4f, -7.2f, -1.4f, 1.4f, -4.4f, 1.2f, ow).b(-0.3f, -5.8f, -1.9f, 0.3f, -5.2f, -1.4f, 0x3A3A40).g().b(-1.3f, -6.7f, -1.46f, -0.3f, -5.6f, -1.4f, 0xFFFFFF).mirror().eyes2(0.75f, -6.1f, -1.46f, 0.6f, 0x14141A).headEnd().halo(0xBFE0FF).done());

        // cat with a heart
        int lc = 0xE8ECF0, lg = 0xB8C4CC;
        D c = n("s_lovecat", "Love Cat").b(-1.3f, -3.3f, -1, 1.3f, 0, 2.2f, lc).b(-1.35f, -3.35f, 0.3f, 1.35f, -1.8f, 0.8f, lg).b(-1.35f, -3.35f, 1.4f, 1.35f, -1.8f, 1.9f, lg).b(-1.4f, -3.6f, -1.1f, 1.4f, -3.1f, 1, 0xD02A44).g().b(-1.2f, -0.6f, -1.6f, -0.4f, 0, -0.7f, 0xFFFFFF).mirror()
            .g().b(-0.3f, -3.4f, 2.1f, 0.3f, -2.8f, 4.4f, lg).rot(0, -3, 2.1f, 14, 0, 0, A_TAIL);
        c.g().glow().b(0.2f, -2.6f, -2.2f, 1, -1.6f, -1.7f, 0xF03A54).b(1.2f, -2.6f, -2.2f, 2, -1.6f, -1.7f, 0xF03A54).b(0.4f, -2.2f, -2.2f, 1.8f, -1.2f, -1.7f, 0xF03A54).b(0.8f, -1.3f, -2.2f, 1.4f, -0.7f, -1.7f, 0xF03A54).glowEnd().rot(1.1f, -2.9f, -1.9f, 0, 0, 0, A_SWING);
        l.add(c.head(0, -3.3f, -0.3f).b(-1.9f, -6.4f, -2, 1.9f, -3.3f, 0.9f, lc).b(-0.6f, -6.45f, -2.05f, 0.6f, -5.8f, 0, lg).b(-0.3f, -4.5f, -2.2f, 0.3f, -4.1f, -2, 0xF07A5A).g().b(-1.9f, -7.6f, -0.6f, -0.8f, -6.4f, 0.2f, lg).b(-1.65f, -7.3f, -0.7f, -1.05f, -6.5f, -0.6f, 0xFF9AB4).rot(-1.35f, -6.4f, -0.2f, 0, 0, 0, A_EAR_L).mirror()
            .g().b(-1.4f, -5.4f, -2.08f, -1.05f, -4.9f, -2, 0x202430).b(-1.1f, -5.7f, -2.08f, -0.75f, -5.3f, -2, 0x202430).b(-0.8f, -5.4f, -2.08f, -0.45f, -4.9f, -2, 0x202430).b(-1.7f, -4.7f, -2.06f, -1.1f, -4.3f, -2, 0xFFA8B8).mirror().headEnd().halo(0xFF7A9A).done());

        // a little black hole that looks at you
        D h = n("s_blackhole", "Tiny Black Hole").floaty().b(-1.7f, -4.6f, -1.7f, 1.7f, -1.8f, 1.7f, 0x08080C).b(-1.2f, -5.1f, -1.2f, 1.2f, -1.3f, 1.2f, 0x08080C).b(-2, -4, -1.2f, 2, -2.4f, 1.2f, 0x08080C).b(-1.2f, -4, -2, 1.2f, -2.4f, 2, 0x08080C);
        h.glow().g().b(-1.2f, -3.8f, -2.1f, -0.4f, -3.2f, -2, 0xFFF4C8).anim(A_BLINK).mirror();
        for (int ring = 0; ring < 3; ring++) h.circle(2.9f + ring * 0.75f, -3 + (ring - 1) * 0.08f, 14 + ring * 4, 0.85f - ring * 0.16f, new int[]{0xFFFFF8E0, 0xFFFFD878, 0xFFE89A40}[ring], ring == 1 ? A_SPIN_REV : A_SPIN);
        l.add(h.glowEnd().halo(0xFFD07A).done());

        // demon lord
        int dk = 0x1C1A20, dg = 0x3A3640;
        D q = n("s_demonlord", "Demon Lord").b(-1.4f, -4.8f, -0.8f, 1.4f, -1.4f, 0.8f, dk).b(-0.7f, -4.4f, -0.9f, 0.7f, -1.6f, -0.8f, dg).g().b(-1.2f, -1.5f, -0.6f, -0.3f, 0, 0.6f, dk).mirror().g().b(1.4f, -5, -0.8f, 2.6f, -4, 0.8f, dg).b(1.5f, -4.1f, -0.5f, 2.3f, -1.8f, 0.5f, dk).b(1.55f, -1.9f, -0.6f, 2.25f, -1.3f, 0.5f, 0xA8A8B8).rot(1.6f, -4.6f, 0, 0, 0, -8, A_ARM_L).mirror();
        q.g(); for (int i = 0; i < 5; i++) q.b(-2 + i * 0.8f, -4.8f, 0.9f, -1.2f + i * 0.8f, -0.9f + (i % 2) * 0.6f, 1.2f, i % 2 == 0 ? 0x141218 : 0x201E26); q.rot(0, -4.8f, 0.9f, 10, 0, 0, A_NODDY);
        wing(q, -4.6f, 1.2f, 4.2f, 3.4f, 0x2A2830, 0x141218, A_BEAT_L);
        l.add(q.head(0, -4.8f, 0).b(-1.2f, -7.4f, -1.2f, 1.2f, -4.8f, 1.1f, dk).b(-0.8f, -5.6f, -1.4f, 0.8f, -4.9f, -1.2f, dg).g().b(-2.4f, -7.6f, -0.4f, -1.1f, -6.9f, 0.3f, dg).b(-2.7f, -9, -0.4f, -2, -7.2f, 0.3f, 0x5A5664).b(-2.3f, -9.7f, -0.3f, -1.8f, -8.8f, 0.2f, 0x8A8694).mirror().glow().eyes2(0.6f, -6.3f, -1.2f, 0.5f, 0xB05AFF).glowEnd().headEnd().halo(0xA05AFF).done());

        int sw = 0xF8F0E4, sf = 0xF0C8A8;
        D s = n("s_littlesheep", "Little Sheep").b(-1.8f, -4, -0.9f, 1.8f, -0.9f, 2.8f, sw).b(-1.5f, -4.4f, -0.5f, 1.5f, -0.7f, 2.4f, 0xFFF8EE).b(-2.1f, -3.6f, -0.4f, 2.1f, -1.4f, 2.3f, 0xFFF8EE).g().b(-1.4f, -1, -0.7f, -0.6f, 0, 0.1f, 0xC88A60).b(-1.4f, -1, 1.7f, -0.6f, 0, 2.5f, 0xC88A60).mirror().b(-1.5f, -3.8f, -1.1f, 1.5f, -3.2f, -0.7f, 0xD05A5A).g().b(-0.5f, -3.4f, 2.8f, 0.5f, -2.2f, 3.6f, sw).rot(0, -2.8f, 2.8f, 0, 0, 0, A_TAIL);
        l.add(s.head(0, -3.6f, -0.7f).b(-1.5f, -6.2f, -2.8f, 1.5f, -3.4f, -0.4f, sf).b(-1.7f, -6.9f, -2.5f, 1.7f, -5.7f, 0, sw).b(-1.1f, -7.3f, -2, 1.1f, -6.6f, -0.4f, 0xFFF8EE).b(-0.3f, -4.6f, -2.95f, 0.3f, -4.2f, -2.8f, 0xF07A8A).g().b(-2.9f, -5.7f, -1.7f, -1.5f, -4.9f, -1.1f, sf).b(-2.7f, -5.5f, -1.75f, -1.7f, -5.1f, -1.7f, 0xFF9AA8).rot(-1.5f, -5.3f, -1.4f, 0, 0, -16, A_EAR_L).mirror()
            .g().b(-1.3f, -5.2f, -2.86f, -0.5f, -4.95f, -2.8f, 0x3A2A28).b(-1.4f, -5, -2.86f, -1.15f, -4.75f, -2.8f, 0x3A2A28).b(-0.65f, -5, -2.86f, -0.4f, -4.75f, -2.8f, 0x3A2A28).b(-1.4f, -4.5f, -2.85f, -0.8f, -4.1f, -2.8f, 0xFFA8A8).mirror().headEnd().halo(0xFFF0D8).done());

        // black and white butterfly
        D m = n("s_inkbutterfly", "Ink Butterfly").floaty().b(-0.35f, -3.9f, -1.6f, 0.35f, -3.2f, 1.6f, 0x1A1A20).b(-0.45f, -4.1f, -2.3f, 0.45f, -3.1f, -1.5f, 0x26262E).g().b(-0.35f, -5.4f, -2.5f, -0.2f, -4, -2.3f, 0x1A1A20).b(-0.5f, -5.7f, -2.6f, -0.1f, -5.3f, -2.2f, 0xFFFFFF).rot(-0.3f, -4, -2.3f, 16, 0, -14, A_EAR_L).mirror();
        m.g(); float[][] bf = {{0.3f, 1.4f, -1.4f, 1.4f}, {1.4f, 2.6f, -2.2f, 1.7f}, {2.6f, 3.8f, -2.9f, 1.3f}, {3.8f, 4.8f, -3, -0.4f}};
        for (float[] r : bf) { m.b(r[0], -3.75f, r[2], r[1], -3.55f, r[3], 0x16161C); for (float z = r[2] + 0.4f; z < r[3] - 0.5f; z += 0.95f) m.b(r[0] + 0.2f, -3.8f, z, r[1] - 0.2f, -3.5f, z + 0.5f, 0xF4F4F8); }
        l.add(m.rot(0.2f, -3.6f, 0, 0, 0, -24, A_BEAT2_L).mirror().halo(0xE0E4FF).done());

        // ghost with a lantern
        D g = n("s_lanternghost", "Lantern Ghost").floaty().head(0, -3.4f, 0).b(-1.8f, -6.6f, -1.6f, 1.8f, -2.4f, 1.6f, 0xFFFFFF).b(-1.5f, -7, -1.3f, 1.5f, -6.6f, 1.3f, 0xF4F6FA);
        for (int i = 0; i < 4; i++) g.b(-1.8f + i * 0.9f, -2.4f, -1.6f, -0.9f + i * 0.9f, -1.8f + (i % 2) * 0.6f, 1.6f, i % 2 == 0 ? 0xFFFFFF : 0xE8ECF4);
        g.g().b(-2.9f, -4.6f, -0.5f, -1.8f, -3.7f, 0.4f, 0xFFFFFF).rot(-1.8f, -4.2f, 0, 0, 0, -18, A_WING_L).mirror().g().b(-1.2f, -5.5f, -1.68f, -0.4f, -4.5f, -1.6f, 0x14141A).anim(A_BLINK).mirror().b(-0.3f, -4.1f, -1.68f, 0.3f, -3.6f, -1.6f, 0x14141A).headEnd();
        g.g().b(-2.7f, -3.8f, -0.9f, -2.5f, -2.2f, -0.7f, 0x6A5A8A).b(-3.1f, -2.4f, -1.3f, -2.1f, -2.1f, -0.3f, 0x4A3A6A).b(-3.1f, -0.9f, -1.3f, -2.1f, -0.6f, -0.3f, 0x4A3A6A).glow().b(-3, -2.1f, -1.2f, -2.2f, -0.9f, -0.4f, 0xC88CFF).glowEnd().rot(-2.6f, -3.8f, -0.8f, 0, 0, 0, A_SWING);
        l.add(g.halo(0xC8A0FF).done());

        // polar bear with a pullover
        int pw = 0xF0F4F8, pu = 0xD07A3A;
        l.add(n("s_cozybear", "Cozy Polar Bear").b(-1.6f, -4, -1, 1.6f, -0.9f, 1.4f, pu).b(-1.65f, -3.2f, -1.05f, 1.65f, -2.8f, 1.45f, 0xE8A05A).b(-1.65f, -2.2f, -1.05f, 1.65f, -1.8f, 1.45f, 0xE8A05A).b(-1.7f, -1.3f, -1.1f, 1.7f, -0.8f, 1.5f, 0xB8622A).g().b(-1.4f, -0.9f, -0.8f, -0.3f, 0, 0.7f, pw).b(-1.4f, -0.4f, -1.2f, -0.3f, 0, -0.8f, pw).mirror()
            .g().b(1.6f, -3.8f, -0.6f, 2.5f, -1.9f, 0.5f, pu).b(1.65f, -2, -0.55f, 2.45f, -1.3f, 0.45f, pw).rot(1.6f, -3.6f, 0, 0, 0, -16, A_ARM_L).mirror().b(-0.3f, -1.6f, 1.4f, 0.3f, -1, 2, pw)
            .head(0, -4, 0).b(-1.9f, -7, -1.8f, 1.9f, -3.9f, 1.3f, pw).b(-0.8f, -5.3f, -2.5f, 0.8f, -4.1f, -1.8f, 0xFFFFFF).b(-0.35f, -5.35f, -2.6f, 0.35f, -4.85f, -2.4f, 0x1A1E28).g().b(-2.1f, -7.9f, -0.7f, -1, -6.8f, 0.1f, pw).b(-1.8f, -7.6f, -0.8f, -1.3f, -7, -0.7f, 0x4A5260).rot(-1.5f, -6.9f, -0.3f, 0, 0, -4, A_EAR_L).mirror().g().b(-1.75f, -5, -1.86f, -1.1f, -4.6f, -1.8f, 0xFFA8B8).mirror().eyes2(1, -5.7f, -1.8f, 0.55f, 0x1A1E28).headEnd().halo(0xD8E8FF).done());

        // little death with a scythe
        int kk = 0x16161A;
        D r = n("s_littledeath", "Little Death").floaty().b(-1.4f, -4.6f, -0.9f, 1.4f, -1.4f, 1, kk);
        for (int i = 0; i < 5; i++) r.b(-1.6f + i * 0.64f, -1.6f, -1, -0.96f + i * 0.64f, -0.6f + (i % 2) * 0.7f, 1.1f, i % 2 == 0 ? 0x202026 : 0x0E0E12);
        r.g().b(1.3f, -4.4f, -0.6f, 2.2f, -2.4f, 0.6f, 0x202026).b(1.5f, -2.5f, -0.4f, 2, -2, 0.3f, 0xE8E4D8).rot(1.5f, -4.2f, 0, -24, 0, -10, A_ARM_L).mirror();
        r.g().b(-2.1f, -8, -1.7f, -1.8f, 0, -1.4f, 0x5A3A28).b(-2, -8.2f, -1.65f, 0.4f, -7.6f, -1.45f, 0xC8D0DC).b(0.2f, -7.9f, -1.65f, 1.2f, -7.2f, -1.45f, 0xE8F0F8).b(1, -7.5f, -1.65f, 1.7f, -6.6f, -1.45f, 0xFFFFFF).rot(-2, -2.4f, -1.5f, 0, 0, -6, A_SWAY);
        wing(r, -4.3f, 1, 4, 3.2f, 0x26262C, 0x121216, A_BEAT_L);
        l.add(r.head(0, -4.6f, 0).b(-1.5f, -7.6f, -1.2f, 1.5f, -4.5f, 1.4f, kk).b(-1.6f, -7.7f, -1.5f, 1.6f, -6.9f, -0.8f, 0x202026).b(-1, -6.9f, -1.3f, 1, -4.9f, -1.2f, 0xD8D4C8).b(-0.6f, -5.3f, -1.36f, 0.6f, -5, -1.3f, 0x2A2830).glow().eyes2(0.5f, -6.1f, -1.32f, 0.5f, 0x8CE8FF).glowEnd().headEnd().halo(0x9AB8FF).done());
    }

    // ================================================================ builders
    /** A pair of wings with steps at the lower edge: h = how deep, len = how long. */
    private static void wing(D d, float y, float z, float len, float h, int bone, int skin, int anim) {
        int n = 6; float x0 = 0.9f, w = len / n;
        d.g().b(x0, y - 0.25f, z, x0 + len, y + 0.25f, z + 0.5f, bone).b(x0 + len, y - 0.8f, z + 0.1f, x0 + len + 0.35f, y + 0.4f, z + 0.4f, light(bone, 1.4f));
        for (int i = 0; i < n; i++) d.b(x0 + w * i, y + 0.2f, z + 0.15f, x0 + w * (i + 1), y + h * (1 - 0.42f * i / n) * (i % 2 == 0 ? 1 : 0.76f), z + 0.35f, i % 2 == 0 ? skin : light(skin, 1.22f));
        d.rot(x0, y, z + 0.2f, 0, -20, -10, anim).mirror();
    }

    private static Shape drake(String key, String name, int c, int belly, int spike, int eye, int halo) {
        D d = n(key, name).b(-1.3f, -3.3f, -1, 1.3f, -0.9f, 2.6f, c).b(-0.9f, -1, -0.8f, 0.9f, -0.75f, 2.4f, belly);
        for (int i = 0; i < 4; i++) d.b(-0.25f, -4.1f, -0.7f + i * 0.9f, 0.25f, -3.2f, -0.1f + i * 0.9f, spike);
        d.g().b(-1.6f, -1.5f, -1, -0.7f, 0, 0, c).b(-1.6f, -0.3f, -1.4f, -0.7f, 0, -0.9f, spike).b(-1.6f, -1.5f, 1.6f, -0.7f, 0, 2.6f, c).b(-1.6f, -0.3f, 1.2f, -0.7f, 0, 1.7f, spike).mirror();
        d.g().b(-0.7f, -2.8f, 2.6f, 0.7f, -1.6f, 4.4f, c).b(-0.5f, -3.4f, 4.2f, 0.5f, -2.3f, 6, c).b(-0.2f, -3.9f, 3.4f, 0.2f, -2.8f, 3.9f, spike).b(-1.1f, -5, 5.6f, -0.6f, -2.9f, 6.2f, spike).b(0.6f, -5, 5.6f, 1.1f, -2.9f, 6.2f, spike).b(-0.25f, -5.4f, 5.8f, 0.25f, -2.9f, 6.4f, spike).rot(0, -2.2f, 2.6f, 0, 0, 0, A_TAIL);
        d.g().b(1.1f, -3.6f, -0.2f, 3.2f, -3.3f, 1.4f, belly).b(2.8f, -3.7f, 0.2f, 3.8f, -3.35f, 2, spike).rot(1.1f, -3.4f, 0.4f, 0, -20, -26, A_WING_L).mirror();
        return d.head(0, -3, -0.8f).b(-1.5f, -5.6f, -3.4f, 1.5f, -2.8f, -0.7f, c).b(-1.1f, -4.3f, -4.5f, 1.1f, -2.9f, -3.4f, belly).g().b(-0.8f, -4.45f, -4.4f, -0.4f, -4.2f, -4, c).b(-1.6f, -7.3f, -1.2f, -1, -5.4f, -0.6f, spike).b(-2, -5.6f, -1.3f, -1.4f, -4.4f, -0.4f, spike).rot(-1.2f, -5.4f, -1, -14, 0, -6, 0).mirror()
            .glow().eyes2(1, -4.7f, -3.4f, 0.8f, eye).glowEnd().g().b(-0.95f, -4.9f, -3.55f, -0.65f, -4.4f, -3.5f, 0x101014).anim(A_BLINK).mirror().headEnd().halo(halo).done();
    }

    /** Flies upright over the shoulder: big beating wings, hanging tail. */
    private static Shape wyvern(String key, String name, int c, int belly, int wing, int eye, int halo) {
        D d = n(key, name).floaty().b(-1, -5.2f, -0.8f, 1, -2.4f, 0.8f, c).b(-0.7f, -5, -0.9f, 0.7f, -2.6f, -0.8f, belly);
        d.g().b(-1.3f, -2.8f, -0.6f, -0.5f, -1.3f, 0.4f, c).b(-1.3f, -1.4f, -1.1f, -0.5f, -1, 0.2f, belly).b(-1.5f, -4.6f, -1.6f, -1, -4, -0.4f, c).b(-1.5f, -4.6f, -1.9f, -1, -4.1f, -1.6f, 0xD8D8E0).mirror();
        d.g().b(-0.6f, -2.6f, 0, 0.6f, -0.9f, 0.9f, c).b(-0.45f, -1, 0.2f, 0.45f, 0.6f, 0.9f, belly).b(-0.3f, 0.5f, 0.3f, 0.3f, 2, 0.8f, c).b(-0.6f, 1.8f, 0.35f, 0.6f, 2.7f, 0.75f, wing).rot(0, -2.6f, 0.4f, 16, 0, 0, A_SWING);
        wing(d, -4.8f, 0.5f, 5, 3.6f, c, wing, A_BEAT_L);
        for (int i = 0; i < 3; i++) d.b(-0.2f, -5 + i * 0.9f, 0.8f, 0.2f, -4.4f + i * 0.9f, 1.3f, wing);
        return d.head(0, -5.2f, 0).b(-0.7f, -6.2f, -0.6f, 0.7f, -5, 0.5f, c).b(-1.1f, -8, -1.6f, 1.1f, -6, 0.6f, c).b(-0.8f, -7.1f, -2.8f, 0.8f, -6.1f, -1.6f, belly).g().b(-1.3f, -9.5f, -0.2f, -0.7f, -7.8f, 0.4f, belly).b(-1.9f, -7.8f, 0, -1.1f, -6.8f, 0.5f, wing).rot(-0.9f, -7.8f, 0.1f, -18, 0, -10, 0).mirror()
            .glow().eyes2(0.75f, -7.3f, -1.6f, 0.5f, eye).glowEnd().headEnd().halo(halo).done();
    }

    /** Long dragon without wings: its body runs in waves through the air. */
    private static Shape serpent() {
        int c = 0x1E4A7A, m = 0x3AC8B8, b = 0x8CE8F0;
        D d = n("s_skyserpent", "Sky Serpent").floaty().g();
        for (int i = 0; i < 12; i++) {
            float z = -1.4f + i * 0.85f, r = 1.05f - Math.max(0, i - 5) * 0.12f;
            d.b(-r, -3.4f - r, z, r, -3.4f + r, z + 0.95f, i % 2 == 0 ? c : light(c, 1.25f)).b(-r * 0.7f, -3.5f + r, z, r * 0.7f, -3.3f + r, z + 0.95f, b).b(-0.2f, -4.2f - r, z + 0.1f, 0.2f, -3.4f - r, z + 0.65f, m);
            if (i == 1 || i == 6) d.b(-r - 0.3f, -3, z, -r + 0.3f, -1.5f, z + 0.6f, c).b(r - 0.3f, -3, z, r + 0.3f, -1.5f, z + 0.6f, c);
        }
        d.b(-0.8f, -4.4f, 8.6f, 0.8f, -2.4f, 9.4f, m).b(-0.3f, -4.9f, 9.2f, 0.3f, -2, 10.2f, m).anim(A_SNAKE);
        d.g().b(-1.2f, -5, -3.4f, 1.2f, -2.4f, -1.3f, c).b(-0.9f, -4, -5.2f, 0.9f, -2.6f, -3.4f, light(c, 1.2f)).b(-0.7f, -2.7f, -4.9f, 0.7f, -2.3f, -3, b).anim(A_SNAKE);
        d.g().b(-1.1f, -6.4f, -2, -0.7f, -4.9f, -1.6f, b).b(-1.1f, -6.9f, -1.6f, -0.7f, -6, -0.6f, b).b(-1.7f, -4.4f, -2.2f, -1.2f, -2.6f, -1.2f, m).b(-0.9f, -3.6f, -5.4f, -0.7f, -3.4f, -5.2f, b).b(-1.5f, -3.5f, -5.2f, -0.9f, -3.3f, -5, b).b(-2.4f, -3.6f, -5, -1.4f, -3.4f, -4.8f, b).anim(A_SNAKE).mirror();
        d.glow().g().b(-1.26f, -4.4f, -3.3f, -0.6f, -3.9f, -2.7f, 0xE8FFFF).anim(A_SNAKE).mirror().glowEnd();
        return d.halo(0x5AE0FF).done();
    }

    private static Shape raven(String key, String name, boolean clock, int eye, int halo) {
        int c = 0x22242E, k = 0x16171E;
        D d = n(key, name).floaty().b(-1.2f, -4.6f, -1, 1.2f, -2, 1.8f, c).b(-0.9f, -4.3f, -1.15f, 0.9f, -2.4f, -1, k).b(-0.8f, -3.4f, 1.8f, 0.8f, -2.7f, 4, k).b(-1.1f, -3.3f, 3, 1.1f, -2.9f, 4.4f, c).g().b(-0.8f, -2.1f, -0.3f, -0.5f, -1.2f, 0, 0x5A5A66).b(-0.9f, -1.3f, -0.8f, -0.4f, -1.1f, 0.2f, 0x5A5A66).mirror();
        wing(d, -4.2f, 0, 4.6f, 2.2f, k, c, A_BEAT_L);
        if (clock) d.g().b(-0.12f, -1.3f, -0.5f, 0.12f, 0.6f, -0.3f, 0xE8B848).b(-1, 0.6f, -0.65f, 1, 2.6f, -0.15f, 0xD8A030).b(-1.2f, 0.9f, -0.6f, 1.2f, 2.3f, -0.2f, 0xD8A030).glow().b(-0.75f, 0.85f, -0.72f, 0.75f, 2.35f, -0.65f, 0xFFF8E0).glowEnd().b(-0.08f, 1, -0.78f, 0.08f, 1.65f, -0.72f, 0x201810).b(-0.05f, 1.5f, -0.78f, 0.5f, 1.65f, -0.72f, 0x201810).rot(0, -1.3f, -0.4f, 0, 0, 0, A_SWING);
        return d.head(0, -4.2f, -0.6f).b(-1.1f, -6.6f, -2, 1.1f, -4.2f, 0.4f, c).b(-0.45f, -5.6f, -3.6f, 0.45f, -4.9f, -2, 0x3A3C48).b(-0.35f, -5, -4, 0.35f, -4.6f, -3.2f, 0x2A2C36).glow().eyes2(0.75f, -5.8f, -2, 0.45f, eye).glowEnd().headEnd().halo(halo).done();
    }

    private static Shape bunny(String key, String name, int c, int shirt, int in, boolean bow, int halo) {
        D d = n(key, name).b(-1.2f, -2.9f, -0.8f, 1.2f, -0.8f, 1.2f, shirt).b(-0.7f, -2.6f, -0.9f, 0.7f, -1, -0.8f, in).g().b(-1.2f, -0.9f, -1.3f, -0.2f, 0, 0.9f, c).mirror().g().b(1.1f, -2.7f, -0.8f, 1.8f, -1.3f, 0.2f, c).rot(1.2f, -2.5f, -0.2f, 0, 0, -10, A_ARM_L).mirror().g().b(-0.5f, -1.6f, 1.2f, 0.5f, -0.6f, 2.1f, 0xFFFFFF).rot(0, -1.1f, 1.2f, 0, 0, 0, A_TAIL);
        d.head(0, -2.9f, 0).b(-1.7f, -6, -1.6f, 1.7f, -2.8f, 1.4f, c).b(-0.7f, -4, -1.8f, 0.7f, -3.1f, -1.6f, in).b(-0.25f, -4.1f, -1.88f, 0.25f, -3.8f, -1.7f, 0xE0607A).g().b(-1.4f, -9.4f, -0.4f, -0.4f, -5.9f, 0.3f, c).b(-1.15f, -9, -0.5f, -0.65f, -6.2f, -0.4f, 0xFFB0C8).rot(-0.9f, -6, 0, 0, 0, -7, A_EAR_L).mirror().g().b(-1.5f, -4.1f, -1.68f, -0.9f, -3.7f, -1.6f, 0xFFB0B8).mirror().eyes2(0.9f, -4.8f, -1.6f, 0.65f, 0x2A1A20);
        if (bow) d.b(-1.9f, -6.9f, -0.9f, -0.5f, -5.9f, -0.5f, 0xF0507A).b(-1.4f, -6.7f, -1, -1, -6.1f, -0.4f, 0xC02A54).b(-2.1f, -7.2f, -0.85f, -1.5f, -5.6f, -0.55f, 0xFF7A9C).b(-0.9f, -7.2f, -0.85f, -0.3f, -5.6f, -0.55f, 0xFF7A9C);
        else d.b(-1.65f, -6.05f, -1.66f, -0.3f, -5.4f, -1.5f, shirt).b(0.3f, -6.05f, -1.66f, 1.65f, -5.4f, -1.5f, shirt);
        return d.headEnd().halo(halo).done();
    }

    // ================================================================ mini figures: they wear your own skin
    /** Arms of all mini figures: {box, 0 = right / 1 = left, 0 = skin / 1 = second layer} - slim skins have thinner arms. */
    private static final List<Object[]> ARMS = new ArrayList<>();
    private static boolean slim;
    private static final float BODY = 0.2f, HEAD = 0.44f;

    private static Shape mini(String key, String name, int kind, int halo) {
        D d = n(key, name); if (kind == 3) d.floaty();
        d.s.mini = true;
        float leg = -12 * BODY, neck = -24 * BODY;
        for (int k = 0; k < 2; k++) {
            float g = k * 0.06f;
            skin(d, -0.8f - g, leg - g, -0.4f - g, 0 + g * 0.5f, g * 0.2f, 0.4f + g, 4, 12, 4, k == 0 ? 0 : 0, k == 0 ? 16 : 32); d.g0(1).rot(-0.4f, leg, 0, 0, 0, 0, A_LEG_L);
            skin(d, -g * 0.5f, leg - g, -0.4f - g, 0.8f + g, g * 0.2f, 0.4f + g, 4, 12, 4, k == 0 ? 16 : 0, 48); d.g0(1).rot(0.4f, leg, 0, 0, 0, 0, A_LEG_R);
            skin(d, -0.8f - g, neck - g, -0.4f - g, 0.8f + g, leg + g, 0.4f + g, 8, 12, 4, 16, k == 0 ? 16 : 32);
            skin(d, -1.6f - g, neck - g, -0.4f - g, -0.8f + g, leg + g, 0.4f + g, 4, 12, 4, 40, k == 0 ? 16 : 32); ARMS.add(new Object[]{d.last(), 0, k}); d.g0(1).rot(-1.1f, neck + 0.3f, 0, kind == 2 ? -40 : 0, 0, 6, kind == 0 ? A_HAND_R : A_ARM_R);
            skin(d, 0.8f - g, neck - g, -0.4f - g, 1.6f + g, leg + g, 0.4f + g, 4, 12, 4, k == 0 ? 32 : 48, 48); ARMS.add(new Object[]{d.last(), 1, k}); d.g0(1).rot(1.1f, neck + 0.3f, 0, kind == 3 ? -50 : 0, 0, -6, A_ARM_L);
        }
        float r = 4 * HEAD;
        d.head(0, neck, 0);
        for (int k = 0; k < 2; k++) { float g = k * 0.2f; skin(d, -r - g, neck - 2 * r - g, -r - g, r + g, neck + g, r + g, 8, 8, 8, k * 32, 0); }
        float top = neck - 2 * r - 0.2f;
        if (kind == 1) d.b(-r - 0.3f, top - 0.3f, -r - 0.3f, r + 0.3f, top + 0.6f, r + 0.3f, 0xFFFFFF).b(-1.6f, top - 1.5f, -1.5f, 1.6f, top - 0.3f, 1.7f, 0xD8202A).b(-1.1f, top - 2.4f, -0.7f, 1.1f, top - 1.4f, 2.1f, 0xC01A24).g().b(-0.6f, top - 2.5f, 1.6f, 0.6f, top - 1.7f, 3.1f, 0xD8202A).b(-0.7f, top - 2.2f, 2.8f, 0.7f, top - 0.8f, 4.1f, 0xFFFFFF).rot(0, top - 2.2f, 1.6f, 0, 0, 0, A_TAIL);
        if (kind == 2) d.b(-r - 0.4f, top - 0.4f, -r + 0.2f, r + 0.4f, neck + 0.1f, r + 0.5f, 0x16141C).b(-r - 0.4f, top - 0.4f, -r - 0.5f, r + 0.4f, top + 0.5f, -r + 0.3f, 0x201E28);
        if (kind == 3) d.glow().circle(1.5f, top - 0.9f, 14, 0.5f, 0xFFFFE27A, A_SPIN).glowEnd();
        d.headEnd();
        if (kind == 1) d.g().b(-1.45f, -4.6f, -1, -1.15f, -1.3f, -0.7f, 0xFFFFFF).b(-1.47f, -3.9f, -1.02f, -1.13f, -3.4f, -0.68f, 0xE02A34).b(-1.47f, -2.9f, -1.02f, -1.13f, -2.4f, -0.68f, 0xE02A34).b(-1.47f, -1.9f, -1.02f, -1.13f, -1.4f, -0.68f, 0xE02A34).b(-1.45f, -4.9f, -1, -0.5f, -4.6f, -0.7f, 0xE02A34).rot(-1.3f, -2.6f, -0.8f, 0, 0, 0, A_SWAY);
        if (kind == 2) {
            d.g(); for (int i = 0; i < 5; i++) d.b(-1.3f + i * 0.52f, neck, 0.45f, -0.78f + i * 0.52f, -1.3f + (i % 2) * 0.7f, 0.75f, i % 2 == 0 ? 0x16141C : 0x24222E); d.rot(0, neck, 0.5f, 10, 0, 0, A_NODDY);
            d.g().b(-1.5f, -8.6f, -2, -1.2f, -0.4f, -1.7f, 0x4A3020).b(-1.4f, -8.8f, -1.95f, 1, -8.2f, -1.75f, 0xB8C4D4).b(0.8f, -8.5f, -1.95f, 1.8f, -7.7f, -1.75f, 0xE0E8F4).b(1.5f, -8, -1.95f, 2.2f, -7, -1.75f, 0xFFFFFF).rot(-1.35f, -3, -1.8f, 0, 0, -8, A_SWAY);
        }
        if (kind == 3) {
            wing(d, neck + 0.5f, 0.45f, 3, 2.1f, 0xFFFFFF, 0xE8EEF8, A_BEAT_L);
            d.g().b(1, -5.6f, -2.2f, 1.25f, -4.7f, -1.9f, 0xE8B040).b(1, -4.8f, -2.5f, 1.25f, -2.8f, -2.2f, 0xE8B040).b(1, -2.9f, -2.2f, 1.25f, -2, -1.9f, 0xE8B040).b(1.08f, -5.4f, -1.95f, 1.16f, -2.2f, -1.88f, 0xFFFFFF).b(1.03f, -3.95f, -3.2f, 1.21f, -3.75f, -1.2f, 0xC88A50).glow().b(0.85f, -4.15f, -3.8f, 1.4f, -3.55f, -3.2f, 0xFF4A7A).glowEnd().rot(1.1f, -3.8f, -2, 0, 0, 0, A_SWAY);
        }
        return d.halo(halo).done();
    }

    /** One box with a part of the player skin on it: w h d = size in skin pixels, u v = where it starts. */
    private static void skin(D d, float x0, float y0, float z0, float x1, float y1, float z1, int w, int h, int dp, int u, int v) {
        d.b(x0, y0, z0, x1, y1, z1, 0xFFFFFF);
        Box b = d.last(); b.tex = 1; b.uv = uvs(w, h, dp, u, v);
    }

    private static float[][] uvs(int w, int h, int d, int a, int b) {
        return new float[][]{uv(a + d + w, b + d, a + d, b + d + h), uv(a + 2 * d + 2 * w, b + d, a + 2 * d + w, b + d + h), uv(a + d, b + d, a, b + d + h), uv(a + 2 * d + w, b + d, a + d + w, b + d + h),
            uv(a + d, b + d, a + d + w, b), uv(a + d + w, b, a + d + 2 * w, b + d)};
    }
    private static float[] uv(float u0, float v0, float u1, float v1) { return new float[]{u0 / 64f, v0 / 64f, u1 / 64f, v1 / 64f}; }

    /** Slim skins (3 pixel arms) need another cut of the arms. */
    static void slim(boolean on) {
        if (on == slim) return;
        slim = on;
        int w = on ? 3 : 4;
        for (Object[] a : ARMS) {
            Box b = (Box) a[0]; int k = (Integer) a[2]; float g = k * 0.06f, wide = w * BODY;
            if ((Integer) a[1] == 0) { b.x0 = -0.8f - wide - g; b.uv = uvs(w, 12, 4, 40, k == 0 ? 16 : 32); }
            else { b.x1 = 0.8f + wide + g; b.uv = uvs(w, 12, 4, k == 0 ? 32 : 48, 48); }
        }
    }
}
