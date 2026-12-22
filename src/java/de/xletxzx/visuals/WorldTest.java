package de.xletxzx.visuals;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * "Test in world": only on Extras pages that have an effect you can trigger. The mod menu closes for a few seconds,
 * the effect happens in the world (on yourself, in F5 where it can only be seen from outside), then the same menu
 * page opens again and the camera goes back.
 */
final class WorldTest {
    private WorldTest() {}

    static final long SHOW_MS = 4000;
    private static Screen back;
    private static long until, nextRepeat;
    private static int tab = -1;
    private static CameraType camBefore;
    private static boolean popAdded;

    /** Pages with a test (the Effects page has its own "Test in the world" button next to its preview). */
    static boolean has(int t) {
        switch (t) {
            case ExtrasPanel.ARMORT:   // armour warning
            case ExtrasPanel.CHAMS:    // pop chams ghost
            case ExtrasPanel.POP:      // pop counter above your head
            case ExtrasPanel.HIT:      // hit colour on yourself
            case ExtrasPanel.CHIT:     // cleaner hit swing
            case ExtrasPanel.SWINGSP:  // swing speed
                return true;
            default:
                return false;
        }
    }

    /** Pages whose effect is only seen from outside: F5 for the test. */
    private static boolean outside(int t) {
        return t == ExtrasPanel.CHAMS || t == ExtrasPanel.POP || t == ExtrasPanel.HIT;
    }

    /** Closes the menu, starts the effect and opens the menu again after SHOW_MS. Returns false outside a world. */
    static boolean start(Minecraft mc, int page, int effectSub) {
        if (mc.player == null || mc.level == null) return false;
        if (back != null) finish(mc, false);
        back = V.screen(mc);
        tab = page;
        until = System.currentTimeMillis() + SHOW_MS;
        nextRepeat = 0;
        V.setScreen(mc, null);
        if (outside(page)) {
            camBefore = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        try {
            switch (page) {
                case ExtrasPanel.EFFECTS:
                case ExtrasPanel.KILL:
                    if (effectSub == 0) KillFx.play(mc, mc.player);
                    else KillFx.showAt(mc, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getBbHeight(), effectSub);
                    break;
                case ExtrasPanel.ARMORT: ArmorWarn.test(); break;
                case ExtrasPanel.CHAMS: PopChams.testGhost(mc.player); break;
                case ExtrasPanel.POP: PopCounter.testPop(mc.player); popAdded = true; break;
                default: break;
            }
        } catch (Throwable ignored) {}
        return true;
    }

    /** Every client tick: repeats hit / swing effects, ends the test when the time is over. */
    static void tick(Minecraft mc) {
        if (back == null) return;
        long now = System.currentTimeMillis();
        if (mc.player != null && now >= nextRepeat) {
            try {
                if (tab == ExtrasPanel.HIT) {   // you flash in your hit colour like when you get hit
                    mc.player.hurtDuration = 10;
                    mc.player.hurtTime = 10;
                    nextRepeat = now + 1000;
                } else if (tab == ExtrasPanel.CHIT || tab == ExtrasPanel.SWINGSP) {   // the item in your hand swings
                    //#if MC >= 26.3
                    //$$ mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
                    //#else
                    mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    //#endif
                    nextRepeat = now + Math.max(600, 100 + 50 * SwingSpeed.duration(mc.player, 6));
                }
            } catch (Throwable ignored) {}
        }
        if (now >= until) finish(mc, true);
    }

    private static void finish(Minecraft mc, boolean reopen) {
        Screen s = back;
        back = null;
        if (camBefore != null) { mc.options.setCameraType(camBefore); camBefore = null; }
        if (popAdded && mc.player != null) PopCounter.testUndo(mc.player);
        popAdded = false;
        tab = -1;
        if (reopen && mc.player != null && V.screen(mc) == null) V.setScreen(mc, s);
    }
}
