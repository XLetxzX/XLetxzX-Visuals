package de.xletxzx.visuals;

import java.util.ArrayList;
import java.util.List;

/**
 * Extras > Creator Code: whoever types in the code of a creator gets the creator's mod icon for two weeks, the code of
 * the owner stays for ever (user 2026-12-24). It can be changed on Extras > Icon, everybody with the mod sees it next to the name. Own codes: linked players apply with a ticket on Discord
 * ("Creator Application" in the ticket menu or !creatorcode). A new code = one line in ALL, one in ModLogo.NAMES, the pictures icon_x.png (256 x 256) and
 * textures/font/modicon_x_tag.png (128 x 256), font/modicon_x.json - and its name in CREATOR_CODES of the bot.
 */
public final class CreatorCodes {
    private CreatorCodes() {}

    /** icon = number of the icon in ModLogo and Config.icon. */
    record Code(String name, int icon, boolean forever) {}
    static final long TIME = 14L * 24 * 60 * 60 * 1000;

    static final Code[] ALL = {new Code("Kai", 2, false), new Code("DX", 3, false), new Code("XLetxzX", 4, true)};

    /** The ticket channel on our Discord ("Creator Application" is in the menu there). */
    static final String TICKETS = "https://discord.com/channels/1515098681009770536/1515101553772597340";

    /** The text fields of the page. */
    static String typed = "", wanted = "";

    static Code find(String s) {
        String k = s == null ? "" : s.trim();
        for (Code c : ALL) if (c.name().equalsIgnoreCase(k)) return c;
        return null;
    }

    /** The code that is in use, or null. */
    static Code active() {
        Code c = find(Config.get().creatorCode);
        return c != null && unlocked(c.icon()) ? c : null;
    }

    /** How long this code still works: Long.MAX_VALUE = for ever, 0 = over. */
    static long left(Code c) {
        if (c.forever()) return Long.MAX_VALUE;
        java.util.Map<String, Long> m = Config.get().creatorAt;
        Long at = m == null ? null : m.get(c.name());
        return at == null ? TIME : Math.max(0, Math.min(TIME, at + TIME - System.currentTimeMillis()));
    }

    /** The code whose time ran out while the game was open (shown on the page), or "". */
    static String over = "";
    private static long looked;
    /** Called every tick, looks every 10 s: codes that are over go away together with their icon. */
    static void tick() {
        long now = System.currentTimeMillis();
        if (Math.abs(now - looked) < 10_000) return;
        looked = now;
        Config g = Config.get();
        if (g.creatorCodes == null || g.creatorCodes.isEmpty()) return;
        if (g.creatorAt == null) g.creatorAt = new java.util.HashMap<>();
        boolean changed = false;
        for (String s : List.copyOf(g.creatorCodes)) {
            Code c = find(s);
            if (c == null || c.forever()) continue;
            Long at = g.creatorAt.get(c.name());
            if (at == null || at > now) { g.creatorAt.put(c.name(), now); changed = true; }   // typed in before this update, or the clock was changed
            else if (now - at >= TIME) { drop(c); over = c.name(); changed = true; }
        }
        if (changed) Config.save();
    }

    private static void drop(Code c) {
        Config g = Config.get();
        if (g.creatorCodes != null) g.creatorCodes.removeIf(s -> c.name().equalsIgnoreCase(s));
        if (g.creatorAt != null) g.creatorAt.remove(c.name());
        if (c.name().equalsIgnoreCase(g.creatorCode)) g.creatorCode = "";
        if (g.icon == c.icon()) g.icon = 1;
    }

    /** The icon of a code can be picked once the code was typed in. */
    static boolean unlocked(int icon) {
        if (icon < 2) return true;
        List<String> l = Config.get().creatorCodes;
        if (l != null) for (String s : l) { Code c = find(s); if (c != null && c.icon() == icon) return left(c) > 0; }
        return false;
    }

    /** All icons this player can pick, in the order of the page Icon. */
    static List<Integer> icons() {
        List<Integer> l = new ArrayList<>(List.of(0, 1));
        for (Code c : ALL) if (unlocked(c.icon())) l.add(c.icon());
        return l;
    }

    /** Uses a code: the icon is there at once. False = this code does not exist. */
    static boolean use(String s) {
        Code c = find(s);
        if (c == null) return false;
        Config g = Config.get();
        if (g.creatorCodes == null) g.creatorCodes = new ArrayList<>();
        if (g.creatorAt == null) g.creatorAt = new java.util.HashMap<>();
        if (g.creatorCodes.stream().noneMatch(x -> c.name().equalsIgnoreCase(x))) g.creatorCodes.add(c.name());
        if (!c.forever()) g.creatorAt.put(c.name(), System.currentTimeMillis());   // typed in again = two new weeks
        over = "";
        g.creatorCode = c.name();
        g.icon = c.icon();
        Config.save();
        return true;
    }

    /** Takes the code away again. Its icon goes back to the star with the hat, another icon stays. */
    static void remove() {
        Config g = Config.get();
        Code c = active();
        if (c != null) drop(c);
        g.creatorCode = "";
        if (!unlocked(g.icon)) g.icon = 1;
        Config.save();
    }

    /** A code like the bot takes it: 2 to 16 letters, numbers or _. */
    static boolean valid(String s) { return s != null && s.trim().matches("[A-Za-z0-9_]{2,16}"); }
}
