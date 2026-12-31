package de.xletxzx.visuals;

import de.xletxzx.visuals.mixin.CreativeScrollAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Extras > Smooth Scroll for places of Minecraft that scroll in whole rows (creative inventory, trades, stonecutter,
 * loom, chat, hotbar). The game itself jumps at once like always, so a click always hits the right thing. Only the
 * picture starts at the old place and glides to the new one. Nothing is calculated while nothing glides.
 */
public final class Glide {
    public static final Glide CREATIVE = new Glide(16), TRADES = new Glide(16), CUTTER = new Glide(16), LOOM = new Glide(16), CHAT = new Glide(16), HOTBAR = new Glide(26);

    private final double speed;
    private int of, row;
    private float off;     // how far the picture is still away from its place
    private long last;
    Glide(double speed) { this.speed = speed; }

    /**
     * Once per frame. of = what is shown (another tab or item starts without gliding), row = first row that is shown,
     * page = rows on one page. Returns how many points lower the picture has to be drawn right now.
     */
    public float rows(int of, int row, float rowH, int page) {
        if (!SmoothScroll.lists()) { off = 0; last = 0; return 0; }
        long now = System.nanoTime();
        if (of != this.of || now - last > 250_000_000L) { off = 0; last = now; }   // new or not shown for a while
        else if (row != this.row) push((row - this.row) * rowH, Math.abs(page * rowH), now);
        this.of = of;
        this.row = row;
        return step(now);
    }

    private void push(float d, float max, long now) {
        if (off == 0) last = now;
        off = Math.max(-max, Math.min(max, off + d));
    }
    /** The place moved by d points (chat). */
    public void push(float d, float max) { if (SmoothScroll.lists()) push(d, max, System.nanoTime()); }

    public float step() { return off == 0 ? 0 : step(System.nanoTime()); }
    private float step(long now) {
        double dt = Math.min(0.05, (now - last) / 1e9);
        last = now;
        if (off == 0) return 0;
        off = move(off, dt, speed);
        return now();
    }

    static float move(float off, double dt, double speed) {
        double s = Math.max(Math.abs(off) * (1 - Math.exp(-dt * speed)), 45 * dt);
        return s >= Math.abs(off) ? 0 : (float) (off - Math.signum(off) * s);
    }

    public void stop() { off = 0; }

    /** The same again without moving on, on whole pixels of the screen so that nothing gets blurry. */
    public float now() {
        if (off == 0) return 0;
        float s = (float) Minecraft.getInstance().getWindow().getGuiScale();
        return Math.round(off * s) / s;
    }

    /** Extra rows above / below that are seen while it glides. */
    public static int above(float off, float rowH, int row) { return off <= 0 ? 0 : Math.min(row, (int) Math.ceil(off / rowH)); }
    public static int below(float off, float rowH) { return off >= 0 ? 0 : (int) Math.ceil(-off / rowH); }

    /** Everything until end() is drawn y points lower, and only inside of the box. */
    public static void begin(GuiGraphics g, int x0, int y0, int x1, int y1, float y) {
        g.enableScissor(x0, y0, x1, y1);
        g.pose().pushMatrix();
        g.pose().translate(0f, y);
    }
    public static void end(GuiGraphics g) { g.pose().popMatrix(); g.disableScissor(); }

    // ---- creative inventory: 9 x 5 items, the box starts at 9, 18 of the window
    /** Only for 26.4: where the window starts, and how far the slots are away from their place right now. */
    public static int boxX, boxY;
    public static float slots;
    private static List<ItemStack> items(CreativeModeInventoryScreen s) { return s.getMenu().items; }
    private static int overRows(List<ItemStack> l) { return (l.size() + 8) / 9 - 5; }
    private static int creativeRow(CreativeModeInventoryScreen s, int over) { return Math.max(0, (int) (((CreativeScrollAccess) s).xletxzx$scroll() * over + 0.5)); }

    public static float creative(CreativeModeInventoryScreen s) {
        if (!SmoothScroll.lists()) return 0;
        List<ItemStack> l = items(s);
        int over = overRows(l);
        if (over <= 0) { CREATIVE.stop(); return 0; }
        int of = l.size() * 31 + System.identityHashCode(l.get(0).getItem()) * 17 + System.identityHashCode(l.get(l.size() - 1).getItem());
        return CREATIVE.rows(of, creativeRow(s, over), 18, 5);
    }

    /** The scroll bar next to the items glides too. */
    public static float creativeBar(CreativeModeInventoryScreen s, float at) {
        float off = CREATIVE.now();
        return off == 0 ? at : bar(at, off, 18, overRows(items(s)));
    }
    public static float bar(float at, float off, float rowH, int over) { return off == 0 || over <= 0 ? at : Math.max(0, Math.min(1, at - off / rowH / over)); }

    public static void creativeBox(GuiGraphics g, float off) { begin(g, boxX + 9, boxY + 17, boxX + 171, boxY + 107, off); }

    /** The rows that are leaving (they are not in the slots any more). */
    public static void creativeRest(CreativeModeInventoryScreen s, GuiGraphics g, float off) {
        List<ItemStack> l = items(s);
        int row = creativeRow(s, overRows(l)), from = off > 0 ? -above(off, 18, row) : 5, to = off > 0 ? 0 : 5 + below(off, 18);
        creativeBox(g, off);
        for (int i = Math.max(0, (row + from) * 9); i < Math.min(l.size(), (row + to) * 9); i++) {
            ItemStack st = l.get(i);
            int x = boxX + 9 + i % 9 * 18, y = boxY + 18 + (i / 9 - row) * 18;
            float f = ItemScale.of(2, st);
            if (f != 1f) ItemScale.push(g, x, y, f);
            g.renderItem(st, x, y);
            if (f != 1f) ItemScale.pop(g);
        }
        end(g);
    }
}
