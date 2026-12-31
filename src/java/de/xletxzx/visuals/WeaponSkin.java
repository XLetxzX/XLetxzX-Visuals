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
    /** Per hand (0 = right, 1 = left). The moves themselves are in KnifeMoves. */
    private static final KnifeMoves.Track[] HANDS = {new KnifeMoves.Track(), new KnifeMoves.Track()};
    private static boolean swung;
    private static int swingAt, slot = -1;
    /** Key "Look at your knife" (H, can be changed). */
    public static net.minecraft.client.KeyMapping lookKey;
    private static long lookAt;
    public static void look() { lookAt = System.currentTimeMillis(); }

    /** Where the knife is right now, see KnifeMoves.X ... */
    private static float[] moves(int hand, KnifeMesh m) {
        KnifeMoves.Track k = HANDS[hand];
        if (!Config.get().cos.animate) { k.still(); return k.out; }
        long now = System.currentTimeMillis();
        var mc = Minecraft.getInstance(); var p = mc.player;
        boolean main = (mc.options.mainHand().get() == HumanoidArm.LEFT) == (hand == 1), fresh = false;
        if (p != null && main) { int s = V.selectedSlot(p.getInventory()); fresh = s != slot; slot = s; }
        k.see(m.moves, now, fresh);
        if (p != null && main) {
            boolean s = ShieldSync.swinging(p); int at = ShieldSync.swingTime(p);
            if (s && (!swung || at < swingAt)) k.hit(m.moves, now, !p.onGround() && p.fallDistance > 0);
            swung = s; swingAt = at;
        }
        if (now - lookAt < 200) { if (main || !swordInMain(p)) lookAt = 0; k.look(m.moves, now); }
        k.step(m.moves, now);
        return k.out;
    }
    private static boolean swordInMain(net.minecraft.world.entity.player.Player p) { return p != null && p.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS); }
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
                float[] o = moves(left ? 1 : 0, m);
                float side = left ? -1 : 1;   // the left hand is the mirror picture
                if (first) {   // the hand itself moves only in your own view, seen from outside your arm does that
                    ps.translate(side * o[KnifeMoves.X] / 16f, o[KnifeMoves.Y] / 16f, o[KnifeMoves.Z] / 16f);
                }
                ps.translate(at.x / 16f, (at.y + (first ? up : 0)) / 16f, (at.z + (first ? 0 : up)) / 16f);
                if (first) {
                    ps.mulPose(Axis.YP.rotationDegrees(side * o[KnifeMoves.YAW]));
                    ps.mulPose(Axis.XP.rotationDegrees(o[KnifeMoves.PITCH]));
                    ps.mulPose(Axis.ZP.rotationDegrees(side * o[KnifeMoves.ROLL]));
                }
                //#if MC >= 26.3
                //$$ ps.rotate(q);
                //#else
                ps.mulPose(q);
                //#endif
                float k = (first ? 0.7f : 0.85f) * size, a = o[KnifeMoves.SPIN];
                ps.scale(k, k, k);   // around the grip: it stays in the hand with every size
                if (turn != 0) ps.mulPose(Axis.YP.rotationDegrees(turn));
                if (a != 0) turnAt(ps, m.ringX, m.ringY, a);
                boolean see = alpha < 100 || m.glass && pic == null;
                Identifier tex = pic != null ? pic : Cosmetics3D.white();
                var type = see ? RenderTypes.entityTranslucent(tex) : RenderTypes.entityCutoutNoCull(tex);
                float open = m.fold() ? o[KnifeMoves.FOLD] : 0;
                if (open == 0) out.geo(ps, type, (pose, vc) -> Cosmetics3D.drawMesh(pose, vc, m, pic != null, light, alpha));
                else {   // the handle in the hand stays, the blade turns around its pin, the loose handle around the pin in the blade
                    out.geo(ps, type, (pose, vc) -> Cosmetics3D.drawMesh(pose, vc, m, pic != null, light, alpha, 0, m.foldA));
                    turnAt(ps, m.pinBX, m.pinBY, open);
                    out.geo(ps, type, (pose, vc) -> Cosmetics3D.drawMesh(pose, vc, m, pic != null, light, alpha, m.foldB, m.foldC));
                    if (m.foldB > m.foldA) {
                    turnAt(ps, m.pinAX, m.pinAY, open);
                    out.geo(ps, type, (pose, vc) -> Cosmetics3D.drawMesh(pose, vc, m, pic != null, light, alpha, m.foldA, m.foldB));
                    }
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
