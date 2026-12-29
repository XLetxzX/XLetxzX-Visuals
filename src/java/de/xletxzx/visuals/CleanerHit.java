package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.item.ItemStack;

/** Extras > Cleaner Hit: which item is drawn in first person right now, and whether it swings like in Bedrock. */
public final class CleanerHit {
    private CleanerHit() {}

    /** The item of the hand that is drawn right now (set by ViewModelMixin before every hand). */
    public static ItemStack hand = ItemStack.EMPTY;

    /** Is the main hand drawn right now, and how far is its swing (0..1)? Set together with hand. */
    public static boolean mainHand;
    public static float swing;

    /** The own swing (strength + picked items). */
    public static boolean use() {
        Config.CleanerHit c = Config.get().chit;
        if (c == null || !c.on) return false;
        ItemStack s = hand;
        return s != null && !s.isEmpty() && c.items.contains(DropTweaks.key(s));
    }

    /** "Bedrock hit" is on: every item, nothing to pick. */
    public static boolean bedrock() {
        Config.CleanerHit c = Config.get().chit;
        return c != null && c.bedrock;
    }

    /**
     * "1.8 hit" is on. The swing path of Minecraft is still the one of 1.8 (same numbers), new since 1.9 is only how the
     * item comes up: see BedrockHitMixin. So here the own swings are just left out.
     */
    public static boolean old() {
        Config.CleanerHit c = Config.get().chit;
        return c != null && c.old && !c.bedrock;
    }

    // ---- 1.8 hit: the old sword block, and hits that go on while an item is used (block hit) ----

    /** The turn of a swing, the same numbers in 1.7, 1.8 and today. */
    private static void turn(PoseStack pose, int i, float t) {
        float f = sin(t * t * 180f), g = sin((float) Math.sqrt(t) * 180f);
        pose.mulPose(Axis.YP.rotationDegrees(i * (45f - f * 20f)));
        pose.mulPose(Axis.ZP.rotationDegrees(-i * g * 20f));
        pose.mulPose(Axis.XP.rotationDegrees(-g * 80f));
        pose.mulPose(Axis.YP.rotationDegrees(-i * 45f));
    }

    private static boolean usable(ItemStack s) {   // what could be used while hitting in the old versions
        if (s.getItem() instanceof net.minecraft.world.item.ShieldItem) return false;
        return switch (s.getUseAnimation()) { case EAT, DRINK, BLOCK, BOW -> true; default -> false; };
    }

    /**
     * Right click with a sword: it blocks like before 1.9. Only a picture, it protects from nothing and nothing is sent.
     * Not when the other hand holds something that right click would use.
     */
    public static boolean swordBlock() {
        if (!old() || !mainHand || hand == null || !hand.is(net.minecraft.tags.ItemTags.SWORDS)) return false;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null || V.screen(mc) != null || !mc.options.keyUse.isDown() || mc.player.isUsingItem()) return false;
        ItemStack off = mc.player.getOffhandItem();
        return off.isEmpty() || off.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
    }

    /** Instead of the swing while the sword blocks: no way to the side, only the turn, then the old block pose. */
    public static void blockHit(PoseStack pose, int i, float t) {
        float root = (float) Math.sqrt(t) * 180f;
        pose.translate(i * 0.4f * sin(root), -0.2f * sin(root * 2f), 0.2f * sin(t * 180f));   // the path off
        turn(pose, i, t);
        pose.translate(i * -0.14142136f, 0.08f, 0.14142136f);
        pose.mulPose(Axis.XP.rotationDegrees(-102.25f));
        pose.mulPose(Axis.YP.rotationDegrees(i * 13.365f));
        pose.mulPose(Axis.ZP.rotationDegrees(i * 78.05f));
    }

    /** The item is at its resting place: a used item (food, bow, a sword the server lets block) swings on. */
    public static void usedHit(PoseStack pose, int i) {
        if (!old() || swing <= 0f || hand == null || hand.isEmpty()) return;
        var p = net.minecraft.client.Minecraft.getInstance().player;
        if (p == null || !p.isUsingItem() || (p.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND) != mainHand || !usable(hand)) return;
        turn(pose, i, swing);
    }

    /** Hitting a block while an item is used: before 1.8 the hand swung then. Only your own picture, nothing is sent or broken. */
    static void tick(net.minecraft.client.Minecraft mc) {
        if (!old() || mc.player == null || V.screen(mc) != null || !mc.player.isUsingItem() || !mc.options.keyAttack.isDown()) return;
        if (mc.hitResult == null || mc.hitResult.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK || !usable(mc.player.getUseItem())) return;
        //#if MC >= 26.3
        //$$ mc.player.swing(mc.player.getUsedItemHand(), net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        //#else
        mc.player.swing(mc.player.getUsedItemHand(), false);
        //#endif
    }

    /**
     * How far the item in the hand is up again (0..1) after a hit or a change of the item. 1.8 has no attack cooldown:
     * the item stays up after a hit and comes up at once after a change. Only the look, the cooldown itself stays.
     */
    public static float raise(float scale) {
        if (old()) return 1f;
        //#if MC < 1.21.9
        //$$ if (bedrock()) return 1f;   // here the item would sink after every hit
        //#endif
        return scale;
    }

    private static float sin(float degrees) { return (float) Math.sin(Math.toRadians(degrees)); }

    /**
     * The first person swing of Bedrock Edition with the numbers Mojang publishes for it (bedrock-samples,
     * player_firstperson: attack_rotation on top of the resting arm). Bedrock turns the whole arm around the shoulder
     * and the item goes with it; here that same movement is put on the item of Java. t = swing 0..1, i = 1 right, -1 left.
     * Called after Java moved the item to its resting place and added its own swing path, which is taken away first.
     */
    public static void bedrockSwing(PoseStack pose, int i, float t) {
        if (t <= 0f || t >= 1f) return;
        float root = (float) Math.sqrt(t) * 180f;
        pose.translate(i * 0.4f * sin(root), -0.2f * sin(root * 2f), 0.2f * sin(t * 180f));   // Java's path off

        float f = sin((1f - t) * 180f), q = (1f - t) * (1f - t);
        float side = sin(f * t * 112f), turn = sin(f * q * 280f);
        // the arm in pixels, seen from the camera (at rest 8.5 / -12 / -12)
        float x = 8.5f + Math.max(-15.5f * side, -7f) * side;
        float y = -12f + sin(f * q * 200f) * 7.5f - f * t * 15f;
        float z = -12f - sin(f * t * 120f) * 1.75f;

        // the resting place of an item in Java is 0.56 / -0.52 / -0.72
        pose.translate(i * (x / 16f - 0.56f), y / 16f + 0.52f, z / 16f + 0.72f);
        pose.mulPose(Axis.ZP.rotationDegrees(-i * (115f + 20f * turn)));
        pose.mulPose(Axis.YP.rotationDegrees(i * (45f - 40f * turn)));
        pose.mulPose(Axis.XP.rotationDegrees(95f - 60f * turn));
        // minus the resting arm
        pose.mulPose(Axis.XP.rotationDegrees(-95f));
        pose.mulPose(Axis.YP.rotationDegrees(-i * 45f));
        pose.mulPose(Axis.ZP.rotationDegrees(i * 115f));
        pose.translate(i * (0.56f - 8.5f / 16f), -0.52f + 0.75f, -0.72f + 0.75f);
    }
}
