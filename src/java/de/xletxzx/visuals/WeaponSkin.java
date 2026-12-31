package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Cosmetics > Weapons (2026-12-28, new models 2026-12-29): your sword looks like something else in your own hand. Only the picture on
 * your screen is different, the sword stays the same item. The hands tell us which item comes next (ThirdItemMixin, HandScaleMixin),
 * WeaponSkinMixin asks draw() before Minecraft draws the item. So every setting of the hand (View Model, sizes, swings, main hand)
 * is already in the pose; we only add where the fingers hold the grip. The left hand gets the exact mirror picture.
 */
public final class WeaponSkin {
    private WeaponSkin() {}

    /** The item that is drawn next is a sword in your own hand and gets our look. */
    public static boolean next;
    /** When our look was on the screen the last time (for the test). */
    static long drawnAt;

    private static String chosen() {
        Config c = Config.get();
        return c == null || c.cos == null ? "" : c.cos.slot.getOrDefault("weapon", "");
    }

    public static boolean wants(ItemStack st, boolean me) {
        try {
            if (!me || st == null || st.isEmpty() || !st.is(net.minecraft.tags.ItemTags.SWORDS)) return false;
            String v = chosen();
            return !v.isEmpty() && (PremiumThings.can() || !PremiumThings.is(v.replace("gen:", "")));
        } catch (Throwable t) { return false; }
    }

    // ---------------------------------------------------------------- how it moves
    /** Per hand (0 = right, 1 = left): seen the last time, taken into the hand, last hit, last spin after a fight. */
    private static final long[] SEEN = new long[2], TAKEN = new long[2], HIT = new long[2], SPUN = new long[2];
    private static boolean swung;
    private static int swingAt;

    /** Degrees around the finger ring (claw knives) or around the grip. */
    private static float move(int hand, boolean claw) {
        long now = System.currentTimeMillis();
        if (now - SEEN[hand] > 300) { TAKEN[hand] = now; HIT[hand] = 0; SPUN[hand] = now; }
        SEEN[hand] = now;
        var p = Minecraft.getInstance().player;
        boolean main = (Minecraft.getInstance().options.mainHand().get() == HumanoidArm.LEFT) == (hand == 1);
        if (p != null && main) {
            boolean s = ShieldSync.swinging(p); int at = ShieldSync.swingTime(p);
            if (s && (!swung || at < swingAt)) HIT[hand] = now;
            swung = s; swingAt = at;
        }
        if (!Config.get().cos.animate) return 0;
        float a = 0;
        // taken into the hand: it spins around the finger and comes to rest
        float t = (now - TAKEN[hand]) / (claw ? 750f : 480f);
        if (t < 1) a -= (claw ? 720 : 360) * (float) Math.pow(1 - t, 3);
        if (claw) {
            float h = (now - HIT[hand]) / 260f;   // a hit: the claw hooks forward
            if (h < 1) a += 46 * (float) Math.sin(Math.PI * Math.pow(h, 0.7));
            if (HIT[hand] > SPUN[hand] && now - HIT[hand] > 1100) SPUN[hand] = now;   // the fight is over: one more spin
            float e = (now - SPUN[hand]) / 520f;
            if (HIT[hand] != 0 && e < 1) a -= 360 * (float) Math.pow(1 - e, 2.4);
            a += 2.4f * (float) Math.sin(now % 1_000_000L / 1000.0 * 1.7);   // hangs loosely
        }
        return a;
    }

    /** Butterfly knife: how far the blade is turned (0 = open, -180 = closed). It opens when you take it and flips once after a fight. */
    private static float fold(int hand) {
        if (!Config.get().cos.animate) return 0;
        long now = System.currentTimeMillis();
        float t = (now - TAKEN[hand]) / 620f;
        if (t < 1) { float e = 1 - t; return -180 * e * e * (1 + 2 * t) + 9 * (float) Math.sin(Math.PI * Math.max(0, t * 3 - 2)); }
        if (HIT[hand] > SPUN[hand] && now - HIT[hand] > 1100) SPUN[hand] = now;
        t = (now - SPUN[hand]) / 760f;
        return HIT[hand] != 0 && t < 1 ? -180 * (float) Math.pow(Math.sin(Math.PI * t), 1.4) : 0;
    }
    private static void turnAt(PoseStack ps, float x, float y, float deg) { ps.translate(x / 16f, y / 16f, 0); ps.mulPose(Axis.ZP.rotationDegrees(deg)); ps.translate(-x / 16f, -y / 16f, 0); }

