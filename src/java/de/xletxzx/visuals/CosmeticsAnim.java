package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * How the cosmetics move (2026-12-23). Every kind of wing has its own beat, the beat runs as a wave to the tips,
 * wings beat faster in the air and fold when you sneak. Blades, crystals and crowns get a shine that runs over them.
 * Everything is worked out per pixel COLUMN (not per corner), so it costs next to nothing.
 */
final class CosmeticsAnim {
    private CosmeticsAnim() {}

    // ---------------------------------------------------------------- kinds of wings
    static final int FEATHER = 1, SKIN = 2, INSECT = 3, FAIRY = 4, BLADE = 5, FLAME = 6, SOFT = 7;
    //                                        -  feather skin insect fairy blade flame soft
    private static final float[] BEAT = {0, 2.5f, 2.1f, 4.6f, 17f, 1.7f, 3.6f, 1.6f};      // speed
    private static final float[] SWING = {0, 13, 14, 24, 11, 7, 6, 7};                     // degrees of the whole wing
    private static final float[] BEND = {0, 11, 14, 5, 3, 4, 8, 5};                        // extra degrees at the tip
    private static final float[] LAG = {0, 0.11f, 0.13f, 0.05f, 0.04f, 0.09f, 0.32f, 0.1f}; // how late the tip follows
    private static final float[] LIFT = {0, 5, 6, 3, 2, 2, 2, 3};                          // up and down

    // ---------------------------------------------------------------- light effects
    static final int FX_SHINE = 1, FX_GLOW = 2, FX_FIRE = 3;

    // ---------------------------------------------------------------- the clock (once per picture)
    private static final double[] T = new double[BEAT.length];
    private static final float[] SIN = new float[BEAT.length], LIFTS = new float[BEAT.length];
    private static long last;
    private static double clock;
    private static float speed = 1, fold, move, band;

    static void tick() {
        long now = System.nanoTime();
        float dt = (now - last) / 1e9f;
        if (dt < 0.0008f && dt >= 0) return;
        last = now;
        dt = Math.max(0, Math.min(0.1f, dt));
        clock += dt;
        float sp = 1, fo = 0, mv = 0;
        var p = Minecraft.getInstance().player;
        if (p != null) {
            var v = p.getDeltaMovement();
            mv = (float) Math.min(1, Math.sqrt(v.x * v.x + v.z * v.z) / 0.28);
            sp = p.isFallFlying() ? 0.7f : p.onGround() ? 1 + 0.5f * mv : 2.1f;
            if (p.isCrouching()) fo = 1;
        }
        speed += (sp - speed) * Math.min(1, dt * 5);
        fold += (fo - fold) * Math.min(1, dt * 7);
        move += (mv - move) * Math.min(1, dt * 5);
        for (int i = 1; i < T.length; i++) {
            T[i] = (T[i] + dt * BEAT[i] * speed) % (Math.PI * 2);
            SIN[i] = (float) Math.sin(T[i]);
            LIFTS[i] = LIFT[i] * (float) Math.sin(T[i] + 0.7);
        }
        // butterflies do not beat all the time the same: sometimes wide, sometimes calm
        SIN[INSECT] *= 0.62f + 0.38f * (float) Math.sin(clock * 0.9);
        band = (float) (clock * 26 % 130) - 40;   // the shine runs over the thing, then there is a pause
    }

    /** The rotation of the wing at the distance d (pixels from the back), written into out. */
    static void wing(int kind, boolean left, float d, Cosmetics3D.Box b, float[] out) {
        float tip = Math.min(1.3f, d / 18f);
        float a = (SWING[kind] * (SIN[kind] - 0.5f) + BEND[kind] * tip * (float) Math.sin(T[kind] - LAG[kind] * d)) * (1 - 0.6f * fold) - 34 * fold;
        float l = LIFTS[kind] * (1 - 0.6f * fold);
        Cosmetics3D.matrix(b.rx, b.ry + (left ? a : -a), b.rz + (left ? l : -l), out);
    }

    /**
     * Petal Swirl: where a petal is at the time t and how it is turned, written into o (x, y, z, rx, ry, rz).
     * Lane 0 and 1 = two ribbons that wind around you from the feet to the head and back, lane 2 = the ring at the head.
     */
    static void petal(int lane, float ph, float t, float[] o) {
        double q, a, r, y;
        if (lane == 2) {
            q = ph + t * 0.75; a = -q; r = 7.4 + 0.35 * Math.sin(t * 1.3 + ph * 2); y = -3.4 + 0.7 * Math.sin(t * 1.7 + ph * 3);
        } else {
            q = ph + t * 1.15; a = q + lane * Math.PI; r = 8.8 + 1.1 * Math.sin(q * 1.5); y = 9.5 + 11.5 * Math.sin(q * 0.5 + lane * Math.PI / 2);
        }
        o[0] = (float) (Math.cos(a) * r); o[1] = (float) y; o[2] = (float) (Math.sin(a) * r);
        o[3] = (float) Math.sin(t * 1.9 + ph * 4.1) * 38;
        o[4] = (float) (-Math.toDegrees(a) % 360) + 90;   // along the path
        o[5] = (float) Math.sin(t * 1.4 + ph * 2.7) * 32;
    }

