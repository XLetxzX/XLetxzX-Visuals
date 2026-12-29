package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.lwjgl.glfw.GLFW;

/**
 * Shulker Box Tooltip: look into a shulker box in the inventory. Works like the Modrinth mod "Shulker Box Tooltip"
 * (own code, nothing copied): Shift = what is inside, put together, the most first; Alt + Shift = every slot;
 * Ctrl while it is open = the window stays and you can point at the items in it. All three keys are in Controls > Key Binds.
 * Hooks: ShulkerImageMixin (window in the tooltip), ShulkerLockMixin (holding it), ShulkerKeysMixin (keys may be shared).
 */
public final class ShulkerTip {
    private ShulkerTip() {}

    /** Set by XLetxzXVisualsMenu when the keys are registered. */
    public static KeyMapping viewKey, fullKey, lockKey;
    public static boolean isKey(Object k) { return k != null && (k == viewKey || k == fullKey || k == lockKey); }

    /** The Modrinth mod itself is there too: only one of the two may draw. */
    static final boolean OTHER = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("shulkerboxtooltip");

    static Config.Shulk cfg() { return Config.get().shulk; }
    static boolean active() { return cfg().on && !OTHER; }

    static void register() {
        ItemTooltipCallback.EVENT.register((stack, ctx, type, lines) -> { try { text(stack, lines); } catch (Throwable t) { failed(t); } });
        //#if MC >= 26.1
        //$$ net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback.EVENT.register(c -> c instanceof Data d ? new View(d) : null);
        //#else
        net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback.EVENT.register(c -> c instanceof Data d ? new View(d) : null);
        //#endif
    }

    private static boolean told;
    static void failed(Throwable t) { if (!told) { told = true; System.err.println("[XLetxzX] shulker tooltip failed: " + t); } }

    // ---------------------------------------------------------------- keys
    static boolean down(KeyMapping k) {
        if (k == null) return false;
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(k);
        int code = key.getValue();
        if (code < 0) return false;
        long win = V.window(Minecraft.getInstance());
        if (win == 0) return false;
        boolean mouse = key.getType() == InputConstants.Type.MOUSE;
        //#if MC >= 26.3
        //$$ code = mouse ? GLFW.mouse(code) : GLFW.fromSdl(code);
        //#endif
        return code >= 0 && (mouse ? GLFW.glfwGetMouseButton(win, code) : GLFW.glfwGetKey(win, code)) == GLFW.GLFW_PRESS;
    }

    static String name(KeyMapping k) { return k == null ? "?" : k.getTranslatedKeyMessage().getString(); }

    /** 0 nothing, 1 put together, 2 every slot. */
    static int mode() {
        if (!active() || V.screen(Minecraft.getInstance()) == null) return 0;
        Config.Shulk c = cfg();
        if (!c.always && !down(viewKey)) return 0;
        return down(fullKey) != c.swap ? 2 : 1;
    }

    // ---------------------------------------------------------------- what is inside
    /** One look into a box: every slot, and the same put together. */
    static final class Inside {
        final List<ItemStack> slots = new ArrayList<>(), merged = new ArrayList<>();
        final List<Integer> counts = new ArrayList<>();
        int stacks;
        int color = 0xFFFFFF;

