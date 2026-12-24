package de.xletxzx.visuals;

import net.minecraft.resources.Identifier;

/** Extras > Icon: which mod icon this player uses everywhere (0 = star, 1 = star with Christmas hat, then the icons of the creator codes). */
public final class ModLogo {
    private ModLogo() {}

    private static final String[] NAMES = {"", "_hat", "_kai", "_dx", "_xletxzx"};
    /** Names on the page Icon. */
    static final String[] TITLES = {"Star", "Star with hat", "Kai", "DX", "XLetxzX"};
    /** Names for the server, so everybody with the mod sees the icon of each player. Never change an old one. */
    static final String[] KEYS = {"star", "hat", "kai", "dx", "xletxzx"};
    private static final Identifier[] ICON = new Identifier[NAMES.length];
    static { for (int i = 0; i < NAMES.length; i++) ICON[i] = Identifier.fromNamespaceAndPath("xletxzx", "icon" + NAMES[i] + ".png"); }

    /** The icon in use. The icon of a code only works while the code is typed in. */
    static int now() {
        try {
            int i = Config.get().icon;
            return i < 0 || i >= NAMES.length || !CreatorCodes.unlocked(i) ? 1 : i;
        } catch (Throwable t) { return 0; }
    }

    static Identifier icon(int i) { return ICON[i]; }

    /** The big icon (256 x 256): title screen, menu, updates, inventory button. */
    public static Identifier icon() { return ICON[now()]; }

    /** The icon next to names, drawn by the mod itself (the same 256 x 256 picture). */
    public static Identifier small() { return ICON[now()]; }
    public static Identifier small(String player) { return ICON[OnlineCounter.iconOf(player)]; }

    /** The font with the icon letter for names, tab list and chat. */
    public static String font() { return "modicon" + NAMES[now()]; }

    /** The icon of a player by the name of the server (a newer icon this version does not know: star with hat). */
    static int byKey(String key) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
        return 1;
    }
    static String key() { return KEYS[now()]; }
    static String font(int i) { return "modicon" + NAMES[i]; }

    /** The big icon as a file inside the jar (picture of the own pack). */
    public static String path() { return "/assets/xletxzx/icon" + NAMES[now()] + ".png"; }
}