    /** How fast you move (0..1), smooth. */
    static float move() { return move; }

    /** Swords and axes on the back swing a little, more when you run. */
    static float sway() { return (float) Math.sin(clock * 1.7) * 1.3f + (float) Math.sin(clock * 9) * 2.2f * move; }

    /** The colour with shine / glow / fire. */
    static int light(int fx, int col, Cosmetics3D.Box b) {
        float x = Math.abs(b.x0 + b.x1) * 0.5f, y = (b.y0 + b.y1) * 0.5f;
        if (fx == FX_SHINE) {
            float k = 1 - Math.abs(x + y * 0.7f + 14 - band) / 4.5f;
            if (k <= 0) return col;
            k *= 0.6f;
            int r = col >> 16 & 255, g = col >> 8 & 255, bl = col & 255;
            return col & 0xFF000000 | (int) (r + (255 - r) * k) << 16 | (int) (g + (255 - g) * k) << 8 | (int) (bl + (255 - bl) * k);
        }
        float k = fx == FX_GLOW ? 0.8f + 0.2f * (float) Math.sin(clock * 3.2 - (x + Math.abs(y) * 0.5f) * 0.42)
            : 0.84f + 0.16f * (float) Math.sin(clock * 10 - x * 0.8 + y * 1.1);
        return col & 0xFF000000 | (int) ((col >> 16 & 255) * k) << 16 | (int) ((col >> 8 & 255) * k) << 8 | (int) ((col & 255) * k);
    }

    // ---------------------------------------------------------------- which thing moves how
    private static final Set<String> INSECTS = Set.of("w_prism", "w_monarch", "w_morpho", "w_luna", "w_rosefly", "w_nightfly", "butterfly"),
        FAIRIES = Set.of("w_dragonfly", "w_pixie", "w_forest", "w_frostfairy", "fairy", "beew"),
        SKINS = Set.of("w_prismdragon", "w_frostdragon", "w_voiddragon", "w_emberdragon", "w_nether", "w_emerald", "w_sapphire", "w_golddragon", "w_pumpkin", "w_vampire", "w_ghost", "w_ender", "w_bones", "devil", "dragon", "bat"),
        BLADES = Set.of("w_amethyst", "w_diamond", "w_neonblue", "w_neonred", "w_neonpink", "w_holo", "w_steel", "w_steam", "w_candy", "w_snow", "mecha"),
        FLAMES = Set.of("w_inferno", "w_soulfire"),
        SOFTS = Set.of("w_lightstrands", "w_soulstrands", "w_hearts", "w_cloud", "w_leaf", "w_peacock"),
        SHINES = Set.of("w_prismfeather", "w_prismdragon", "k_shadowclaw", "k_glassclaw", "k_glassblade", "k_moonscythe", "k_karambit_sun", "k_karambit_space", "k_karambit_ruby", "k_butterfly_sun", "k_butterfly_space", "k_butterfly_ice", "k_bayonet", "k_combat", "k_flip", "k_gut", "k_hunter", "k_bowie", "k_skeleton", "w_amethyst", "w_diamond", "w_steel", "w_golddragon", "w_snow", "mecha", "b_starshield", "b_iceshield", "b_goldshield", "b_jadeshield", "b_angeldisc", "b_demondisc", "b_samuraidisc",
            "b_starkite", "b_starround", "b_runeplate", "b_dragonmantle", "b_steamsword", "b_steamhammer", "b_jadeblade", "b_katana", "b_battleaxe", "b_bamboo", "crown", "h_gearcrown", "h_crownblue", "h_crownrainbow",
            "h_crownwhite", "h_crowngold", "h_crownred", "h_crownmint", "f_goggles", "f_visor", "f_starshades", "f_goldshades"),
        GLOWS = Set.of("w_lightstrands", "w_soulstrands", "k_lavaclaw", "k_voidblade", "w_neonblue", "w_neonred", "w_neonpink", "w_holo", "w_ghost", "w_pixie", "w_forest", "w_frostfairy", "b_energyblade"),
        SWAYS = Set.of("b_steamsword", "b_steamhammer", "b_jadeblade", "b_katana", "b_energyblade", "b_battleaxe", "b_bamboo");

    static void setup(List<Cosmetics3D.Shape> all) {
        for (Cosmetics3D.Shape s : all) {
            String k = s.key;
            if (s.slot.equals("wings")) s.wing = INSECTS.contains(k) || k.startsWith("w_b") && !k.equals("w_bones") && k.length() == 4 ? INSECT : FAIRIES.contains(k) ? FAIRY : SKINS.contains(k) ? SKIN
                : BLADES.contains(k) ? BLADE : FLAMES.contains(k) ? FLAME : SOFTS.contains(k) ? SOFT : FEATHER;
            s.fx = SHINES.contains(k) ? FX_SHINE : GLOWS.contains(k) ? FX_GLOW : FLAMES.contains(k) ? FX_FIRE : 0;
            s.sway = SWAYS.contains(k);
            if (s.slot.equals("shoulder") && s.halo == 0) s.halo = own(s);
            if (s.fx == FX_SHINE || s.fx == FX_GLOW) split(s);
        }
    }

