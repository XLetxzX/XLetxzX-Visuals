import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.List;
import java.util.zip.*;

/**
 * The textures for players with the role "Linked" (user 2026-12-24): his crystal (tools/linked_crystal.png) in five
 * colours and the most important PvP items in the same five colours. They are added to preinstalled.zip as sets called
 * "Linked ..." (old ones are replaced); Preinstalled.linkedOnly shows them only to linked players.
 * Second part (user 2026-12-24): "Premium ..." = the crystal and 17 PvP items in 30 colours for the role "Premium".
 * Run: java tools/LinkedPack.java <minecraft client jar> tools/linked_crystal.png src/res/xletxzx_pre/preinstalled.zip [sheet.png]
 */
public class LinkedPack {
    /** name, hue of the light part, hue of the runes, how strong (0..1) */
    static final Object[][] COL = {{"pink", 286f, 326f, 0.62f}, {"blau", 200f, 226f, 0.62f}, {"rot", 2f, 348f, 0.66f}, {"grün", 146f, 164f, 0.60f}, {"gold", 46f, 26f, 0.66f}};
    /** Premium: name, hue of the light part, hue of the deep part, how strong, saturation of the deep steps, brightness */
    static final Object[][] PREMIUM = {
        {"rot", 2f, 352f, 0.66f, 1f, 1f}, {"dunkelrot", 356f, 350f, 0.80f, 1.1f, 0.62f}, {"koralle", 14f, 4f, 0.55f, 0.9f, 1f}, {"lachs", 18f, 8f, 0.42f, 0.6f, 1f}, {"orange", 28f, 14f, 0.72f, 1.1f, 1f},
        {"kupfer", 24f, 16f, 0.55f, 0.85f, 0.82f}, {"gold", 46f, 26f, 0.66f, 1f, 1f}, {"gelb", 56f, 46f, 0.66f, 1.1f, 1f}, {"limette", 80f, 92f, 0.68f, 1.1f, 1f}, {"hellgrün", 120f, 130f, 0.48f, 0.85f, 1f},
        {"grün", 130f, 140f, 0.66f, 1f, 0.92f}, {"dunkelgrün", 140f, 148f, 0.75f, 1.1f, 0.55f}, {"mint", 158f, 166f, 0.38f, 0.6f, 1f}, {"türkis", 174f, 182f, 0.62f, 1f, 1f}, {"petrol", 188f, 194f, 0.70f, 1.1f, 0.62f},
        {"hellblau", 200f, 210f, 0.42f, 0.8f, 1f}, {"himmelblau", 196f, 206f, 0.58f, 0.95f, 1f}, {"blau", 216f, 226f, 0.68f, 1.1f, 1f}, {"marineblau", 226f, 232f, 0.78f, 1.15f, 0.55f}, {"violett", 264f, 270f, 0.66f, 1.05f, 0.95f},
        {"lila", 280f, 284f, 0.60f, 1f, 1f}, {"flieder", 276f, 282f, 0.36f, 0.55f, 1f}, {"magenta", 304f, 312f, 0.68f, 1.1f, 1f}, {"pink", 286f, 326f, 0.62f, 1f, 1f}, {"braun", 26f, 20f, 0.62f, 0.95f, 0.55f},
        {"beige", 38f, 34f, 0.26f, 0.35f, 0.95f}, {"oliv", 66f, 72f, 0.62f, 0.95f, 0.58f}, {"weiß", 210f, 215f, 0.04f, 0.06f, 1.6f}, {"schwarz", 230f, 235f, 0.10f, 0.12f, 0.34f}, {"grau", 215f, 220f, 0.06f, 0.08f, 0.72f}};
    static float extra(Object[] col, int i) { return col.length > i ? (Float) col[i] : 1f; }
    /** folder, brightest step of the colour ladder, only coloured pixels, textures */
    static final Object[][] ITEMS = {
        {"anchor", 1f, false, "block/respawn_anchor_top", "block/respawn_anchor_side4", "block/respawn_anchor_top_off", "block/respawn_anchor_side0", "block/respawn_anchor_side1", "block/respawn_anchor_side2", "block/respawn_anchor_side3", "block/respawn_anchor_bottom"},
        {"glowstone", 1f, false, "block/glowstone"},
        {"obsidian", 0.62f, false, "block/obsidian"},
        {"totem", 1f, false, "item/totem_of_undying"},
        {"pearl", 0.95f, false, "item/ender_pearl"},
        {"gold apple", 1f, true, "item/golden_apple"},
        {"xp bottle", 1f, true, "item/experience_bottle"},
        {"netherite sword", 0.9f, false, "item/netherite_sword"},
        // from here on only Premium
        {"netherite axe", 0.9f, false, "item/netherite_axe"}, {"netherite pickaxe", 0.9f, false, "item/netherite_pickaxe"}, {"mace", 0.95f, false, "item/mace"},
        {"netherite armor", 0.8f, false, "item/netherite_helmet", "item/netherite_chestplate", "item/netherite_leggings", "item/netherite_boots", "entity/equipment/humanoid/netherite", "entity/equipment/humanoid_leggings/netherite"},
        {"elytra", 0.95f, false, "item/elytra", "entity/equipment/wings/elytra", "item/elytra_broken"}, {"wind charge", 1f, false, "item/wind_charge", "entity/projectiles/wind_charge"},
        {"bow", 0.9f, false, "item/bow", "item/bow_pulling_0", "item/bow_pulling_1", "item/bow_pulling_2"},
        {"crossbow", 0.9f, false, "item/crossbow_standby", "item/crossbow_arrow", "item/crossbow_firework", "item/crossbow_pulling_0", "item/crossbow_pulling_1", "item/crossbow_pulling_2"},
        {"shield", 0.9f, false, "entity/shield_base_nopattern", "entity/shield_base"},
        // 2026-12-29 (user): trident and the other important items; these are there for everybody too (third part)
        {"trident", 1f, false, "item/trident", "entity/trident"}, {"arrow", 0.95f, false, "item/arrow", "entity/projectiles/arrow"}, {"fishing rod", 0.95f, false, "item/fishing_rod", "item/fishing_rod_cast"},
        {"potion", 1f, false, "item/splash_potion", "item/potion", "item/lingering_potion"}, {"flint and steel", 0.95f, false, "item/flint_and_steel"}, {"golden carrot", 1f, false, "item/golden_carrot"},
        {"chorus fruit", 0.95f, false, "item/chorus_fruit"}, {"ender chest", 0.8f, false, "entity/chest/ender"}, {"crying obsidian", 0.75f, false, "block/crying_obsidian"}};
    static final int FREE_FROM = 17;
    static final int LINKED_ITEMS = 8;

