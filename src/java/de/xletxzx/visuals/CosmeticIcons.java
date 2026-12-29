package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Small 3D pictures of the cosmetics for the menu tiles: every cosmetic is drawn from the front-left and a bit from
 * above, with light and shadow, its colours, your picture or the model's own texture - so the menu shows pictures
 * instead of names. The tile under the mouse turns around.
 */
final class CosmeticIcons {
    private CosmeticIcons() {}

    static final int SIZE = 64, SS = 2;   // picture size, supersampling (smooth edges)
    private static final Map<String, Identifier> CACHE = new HashMap<>();
    private static int counter;
    private static DynamicTexture spinTex;
    private static Identifier spinId;
    private static String spinKey = "";
    private static long spinLast;

    /** Forget all pictures (pictures / models were reloaded). */
    static void clear() {
        Minecraft mc = Minecraft.getInstance();
        for (Identifier id : CACHE.values()) { try { mc.getTextureManager().release(id); } catch (Throwable ignored) {} }
        CACHE.clear();
        clearCards();
        CAPE.clear();
        cardKey = "";
        spinKey = "";
    }

    /** Texture with the picture of a cosmetic. spin = the turning version (only one at a time: the tile under the mouse). */
    static Identifier icon(Cosmetics3D.Shape s, String picFile, boolean spin) {
        if (s == null) return null;
        String key = s.key + "|" + (picFile == null ? "" : picFile);
        try {
            if (spin) {
                long now = System.currentTimeMillis();
                if (spinTex == null) {
                    spinTex = new DynamicTexture(() -> "xletxzx cosmetic spin", SIZE, SIZE, true);
                    spinId = Identifier.fromNamespaceAndPath("xletxzx_visuals", "cosmetics/icon_spin");
                    Minecraft.getInstance().getTextureManager().register(spinId, spinTex);
                }
                if (!key.equals(spinKey) || now - spinLast > 33) {
                    spinKey = key;
                    spinLast = now;
                    float yaw = 35 + (now % 6000) / 6000f * 360f;
                    paint(spinTex.getPixels(), s, picFile, yaw);
                    spinTex.upload();
                }
                return spinId;
            }
            Identifier id = CACHE.get(key);
            if (id != null) return id;
            NativeImage img = new NativeImage(SIZE, SIZE, true);
            paint(img, s, picFile, 35);
            id = Identifier.fromNamespaceAndPath("xletxzx_visuals", "cosmetics/icon_" + (counter++));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "xletxzx cosmetic icon", img));
            CACHE.put(key, id);
            return id;
        } catch (Throwable t) {
            return null;
        }
    }

    // ================================================================ tiny 3D renderer
    private static final float[][] FACE_N = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}};

    /** Draws the cosmetic alone into img (SIZE x SIZE): turned by yaw, seen a bit from above. */
    static void paint(NativeImage img, Cosmetics3D.Shape s, String picFile, float yaw) {
        int[] pic = picFile == null || picFile.isEmpty() ? null : Cosmetics.picPixels(picFile);
        copy(render(SIZE, new Part[]{new Part(s, null, pic)}, yaw, 24, 0, 0), img, SIZE);
    }

    private static void copy(int[] px, NativeImage img, int size) { for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) img.setPixel(x, y, px[y * size + x]); }

    /** Something to draw: a shape, where it sits {pivot x,y,z, scale, place x,y,z} (null = as it is) and an own picture as its look. */
    static final class Part {
        final Cosmetics3D.Shape s; final float[] at; final int[] pic;
        int halo;   // colour of the soft light around it, 0 = none
        Part(Cosmetics3D.Shape s, float[] at, int[] pic) { this.s = s; this.at = at; this.pic = pic; }
    }

    /**
     * Draws all parts into a size x size picture (ARGB). half = 0: everything fits exactly, the middle is found by itself.
     * half > 0: at least this many model pixels up and down around the height midY (more when something is bigger).
     */
    static int[] render(int size, Part[] parts, float yaw, float pitch, float midY, float half) {
        int R = size * SS;
        float[] zbuf = new float[R * R];
        int[] cbuf = new int[R * R];
        java.util.Arrays.fill(zbuf, Float.MAX_VALUE);
        double ya = Math.toRadians(yaw), pa = Math.toRadians(pitch);
        float cy = (float) Math.cos(ya), sy = (float) Math.sin(ya), cp = (float) Math.cos(pa), sp = (float) Math.sin(pa);

        // all faces as quads in view space: x right, y down, z away from you
        java.util.List<Quad> quads = new java.util.ArrayList<>(), glass = new java.util.ArrayList<>();
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        float hx0 = Float.MAX_VALUE, hx1 = -Float.MAX_VALUE, hy0 = Float.MAX_VALUE, hy1 = -Float.MAX_VALUE;
        int light = 0;
        float[] p = new float[3], n = new float[3];
        for (Part part : parts) {
            Cosmetics3D.Shape s = part.s;
            float[] at = part.at;
            if (s.mesh != null) for (int f = 0; f < s.mesh.n; f++) {   // smooth model
                KnifeMesh k = s.mesh; int e = f * 12;
                n[0] = (k.nrm[e] + k.nrm[e + 6]) / 2; n[1] = (k.nrm[e + 1] + k.nrm[e + 7]) / 2; n[2] = (k.nrm[e + 2] + k.nrm[e + 8]) / 2;
                view(n, cy, sy, cp, sp);
                boolean see = part.pic == null && (k.col[f * 4] >>> 24) < 250;
                if (n[2] > 0.3f && !see) continue;
                Quad q = new Quad();
                for (int i = 0; i < 4; i++) {
                    for (int w = 0; w < 3; w++) p[w] = at == null ? k.pos[e + i * 3 + w] : (k.pos[e + i * 3 + w] - at[w]) * at[3] + at[4 + w];
                    view(p, cy, sy, cp, sp);
                    q.v[i * 5] = p[0]; q.v[i * 5 + 1] = p[1]; q.v[i * 5 + 2] = p[2]; q.v[i * 5 + 3] = k.uv[(f * 4 + i) * 2]; q.v[i * 5 + 4] = k.uv[(f * 4 + i) * 2 + 1];
                    minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]); minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
                }
                q.bright = k.glow[f] ? 1.05f : 0.8f + 0.5f * Math.max(0, n[0] * LX + n[1] * LY + n[2] * LZ);
                q.col = KnifeMesh.mix(KnifeMesh.mix(k.col[f * 4], k.col[f * 4 + 1], 0.5f), KnifeMesh.mix(k.col[f * 4 + 2], k.col[f * 4 + 3], 0.5f), 0.5f);
                q.textured = part.pic != null; q.tex = part.pic;
                (see ? glass : quads).add(q);
            }
            for (Cosmetics3D.Box b : s.boxes) {
                boolean own = s.mini && b.tex == 1, tx = s.imported || own;   // own = wears your skin
                float[][] c = {
                    {b.x1, b.y0, b.z0, b.x0, b.y0, b.z0, b.x0, b.y1, b.z0, b.x1, b.y1, b.z0},
                    {b.x0, b.y0, b.z1, b.x1, b.y0, b.z1, b.x1, b.y1, b.z1, b.x0, b.y1, b.z1},
                    {b.x0, b.y0, b.z0, b.x0, b.y0, b.z1, b.x0, b.y1, b.z1, b.x0, b.y1, b.z0},
                    {b.x1, b.y0, b.z1, b.x1, b.y0, b.z0, b.x1, b.y1, b.z0, b.x1, b.y1, b.z1},
                    {b.x0, b.y0, b.z0, b.x1, b.y0, b.z0, b.x1, b.y0, b.z1, b.x0, b.y0, b.z1},
                    {b.x0, b.y1, b.z1, b.x1, b.y1, b.z1, b.x1, b.y1, b.z0, b.x0, b.y1, b.z0}
                };
                for (int f = 0; f < 6; f++) {
                    if ((b.hide >> f & 1) != 0) continue;
                    float u0 = 0, v0 = 0, u1 = 1, v1 = 1;
                    if (part.pic != null && b.pu != null) { u0 = b.pu[f == 0 ? 2 : 0]; u1 = b.pu[f == 0 ? 0 : 2]; v0 = b.pu[1]; v1 = b.pu[3]; }
                    else if (part.pic == null && b.uv != null && b.uv[f] != null) {
                        if (b.uv[f][0] < 0) continue;
                        u0 = b.uv[f][0]; v0 = b.uv[f][1]; u1 = b.uv[f][2]; v1 = b.uv[f][3];
                    }
                    n[0] = FACE_N[f][0]; n[1] = FACE_N[f][1]; n[2] = FACE_N[f][2];
                    Cosmetics3D.rotate(n, 0, 0, 0, b.rx, b.ry, b.rz);
                    view(n, cy, sy, cp, sp);
                    boolean see = part.pic == null && !tx && (b.col >>> 24) < 250;
                    if (n[2] > 0.02f && part.pic == null && !tx && !see) continue;   // looks away from you
                    float[] uu = {u0, u1, u1, u0}, vv = {v0, v0, v1, v1};
                    Quad q = new Quad();
                    for (int i = 0; i < 4; i++) {
                        p[0] = c[f][i * 3]; p[1] = c[f][i * 3 + 1]; p[2] = c[f][i * 3 + 2] + (p[0] == b.x0 ? b.s0 : b.s1);
                        Cosmetics3D.rotate(p, b.px, b.py, b.pz, b.rx, b.ry, b.rz);
                        if (at != null) for (int k = 0; k < 3; k++) p[k] = (p[k] - at[k]) * at[3] + at[4 + k];
                        view(p, cy, sy, cp, sp);
                        q.v[i * 5] = p[0]; q.v[i * 5 + 1] = p[1]; q.v[i * 5 + 2] = p[2]; q.v[i * 5 + 3] = uu[i]; q.v[i * 5 + 4] = vv[i];
                        if (part.halo != 0) { hx0 = Math.min(hx0, p[0]); hx1 = Math.max(hx1, p[0]); hy0 = Math.min(hy0, p[1]); hy1 = Math.max(hy1, p[1]); light = part.halo; }
                        minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]); minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
                    }
                    // light from the front-left and above: faces looking at it are bright, the others darker
                    q.bright = b.glow ? 1.05f : 0.5f + 0.55f * Math.max(0, n[0] * LX + n[1] * LY + n[2] * LZ);
                    q.col = b.col;
                    q.add = s.add;
                    q.textured = part.pic != null || tx;
                    q.tex = part.pic != null ? part.pic : own ? figFor : s.imported && b.tex < s.texPix.size() ? s.texPix.get(b.tex) : null;
                    (see ? glass : quads).add(q);
                }
            }
        }
        if (quads.isEmpty() && glass.isEmpty()) return new int[size * size];
        float scale, ox, oy;
        if (half <= 0) {
            scale = R * 0.84f / Math.max(0.01f, Math.max(maxX - minX, maxY - minY));
            ox = R / 2f - (minX + maxX) / 2f * scale; oy = R / 2f - (minY + maxY) / 2f * scale;
        } else {
            float[] it = itemBounds(parts, cy, sy, cp, sp);
            float m = midY * cp, top = Math.max(-half * 2.2f, Math.min(0, it[0] - m + half)), h2 = half - top / 2;   // higher things: more room at the top
            m += top / 2;
            float mx = Math.max(-3.5f, Math.min(3.5f, (it[1] + it[2]) / 2 * 0.45f));   // a buddy on one side: look a little there
            h2 = Math.max(h2, Math.min(half * 1.5f, Math.max(it[2] - mx, mx - it[1]) + 0.4f));
            scale = R * 0.96f / (2 * h2); ox = R / 2f - mx * scale; oy = R / 2f - m * scale;
        }
        for (Quad q : quads) { tri(q, 0, 1, 2, scale, ox, oy, R, zbuf, cbuf); tri(q, 0, 2, 3, scale, ox, oy, R, zbuf, cbuf); }
        for (Quad q : glass) { tri(q, 0, 1, 2, scale, ox, oy, R, zbuf, cbuf); tri(q, 0, 2, 3, scale, ox, oy, R, zbuf, cbuf); }

        // down-sample (smooth edges) + a soft dark outline so the picture stands out on the tile
        int[] out = new int[size * size], res = new int[size * size];
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int a = 0, r = 0, g = 0, bl = 0;
            for (int dy = 0; dy < SS; dy++) for (int dx = 0; dx < SS; dx++) {
                int c = cbuf[(y * SS + dy) * R + x * SS + dx];
                int ca = c >>> 24;
                a += ca; r += ((c >> 16) & 255) * ca; g += ((c >> 8) & 255) * ca; bl += (c & 255) * ca;
            }
            int n2 = SS * SS;
            out[y * size + x] = a == 0 ? 0 : ((a / n2) << 24) | ((r / a) << 16) | ((g / a) << 8) | (bl / a);
        }
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int c = out[y * size + x];
            if ((c >>> 24) > 20) { res[y * size + x] = c; continue; }
            boolean edge = false;
            for (int dy = -1; dy <= 1 && !edge; dy++) for (int dx = -1; dx <= 1; dx++) {
                int xx = x + dx, yy = y + dy;
                if (xx < 0 || yy < 0 || xx >= size || yy >= size) continue;
                if ((out[yy * size + xx] >>> 24) > 120) { edge = true; break; }
            }
            res[y * size + x] = edge ? 0x70000000 : c;
        }
        if (light != 0) {   // the same soft light as in the game, behind everything
            float gx = ((hx0 + hx1) / 2 * scale + ox) / SS, gy = ((hy0 + hy1) / 2 * scale + oy) / SS, rad = size * 0.34f;
            for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
                float d = (float) Math.sqrt((x - gx) * (x - gx) + (y - gy) * (y - gy)) / rad;
                int c = res[y * size + x], ca = c >>> 24;
                if (d >= 1 || ca == 255) continue;
                float k = (1 - d) * (1 - d) * (1 + 0.6f * d) * 0.75f * (255 - ca), all = ca + k;
                if (all < 1) continue;
                int r = (int) (((c >> 16 & 255) * ca + (light >> 16 & 255) * k) / all), g = (int) (((c >> 8 & 255) * ca + (light >> 8 & 255) * k) / all), b = (int) (((c & 255) * ca + (light & 255) * k) / all);
                res[y * size + x] = (int) all << 24 | r << 16 | g << 8 | b;
            }
        }
        return res;
    }

    /** {top, left, right} of everything except the figure (the first part). */
    private static float[] itemBounds(Part[] parts, float cy, float sy, float cp, float sp) {
        float top = Float.MAX_VALUE, left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
        float[] p = new float[3];
        for (int k = 1; k < parts.length; k++) if (parts[k].s.mesh != null) return new float[]{100, 0, 0};
        for (int k = 1; k < parts.length; k++) for (Cosmetics3D.Box b : parts[k].s.boxes) for (int i = 0; i < 8; i++) {
            p[0] = (i & 1) == 0 ? b.x0 : b.x1; p[1] = (i & 2) == 0 ? b.y0 : b.y1; p[2] = (i & 4) == 0 ? b.z0 : b.z1;
            Cosmetics3D.rotate(p, b.px, b.py, b.pz, b.rx, b.ry, b.rz);
            float[] at = parts[k].at;
            if (at != null) for (int q = 0; q < 3; q++) p[q] = (p[q] - at[q]) * at[3] + at[4 + q];
            view(p, cy, sy, cp, sp);
            top = Math.min(top, p[1]); left = Math.min(left, p[0]); right = Math.max(right, p[0]);
        }
        return top == Float.MAX_VALUE ? new float[]{100, 0, 0} : new float[]{top - 1, left, right};
    }

    private static final class Quad { final float[] v = new float[20]; float bright; int col; int[] tex; boolean textured, add; }
    private static final float LL = (float) Math.sqrt(0.45 * 0.45 + 0.8 * 0.8 + 0.4 * 0.4), LX = -0.45f / LL, LY = -0.8f / LL, LZ = -0.4f / LL;

    // ================================================================ cards: your own figure wears the thing
    static final int CARD = 144;
    private static final Map<String, Identifier> CARDS = new HashMap<>();
    private static DynamicTexture cardTex;
    private static Identifier cardId;
    private static String cardKey = "";
    private static long cardLast;
    private static int madeNow;
    private static long madeAt;

    /** Picture of your figure wearing s on this place (null = not ready yet, a few are made per frame). turn = it turns around (mouse over it). */
    static Identifier card(String slot, Cosmetics3D.Shape s, String picFile, boolean turn) {
        try {
            int[] skin = skin();
            String key = skinKey + (glows() ? "|" : "||") + slot + "|" + (s == null ? "" : s.key) + "|" + (picFile == null ? "" : picFile);
            long now = System.currentTimeMillis();
            if (turn) {
                if (cardTex == null) {
                    cardTex = new DynamicTexture(() -> "xletxzx cosmetic card", CARD, CARD, true);
                    cardId = Identifier.fromNamespaceAndPath("xletxzx_visuals", "cosmetics/card_turn");
                    Minecraft.getInstance().getTextureManager().register(cardId, cardTex);
                }
                if (!key.equals(cardKey)) { cardKey = key; cardStart = now; cardLast = 0; }
                if (now - cardLast > 40) {
                    cardLast = now;
                    if (s != null && s.live != null) s.live.accept(CARD_T + (now - cardStart) / 1000.0);
                    copy(cardPixels(slot, s, picFile, skin, skinSlim, (now - cardStart) / 5000f * 360f), cardTex.getPixels(), CARD);
                    cardTex.upload();
                }
                return cardId;
            }
            Identifier id = CARDS.get(key);
            if (id != null) return id;
            if (now - madeAt > 12) { madeAt = now; madeNow = 0; }
            if (madeNow++ >= 2) return null;
            if (CARDS.size() > 260) clearCards();
            NativeImage img = new NativeImage(CARD, CARD, true);
            if (s != null && s.live != null) s.live.accept(CARD_T);
            copy(cardPixels(slot, s, picFile, skin, skinSlim, 0), img, CARD);
            id = Identifier.fromNamespaceAndPath("xletxzx_visuals", "cosmetics/card_" + (counter++));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "xletxzx cosmetic card", img));
            CARDS.put(key, id);
            return id;
        } catch (Throwable t) { return null; }
    }
    private static long cardStart;
    static final double CARD_T = 1.2;   // the second a still card shows

    private static void clearCards() {
        for (Identifier id : CARDS.values()) { try { Minecraft.getInstance().getTextureManager().release(id); } catch (Throwable ignored) {} }
        CARDS.clear();
    }

    /** The view of each place: {turned by, looked at from above, height of the middle, half height}. */
    private static float[] camera(String slot) {
        switch (slot) {
            case "hat": case "bandana": return new float[]{24, 8, -4.5f, 9.5f};
            case "face": return new float[]{20, 6, -3.2f, 7.5f};
            case "above": return new float[]{20, 6, -5.5f, 13};
            case "wings": return new float[]{194, 8, 3.5f, 16.5f};
            case "back": case "cape": return new float[]{206, 8, 5, 14.5f};
            case "body": return new float[]{22, 8, 0.5f, 9.5f};
            case "shoulderL": return new float[]{-16, 8, -2.6f, 10.5f};
            case "shoulderR": return new float[]{16, 8, -2.6f, 10.5f};
            default: return new float[]{20, 14, 7.5f, 19};
        }
    }

    static int[] cardPixels(String slot, Cosmetics3D.Shape s, String picFile, int[] skin, boolean slim, float turn) {
        CosmeticsBuddies.slim(slim);
        float[] cam = camera(slot);
        int[] dress = slot.equals("costume") && s != null ? Costumes.card(s.key, slim) : null;
        Part fig = new Part(figure(dress != null ? dress : skin, slim), null, null);
        int[] pic = picFile == null || picFile.isEmpty() ? null : Cosmetics.picPixels(picFile);
        float[] at = null;
        if (s != null && !slot.equals("cape")) {
            float[] f = Cosmetics3D.fit(slot, s), a = Cosmetics3D.anchor(slot);
            float up = s.floaty && slot.startsWith("shoulder") ? 2.2f : 0;
            at = new float[]{f[0], f[1], f[2], f[3], a[0], a[1] - up, a[2]};
            if (s.mesh != null) at = new float[]{(s.minX + s.maxX) / 2, (s.minY + s.maxY) / 2, 0, Math.min(1.05f, 19 / (s.maxY - s.minY)), a[0], a[1], a[2]};   // in the middle in front of you
        }
        Part it = s == null ? null : new Part(s, at, pic);
        if (it != null && slot.startsWith("shoulder") && glows()) it.halo = s.halo;
        return render(CARD, it == null ? new Part[]{fig} : new Part[]{fig, it}, cam[0] + turn, cam[1], cam[2], cam[3]);
    }

    private static boolean glows() {
        try { Config c = Config.get(); return c == null || c.cos.shoulderGlow; } catch (Throwable t) { return true; }
    }

    // ---------------------------------------------------------------- your skin as boxes
    static int[] skinPx;
    private static String skinKey = "";
    private static boolean skinSlim;
    private static long skinCheck;

    static int[] skin() {
        long now = System.currentTimeMillis();
        if (skinPx != null && now - skinCheck < 2000) return skinPx;
        skinCheck = now;
        String info = Bridge.skinInfo();
        if (info == null) info = "minecraft:textures/entity/player/wide/steve.png|wide";
        if (skinPx != null && info.equals(skinKey)) return skinPx;
        String id = info.substring(0, info.lastIndexOf('|'));
        Identifier tex = Identifier.parse(id);
        int[] px = null;
        Minecraft mc = Minecraft.getInstance();
        try { if (mc.getTextureManager().getTexture(tex) instanceof DynamicTexture d && d.getPixels() != null) px = Cosmetics3D.pix(d.getPixels()); } catch (Throwable ignored) {}
        if (px == null) px = file(mc, tex);
        boolean own = px != null;
        if (px == null) px = file(mc, Identifier.parse("minecraft:textures/entity/player/wide/steve.png"));
        if (px == null) return skinPx;
        String k = own ? info : "steve";
        if (!k.equals(skinKey)) { skinKey = k; clearCards(); cardKey = ""; }
        skinSlim = own && info.endsWith("|slim");
        return skinPx = px;
    }
    private static int[] file(Minecraft mc, Identifier id) {
        try (java.io.InputStream in = mc.getResourceManager().getResourceOrThrow(id).open(); NativeImage img = NativeImage.read(in)) { return Cosmetics3D.pix(img); }
        catch (Throwable t) { return null; }
    }

    private static Cosmetics3D.Shape fig;
    private static int[] figFor;
    private static boolean figSlim;

    /** The player figure (both skin layers) in the same model space as the cosmetics. */
    static Cosmetics3D.Shape figure(int[] skin, boolean slim) {
        if (fig != null && figFor == skin && figSlim == slim) return fig;
        Cosmetics3D.Shape s = new Cosmetics3D.Shape("figure", "", "");
        s.imported = true;
        s.texPix.add(skin);
        int aw = slim ? 3 : 4;
        limb(s, -4, -8, -4, 8, 8, 8, 0, 0, 32, 0, 0.5f);
        limb(s, -4, 0, -2, 8, 12, 4, 16, 16, 16, 32, 0.25f);
        limb(s, -4 - aw, 0, -2, aw, 12, 4, 40, 16, 40, 32, 0.25f);
        limb(s, 4, 0, -2, aw, 12, 4, 32, 48, 48, 48, 0.25f);
        limb(s, -4, 12, -2, 4, 12, 4, 0, 16, 0, 32, 0.25f);
        limb(s, 0, 12, -2, 4, 12, 4, 16, 48, 0, 48, 0.25f);
        fig = s; figFor = skin; figSlim = slim;
        return s;
    }
    private static void limb(Cosmetics3D.Shape s, float x, float y, float z, int w, int h, int d, int u, int v, int u2, int v2, float grow) {
        for (int k = 0; k < 2; k++) {
            float g = k == 0 ? 0 : grow; int a = k == 0 ? u : u2, b = k == 0 ? v : v2;
            Cosmetics3D.Box q = new Cosmetics3D.Box();
            q.x0 = x - g; q.y0 = y - g; q.z0 = z - g; q.x1 = x + w + g; q.y1 = y + h + g; q.z1 = z + d + g;
            q.uv = new float[][]{uv(a + d + w, b + d, a + d, b + d + h), uv(a + 2 * d + 2 * w, b + d, a + 2 * d + w, b + d + h),
                uv(a + d, b + d, a, b + d + h), uv(a + 2 * d + w, b + d, a + d + w, b + d + h),
                uv(a + d, b + d, a + d + w, b), uv(a + d + w, b, a + d + 2 * w, b + d)};
            s.boxes.add(q);
        }
    }
    private static float[] uv(float u0, float v0, float u1, float v1) { return new float[]{u0 / 64f, v0 / 64f, u1 / 64f, v1 / 64f}; }

    // ---------------------------------------------------------------- capes
    private static final Map<String, Cosmetics3D.Shape> CAPE = new HashMap<>();
    /** A cape as a shape for the card. px = {w, h, argb...}; the picture is cut to the 10:16 cape form. */
    static Cosmetics3D.Shape cape(String key, int[] px) {
        Cosmetics3D.Shape s = CAPE.get(key);
        if (s != null && s.texPix.get(0) == px) return s;
        s = new Cosmetics3D.Shape("cape:" + key, "", "cape");
        s.imported = true;
        s.texPix.add(px);
        float w = px[0], h = px[1], cu = 1, cv = 1;
        if (w / h > 10f / 16f) cu = h * 10 / 16f / w; else cv = w * 1.6f / h;
        float a = (1 - cu) / 2, b = (1 - cv) / 2, e = 0.004f;
        Cosmetics3D.Box q = new Cosmetics3D.Box();
        q.x0 = -5; q.x1 = 5; q.y0 = 0; q.y1 = 16; q.z0 = 2.1f; q.z1 = 3.1f; q.py = 0; q.pz = 2.1f; q.rx = 9;
        float[] full = {1 - a, b, a, 1 - b}, l = {a, b, a + e, 1 - b}, r = {1 - a - e, b, 1 - a, 1 - b}, t = {a, b, 1 - a, b + e}, d = {a, 1 - b - e, 1 - a, 1 - b};
        q.uv = new float[][]{full, full, r, l, t, d};
        s.boxes.add(q);
        CAPE.put(key, s);
        return s;
    }
    /** Turn around the vertical axis (yaw), then tip towards you (pitch: we look a bit from above). */
    private static void view(float[] p, float cy, float sy, float cp, float sp) {
        float x = p[0] * cy - p[2] * sy, z = p[0] * sy + p[2] * cy, y = p[1];
        float y2 = y * cp - z * sp, z2 = y * sp + z * cp;
        p[0] = x; p[1] = y2; p[2] = z2;
    }

    /** One triangle with depth test and texture / colour. */
    private static void tri(Quad qd, int a, int b, int c, float scale, float ox, float oy, int R, float[] zbuf, int[] cbuf) {
        float[] q = qd.v; float bright = qd.bright; int col = qd.col; int[] texPx = qd.tex; boolean textured = qd.textured;
        float ax = q[a * 5] * scale + ox, ay = q[a * 5 + 1] * scale + oy, az = q[a * 5 + 2];
        float bx = q[b * 5] * scale + ox, by = q[b * 5 + 1] * scale + oy, bz = q[b * 5 + 2];
        float cx = q[c * 5] * scale + ox, cyy = q[c * 5 + 1] * scale + oy, cz = q[c * 5 + 2];
        float area = (bx - ax) * (cyy - ay) - (by - ay) * (cx - ax);
        if (Math.abs(area) < 1e-6f) return;
        int x0 = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)))), x1 = Math.min(R - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int y0 = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cyy)))), y1 = Math.min(R - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cyy))));
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            float px = x + 0.5f, py = y + 0.5f;
            float w0 = ((bx - px) * (cyy - py) - (by - py) * (cx - px)) / area;
            float w1 = ((cx - px) * (ay - py) - (cyy - py) * (ax - px)) / area;
            float w2 = 1 - w0 - w1;
            if (w0 < 0 || w1 < 0 || w2 < 0) continue;
            float z = w0 * az + w1 * bz + w2 * cz;
            int i = y * R + x;
            if (z >= zbuf[i]) continue;
            int base;
            if (textured && texPx != null) {
                float u = w0 * q[a * 5 + 3] + w1 * q[b * 5 + 3] + w2 * q[c * 5 + 3];
                float v = w0 * q[a * 5 + 4] + w1 * q[b * 5 + 4] + w2 * q[c * 5 + 4];
                int tw = texPx[0], th = texPx[1];
                int tx = Math.max(0, Math.min(tw - 1, (int) (u * tw))), ty = Math.max(0, Math.min(th - 1, (int) (v * th)));
                base = texPx[2 + ty * tw + tx];
                if (!col_isOpaque(col)) base = (base & 0x00FFFFFF) | (Math.min(base >>> 24, col >>> 24) << 24);
            } else if (textured) base = 0xFFFFFFFF;
            else base = col;
            int al = base >>> 24;
            if (al < 16) continue;   // see-through part of a picture
            zbuf[i] = al > 200 ? z : zbuf[i];   // glass-like parts do not hide what is behind
            int r = Math.min(255, (int) (((base >> 16) & 255) * bright)), g = Math.min(255, (int) (((base >> 8) & 255) * bright)), bl = Math.min(255, (int) ((base & 255) * bright));
            int old = cbuf[i];
            if (qd.add) {   // light on top: brighter, what is below stays visible
                if ((old >>> 24) > 0) cbuf[i] = (old & 0xFF000000) | Math.min(255, (old >> 16 & 255) + r) << 16 | Math.min(255, (old >> 8 & 255) + g) << 8 | Math.min(255, (old & 255) + bl);
                continue;
            }
            if (al < 250 && (old >>> 24) > 0) {   // blend see-through colours over what is there
                float k = al / 255f;
                r = (int) (r * k + ((old >> 16) & 255) * (1 - k)); g = (int) (g * k + ((old >> 8) & 255) * (1 - k)); bl = (int) (bl * k + (old & 255) * (1 - k));
                al = Math.max(al, old >>> 24);
            }
            cbuf[i] = (al << 24) | (r << 16) | (g << 8) | bl;
        }
    }

    private static boolean col_isOpaque(int col) { return (col >>> 24) == 255; }
}