    /** True = our look was drawn, Minecraft leaves its sword out. */
    public static boolean draw(PoseStack ps, SubmitNodeCollector nodes, int light) {
        if (!next || ThirdItem.ctx == null) return false;
        Cosmetics3D.Shape s = Cosmetics3D.resolve(chosen());
        if (s == null) return false;
        boolean first = !ThirdItem.outside();
        boolean left = ThirdItem.ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || ThirdItem.ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        Config.Cosmetics c = Config.get().cos;
        float[] f = Cosmetics3D.fit("weapon", s);
        float size = (first ? ThirdItem.first : ThirdItem.scale) * f[3] * c.slotScale.getOrDefault("weapon", 100) / 100f;
        int alpha = Math.max(0, Math.min(100, ThirdItem.alpha)), up = c.slotY.getOrDefault("weapon", 0), turn = c.slotTurn.getOrDefault("weapon", 0);
        Identifier pic = Cosmetics3D.picture(c.slotPic.get("weapon"));
        CosmeticLayer.Out out = new CosmeticLayer.Out(nodes);
        ps.pushPose();
        try {
            if (s.mesh != null) {
                KnifeMesh m = s.mesh;
                Vector3f at = new Vector3f(); Quaternionf q = new Quaternionf();
                KnifeMesh.hold(m.claw, first, left, at, q);
                ps.translate(at.x / 16f, (at.y + (first ? up : 0)) / 16f, (at.z + (first ? 0 : up)) / 16f);
                //#if MC >= 26.3
                //$$ ps.rotate(q);
                //#else
                ps.mulPose(q);
                //#endif
                float k = (first ? 0.7f : 0.85f) * size, a = move(left ? 1 : 0, m.claw);
                ps.scale(k, k, k);   // around the grip: it stays in the hand with every size
                if (turn != 0) ps.mulPose(Axis.YP.rotationDegrees(turn));
                if (a != 0) turnAt(ps, m.ringX, m.ringY, a);
                boolean see = alpha < 100 || m.glass && pic == null;
                Identifier tex = pic != null ? pic : Cosmetics3D.white();
                var type = see ? RenderTypes.entityTranslucent(tex) : RenderTypes.entityCutoutNoCull(tex);
                float open = m.fold() ? fold(left ? 1 : 0) : 0;
                if (open == 0) out.geo(ps, type, (pose, vc) -> Cosmetics3D.drawMesh(pose, vc, m, pic != null, light, alpha));
                else {   // the handle in the hand stays, the blade turns around its pin, the loose handle around the pin in the blade
                    out.geo(ps, type, (pose, vc) -> Cosmetics3D.drawMesh(pose, vc, m, pic != null, light, alpha, 0, m.foldA));
                    turnAt(ps, m.pinBX, m.pinBY, open);
                    out.geo(ps, type, (pose, vc) -> Cosmetics3D.drawMesh(pose, vc, m, pic != null, light, alpha, m.foldB, m.foldC));
                    turnAt(ps, m.pinAX, m.pinAY, open);
                    out.geo(ps, type, (pose, vc) -> Cosmetics3D.drawMesh(pose, vc, m, pic != null, light, alpha, m.foldA, m.foldB));
                }
                drawnAt = System.currentTimeMillis();
                return true;
            }
            // own models: the same place as every sword of Minecraft (model item/handheld)
            if (first) ps.translate((left ? -1.13f : 1.13f) / 16f, 3.2f / 16f, 1.13f / 16f); else ps.translate(0, 4f / 16f, 0.5f / 16f);
            ps.mulPose(Axis.YP.rotationDegrees(-90));
            ps.mulPose(Axis.ZP.rotationDegrees(first ? 25 : 55));
            float k = (first ? 0.68f : 0.85f) * size;
            ps.scale(k, k, k);
            ps.translate(0, up / 16f, 0);
            if (turn != 0) ps.mulPose(Axis.YP.rotationDegrees(turn));
            ps.mulPose(Axis.XP.rotationDegrees(180));   // our shapes count y downwards
            ps.translate(-f[0] / 16f, -f[1] / 16f, -f[2] / 16f);
            if (pic != null) out.geo(ps, RenderTypes.entityCutoutNoCull(pic), (pose, vc) -> Cosmetics3D.draw(pose, vc, s, 0, true, light));
            else if (s.imported && !s.textures.isEmpty()) for (int i = 0; i < s.textures.size(); i++) {
                final int ti = i;
                out.geo(ps, RenderTypes.entityCutoutNoCull(s.textures.get(i)), (pose, vc) -> Cosmetics3D.draw(pose, vc, s, ti, false, light));
            } else out.geo(ps, s.glass ? RenderTypes.entityTranslucent(Cosmetics3D.white()) : RenderTypes.entityCutoutNoCull(Cosmetics3D.white()), (pose, vc) -> Cosmetics3D.draw(pose, vc, s, 0, false, light));
            drawnAt = System.currentTimeMillis();
            return true;
        } catch (Throwable t) { return false; }
        finally { ps.popPose(); }
    }
}
