package de.xletxzx.visuals;

import de.xletxzx.visuals.mixin.ContainerScreenAccess;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Invsee Counter: after you typed /invsee the window the server opens is counted - how many of the items you picked
 * the other player has, written right on top of the window (or on its left). Works on every server that has the command for you; only
 * what the server shows in that window is counted, your own inventory below it is left out.
 */
public final class InvseeCounter {
    private InvseeCounter() {}

    private static final Set<String> INV = Set.of("invsee", "inventorysee", "openinv", "oi", "inspect", "seeinv");
    private static final Set<String> ENDER = Set.of("endersee", "ecsee", "enderchestsee", "openender", "oe", "enderchest", "ec", "echest", "endersechest");

    /** The window of a typed command has to open until then. */
    private static long until;
    private static Screen shown;
    private static long closedAt;

    static void register() {
        ClientSendMessageEvents.COMMAND.register(InvseeCounter::command);
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs) || screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) return;
            long now = System.currentTimeMillis();
            // the window of the command, the same one again (new size), or the next page of it (closed and opened at once)
            boolean mine = now < until || screen == shown || shown == null && now - closedAt < 600;
            if (!mine && !Config.get().invsee.every) return;
            if (mine) {
                until = 0;
                shown = screen;
                ScreenEvents.remove(screen).register(sc -> { if (shown == sc) { shown = null; closedAt = System.currentTimeMillis(); } });
            }
            countedAt = 0;
            ScreenEvents.afterRender(screen).register((sc, g, mx, my, dt) -> {
                try { draw(cs, g); } catch (Throwable ignored) {}
            });
        });
    }

    /** A command you sent, without the "/". */
    static void command(String c) {
        if (opens(c, Config.get().invsee)) until = System.currentTimeMillis() + 8000;
    }

    static boolean opens(String c, Config.Invsee s) {
        if (c == null || s == null || !s.on) return false;
        String[] p = c.trim().split("\\s+");
        String n = p[0].toLowerCase(Locale.ROOT);
        if (n.startsWith("/")) n = n.substring(1);
        n = n.substring(n.indexOf(':') + 1);   // "essentials:invsee"
        return INV.contains(n) || s.ender && p.length > 1 && ENDER.contains(n);   // "/ec" without a name is your own one
    }

    // ---------------------------------------------------------------- counting
    private static final Map<String, Integer> COUNT = new HashMap<>();
    private static long countedAt;

    /** Adds one stack (and what is inside of it, e.g. a shulker box). */
    static void add(Map<String, Integer> to, ItemStack s, boolean inside) {
        if (s == null || s.isEmpty()) return;
        to.merge(DropTweaks.key(s), s.getCount(), Integer::sum);
        if (!inside) return;
        var box = s.get(net.minecraft.core.component.DataComponents.CONTAINER);
        if (box == null) return;
        //#if MC >= 26.1
        //$$ box.nonEmptyItemCopyStream().forEach(i -> to.merge(DropTweaks.key(i), i.getCount() * s.getCount(), Integer::sum));
        //#else
        for (ItemStack i : box.nonEmptyItems()) to.merge(DropTweaks.key(i), i.getCount() * s.getCount(), Integer::sum);
        //#endif
    }

    private static void count(AbstractContainerScreen<?> cs, Config.Invsee c) {
        long now = System.currentTimeMillis();
        if (now - countedAt < 100 && now >= countedAt) return;   // ten times a second is enough
        countedAt = now;
        COUNT.clear();
        for (Slot s : cs.getMenu().slots) if (!(s.container instanceof Inventory inv && inv.player == Minecraft.getInstance().player)) add(COUNT, s.getItem(), c.boxes);
    }

    // ---------------------------------------------------------------- drawing
    private static final Map<String, DropTweaks.Entry> ENTRY = new HashMap<>();
    private static List<DropTweaks.Entry> entriesOf;

    static DropTweaks.Entry entry(String id) {
        List<DropTweaks.Entry> all = DropTweaks.all();
        if (all != entriesOf) { ENTRY.clear(); for (DropTweaks.Entry e : all) ENTRY.put(e.id(), e); entriesOf = all; }
        return ENTRY.get(id);
    }

    private static void draw(AbstractContainerScreen<?> cs, GuiGraphics g) {
        Config.Invsee c = Config.get().invsee;
        if (!c.on || c.items.isEmpty() || shown != cs && !c.every) return;
        count(cs, c);
        int left, top, width;
        try {
            ContainerScreenAccess a = (ContainerScreenAccess) cs;
            left = a.xletxzx$left(); top = a.xletxzx$top(); width = a.xletxzx$imageWidth();
        } catch (Throwable t) { left = (cs.width - 176) / 2; top = (cs.height - 222) / 2; width = 176; }
        Font f = Minecraft.getInstance().font;
        int[] old = Tone.begin(ExtrasPanel.INVSEE);
        // no room at all above the window: on the left instead
        if (c.place != 0 || !top(g, f, c, COUNT, left, top - 2, width, top - 4))
            list(g, f, c, COUNT, c.x, cs.height / 2 - c.y, c.fit ? left - c.x - 4 : Integer.MAX_VALUE, c.size / 100f);
        Tone.end(old);
    }

    /** One item with its number, w = how wide it is. */
    private record Line(ItemStack icon, String name, String num, boolean none, int w) {}

    private static List<Line> lines(Font f, Config.Invsee c, Map<String, Integer> n) {
        List<Line> l = new ArrayList<>();
        boolean items = !DropTweaks.all().isEmpty();   // 26.x without a world: no items yet, only the names
        for (String id : c.items) {
            DropTweaks.Entry e = entry(id);
            int k = n.getOrDefault(id, 0);
            if (e == null && items || k == 0 && !c.zero) continue;
            String a = c.names ? name(id, e, c) + ": " : "", b = number(k, c);
            l.add(new Line(e == null ? ItemStack.EMPTY : e.stack(), a, b, k == 0, (c.icons ? 18 : 0) + f.width(a) + f.width(b)));
        }
        return l;
    }

    private static void line(GuiGraphics g, Font f, Config.Invsee c, Line l, int x, int y, int row) {
        if (c.icons && !l.icon.isEmpty()) g.renderItem(l.icon, x, y + (row - 16) / 2);
        int tx = x + (c.icons ? 18 : 0), ty = y + (row - 8) / 2;
        Tone.text(g, f, l.name, tx, ty, 0xFF000000 | c.nameColor, c.shadow);
        Tone.text(g, f, l.num, tx + f.width(l.name), ty, 0xFF000000 | (l.none ? c.zeroColor : c.countColor), c.shadow);
    }

    private static final int PAD = 3, GAP = 5;

    /**
     * The bar right on top of the window: exactly as wide as the window, its lower edge at bottom, at most room high.
     * As big as it fits (never more than the size of the settings). False = there is no room for it.
     */
    static boolean top(GuiGraphics g, Font f, Config.Invsee c, Map<String, Integer> n, int x, int bottom, int w, int room) {
        List<Line> l = lines(f, c, n);
        if (l.isEmpty()) return true;
        int row = c.icons ? 17 : 11, cols = 0;
        float max = c.topSize / 100f, s = 0;
        // first the sizes with sharp letters (whole pixels), then anything smaller
        double gs = Math.max(1, (double) Minecraft.getInstance().getWindow().getGuiScale());
        for (int k = (int) Math.floor(max * gs + 0.001); k >= 1 && cols == 0; k--) { s = (float) (k / gs); if (s >= 0.4f) cols = columns(l, w / s, room / s, row); }
        for (float q = Math.min(max, 1f); q >= 0.4f && cols == 0; q -= 0.04f) { s = q; cols = columns(l, w / s, room / s, row); }
        if (cols == 0) return false;
        int rows = (l.size() + cols - 1) / cols, h = (int) Math.ceil((rows * row + 2 * PAD) * s), y = bottom - h;
        if (c.topBg) {
            int col = (c.bgAlpha * 255 / 100) << 24 | c.bgColor & 0xFFFFFF;
            Tone.fill(g, x + 1, y, x + w - 1, y + h, col);
            Tone.fill(g, x, y + 1, x + 1, y + h - 1, col);
            Tone.fill(g, x + w - 1, y + 1, x + w, y + h - 1, col);
        }
        // straight columns when they fit, else every row spread on its own
        int[] cw = widths(l, cols);
        float in = w / s - 2 * PAD;
        boolean straight = sum(cw) + (cols - 1) * GAP <= in;
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(s, s);
        for (int r = 0; r < rows; r++) {
            List<Line> part = l.subList(r * cols, Math.min(l.size(), (r + 1) * cols));
            int[] pw = straight ? cw : widths(part, part.size());
            float free = Math.max(0, in - sum(pw)) / pw.length, cx = PAD + free / 2;   // the same room around every one
            for (int i = 0; i < part.size(); i++) { line(g, f, c, part.get(i), Math.round(cx), PAD + r * row, row); cx += pw[i] + free; }
        }
        g.pose().popMatrix();
        return true;
    }

    private static int[] widths(List<Line> l, int cols) {
        int[] w = new int[cols];
        for (int i = 0; i < l.size(); i++) w[i % cols] = Math.max(w[i % cols], l.get(i).w);
        return w;
    }

    private static int sum(int[] w) { int s = 0; for (int v : w) s += v; return s; }

    /** How many columns fit (as few rows as possible, evenly filled), 0 = it does not fit. */
    private static int columns(List<Line> l, float w, float h, int row) {
        int n = l.size(), best = 0, rows = 0;
        for (int cols = n; cols >= 1; cols--) {
            int r = (n + cols - 1) / cols, wide = 0;
            if (best > 0 && r > rows) break;
            for (int i = 0; i < n; i += cols) { List<Line> part = l.subList(i, Math.min(n, i + cols)); wide = Math.max(wide, sum(widths(part, part.size())) + (part.size() - 1) * GAP); }
            if (wide + 2 * PAD <= w) { best = cols; rows = r; }
        }
        return best > 0 && rows * row + 2 * PAD <= h ? best : 0;
    }

    /** The list on the left, its middle at cy. room = how wide it may be at most (it gets smaller then). */
    static void list(GuiGraphics g, Font f, Config.Invsee c, Map<String, Integer> n, int x, int cy, int room, float scale) {
        List<Line> l = lines(f, c, n);
        if (l.isEmpty()) return;
        int w = 0, row = c.icons ? 18 : 12, pad = c.bg ? 4 : 0;
        for (Line i : l) w = Math.max(w, i.w);
        float s = Math.max(0.4f, Math.min(scale, room / (float) (w + 2 * pad)));
        int h = l.size() * row;
        g.pose().pushMatrix();
        g.pose().translate((float) x, cy - (h + 2 * pad) * s / 2f);
        g.pose().scale(s, s);
        if (c.bg) Tone.fill(g, 0, 0, w + 2 * pad, h + 2 * pad, (c.bgAlpha * 255 / 100) << 24 | c.bgColor & 0xFFFFFF);
        int y = pad;
        for (Line i : l) { line(g, f, c, i, pad, y, row); y += row; }
        g.pose().popMatrix();
    }

    /** What players call these items, the same in every language. */
    private static final Map<String, String> SHORT = Map.of("end_crystal", "Crystal", "totem_of_undying", "Totem", "enchanted_golden_apple", "God Apple",
        "golden_apple", "Gapple", "ender_pearl", "Pearl", "experience_bottle", "XP", "respawn_anchor", "Anchor");

    private static String name(String id, DropTweaks.Entry e, Config.Invsee c) {
        String s = c.shortNames ? SHORT.get(id) : null;
        return s != null ? s : e != null ? e.name() : id.substring(id.indexOf(':') + 1).replace('_', ' ');
    }

    /** "130x", or with stacks "130x (2x64 + 2)". */
    static String number(int k, Config.Invsee c) {
        if (!c.stacks || k < 64) return k + "x";
        int r = k % 64;
        return k + "x (" + k / 64 + "x64" + (r > 0 ? " + " + r : "") + ")";
    }

    // ---------------------------------------------------------------- picture on the page
    private static final int WIN_W = 176, WIN_H = 17 + 5 * 18 + 7, ROOM = 58;
    /** Where the picked items lie in the shown inventory, and how many. */
    private static final int[] SPOT = {10, 3, 21, 14, 28, 5, 17, 30, 8, 23, 12, 33, 19, 26, 7, 35, 16, 2, 31, 24}, MANY = {12, 3, 1, 5, 24, 0, 40, 2};
    private static final ItemStack[] SLOTS = new ItemStack[45];
    private static final Map<String, Integer> PREVIEW = new HashMap<>();
    private static String previewOf;

    /** The inventory of another player: some gear and the picked items. It is counted like a real one. */
    private static void fill(Config.Invsee c) {
        boolean items = !DropTweaks.all().isEmpty();
        String of = items + " " + c.items;
        if (of.equals(previewOf)) return;
        previewOf = of;
        PREVIEW.clear();
        java.util.Arrays.fill(SLOTS, ItemStack.EMPTY);
        int i = 0;
        if (!items) { for (String id : c.items) PREVIEW.put(id, MANY[i++ % MANY.length]); return; }
        String[] gear = {"netherite_sword", "netherite_pickaxe", "cooked_beef", "netherite_helmet", "netherite_chestplate", "netherite_leggings", "netherite_boots", "shield"};
        int[] at = {0, 1, 4, 36, 37, 38, 39, 40};
        for (int k = 0; k < gear.length; k++) { DropTweaks.Entry e = entry(gear[k]); if (e != null) SLOTS[at[k]] = e.stack(); }
        int spot = 0;
        for (String id : c.items) {
            DropTweaks.Entry e = entry(id);
            int left = MANY[i++ % MANY.length];
            for (int part = 0; e != null && left > 0 && part < 4 && spot < SPOT.length; part++) {
                ItemStack s = e.stack().copy();
                s.setCount(Math.min(left, Math.max(1, s.getMaxStackSize())));
                left -= s.getCount();
                SLOTS[SPOT[spot++]] = s;
            }
        }
        for (ItemStack s : SLOTS) add(PREVIEW, s, c.boxes);
    }

    static int previewHeight() { return ROOM + 2 + WIN_H + 14; }

    /** A real invsee window with the counter exactly like in the game. */
    static void preview(GuiGraphics g, Font f, Config.Invsee c, int x, int y, int w) {
        fill(c);
        int h = previewHeight();
        boolean top = c.place == 0;
        g.fillGradient(x, y, x + w, y + h, 0xFF141A2C, 0xFF0B0D18);
        g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
        float s = Math.min(1f, (top ? w - 16 : w * 0.55f) / WIN_W);
        int ww = Math.round(WIN_W * s), wh = Math.round(WIN_H * s), wx = top ? x + (w - ww) / 2 : x + w - ww - 8, wy = top ? y + h - 8 - wh : y + (h - wh) / 2;
        int[] old = Tone.begin(ExtrasPanel.INVSEE);
        if (top) top(g, f, c, PREVIEW, wx, wy - 2, ww, ROOM);
        else list(g, f, c, PREVIEW, x + Math.min(c.x, 20), y + h / 2, wx - x - Math.min(c.x, 20) - 4, c.size / 100f);
        Tone.end(old);
        g.pose().pushMatrix();
        g.pose().translate((float) wx, (float) wy);
        g.pose().scale(s, s);
        var tex = net.minecraft.resources.Identifier.parse("minecraft:textures/gui/container/generic_54.png");
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, 0, 0, 0, 0, WIN_W, WIN_H - 7, 256, 256);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, 0, WIN_H - 7, 0, 215, WIN_W, 7, 256, 256);
        g.drawString(f, "Invsee: Steve", 8, 6, 0xFF404040, false);
        for (int i = 0; i < SLOTS.length; i++) if (!SLOTS[i].isEmpty()) {
            int sx = 8 + i % 9 * 18, sy = 18 + i / 9 * 18;
            g.renderItem(SLOTS[i], sx, sy);
            g.renderItemDecorations(f, SLOTS[i], sx, sy);
        }
        g.pose().popMatrix();
        g.disableScissor();
    }
}