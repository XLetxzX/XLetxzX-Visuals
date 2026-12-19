package de.xletxzx.visuals;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * The owner's settings as the start settings for every player (made by tools/make-defaults.ps1, without Protection /
 * online counter, own packs, own pictures, presets, language and menu key). Taken over one time per DEF_VER: by new
 * players and by everyone after the update. A setting that cannot be read is skipped, the player's one stays.
 */
public final class OwnerDefaults {
    /** 1 = everyone got the owner's settings (build 2026-12-18). 2 = only the Owner jar keeps them, everyone else is back on standard. */
    public static final int DEF_VER = 2;

    private OwnerDefaults() {}

    /**
     * Called once per DEF_VER from the configs. Owner jar: a fresh config gets the owner's settings. Normal jar: who got
     * the owner's settings with version 1 goes back to the standard settings, but only where the setting is still the
     * owner's one (what the player changed himself stays).
     */
    public static void update(Object target, String name, Gson gson, int had) {
        if (OnlineCounter.ownerBuild()) { if (had == 0) apply(target, name, gson); }
        else if (had == 1) undo(target, name, gson);
    }

    private static JsonObject read(String name) {
        try (InputStream in = OwnerDefaults.class.getResourceAsStream("/xletxzx_defaults/" + name)) {
            if (in == null) return null;
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            System.err.println("[XLetxzX] start settings not readable: " + e);
            return null;
        }
    }

    /** Every setting that is still exactly the owner's one goes back to the standard value. */
    static void undo(Object target, String name, Gson gson) {
        JsonObject d = read(name);
        if (d == null) return;
        JsonObject cur, std;
        try {
            cur = gson.toJsonTree(target).getAsJsonObject();
            java.lang.reflect.Constructor<?> c = target.getClass().getDeclaredConstructor();
            c.setAccessible(true);
            std = gson.toJsonTree(c.newInstance()).getAsJsonObject();
        } catch (Throwable t) {
            System.err.println("[XLetxzX] standard settings not readable: " + t);
            return;
        }
        int n = 0;
        for (Map.Entry<String, JsonElement> e : d.entrySet()) {
            try {
                Field f = target.getClass().getField(e.getKey());
                if (Modifier.isStatic(f.getModifiers()) || Modifier.isFinal(f.getModifiers())) continue;
                JsonElement own = e.getValue(), now = cur.get(e.getKey()), def = std.get(e.getKey());
                if (now == null || def == null) continue;
                JsonElement v;
                if (own.isJsonObject() && now.isJsonObject() && def.isJsonObject()) {
                    JsonObject m = now.getAsJsonObject().deepCopy();
                    boolean ch = false;
                    for (Map.Entry<String, JsonElement> s : own.getAsJsonObject().entrySet()) {
                        JsonElement sn = m.get(s.getKey()), sd = def.getAsJsonObject().get(s.getKey());
                        if (sd != null && s.getValue().equals(sn) && !sd.equals(sn)) { m.add(s.getKey(), sd); ch = true; }
                    }
                    if (!ch) continue;
                    v = m;
                } else if (own.equals(now) && !def.equals(now)) v = def;
                else continue;
                Object val = gson.fromJson(v, f.getGenericType());
                if (val != null || !f.getType().isPrimitive()) { f.set(target, val); n++; }
            } catch (Throwable t) {
                System.err.println("[XLetxzX] standard setting skipped: " + e.getKey() + " (" + t + ")");
            }
        }
        System.out.println("[XLetxzX] back to standard settings: " + n + " (" + name + ")");
    }

    /** Puts the settings of /xletxzx_defaults/<name> into target. Objects are merged one level deep. */
    public static void apply(Object target, String name, Gson gson) {
        JsonObject d;
        try (InputStream in = OwnerDefaults.class.getResourceAsStream("/xletxzx_defaults/" + name)) {
            if (in == null) return;
            d = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            System.err.println("[XLetxzX] start settings not readable: " + e);
            return;
        }
        JsonObject cur = gson.toJsonTree(target).getAsJsonObject();
        int ok = 0;
        for (Map.Entry<String, JsonElement> e : d.entrySet()) {
            try {
                Field f = target.getClass().getField(e.getKey());
                if (Modifier.isStatic(f.getModifiers()) || Modifier.isFinal(f.getModifiers())) continue;
                JsonElement v = e.getValue();
                JsonElement old = cur.get(e.getKey());
                if (v.isJsonObject() && old != null && old.isJsonObject()) {
                    JsonObject m = old.getAsJsonObject().deepCopy();
                    for (Map.Entry<String, JsonElement> s : v.getAsJsonObject().entrySet()) m.add(s.getKey(), s.getValue());
                    v = m;
                }
                Object val = gson.fromJson(v, f.getGenericType());
                if (val != null || !f.getType().isPrimitive()) { f.set(target, val); ok++; }
            } catch (Throwable t) {
                System.err.println("[XLetxzX] start setting skipped: " + e.getKey() + " (" + t + ")");
            }
        }
        System.out.println("[XLetxzX] start settings taken over: " + ok + " of " + d.size() + " (" + name + ")");
    }
}
