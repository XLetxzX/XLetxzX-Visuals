package de.xletxzx.visuals;

/**
 * What only the role "Premium" (and the owner) can use in Extras > Cosmetics and Custom Sky (user 2026-12-29): the big scene skies,
 * the prism wings and strands, the looks for the sword, the costumes and everything of the section "World".
 * Everybody sees them in the menu, dark and with a lock.
 */
final class PremiumThings {
    private PremiumThings() {}

    static boolean can() { return NameAnim.canUse(); }

    private static final java.util.Set<String> WINGS = java.util.Set.of("w_prismfeather", "w_prismdragon", "w_lightstrands", "w_soulstrands");

    /** This built-in cosmetic is one of them. */
    static boolean is(String key) { return key != null && (key.startsWith("k_") || key.startsWith("co_") || WINGS.contains(key)); }
    static boolean is(Cosmetics3D.Shape s) { return s != null && !s.imported && is(s.key); }

    /** The shape, or null when it is locked for this player. */
    static Cosmetics3D.Shape usable(Cosmetics3D.Shape s) { return is(s) && !can() ? null : s; }

    /** This sky is one of them. */
    static boolean sky(int id) { return SkyArt.scene(id); }
}
