package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.item.ItemStack;

/** Extras > Cleaner Hit: which item is drawn in first person right now, and whether it swings like in Bedrock. */
public final class CleanerHit {
    private CleanerHit() {}

    /** The item of the hand that is drawn right now (set by ViewModelMixin before every hand). */
    public static ItemStack hand = ItemStack.EMPTY;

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
