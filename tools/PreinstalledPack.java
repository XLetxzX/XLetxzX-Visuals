import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Builds src/res/xletxzx_pre/preinstalled.zip (a normal zip: names.txt, files.txt, f/*.png) from a folder of item folders (one zip per texture set).
 * Only assets/minecraft/textures/** (.png, .png.mcmeta) is taken. PNGs are made smaller WITHOUT changing a pixel
 * (palette PNG when there are at most 256 colours, else re-encoded; the smallest exact one wins), and every
 * identical file is stored only once.
 * Run: java tools/PreinstalledPack.java <source folder> src/res/xletxzx_pre/preinstalled.zip
 */
public class PreinstalledPack {
    public static void main(String[] a) throws Exception {
        if (a[0].equals("--from-bin")) { fromBin(Paths.get(a[1]), Paths.get(a[2])); return; }
        Path src = Paths.get(a[0]), out = Paths.get(a[1]);
        List<byte[]> blobs = new ArrayList<>();
        Map<String, Integer> byHash = new HashMap<>();
        Map<String, byte[]> optCache = new HashMap<>();
        List<String> paths = new ArrayList<>();
        List<Integer> refs = new ArrayList<>();
        StringBuilder names = new StringBuilder();
        long before = 0;
        int i = 0;
        List<Path> items = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(src)) { for (Path p : ds) if (Files.isDirectory(p)) items.add(p); }
        items.sort(Comparator.comparing(p -> p.getFileName().toString()));
        for (Path item : items) {
            List<Path> zips = new ArrayList<>();
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(item, "*.zip")) { for (Path p : ds) zips.add(p); }
            zips.sort(Comparator.comparing(p -> p.getFileName().toString()));
            for (Path zp : zips) {
                String id = String.format("p%03d", i);
                int n = 0;
                try (ZipFile z = new ZipFile(zp.toFile(), StandardCharsets.UTF_8)) {
                    for (ZipEntry e : Collections.list(z.entries())) {
                        String p = e.getName().replace('\\', '/');
                        int k = p.indexOf("assets/minecraft/textures/");
                        if (k < 0 || e.isDirectory() || !(p.endsWith(".png") || p.endsWith(".png.mcmeta"))) continue;
                        byte[] b;
                        try (InputStream in = z.getInputStream(e)) { b = in.readAllBytes(); }
                        if (b.length == 0) continue;
                        before += b.length;
                        String raw = hash(b);
                        byte[] o = optCache.get(raw);
                        if (o == null) { o = p.endsWith(".png") ? smallest(b) : b; optCache.put(raw, o); }
                        String h = hash(o);
                        Integer bi = byHash.get(h);
                        if (bi == null) { bi = blobs.size(); blobs.add(o); byHash.put(h, bi); }
                        paths.add(id + "/" + p.substring(k + "assets/minecraft/".length()));
                        refs.add(bi);
                        n++;
                    }
                }
                if (n == 0) continue;
                String name = zp.getFileName().toString().replaceFirst("\\.zip$", "");
                name = name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
                names.append(id).append('\t').append(item.getFileName()).append('\t').append(name).append('\n');
                i++;
            }
        }
        List<String> exts = new ArrayList<>();
        for (int j = 0; j < blobs.size(); j++) exts.add(null);
        for (int j = 0; j < paths.size(); j++) if (exts.get(refs.get(j)) == null) exts.set(refs.get(j), paths.get(j).endsWith(".mcmeta") ? ".mcmeta" : ".png");
        long after = write(out, names.toString(), blobs, exts, paths, refs);
        System.out.println(i + " sets, " + paths.size() + " files, " + blobs.size() + " unique; textures " + before / 1024 + " KB -> " + after / 1024 + " KB");
    }

    /**
     * Plain, readable layout (no own file format): out/names.txt, out/files.txt ("pNNN/textures/...<TAB>f/NNNNN.png"),
     * out/f/NNNNN.png|.mcmeta = normal PNG / mcmeta files. The first line of files.txt is a hash of everything, so the
     * game unpacks again only when something changed.
     */
    static long write(Path zipFile, String names, List<byte[]> blobs, List<String> exts, List<String> paths, List<Integer> refs) throws Exception {
        Path out = Files.createTempDirectory("xpre");
        long n = writeDir(out, names, blobs, exts, paths, refs);
        Files.deleteIfExists(zipFile);
        Files.createDirectories(zipFile.toAbsolutePath().getParent());
        try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(Files.newOutputStream(zipFile));
             java.util.stream.Stream<Path> s = Files.walk(out)) {
            z.setLevel(9);
            for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile).sorted()::iterator) {
                z.putNextEntry(new ZipEntry(out.relativize(p).toString().replace('\\', '/')));
                Files.copy(p, z);
                z.closeEntry();
            }
        }
        System.out.println("zip " + Files.size(zipFile) / 1024 + " KB");
        return n;
    }

    static long writeDir(Path out, String names, List<byte[]> blobs, List<String> exts, List<String> paths, List<Integer> refs) throws Exception {
        if (Files.exists(out)) try (java.util.stream.Stream<Path> s = Files.walk(out)) {
            for (Path p : (Iterable<Path>) s.sorted(Comparator.reverseOrder())::iterator) Files.delete(p);
        }
        Files.createDirectories(out.resolve("f"));
        MessageDigest all = MessageDigest.getInstance("SHA-1");
        long size = 0;
        List<String> fn = new ArrayList<>();
        for (int j = 0; j < blobs.size(); j++) {
            String f = String.format("f/%05d%s", j, exts.get(j) == null ? ".png" : exts.get(j));
            fn.add(f);
            Files.write(out.resolve(f), blobs.get(j));
            all.update(blobs.get(j));
            size += blobs.get(j).length;
        }
        StringBuilder idx = new StringBuilder();
        for (int j = 0; j < paths.size(); j++) idx.append(paths.get(j)).append('\t').append(fn.get(refs.get(j))).append('\n');
        all.update(names.getBytes(StandardCharsets.UTF_8));
        all.update(idx.toString().getBytes(StandardCharsets.UTF_8));
        Files.writeString(out.resolve("names.txt"), names, StandardCharsets.UTF_8);
        Files.writeString(out.resolve("files.txt"), "#" + HexFormat.of().formatHex(all.digest()) + "\n" + idx, StandardCharsets.UTF_8);
        return size;
    }

    /** One-time: turns an old preinstalled.bin ("XPRE1") into the plain layout. java PreinstalledPack.java --from-bin <bin> <out zip> */
    static void fromBin(Path bin, Path out) throws Exception {
        try (DataInputStream d = new DataInputStream(new BufferedInputStream(Files.newInputStream(bin)))) {
            byte[] magic = new byte[5];
            d.readFully(magic);
            if (!"XPRE1".equals(new String(magic, StandardCharsets.US_ASCII))) throw new IOException("bad bin");
            byte[] nm = new byte[d.readInt()];
            d.readFully(nm);
            List<byte[]> blobs = new ArrayList<>();
            int bc = d.readInt();
            for (int j = 0; j < bc; j++) { byte[] b = new byte[d.readInt()]; d.readFully(b); blobs.add(b); }
            List<String> paths = new ArrayList<>();
            List<Integer> refs = new ArrayList<>();
            List<String> exts = new ArrayList<>();
            for (int j = 0; j < bc; j++) exts.add(null);
            int n = d.readInt();
            for (int j = 0; j < n; j++) {
                String p = d.readUTF();
                int r = d.readInt();
                paths.add(p); refs.add(r);
                if (exts.get(r) == null) exts.set(r, p.endsWith(".mcmeta") ? ".mcmeta" : ".png");
            }
            long size = write(out, new String(nm, StandardCharsets.UTF_8), blobs, exts, paths, refs);
            System.out.println(n + " files, " + bc + " unique, " + size / 1024 + " KB");
        }
    }

    static String hash(byte[] b) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(b)); }

    /** The smallest PNG with exactly the same pixels (ARGB, also of see-through pixels). */
    static byte[] smallest(byte[] png) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
            if (img == null) return png;
            int w = img.getWidth(), h = img.getHeight();
            int[] px = img.getRGB(0, 0, w, h, null, 0, w);
            byte[] best = png;
            BufferedImage argb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            argb.setRGB(0, 0, w, h, px, 0, w);
            best = pick(best, write(argb), px, w, h);
            LinkedHashMap<Integer, Integer> pal = new LinkedHashMap<>();
            for (int c : px) { if (!pal.containsKey(c)) { if (pal.size() == 256) { pal = null; break; } pal.put(c, pal.size()); } }
            if (pal != null) {
                int s = pal.size(), bits = s <= 2 ? 1 : s <= 4 ? 2 : s <= 16 ? 4 : 8;
                int[] cols = new int[s];
                for (Map.Entry<Integer, Integer> en : pal.entrySet()) cols[en.getValue()] = en.getKey();
                byte[] r = new byte[s], g = new byte[s], bl = new byte[s], al = new byte[s];
                for (int j = 0; j < s; j++) { r[j] = (byte) (cols[j] >> 16); g[j] = (byte) (cols[j] >> 8); bl[j] = (byte) cols[j]; al[j] = (byte) (cols[j] >>> 24); }
                IndexColorModel cm = new IndexColorModel(bits, s, r, g, bl, al);
                BufferedImage ind = new BufferedImage(w, h, bits == 8 ? BufferedImage.TYPE_BYTE_INDEXED : BufferedImage.TYPE_BYTE_BINARY, cm);
                java.awt.image.WritableRaster wr = ind.getRaster();
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) wr.setSample(x, y, 0, pal.get(px[y * w + x]));
                best = pick(best, write(ind), px, w, h);
            }
            return best;
        } catch (Exception e) {
            return png;
        }
    }

    static byte[] pick(byte[] best, byte[] cand, int[] px, int w, int h) throws IOException {
        if (cand == null || cand.length >= best.length) return best;
        BufferedImage back = ImageIO.read(new ByteArrayInputStream(cand));
        if (back == null || back.getWidth() != w || back.getHeight() != h) return best;
        int[] q = back.getRGB(0, 0, w, h, null, 0, w);
        return Arrays.equals(px, q) ? cand : best;
    }

    static byte[] write(BufferedImage img) throws IOException {
        ImageWriter wr = ImageIO.getImageWritersByFormatName("png").next();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream os = new MemoryCacheImageOutputStream(bo)) {
            wr.setOutput(os);
            ImageWriteParam p = wr.getDefaultWriteParam();
            if (p.canWriteCompressed()) { p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(0f); }
            wr.write(null, new IIOImage(img, null, null), p);
        } finally { wr.dispose(); }
        return bo.toByteArray();
    }
}
