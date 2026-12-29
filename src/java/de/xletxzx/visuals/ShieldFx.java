package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Shield Status: the colour of the own shield in first person. ShieldMixin draws it as a see-through layer over the whole
 * shield (multiplying it into the brown wood made every colour nearly brown, and a banner on the shield stayed as it was).
 */
public final class ShieldFx {
    private ShieldFx() {}

    /** How much of the shield the colour covers at 100 % opacity. */
    private static final float COVER = 0.6f;

    /** ARGB of the colour layer for the shield that is drawn right now, 0 = none (other players, inventory, F5 ...). */
    public static int layer(ItemDisplayContext ctx) {
        try {
            boolean right = ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
            if (!right && ctx != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) return 0;
            Config.Shield c = Config.get().shield;
            if (c == null || !c.on) return 0;
            Player p = Minecraft.getInstance().player;
            if (p == null) return 0;
            InteractionHand hand = right == (p.getMainArm() == HumanoidArm.RIGHT) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            ItemStack st = p.getItemInHand(hand);
            if (!st.is(Items.SHIELD)) return 0;
            float cd = p.getCooldowns().getCooldownPercent(st, 0f);
            boolean using = p.isUsingItem() && p.getUsedItemHand() == hand && p.getUseItem().is(Items.SHIELD);
            return pick(c, cd, using, using && p.isBlocking(), Tone.c(ExtrasPanel.SHIELD, 0xFF000000) >>> 24, ThirdItem.alpha);
        } catch (Throwable t) {
            return 0;
        }
    }

    /** The colour for one state; cd = 1 just disabled ... 0 ready again, tone 0-255 and alpha 0-100 = the opacity settings. */
    static int pick(Config.Shield c, float cd, boolean using, boolean blocking, int tone, int alpha) {
        boolean show;
        int col;
        float a = COVER;
        if (cd > 0f) {
            show = c.tintDisabled; col = c.disabled;
            if (c.fade) a *= 0.3f + 0.7f * Math.min(1f, cd);
        } else if (blocking) { show = c.tintBlock; col = c.block; }
        else if (using) { show = c.tintRaise; col = c.raise; }
        else { show = c.tintReady; col = c.ready; }
        if (!show) return 0;
        int al = Math.round(a * tone * Math.max(0, Math.min(100, alpha)) / 100f);
        return al <= 0 ? 0 : al << 24 | Tone.rgb(ExtrasPanel.SHIELD, col & 0xFFFFFF);
    }

    public static Identifier white() { return Cosmetics3D.white(); }
}