    static int rgb(float h, float s, float v, int a) { return (a << 24) | (Color.HSBtoRGB(((h % 360) + 360) % 360 / 360f, Math.max(0, Math.min(1, s)), Math.max(0, Math.min(1, v))) & 0xFFFFFF); }
    static float lum(int c) { return (((c >> 16) & 255) * 0.3f + ((c >> 8) & 255) * 0.59f + (c & 255) * 0.11f) / 255f; }
    static float[] hsb(int c) { return Color.RGBtoHSB((c >> 16) & 255, (c >> 8) & 255, c & 255, null); }

    /** Colour ladder: nearly black - deep rune colour - light colour - nearly white. */
    static int ladder(Object[] col, float t, int a) {
        float hl = (Float) col[1], hr = (Float) col[2], s = (Float) col[3], d = extra(col, 4), v = extra(col, 5);
        int[] st = {rgb(hr, 0.72f * d, 0.10f * Math.max(0.6f, v), 255), rgb(hr, 0.85f * d, 0.42f * v, 255), rgb(hr, 0.80f * d, 0.86f * v, 255), rgb(hl, s, v, 255), rgb(hl, 0.10f * d, v < 1 ? Math.min(1, v + 0.2f) : 1f, 255)};
        float[] at = {0f, 0.28f, 0.52f, 0.76f, 1f};
        t = Math.max(0, Math.min(1, t));
        int k = 0; while (k < 3 && t > at[k + 1]) k++;
        float f = (t - at[k]) / (at[k + 1] - at[k]);
        int o = 0;
        for (int sh = 16; sh >= 0; sh -= 8) { int x = (st[k] >> sh) & 255, y = (st[k + 1] >> sh) & 255; o |= Math.round(x + (y - x) * f) << sh; }
        return (a << 24) | o;
    }

