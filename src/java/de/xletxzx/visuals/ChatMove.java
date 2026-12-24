package de.xletxzx.visuals;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * While the chat is open, everything the mod shows on the screen can be moved and resized with the mouse (user 2026-12-23):
 * drag it = move, mouse wheel over it or drag its corner = size. HUD modules, scoreboard, totem counter, Second Chat windows.
 */
public final class ChatMove {
    private ChatMove() {}

    private interface Place { void at(int x, int y); }

    /** One thing on the screen. rect = {x, y, w, h}; size in percent (min - max); win = a Second Chat window (own width and lines instead). */
    private record Box(String key, String name, Supplier<int[]> rect, int size, int min, int max, IntConsumer setSize, Place place, Config.SWin win) {}

    private static String dragging, hovered;
    private static boolean sizing;               // the corner is dragged, not the whole box
    private static int offX, offY;
    private static boolean left, top;            // which corner has the handle: the one that points to the middle of the screen
    private static int fixX, fixY, w0, h0, size0; // the corner that stays, and how big it was
    private static int wheel;

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof ChatScreen) {
                dragging = hovered = null;
                wheel = 0;
                ScreenEvents.afterRender(screen).register((sc, g, mx, my, dt) -> draw(g, mx, my, sc.width, sc.height));
            }
        });
    }

    /** Mouse wheel (ZoomScrollMixin). True = used for the size of the module under the mouse, the chat does not scroll. */
    public static boolean scroll(double dir) {
        if (hovered == null || dir == 0 || !(V.screen(Minecraft.getInstance()) instanceof ChatScreen)) return false;
        wheel += dir > 0 ? 1 : -1;
        return true;
    }

    private static List<Box> boxes(Config c, int sw, int sh) {
        List<Box> l = new ArrayList<>();
        for (String k : HudRenderer.KEYS) {
            if (k.equals("glow") || k.equals("lyrics")) continue;   // the lyrics hang in the world, they have no box
            Config.Hud h = c.hud.get(k);
            if (!h.on) continue;
            l.add(new Box(k, HudRenderer.LABELS[HudRenderer.indexOf(k)], () -> { int[] s = HudRenderer.sizeS(k); return new int[]{h.x, h.y, s[0], s[1]}; },
                Math.round(h.scale * 100), 50, 300, v -> h.scale = v / 100f, (x, y) -> { h.x = x; h.y = y; }, null));
        }
        if (!Ego.hidden(ExtrasPanel.SCORE) && Scoreboard.rect(sw, sh) != null)
            l.add(new Box("score", "Scoreboard", () -> Scoreboard.rect(sw, sh), c.sb.scale, 50, 200, v -> c.sb.scale = v, (x, y) -> Scoreboard.place(x, y, sw, sh), null));
        if (!Ego.hidden(ExtrasPanel.POP) && PopCounter.hotbarRect(sw, sh) != null)
            l.add(new Box("totems", "Totems above the hotbar", () -> PopCounter.hotbarRect(sw, sh), c.cpvp.popHbSize, 50, 300, v -> c.cpvp.popHbSize = v,
                (x, y) -> PopCounter.hotbarPlace(x, y, sw, sh), null));
        for (boolean ga : new boolean[]{false, true}) if (GameView.shown(ga)) {
            Config.GameLook k = GameView.look(ga);
            l.add(new Box(ga ? "giveaway" : "auction", ga ? "Giveaway" : "Auction", () -> GameView.rect(ga, sw, sh), k.size, 50, 200, v -> k.size = v, (x, y) -> { k.x = x; k.y = y; }, null));
        }
        if (c.schat.on) for (int i = 0; i < c.schat.wins.size(); i++) {
            Config.SWin w = c.schat.wins.get(i);
            if (w.visible) l.add(new Box("schat" + i, "Second Chat", () -> SecondChat.rect(w, sw, sh), 0, 0, 0, v -> {}, (x, y) -> { w.x = x; w.y = y; }, w));
        }
        return l;
    }

    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(Math.max(min, max), v)); }

    /** Puts the box to x, y, but never out of the screen. */
    private static void put(Box b, int x, int y, int sw, int sh) {
        int[] r = b.rect.get();
        int up = b.win != null ? 10 : 0;   // the name of a chat window is above it
        b.place.at(clamp(x, 0, sw - r[2]), clamp(y, up, sh - r[3]));
    }

    /** From now on the corner at the edge of the screen stays where it is. */
    private static void hold(Box b, int[] r, int sw, int sh) {
        left = r[0] + r[2] / 2 > sw / 2;
        top = r[1] + r[3] / 2 > sh / 2;
        fixX = left ? r[0] + r[2] : r[0];
        fixY = top ? r[1] + r[3] : r[1];
        w0 = Math.max(1, r[2]); h0 = Math.max(1, r[3]); size0 = b.size;
    }

    private static void resized(Box b, int sw, int sh) {
        int[] r = b.rect.get();
        put(b, left ? fixX - r[2] : fixX, top ? fixY - r[3] : fixY, sw, sh);
    }

    private static void draw(GuiGraphics g, int mx, int my, int sw, int sh) {
        try {
            Minecraft mc = Minecraft.getInstance();
            Ui.begin(g, mc.font, mx, my);
            Config c = Config.get();
            List<Box> all = boxes(c, sw, sh);
            // what is under the mouse: a corner first, otherwise the smallest box (it may lie on a bigger one)
            Box over = null;
            boolean corner = false;
            int best = Integer.MAX_VALUE;
            for (Box b : all) {
                int[] r = b.rect.get();
                int hx = r[0] + r[2] / 2 > sw / 2 ? r[0] : r[0] + r[2], hy = r[1] + r[3] / 2 > sh / 2 ? r[1] : r[1] + r[3];
                boolean co = Math.abs(mx - hx) <= 4 && Math.abs(my - hy) <= 4;
                int up = b.win != null ? 10 : 0, area = r[2] * r[3];
                if (co ? !corner || area < best : !corner && area < best && Ui.hover(r[0], r[1] - up, r[2], r[3] + up)) { over = b; best = area; corner = co; }
            }
            hovered = over == null ? null : over.key;
            if (Ui.pressed && over != null && dragging == null) {
                int[] r = over.rect.get();
                dragging = over.key; sizing = corner; offX = mx - r[0]; offY = my - r[1];
                hold(over, r, sw, sh);
                if (corner) { offX = mx - (left ? r[0] : r[0] + r[2]); offY = my - (top ? r[1] : r[1] + r[3]); }   // no jump when you grab it a little beside
            }
            if (wheel != 0) {
                if (over != null && dragging == null) {
                    hold(over, over.rect.get(), sw, sh);
                    if (over.win != null) { over.win.width = clamp(over.win.width + wheel * 20, 100, 500); over.win.lines = clamp(over.win.lines + wheel, 3, 30); }
                    else over.setSize.accept(clamp(over.size + wheel * 10, over.min, over.max));
                    resized(over, sw, sh);
                    Config.save();
                }
                wheel = 0;
            }
            for (Box b : all) {
                boolean mine = b.key.equals(dragging);
                if (mine && Ui.down) {
                    if (!sizing) put(b, mx - offX, my - offY, sw, sh);
                    else {
                        int px = mx - offX, py = my - offY, dx = Math.max(1, left ? fixX - px : px - fixX), dy = Math.max(1, top ? fixY - py : py - fixY);
                        if (b.win != null) { b.win.width = clamp(dx, 100, 500); b.win.lines = clamp(Math.round((dy - 4) / 9f), 3, 30); }
                        else b.setSize.accept(clamp(Math.round(size0 * (dx * (float) w0 + dy * (float) h0) / (w0 * (float) w0 + h0 * (float) h0) / 5f) * 5, b.min, b.max));
                        resized(b, sw, sh);
                    }
                }
                int[] r = b.rect.get();
                boolean hv = b == over && dragging == null;
                int oc = mine ? 0xFFFFFFFF : hv ? Ui.accent() : Ui.alpha(Ui.accent(), 110);
                g.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1], oc);
                g.fill(r[0] - 1, r[1] + r[3], r[0] + r[2] + 1, r[1] + r[3] + 1, oc);
                g.fill(r[0] - 1, r[1], r[0], r[1] + r[3], oc);
                g.fill(r[0] + r[2], r[1], r[0] + r[2] + 1, r[1] + r[3], oc);
                boolean l = mine ? left : r[0] + r[2] / 2 > sw / 2, t = mine ? top : r[1] + r[3] / 2 > sh / 2;
                int hx = l ? r[0] : r[0] + r[2], hy = t ? r[1] : r[1] + r[3], s = hv || mine ? 3 : 2;   // the corner to pull
                g.fill(hx - s, hy - s, hx + s, hy + s, mine && sizing || hv && corner ? 0xFFFFFFFF : oc);
            }
            Box show = null;
            for (Box b : all) if (dragging == null ? b == over : b.key.equals(dragging)) show = b;
            if (show != null) label(show, sw, sh);
            if (Ui.released && dragging != null) { dragging = null; Config.save(); }
        } catch (Throwable t) {
            dragging = null;
        }
    }

    /** Name and size next to the box, and at the top how it works. */
    private static void label(Box b, int sw, int sh) {
        int[] r = b.rect.get();
        String size = b.win != null ? b.win.width + " x " + b.win.lines : Math.round(b.size) + " %";
        if (b.win == null) for (Box n : boxes(Config.get(), sw, sh)) if (n.key.equals(b.key)) size = n.size + " %";   // changed in this frame
        int nw = Ui.w(b.name), w = nw + 8 + Ui.w(size), up = b.win != null ? 21 : 13;
        int x = clamp(r[0], 2, sw - w - 4), y = r[1] - up >= 0 ? r[1] - up : Math.min(sh - 12, r[1] + r[3] + 4);
        Ui.rrect(x - 3, y - 2, w + 6, 12, 3, 0xC00B0D14);
        Ui.text(b.name, x, y, 0xFFFFFFFF);
        Ui.text(size, x + nw + 8, y, Ui.accent());
        if (dragging != null) return;
        String how = "Drag = move   Mouse wheel or corner = size";
        int hw = Ui.w(how);
        Ui.rrect((sw - hw) / 2 - 6, 3, hw + 12, 14, 4, 0xC00B0D14);
        Ui.textC(how, sw / 2, 6, 0xFFFFFFFF);
    }
}