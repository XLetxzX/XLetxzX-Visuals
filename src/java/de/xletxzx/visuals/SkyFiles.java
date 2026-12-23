package de.xletxzx.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Custom Sky: the big pictures (7 MB) are not in the jar (user 2026-12-23: the mod was too big). A sky is loaded from our
 * own GitHub project when it is chosen for the first time and stays in the config folder, after that no internet is needed.
 * Nothing about the player is sent. skies/files.txt in the jar (written by build.gradle) has the SHA-256 of every picture:
 * a file that is not exactly ours is never used.
 */
final class SkyFiles {
    private SkyFiles() {}

    private static final String REPO = "https://raw.githubusercontent.com/XLetxzX/XLetxzX-Visuals/", DIR = "/src/res/assets/xletxzx/skies/";
    /** First the state of the day this was made (never changes), then the newest one (when the skies were painted new). */
    private static final String[] FROM = {"523f7c562bd06bff1030ed3f681143e94114f4e0", "main"};

    private static HttpClient client;
    private static Map<String, String> sums;

    private static Map<String, String> sums() throws IOException {
        if (sums == null) {
            Map<String, String> m = new HashMap<>();
            try (InputStream in = SkyArt.open("files.txt")) {
                if (in == null) throw new IOException("list of the sky pictures is missing");
                for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\r?\\n")) {
                    int i = l.indexOf(' ');
                    if (i > 0) m.put(l.substring(0, i), l.substring(i + 1).trim());
                }
            }
            sums = m;
        }
        return sums;
    }

    private static String sha(byte[] b) throws IOException {
        try {
            StringBuilder s = new StringBuilder();
            for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }

    /** The big picture of a sky. Only on the sky thread: it may have to be loaded first. */
    static InputStream open(String name) throws IOException {
        String want = sums().get(name);
        if (want == null) throw new java.io.FileNotFoundException(name);
        Path f = FabricLoader.getInstance().getConfigDir().resolve("xletxzx_skies").resolve(want.substring(0, 24) + ".jpg");
        try {
            if (Files.isRegularFile(f)) {
                byte[] b = Files.readAllBytes(f);
                if (sha(b).equals(want)) return new ByteArrayInputStream(b);
            }
        } catch (IOException ignored) {}   // not readable: load it again
        byte[] b = load(name, want);
        try {
            Files.createDirectories(f.getParent());
            Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
            Files.write(tmp, b);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { System.err.println("[XLetxzX] sky picture not saved: " + e); }
        return new ByteArrayInputStream(b);
    }

    private static byte[] load(String name, String want) throws IOException {
        if (client == null) client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
        String why = "";
        for (String from : FROM) {
            try {
                HttpResponse<byte[]> r = client.send(HttpRequest.newBuilder(URI.create(REPO + from + DIR + name)).timeout(Duration.ofSeconds(20)).build(),
                    HttpResponse.BodyHandlers.ofByteArray());
                if (r.statusCode() != 200) { why = "answer " + r.statusCode(); continue; }
                if (sha(r.body()).equals(want)) return r.body();
                why = "another picture than expected";
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("stopped");
            } catch (IOException e) { why = String.valueOf(e); }
        }
        throw new IOException("sky picture " + name + " not loaded: " + why);
    }
}