    /** The pink and violet parts of the crystal get the new hues, the glass only a breath of it. */
    static BufferedImage crystal(BufferedImage in, Object[] col, boolean own) {
        BufferedImage o = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) for (int x = 0; x < in.getWidth(); x++) {
            int c = in.getRGB(x, y), a = c >>> 24;
            if (a == 0) continue;
            float[] h = hsb(c); float hue = h[0] * 360;
            if (own && col[0].equals("pink")) o.setRGB(x, y, c);
            else if (h[1] > 0.2f && hue > 255 && hue < 350) o.setRGB(x, y, rgb(hue > 312 ? (Float) col[2] : (Float) col[1], (own ? h[1] * (hue > 312 ? 1f : 1.15f) : h[1] * 1.1f) * extra(col, 4), h[2] * extra(col, 5), a));
            else o.setRGB(x, y, rgb((Float) col[1], Math.min(h[1], 0.3f) * 0.9f * Math.min(1, extra(col, 4)), h[2] * Math.max(0.7f, Math.min(1, extra(col, 5))), a));
        }
        return o;
    }

    static byte[] png(BufferedImage i) throws IOException { ByteArrayOutputStream b = new ByteArrayOutputStream(); ImageIO.write(i, "png", b); return b.toByteArray(); }

    public static void main(String[] arg) throws Exception {
        Path zip = Paths.get(arg[2]);
        Map<String, byte[]> all = new LinkedHashMap<>();
        // Old zips have names like f\00001.png. Always turn them round here: on 2026-12-24 they were not recognised, the new pictures
        // got the same numbers as the old ones and 1525 preinstalled textures showed a wrong picture. The f\ ones are the originals: they win.
        Set<String> orig = new HashSet<>();
        try (ZipInputStream z = new ZipInputStream(Files.newInputStream(zip), StandardCharsets.UTF_8)) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                String n = e.getName().replace('\\', '/');
                byte[] b = z.readAllBytes();
                if (e.getName().indexOf('\\') >= 0) { orig.add(n); all.put(n, b); } else if (!orig.contains(n)) all.put(n, b);
            }
        }
        List<String> names = new ArrayList<>(), files = new ArrayList<>();
        Set<String> old = new HashSet<>();
        for (String l : new String(all.get("names.txt"), StandardCharsets.UTF_8).split("\n")) { if (l.isBlank()) continue; if (l.split("\t")[2].startsWith("Linked ") || l.split("\t")[2].startsWith("Premium ") || l.startsWith("n")) old.add(l.split("\t")[0]); else names.add(l); }
        Set<String> used = new HashSet<>();
        for (String l : new String(all.get("files.txt"), StandardCharsets.UTF_8).split("\n")) { if (l.isBlank() || l.startsWith("#") || old.contains(l.substring(0, l.indexOf('/')))) continue; files.add(l); used.add(l.trim().split("\t")[1]); }
        all.keySet().removeIf(k -> k.startsWith("f/") && !used.contains(k));
        int next = 0; for (String k : all.keySet()) if (k.startsWith("f/")) next = Math.max(next, Integer.parseInt(k.replaceAll("\\D", "")) + 1);

        BufferedImage own = ImageIO.read(new File(arg[1]));
        List<List<BufferedImage>> sheet = new ArrayList<>();
        int id = 0, pics = 0;
        try (ZipFile mc = new ZipFile(arg[0])) {
            for (int k = 0; k < COL.length + PREMIUM.length; k++) sheet.add(new ArrayList<>());
            for (int part = 0; part < 3; part++) for (int it = part == 2 ? FREE_FROM : -1; it < (part == 0 ? LINKED_ITEMS + 1 : ITEMS.length); it++) for (int k0 = 0; k0 < (part == 0 ? COL : PREMIUM).length; k0++) {
                Object[] cl = (part == 0 ? COL : PREMIUM)[k0];
                int at = part == 0 && it == LINKED_ITEMS ? FREE_FROM : it;   // Linked: the first eight and the trident
                int k = part == 0 ? k0 : COL.length + k0;
                if (part > 0 && it == (part == 2 ? FREE_FROM : -1) && k0 == 0) id = 0;
                String p = String.format(part == 0 ? "l%03d" : part == 1 ? "m%03d" : "n%03d", id++), item = it < 0 ? "crystal" : (String) ITEMS[at][0];
                names.add(p + "\t" + item + (part == 0 ? "\tLinked " : part == 1 ? "\tPremium " : "\t" + item.substring(0, 1).toUpperCase() + item.substring(1) + " ") + cl[0]);
                Map<String, byte[]> out = new LinkedHashMap<>();
                if (it < 0) {
                    BufferedImage icon = crystal(read(mc, "item/end_crystal"), cl, false), ent = crystal(own, cl, true);
                    out.put("item/end_crystal.png", png(icon)); out.put("entity/end_crystal/end_crystal.png", png(ent));
                    out.put("entity/end_crystal/end_crystal_beam.png", png(paint(List.of(read(mc, "entity/end_crystal/end_crystal_beam")), cl, 1f, false).get(0)));
                    sheet.get(k).add(icon); sheet.get(k).add(ent);
                } else {
                    List<BufferedImage> in = new ArrayList<>();
                    for (int q = 3; q < ITEMS[at].length; q++) in.add(read(mc, (String) ITEMS[at][q]));
                    List<BufferedImage> done = paint(in, cl, (Float) ITEMS[at][1], (Boolean) ITEMS[at][2]);
                    for (int q = 0; q < done.size(); q++) {
                        out.put(ITEMS[at][q + 3] + ".png", png(done.get(q)));
                        ZipEntry m = mc.getEntry("assets/minecraft/textures/" + ITEMS[at][q + 3] + ".png.mcmeta");
                        if (m != null) out.put(ITEMS[at][q + 3] + ".png.mcmeta", mc.getInputStream(m).readAllBytes());
                        if (q < 2 && part < 2) sheet.get(k).add(done.get(q));
                    }
                }
                for (Map.Entry<String, byte[]> e : out.entrySet()) {
                    String f = String.format("f/%05d.%s", next++, e.getKey().endsWith("mcmeta") ? "mcmeta" : "png");
                    if (all.put(f, e.getValue()) != null) throw new IOException("number used twice: " + f);
                    files.add(p + "/textures/" + e.getKey() + "\t" + f); pics++;
                    if (e.getKey().equals("entity/trident.png")) files.add(p + "/textures/entity/trident/trident.png\t" + f);   // its place since 26.1
                }
            }
        }
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        for (Map.Entry<String, byte[]> e : all.entrySet()) if (e.getKey().startsWith("f/")) md.update(e.getValue());
        md.update(String.join("\n", files).getBytes(StandardCharsets.UTF_8)); md.update(String.join("\n", names).getBytes(StandardCharsets.UTF_8));
        StringBuilder hx = new StringBuilder("#"); for (byte b : md.digest()) hx.append(String.format("%02x", b));
        all.put("names.txt", (String.join("\n", names) + "\n").getBytes(StandardCharsets.UTF_8));
        all.put("files.txt", (hx + "\n" + String.join("\n", files) + "\n").getBytes(StandardCharsets.UTF_8));
        Path tmp = zip.resolveSibling("preinstalled.tmp");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(tmp), StandardCharsets.UTF_8)) {
            z.setLevel(9);
            for (Map.Entry<String, byte[]> e : all.entrySet()) { ZipEntry n = new ZipEntry(e.getKey()); n.setTime(315532800000L); z.putNextEntry(n); z.write(e.getValue()); z.closeEntry(); }
        }
        Files.move(tmp, zip, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("sets " + names.size() + ", Linked + Premium, last id " + id + ", new files " + pics + ", " + Files.size(zip) / 1024 + " KB");
        if (arg.length > 3) {
            int n = sheet.get(COL.length).size(), rows = sheet.size(); BufferedImage s = new BufferedImage(n * 100, rows * 100, BufferedImage.TYPE_INT_RGB); Graphics2D g = s.createGraphics(); g.setColor(new Color(0x2A2E3A)); g.fillRect(0, 0, s.getWidth(), s.getHeight());
            for (int k = 0; k < rows; k++) for (int i = 0; i < sheet.get(k).size(); i++) { BufferedImage b = sheet.get(k).get(i); int w = 92, h = b.getHeight() > b.getWidth() ? 92 : 92 * b.getHeight() / b.getWidth(); int sh = b.getHeight() > b.getWidth() ? b.getWidth() : b.getHeight(); g.drawImage(b, i * 100 + 4, k * 100 + 4, i * 100 + 4 + w, k * 100 + 4 + h, 0, 0, b.getWidth(), sh, null); }
            ImageIO.write(s, "png", new File(arg[3]));
        }
    }

    static BufferedImage read(ZipFile mc, String p) throws IOException {
        ZipEntry e = mc.getEntry("assets/minecraft/textures/" + p + ".png");
        if (e == null) throw new FileNotFoundException(p);
        BufferedImage i = ImageIO.read(mc.getInputStream(e)), o = new BufferedImage(i.getWidth(), i.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(i, 0, 0, null);
        return o;
    }

    /** Brightness -> colour ladder, the same scale for all pictures of an item. */
    static List<BufferedImage> paint(List<BufferedImage> in, Object[] col, float top, boolean onlyColoured) {
        float lo = 1, hi = 0;
        for (BufferedImage b : in) for (int y = 0; y < b.getHeight(); y++) for (int x = 0; x < b.getWidth(); x++) { int c = b.getRGB(x, y); if (c >>> 24 < 20 || onlyColoured && hsb(c)[1] < 0.25f) continue; float l = lum(c); lo = Math.min(lo, l); hi = Math.max(hi, l); }
        List<BufferedImage> r = new ArrayList<>();
        for (BufferedImage b : in) {
            BufferedImage o = new BufferedImage(b.getWidth(), b.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < b.getHeight(); y++) for (int x = 0; x < b.getWidth(); x++) {
                int c = b.getRGB(x, y);
                if (c >>> 24 == 0) continue;
                o.setRGB(x, y, onlyColoured && hsb(c)[1] < 0.25f ? c : ladder(col, 0.06f + 0.94f * (lum(c) - lo) / Math.max(0.01f, hi - lo) * top, c >>> 24));
            }
            r.add(o);
        }
        return r;
    }
}