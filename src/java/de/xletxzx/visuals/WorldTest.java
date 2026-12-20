package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * "Test in world" on every Extras page: the mod menu closes for a few seconds, the effect of the page
 * happens in the world (or is simply visible there), then the same menu page opens again.
 */
final class WorldTest {
    private WorldTest() {}

    static final long SHOW_MS = 4000;
    private static Screen back;
    private static long until;

    static boolean running() { return back != null; }

    /** Closes the menu, runs the test of this page and opens the menu again after SHOW_MS. Returns false outside a world. */
    static boolean start(Minecraft mc, int tab, int effectSub) {
        if (mc.player == null || mc.level == null) return false;
        back = V.screen(mc);
        until = System.currentTimeMillis() + SHOW_MS;
        V.setScreen(mc, null);
        try { run(mc, tab, effectSub); } catch (Throwable ignored) {}
        return true;
    }

    /** What happens on each page; pages without an own effect just show the world with their settings. */
    private static void run(Minecraft mc, int tab, int effectSub) {
        switch (tab) {
            case ExtrasPanel.EFFECTS:
            case ExtrasPanel.KILL:
                if (effectSub == 0) KillFx.play(mc, mc.player);
                else KillFx.showAt(mc, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getBbHeight(), effectSub);
                break;
            case ExtrasPanel.ARMORT:
                ArmorWarn.test();
                break;
            default:
                break;
        }
    }

    /** Every client tick: opens the menu again when the time is over (not if another screen was opened meanwhile). */
    static void tick(Minecraft mc) {
        if (back == null || System.currentTimeMillis() < until) return;
        Screen s = back;
        back = null;
        if (mc.player != null && V.screen(mc) == null) V.setScreen(mc, s);
    }
}
