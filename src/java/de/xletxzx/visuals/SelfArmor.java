package de.xletxzx.visuals;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Remembers which player render states belong to YOU, so only your own armor can be hidden. */
public final class SelfArmor {
    private static final Set<Object> MINE = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private SelfArmor() {}

    public static void mark(Object state, boolean mine) {
        if (mine) MINE.add(state); else MINE.remove(state);
    }

    public static boolean isMine(Object state) { return MINE.contains(state); }

    /** Skin previews in the menu (all Extras pages): never any armour, whatever you wear (only the TXT glint preview keeps it). */
    private static final Set<Object> PREVIEW = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    public static void preview(Object state, boolean noArmor) {
        if (noArmor) PREVIEW.add(state); else PREVIEW.remove(state);
    }

    public static boolean isPreview(Object state) { return PREVIEW.contains(state); }

    public static boolean hide(Object state) {
        // 2026-12-21: emptying the equipment in extractRenderState was not enough - the player renderer fills it
        // again after that, so the armour layer itself is skipped for preview states
        return PREVIEW.contains(state) || (Config.get().fx.hideMyArmor && MINE.contains(state));
    }
}
