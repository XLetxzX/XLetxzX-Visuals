package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Which sky is really on the screen right now (user 2026-12-23): Custom Sky, the pack that is drawn, another sky mod or
 * Minecraft's own sky. It asks the code that draws, it does not guess from the list of packs.
 */
final class SkyNow {
    private SkyNow() {}

    static final int NORMAL = 0, CUSTOM = 1, PACK = 2, OTHER = 3;

    /** kind = NORMAL ..., name = what the player reads, note = why it is so (or ""). */
    record Info(int kind, String name, String note) {}

    private static Info last = new Info(NORMAL, "Normal Minecraft sky", "");
    private static long at;

    /** Asked by the menu in every frame, looked up four times per second. */
    static Info get() {
        long now = System.currentTimeMillis();
        if (now - at > 250) {
            at = now;
            try { last = find(); } catch (Throwable t) { last = new Info(NORMAL, "Normal Minecraft sky", ""); }
        }
        return last;
    }

    private static Info find() {
        Minecraft mc = Minecraft.getInstance();
        boolean in = mc.level != null, end = in && mc.level.dimension() == Level.END;
        if (in && mc.level.dimension() == Level.NETHER) return new Info(NORMAL, "Nether", "There is no sky here.");
        String why = "";
        if (CustomSky.on() && !end) {
            String name = SkyArt.NAMES[CustomSky.chosen()];
            if (!in) return new Info(CUSTOM, name, "");
            int st = CustomSky.state();
            if (CustomSky.active()) return new Info(CUSTOM, SkyArt.NAMES[CustomSky.shown], st == 0 ? "" : st == 1 ? name + " is loading ..." : name + ": no internet");
            why = st == 1 ? name + " is loading ..." : st == 2 ? name + ": no internet" : "";
        }
        if (SkyPacks.otherMod()) {
            String mod = Skys.skyboxify() ? "Skyboxify" : Skys.otherSkyMod(), p = highest(mc);
            return p == null ? new Info(NORMAL, normal(end), why) : new Info(OTHER, p, why.isEmpty() ? "Drawn by " + mod : why);
        }
        if (!SkyPacks.on()) return new Info(NORMAL, normal(end), why.isEmpty() && highest(mc) != null ? "Sky packs are off" : why);
        if (!in) {
            String p = highest(mc);
            return p == null ? new Info(NORMAL, normal(false), "") : new Info(PACK, p, "");
        }
        String id = SkyPacks.current(end ? 1 : 0);
        if (id == null) return new Info(NORMAL, normal(end), why.isEmpty() && SkyPacks.foreign() != null ? name(SkyPacks.foreign()) + " needs FabricSkyBoxes" : why);
        if (SkyPacks.active()) return new Info(PACK, name(id), why);
        return new Info(NORMAL, normal(end), why.isEmpty() ? name(id) + (SkyPacks.loading() ? " is loading ..." : " has no sky for this moment") : why);
    }

    private static String normal(boolean end) { return end ? "Normal End sky" : "Normal Minecraft sky"; }

    /** The highest pack with a sky that is switched on (the later one lies on top). */
    private static String highest(Minecraft mc) {
        if (!Skys.scanned && !Skys.scanning) Skys.rescan();
        String cur = null;
        List<PackManager.Pack> list = Skys.found;
        for (String id : new ArrayList<>(mc.getResourcePackRepository().getSelectedIds()))
            for (PackManager.Pack p : list) if (p.id().equals(id)) cur = p.name;
        return cur;
    }

    /** "file/My Sky.zip" -> "My Sky"; the pack of a server has only a long number as its name. */
    private static String name(String id) {
        for (PackManager.Pack p : Skys.found) if (p.id().equals(id)) return p.name;
        if (id.startsWith("server/")) return "Sky of the server";
        String s = id.startsWith("file/") ? id.substring(5) : id;
        if (s.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) s = s.substring(0, s.length() - 4);
        return s.replaceAll("\u00a7.", "").trim();
    }
}