        Inside(List<ItemStack> all, int size) {
            for (int i = 0; i < size; i++) {
                ItemStack s = i < all.size() ? all.get(i) : ItemStack.EMPTY;
                slots.add(s);
                if (s.isEmpty()) continue;
                stacks++;
                int k = 0;
                while (k < merged.size() && !ItemStack.isSameItemSameComponents(merged.get(k), s)) k++;
                if (k == merged.size()) { merged.add(s); counts.add(s.getCount()); } else counts.set(k, counts.get(k) + s.getCount());
            }
            // the most first, same number: the order in the box
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < merged.size(); i++) order.add(i);
            order.sort((a, b) -> counts.get(b) - counts.get(a));
            List<ItemStack> m = new ArrayList<>(merged);
            List<Integer> n = new ArrayList<>(counts);
            for (int i = 0; i < order.size(); i++) { merged.set(i, m.get(order.get(i))); counts.set(i, n.get(order.get(i))); }
        }
    }

    private static ItemContainerContents lastBox;
    private static Block lastBlock;
    private static Inside last;

    /** null = nothing this page is for (no shulker box and nothing in it). */
    static Inside inside(ItemStack s) {
        if (s == null || s.isEmpty()) return null;
        ItemContainerContents box = s.get(DataComponents.CONTAINER);
        if (box == null) return null;
        Block b = Block.byItem(s.getItem());
        if (box == lastBox && b == lastBlock) return last;
        boolean shulker = b instanceof ShulkerBoxBlock;
        NonNullList<ItemStack> all = NonNullList.withSize(256, ItemStack.EMPTY);
        box.copyInto(all);
        int n = 0;
        for (int i = 0; i < all.size(); i++) if (!all.get(i).isEmpty()) n = i + 1;
        Inside in = n == 0 && !shulker ? null : new Inside(all, Math.max(shulker ? 27 : 9, (n + 8) / 9 * 9));
        if (in != null && shulker) {
            var dye = ((ShulkerBoxBlock) b).getColor();
            in.color = dye == null ? 0x9B6B9B : bright(dye.getTextureDiffuseColor());
        }
        lastBox = box; lastBlock = b; last = in;
        return in;
    }

    /** Black boxes: the slots must still be seen. */
    private static int bright(int rgb) {
        int r = Math.max(48, rgb >> 16 & 255), g = Math.max(48, rgb >> 8 & 255), b = Math.max(48, rgb & 255);
        return r << 16 | g << 8 | b;
    }

    // ---------------------------------------------------------------- the lines of the tooltip
    private static void text(ItemStack s, List<Component> l) {
        if (!active()) return;
        Inside in = inside(s);
        if (in == null) return;
        l.removeIf(ShulkerTip::vanilla);
        int at = Math.min(1, l.size());
        if (in.stacks == 0) { l.add(at, Component.literal(Tr.t("Empty")).withStyle(ChatFormatting.GRAY)); return; }
        l.add(at++, Component.literal(in.stacks == 1 ? Tr.t("Contains 1 stack") : Tr.t("Contains {n} stacks").replace("{n}", String.valueOf(in.stacks))).withStyle(ChatFormatting.GRAY));
        Config.Shulk c = cfg();
        if (!c.hints || V.screen(Minecraft.getInstance()) == null) return;
        int m = mode();
        String view = name(viewKey), full = name(fullKey), both = c.always ? full : full + " + " + view;
        if (m == 0) l.add(at++, hint(view, c.swap ? "view every slot" : "view contents"));
        else {
            if (!down(fullKey)) l.add(at++, hint(both, c.swap ? "view contents" : "view every slot"));
            if (lock == null) l.add(at, hint(name(lockKey), "hold the window"));
        }
    }

    private static Component hint(String key, String what) {
        return Component.literal(key + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(Tr.t(what)).withStyle(ChatFormatting.WHITE));
    }

    /** Minecraft's own list ("Diamond x64", "and 5 more..."). */
    private static boolean vanilla(Component c) {
        return c.getContents() instanceof TranslatableContents t && t.getKey().startsWith("container.shulkerBox.");
    }

    // ---------------------------------------------------------------- the window
    /** Asked by ItemStack.getTooltipImage: the window for this item, null = Minecraft's own. */
    public static TooltipComponent image(ItemStack s) {
        try {
            int m = mode();
            if (m == 0) return null;
            Inside in = inside(s);
            return in == null || in.stacks == 0 ? null : new Data(in, m == 2);
        } catch (Throwable t) { failed(t); return null; }
    }

    public record Data(Inside in, boolean full) implements TooltipComponent {}

    static final int EDGE = 7, CELL = 18;

    static int cols(Inside in, boolean full) { return full ? 9 : Math.min(Math.max(1, cfg().row), in.merged.size()); }
    static int rows(Inside in, boolean full) { int c = cols(in, full), n = full ? in.slots.size() : in.merged.size(); return (n + c - 1) / c; }

    /** The window at x, y: a small chest window in the colour of the box. Returns the item under the mouse, or EMPTY. */
    static ItemStack draw(GuiGraphics g, Font f, Inside in, boolean full, int x, int y, int mx, int my) {
        int cols = cols(in, full), rows = rows(in, full), w = EDGE * 2 + cols * CELL, h = EDGE * 2 + rows * CELL;
        int tint = cfg().colored ? in.color : 0xFFFFFF;
        g.fill(x + 2, y, x + w - 2, y + h, tint(0x000000, tint));
        g.fill(x, y + 2, x + w, y + h - 2, tint(0x000000, tint));
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, tint(0x000000, tint));
        g.fill(x + 1, y + 2, x + w - 2, y + h - 3, tint(0xFFFFFF, tint));
        g.fill(x + 2, y + 1, x + w - 3, y + 2, tint(0xFFFFFF, tint));
        g.fill(x + 3, y + 3, x + w - 1, y + h - 2, tint(0x555555, tint));
        g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, tint(0x555555, tint));
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, tint(0xC6C6C6, tint));
        ItemStack over = ItemStack.EMPTY;
        int n = full ? in.slots.size() : in.merged.size();
        for (int i = 0; i < cols * rows; i++) {
            int sx = x + EDGE + i % cols * CELL, sy = y + EDGE + i / cols * CELL;
            g.fill(sx, sy, sx + CELL, sy + CELL, tint(0x373737, tint));
            g.fill(sx + 1, sy + 1, sx + CELL, sy + CELL, tint(0xFFFFFF, tint));
            g.fill(sx + 1, sy + 1, sx + CELL - 1, sy + CELL - 1, tint(0x8B8B8B, tint));
            if (i >= n) continue;
            ItemStack s = full ? in.slots.get(i) : in.merged.get(i);
            if (s.isEmpty()) continue;
            if (mx >= sx && mx < sx + CELL && my >= sy && my < sy + CELL) { over = s; g.fill(sx + 1, sy + 1, sx + CELL - 1, sy + CELL - 1, 0x80FFFFFF); }
            g.renderItem(s, sx + 1, sy + 1);
            int k = full ? s.getCount() : in.counts.get(i);
            g.renderItemDecorations(f, s, sx + 1, sy + 1, k == 1 ? null : number(k));
        }
        return over;
    }

    /** Like the window of a chest, multiplied with the colour of the box. */
    private static int tint(int c, int t) {
        int r = (c >> 16 & 255) * (t >> 16 & 255) / 255, g = (c >> 8 & 255) * (t >> 8 & 255) / 255, b = (c & 255) * (t & 255) / 255;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** 1728 -> 1.7k (the number has to fit on the item). */
    static String number(int k) {
        if (k < 1000 || !cfg().shortNum) return String.valueOf(k);
        int h = k / 100;
        return h >= 100 || h % 10 == 0 ? h / 10 + "k" : h / 10 + "." + h % 10 + "k";
    }

    static final class View implements ClientTooltipComponent {
        private final Data d;
        View(Data d) { this.d = d; }
        @Override public int getHeight(Font f) { return EDGE * 2 + rows(d.in, d.full) * CELL + 3; }
        @Override public int getWidth(Font f) { return EDGE * 2 + cols(d.in, d.full) * CELL; }
        //#if MC >= 26.1
        //$$ @Override public void extractImage(Font f, int x, int y, int w, int h, GuiGraphics g) {
        //#else
        @Override public void renderImage(Font f, int x, int y, int w, int h, GuiGraphics g) {
        //#endif
            try {
                boolean held = lock != null;
                ItemStack over = draw(g, f, d.in, d.full, x, y, held ? mouseX : -1, held ? mouseY : -1);
                if (held && !over.isEmpty()) about(g, f, over);
            } catch (Throwable t) { failed(t); }
        }
    }

    // ---------------------------------------------------------------- holding the window
    private static ItemStack lock;
    private static Object lockScreen;
    private static int lockX, lockY, mouseX, mouseY;

    public static boolean held() { return lock != null; }

    /** True = the held window is shown, Minecraft shows no other tooltip. */
    public static boolean hold(Screen screen, GuiGraphics g, ItemStack hover, boolean carrying, int mx, int my) {
        try {
            if (lock != null && lockScreen != screen) lock = null;
            if (mode() == 0 || !down(lockKey)) { lock = null; return false; }
            if (lock == null) {
                Inside in = carrying ? null : inside(hover);
                if (in == null || in.stacks == 0) return false;
                lock = hover; lockScreen = screen; lockX = mx; lockY = my;
            }
            mouseX = mx; mouseY = my;
            Font f = Minecraft.getInstance().font;
            //#if MC >= 1.21.6
            g.setTooltipForNextFrame(f, lock, lockX, lockY);
            //#else
            //$$ g.renderTooltip(f, lock, lockX, lockY);
            //#endif
            return true;
        } catch (Throwable t) { failed(t); lock = null; return false; }
    }

    /** What the item under the mouse is (small box at the mouse, above the held window). */
    private static void about(GuiGraphics g, Font f, ItemStack s) {
        List<Component> l = Screen.getTooltipFromItem(Minecraft.getInstance(), s);
        int w = 0, h = l.size() * 10 - 2;
        for (Component c : l) w = Math.max(w, f.width(c));
        int x = mouseX + 12, y = mouseY - 12;
        if (x + w + 5 > g.guiWidth()) x = Math.max(5, mouseX - 16 - w);
        y = Math.max(5, Math.min(y, g.guiHeight() - h - 5));
        //#if MC >= 1.21.6
        g.nextStratum();
        //#else
        //$$ GuiGraphics old = g;
        //$$ old.pose().pushPose();
        //$$ old.pose().translate(0f, 0f, 400f);
        //#endif
        g.fill(x - 4, y - 3, x + w + 4, y + h + 3, 0xF0100010);
        g.fill(x - 3, y - 4, x + w + 3, y + h + 4, 0xF0100010);
        g.fillGradient(x - 3, y - 2, x - 2, y + h + 2, 0x505000FF, 0x5028007F);
        g.fillGradient(x + w + 2, y - 2, x + w + 3, y + h + 2, 0x505000FF, 0x5028007F);
        g.fill(x - 3, y - 3, x + w + 3, y - 2, 0x505000FF);
        g.fill(x - 3, y + h + 2, x + w + 3, y + h + 3, 0x5028007F);
        for (int i = 0; i < l.size(); i++) g.drawString(f, l.get(i), x, y + i * 10, 0xFFFFFFFF, true);
        //#if MC < 1.21.6
        //$$ old.pose().popPose();
        //#endif
    }

    // ---------------------------------------------------------------- the picture on the page
    private static Inside sample;
    static final int PREVIEW = EDGE * 2 + 3 * CELL + 46;

    /** A real window with your settings: put together and every slot take turns. */
    static void preview(GuiGraphics g, Font f, int x, int y, int w) {
        if (sample == null) {
            List<ItemStack> a = new ArrayList<>();
            for (int i = 0; i < 27; i++) a.add(ItemStack.EMPTY);
            var I = new net.minecraft.world.level.ItemLike[]{net.minecraft.world.item.Items.END_CRYSTAL, net.minecraft.world.item.Items.OBSIDIAN, net.minecraft.world.item.Items.EXPERIENCE_BOTTLE, net.minecraft.world.item.Items.TOTEM_OF_UNDYING, net.minecraft.world.item.Items.GOLDEN_APPLE};
            int[][] put = {{0, 0, 64}, {1, 0, 64}, {2, 1, 64}, {3, 1, 64}, {4, 1, 64}, {9, 2, 64}, {10, 2, 64}, {12, 3, 1}, {13, 3, 1}, {14, 3, 1}, {18, 4, 64}, {20, 0, 32}, {26, 2, 16}};
            for (int[] p : put) { ItemStack s = V.stack(I[p[1]]); s.setCount(p[2]); a.set(p[0], s); }
            sample = new Inside(a, 27);
            sample.color = 0xB02E26;
        }
        boolean full = System.currentTimeMillis() / 3000 % 2 == 1;
        Config.Shulk c = cfg();
        g.fill(x, y, x + w, y + PREVIEW, 0xF0100010);
        g.drawString(f, Tr.t("Red Shulker Box"), x + 8, y + 7, 0xFFFFFFFF, true);
        String key = full != c.swap ? (c.always ? name(fullKey) : name(fullKey) + " + " + name(viewKey)) : c.always ? "" : name(viewKey);
        g.drawString(f, key.isEmpty() ? Tr.t("without a key") : key, x + 8, y + 19, 0xFFFFAA00, true);
        g.drawString(f, Tr.t("Contains {n} stacks").replace("{n}", String.valueOf(sample.stacks)), x + 8, y + 31, 0xFFAAAAAA, true);
        draw(g, f, sample, full, x + 8, y + 43, (int) Ui.mx, (int) Ui.my);
    }
}