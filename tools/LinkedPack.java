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
 * Run: java tools/LinkedPack.java <minecraft client jar> tools/linked_crystal.png src/res/xletxzx_pre/preinstalled.zip [sheet.png]
 */
public class LinkedPack {
    /** name, hue of the light part, hue of the runes, how strong (0..1) */
    static final Object[][] COL = {{"pink", 286f, 326f, 0.62f}, {"blau", 200f, 226f, 0.62f}, {"rot", 2f, 348f, 0.66f}, {"grün", 146f, 164f, 0.60f}, {"gold", 46f, 26f, 0.66f}};
    /** folder, brightest step of the colour ladder, only coloured pixels, textures */
    static final Object[][] ITEMS = {
        {"anchor", 1f, false, "block/respawn_anchor_top", "block/respawn_anchor_side4", "block/respawn_anchor_top_off", "block/respawn_anchor_side0", "block/respawn_anchor_side1", "block/respawn_anchor_side2", "block/respawn_anchor_side3", "block/respawn_anchor_bottom"},
        {"glowstone", 1f, false, "block/glowstone"},
        {"obsidian", 0.62f, false, "block/obsidian"},
        {"totem", 1f, false, "item/totem_of_undying"},
        {"pearl", 0.95f, false, "item/ender_pearl"},
        {"gold apple", 1f, true, "item/golden_apple"},
        {"xp bottle", 1f, true, "item/experience_bottle"},
        {"netherite sword", 0.9f, false, "item/netherite_sword"}};

    static int rgb(float h, float s, float v, int a) { return (a << 24) | (Color.HSBtoRGB(((h % 360) + 360) % 360 / 360f, Math.max(0, Math.min(1, s)), Math.max(0, Math.min(1, v))) & 0xFFFFFF); }
    static float lum(int c) { return (((c >> 16) & 255) * 0.3f + ((c >> 8) & 255) * 0.59f + (c & 255) * 0.11f) / 255f; }
    static float[] hsb(int c) { return Color.RGBtoHSB((c >> 16) & 255, (c >> 8) & 255, c & 255, null); }

