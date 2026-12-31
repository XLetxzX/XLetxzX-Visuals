package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Translates the mod's English texts into the selected game language (de, es, pl, fr, it). */
public final class Tr {
    private Tr() {}

    private static final String[] CODES = {"de", "es", "pl", "fr", "it", "ru"};
    private static final Map<String, String[]> TABLE = new HashMap<>();
    private static boolean loaded;

    private static void load() {
        loaded = true;
        try (InputStream in = Tr.class.getResourceAsStream("/xletxzx_lang.txt")) {
            if (in == null) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split("\\|", -1);
                if (p.length >= 6) TABLE.put(p[0], new String[]{p[1], p[2], p[3], p[4], p[5], p.length > 6 ? p[6] : ""});
            }
        } catch (Exception e) {
            System.err.println("[XLetxzX] Could not load translations: " + e);
        }
    }

    private static int lang() {
        try {
            String c = Minecraft.getInstance().options.languageCode;
            if (c == null || c.length() < 2) return -1;
            String p = c.substring(0, 2).toLowerCase();
            for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(p)) return i;
        } catch (Throwable ignored) {}
        return -1;
    }

    private static String look(String s, int l) {
        String[] v = TABLE.get(s);
        return v == null || v[l].isEmpty() ? null : v[l];
    }

    /** A path on this PC (C:/Users/..., also with "ext:" in front). */
    private static final java.util.regex.Pattern PATH = java.util.regex.Pattern.compile("(?<![A-Za-z])ext:(?=[A-Za-z]:|/)[^\\n]*|(?<![A-Za-z])[A-Za-z]:[/\\\\][^\\n]*");

    /** Never shows a path on this PC: only the name of the file or folder at its end is left. Every text goes through here. */
    public static String clean(String s) {
        if (s == null || !(s.contains(":/") || s.contains(":\\") || s.contains("ext:"))) return s;
        java.util.regex.Matcher m = PATH.matcher(s);
        if (!m.find()) return s;
        return s.substring(0, m.start()) + fileName(m.group());
    }

    /** Nice name of a file: no folders, no .zip, no colour codes. */
    public static String fileName(String path) {
        String n = path;
        while (n.endsWith("/") || n.endsWith("\\")) n = n.substring(0, n.length() - 1);
        n = n.substring(Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\')) + 1);
        if (n.startsWith("ext:")) n = n.substring(4);
        if (n.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) n = n.substring(0, n.length() - 4);
        String c = PackFiles.clean(n.replace('_', ' '));
        return c.isEmpty() ? n : c;
    }

    /** Public entry for the menu part: translated text, or the input if there is no translation. */
    public static String t(String s) {
        if (s == null || s.length() < 2) return s;
        s = clean(s);
        if (!loaded) load();
        int l = lang();
        if (l < 0) return s;
        String r = look(s, l);
        if (r != null) return r;
        // trailing ": " / ":" labels
        String suf = "";
        String core = s;
        if (core.endsWith(": ")) { suf = ": "; core = core.substring(0, core.length() - 2); }
        else if (core.endsWith(":")) { suf = ":"; core = core.substring(0, core.length() - 1); }
        else if (core.endsWith("...")) { suf = "..."; core = core.substring(0, core.length() - 3); }
        else if (core.endsWith(".")) { suf = "."; core = core.substring(0, core.length() - 1); }
        if (!suf.isEmpty()) {
            r = look(core, l);
            if (r != null) return r + suf;
        }
        // leading number: "5 modules on"
        int i = 0;
        while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '/')) i++;
        if (i > 0 && i < s.length()) {
            r = look(s.substring(i).trim(), l);
            if (r != null) return s.substring(0, i) + " " + r;
        }
        // text followed by a value: "Results for ..." and "Scaling 3"
        for (String key : new String[]{"Results for ", "Added texture pack ", "Imported ", "Could not build the pack: ", "Load failed: ", "Save failed: ", "Import failed: ", "Download failed: ", "Could not open the folder: "}) {
            if (s.startsWith(key)) {
                r = look(key.trim(), l);
                if (r == null) r = look(key, l);
                if (r != null) return r + " " + s.substring(key.length());
            }
        }
        // "Now: Sparkles": the word in front of the value, and the value too when it is known
        i = s.indexOf(": ");
        if (i > 1 && i < 40) {
            r = look(s.substring(0, i), l);
            if (r != null) {
                String v = s.substring(i + 2), tv = v.isEmpty() ? null : look(v, l);
                return r + ": " + (tv != null ? tv : v);
            }
        }
        r = item(s);
        return r != null ? r : s;
    }

    private static final Map<String, String> ITEM = new HashMap<>();
    private static Object itemLang;

    /** "Ender Chest", "Obsidian" ...: Minecraft knows these names in every language, so nobody has to write them down again. */
    private static String item(String s) {
        if (s.length() > 28 || !Character.isUpperCase(s.charAt(0))) return null;
        net.minecraft.locale.Language now = net.minecraft.locale.Language.getInstance();
        if (now != itemLang || ITEM.size() > 4000) { ITEM.clear(); itemLang = now; }
        String r = ITEM.get(s);
        if (r == null) {
            r = "";
            boolean ok = true;
            for (int i = 0; i < s.length() && ok; i++) { char c = s.charAt(i); ok = c == ' ' || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z'; }
            if (ok) for (String k : new String[]{"item.minecraft.", "block.minecraft."}) {
                k += s.toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
                if (now.has(k)) { r = now.getOrDefault(k); break; }
            }
            ITEM.put(s, r);
        }
        return r.isEmpty() ? null : r;
    }
}
