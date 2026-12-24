package de.xletxzx.visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Extras > Item Scale: how big an item is drawn on the ground (0), in the hotbar (1) and in the inventory (2). */
public final class ItemScale {
    private ItemScale() {}

    /** The render state of a dropped item keeps its size here (the state does not know the item). */
    public interface Holder {
        float xletxzx$itemSize();
        void xletxzx$itemSize(float size);
    }

    public static float of(int place, ItemStack stack) {
        Config.ItemScaleCfg c = Config.get().iscale;
        if (!c.on || stack == null || stack.isEmpty()) return 1f;
        Integer own = c.items(place).isEmpty() ? null : c.items(place).get(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
        return Math.max(10, Math.min(400, own != null ? own : c.all[place])) / 100f;
    }

    /** Everything drawn until pop() is f times as big, around the middle of the slot at x, y. */
    public static void push(GuiGraphics ctx, int x, int y, float f) {
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + 8f, y + 8f);
        ctx.pose().scale(f, f);
        ctx.pose().translate(-x - 8f, -y - 8f);
    }

    public static void pop(GuiGraphics ctx) { ctx.pose().popMatrix(); }
}