    /** Colour ladder: nearly black - deep rune colour - light colour - nearly white. */
    static int ladder(Object[] col, float t, int a) {
        float hl = (Float) col[1], hr = (Float) col[2], s = (Float) col[3];
        int[] st = {rgb(hr, 0.72f, 0.10f, 255), rgb(hr, 0.85f, 0.42f, 255), rgb(hr, 0.80f, 0.86f, 255), rgb(hl, s, 1f, 255), rgb(hl, 0.10f, 1f, 255)};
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
            else if (h[1] > 0.2f && hue > 255 && hue < 350) o.setRGB(x, y, rgb(hue > 312 ? (Float) col[2] : (Float) col[1], own ? h[1] * (hue > 312 ? 1f : 1.15f) : h[1] * 1.1f, h[2], a));
            else o.setRGB(x, y, rgb((Float) col[1], Math.min(h[1], 0.3f) * 0.9f, h[2], a));
        }
        return o;
    }

    static byte[] png(BufferedImage i) throws IOException { ByteArrayOutputStream b = new ByteArrayOutputStream(); ImageIO.write(i, "png", b); return b.toByteArray(); }

    public static void main(String[] arg) throws Exception {
        Path zip = Paths.get(arg[2]);
        Map<String, byte[]> all = new LinkedHashMap<>();
        try (ZipInputStream z = new ZipInputStream(Files.newInputStream(zip), StandardCharsets.UTF_8)) { for (ZipEntry e; (e = z.getNextEntry()) != null; ) if (!e.isDirectory()) all.put(e.getName(), z.readAllBytes()); }
        List<String> names = new ArrayList<>(), files = new ArrayList<>();
        Set<String> old = new HashSet<>();
        for (String l : new String(all.get("names.txt"), StandardCharsets.UTF_8).split("\n")) { if (l.isBlank()) continue; if (l.split("\t")[2].startsWith("Linked ")) old.add(l.split("\t")[0]); else names.add(l); }
        Set<String> used = new HashSet<>();
        for (String l : new String(all.get("files.txt"), StandardCharsets.UTF_8).split("\n")) { if (l.isBlank() || l.startsWith("#") || old.contains(l.substring(0, l.indexOf('/')))) continue; files.add(l); used.add(l.trim().split("\t")[1]); }
        all.keySet().removeIf(k -> k.startsWith("f/") && !used.contains(k));
        int next = 0; for (String k : all.keySet()) if (k.startsWith("f/")) next = Math.max(next, Integer.parseInt(k.replaceAll("\\D", "")) + 1);

        BufferedImage own = ImageIO.read(new File(arg[1]));
        List<List<BufferedImage>> sheet = new ArrayList<>();
        int id = 0, pics = 0;
        try (ZipFile mc = new ZipFile(arg[0])) {
            for (int k = 0; k < COL.length; k++) sheet.add(new ArrayList<>());
            for (int it = -1; it < ITEMS.length; it++) for (int k = 0; k < COL.length; k++) {
                String p = String.format("l%03d", id++), item = it < 0 ? "crystal" : (String) ITEMS[it][0];
                names.add(p + "\t" + item + "\tLinked " + COL[k][0]);
                Map<String, byte[]> out = new LinkedHashMap<>();
                if (it < 0) {
                    BufferedImage icon = crystal(read(mc, "item/end_crystal"), COL[k], false), ent = crystal(own, COL[k], true);
                    out.put("item/end_crystal.png", png(icon)); out.put("entity/end_crystal/end_crystal.png", png(ent));
                    out.put("entity/end_crystal/end_crystal_beam.png", png(paint(List.of(read(mc, "entity/end_crystal/end_crystal_beam")), COL[k], 1f, false).get(0)));
                    sheet.get(k).add(icon); sheet.get(k).add(ent);
                } else {
                    List<BufferedImage> in = new ArrayList<>();
                    for (int q = 3; q < ITEMS[it].length; q++) in.add(read(mc, (String) ITEMS[it][q]));
                    List<BufferedImage> done = paint(in, COL[k], (Float) ITEMS[it][1], (Boolean) ITEMS[it][2]);
                    for (int q = 0; q < done.size(); q++) {
                        out.put(ITEMS[it][q + 3] + ".png", png(done.get(q)));
                        ZipEntry m = mc.getEntry("assets/minecraft/textures/" + ITEMS[it][q + 3] + ".png.mcmeta");
                        if (m != null) out.put(ITEMS[it][q + 3] + ".png.mcmeta", mc.getInputStream(m).readAllBytes());
                        if (q < 2) sheet.get(k).add(done.get(q));
                    }
                }
                for (Map.Entry<String, byte[]> e : out.entrySet()) {
                    String f = String.format("f/%05d.%s", next++, e.getKey().endsWith("mcmeta") ? "mcmeta" : "png");
                    all.put(f, e.getValue()); files.add(p + "/textures/" + e.getKey() + "\t" + f); pics++;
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
        System.out.println("sets " + names.size() + ", linked " + id + ", new files " + pics + ", " + Files.size(zip) / 1024 + " KB");
        if (arg.length > 3) {
            int n = sheet.get(0).size(); BufferedImage s = new BufferedImage(n * 100, COL.length * 100, BufferedImage.TYPE_INT_RGB); Graphics2D g = s.createGraphics(); g.setColor(new Color(0x2A2E3A)); g.fillRect(0, 0, s.getWidth(), s.getHeight());
            for (int k = 0; k < COL.length; k++) for (int i = 0; i < n; i++) { BufferedImage b = sheet.get(k).get(i); int w = 92, h = b.getHeight() > b.getWidth() ? 92 : 92 * b.getHeight() / b.getWidth(); int sh = b.getHeight() > b.getWidth() ? b.getWidth() : b.getHeight(); g.drawImage(b, i * 100 + 4, k * 100 + 4, i * 100 + 4 + w, k * 100 + 4 + h, 0, 0, b.getWidth(), sh, null); }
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