    /** A bright version of the main colour, for the soft light around older shoulder buddies. */
    private static int own(Cosmetics3D.Shape s) {
        float r = 0, g = 0, b = 0, n = 0;
        for (Cosmetics3D.Box q : s.boxes) {
            int c = q.col; float cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255, max = Math.max(cr, Math.max(cg, cb)), min = Math.min(cr, Math.min(cg, cb));
            float w = Math.min(20, (q.x1 - q.x0) * (q.y1 - q.y0)) * (0.05f + (max - min) / 255f);   // colourful parts count more
            r += cr * w; g += cg * w; b += cb * w; n += w;
        }
        if (n <= 0) return 0xDCE6FF;
        float max = Math.max(1, Math.max(r, Math.max(g, b))), k = 255 / max;
        r = r * k * 0.75f + 64; g = g * k * 0.75f + 64; b = b * k * 0.75f + 64;
        return (int) Math.min(255, r) << 16 | (int) Math.min(255, g) << 8 | (int) Math.min(255, b);
    }

    // ---------------------------------------------------------------- the soft light (ONE picture with four corners, so it costs nothing)
    static final float HALO = 0.52f;   // half size in blocks

    /** Always turned to you: right and up are worked out from where the buddy is seen. */
    static void halo(com.mojang.blaze3d.vertex.PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer vc, int col, float mid, float strength) {
        var m = pose.pose();
        float x = m.m10() * mid + m.m30(), y = m.m11() * mid + m.m31(), z = m.m12() * mid + m.m32();
        float size = (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02()), h = HALO * size * (1 + 0.05f * (float) Math.sin(clock * 2.1));
        float rx = 1, ry = 0, rz = 0, ux = 0, uy = 1, uz = 0;
        if (size < 4) {   // in the world: 0,0,0 is your eye. In a menu (big scale) the picture simply looks to the front
            float len = (float) Math.sqrt(x * x + y * y + z * z); if (len < 0.05f) return;
            float fx = x / len, fy = y / len, fz = z / len, fl = (float) Math.sqrt(fx * fx + fz * fz);
            if (fl > 0.01f) { rx = -fz / fl; rz = fx / fl; }
            ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy;
            if (uy < 0) { ux = -ux; uy = -uy; uz = -uz; }
            float back = 0.16f; x += fx * back; y += fy * back; z += fz * back;   // a little behind the buddy
        }
        int a = (int) (255 * Math.max(0, Math.min(1, strength * (0.88f + 0.12f * (float) Math.sin(clock * 2.1))))), c = a << 24 | col & 0xFFFFFF;
        for (int i = 0; i < 4; i++) {
            float s = i == 0 || i == 3 ? -h : h, t = i < 2 ? -h : h;
            vc.addVertex(x + rx * s + ux * t, y + ry * s + uy * t, z + rz * s + uz * t, c, i == 0 || i == 3 ? 0 : 1, i < 2 ? 0 : 1, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 15728880, 0, 1, 0);
        }
    }

    private static net.minecraft.resources.Identifier glowId;
    /** The soft round light: bright in the middle, runs out to nothing without an edge. */
    static net.minecraft.resources.Identifier glow() {
        if (glowId != null) return glowId;
        int n = 64;
        var img = new com.mojang.blaze3d.platform.NativeImage(n, n, false);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            double r = Math.min(1, Math.hypot(x - 31.5, y - 31.5) / 31), k = (1 - r) * (1 - r) * (1 + 0.6 * r);
            img.setPixel(x, y, (int) (255 * k) << 24 | 0xFFFFFF);
        }
        glowId = net.minecraft.resources.Identifier.fromNamespaceAndPath("xletxzx_visuals", "cosmetics/glow");
        Minecraft.getInstance().getTextureManager().register(glowId, new DynamicTexture(() -> "xletxzx cosmetic glow", img));
        return glowId;
    }

    /** Long one-coloured parts are cut into pieces, so the light can run along them. */
    private static void split(Cosmetics3D.Shape s) {
        List<Cosmetics3D.Box> l = new ArrayList<>();
        for (Cosmetics3D.Box b : s.boxes) {
            float h = b.y1 - b.y0; int n = (int) Math.ceil(h / 3f);
            if (n < 2 || b.uv != null) { l.add(b); continue; }
            for (int i = 0; i < n; i++) {
                Cosmetics3D.Box q = b.copy();
                q.y0 = b.y0 + h * i / n; q.y1 = b.y0 + h * (i + 1) / n;
                if (i > 0) q.hide |= 16;
                if (i < n - 1) q.hide |= 32;
                if (b.pu != null) { float v = b.pu[3] - b.pu[1]; q.pu = new float[]{b.pu[0], b.pu[1] + v * i / n, b.pu[2], b.pu[1] + v * (i + 1) / n}; }
                l.add(q);
            }
        }
        s.boxes.clear(); s.boxes.addAll(l);
    }
}
