package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Cosmetics > World > Ride a dragon (2026-12-28): a small violet dragon under you, you sit on its back. Only a picture on your own
 * screen: you walk exactly as before. Really flying on it works only in your own closed singleplayer world (fly).
 */
public final class Mount {
    private Mount() {}

    static long drawnAt;
    /** How much higher you sit (blocks). */
    public static final double UP = 0.34;

    /** Is it shown right now? Not while you swim, sleep, glide or sit on something real. */
    public static boolean on() {
        Config c = Config.get();
        LocalPlayer me = Minecraft.getInstance().player;
        return c != null && c.cos != null && c.cos.mount && PremiumThings.can() && me != null && me.isAlive() && !me.isPassenger() && !me.isSleeping() && !me.isFallFlying() && !me.isVisuallySwimming() && !me.isInvisible() && !me.isSpectator();
    }

    /** Every tick of the own world: with the dragon you can fly like in creative mode. It is taken back as soon as the dragon is off. */
    static void fly(net.minecraft.server.MinecraftServer server) {
        Config.Cosmetics c = Config.get().cos;
        if (!c.mount && !c.mountFlew) return;
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null) return;
        var p = server.getPlayerList().getPlayer(me.getUUID());
        if (p == null) return;
        boolean may = c.mount && PremiumThings.can() && c.mountFly && Chains.alone();
        if (p.isCreative() || p.isSpectator()) { c.mountFlew = false; return; }
        if (may) {
            if (!p.getAbilities().mayfly) { p.getAbilities().mayfly = true; p.onUpdateAbilities(); }
            c.mountFlew = true;
            p.resetFallDistance();
        } else if (c.mountFlew) {
            c.mountFlew = false;
            p.getAbilities().mayfly = false; p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.resetFallDistance();   // you may still be in the air
        }
    }

    private static final int SKIN = 0x7A3FD0, DARK = 0x54269C, BELLY = 0xC79CF0, WING = 0x9A5CF0, BONE = 0xEDE4D0;

    static void render(Object ctx) {
        if (!on()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        float part = V.partial(mc);
        Vec3 cam = V.camPos(mc), at = me.getPosition(part);
        float yaw = Mth.rotLerp(part, me.yBodyRotO, me.yBodyRot), k = 0.30f + 0.70f * mc.level.getMaxLocalRawBrightness(me.blockPosition().above()) / 15f;
        double vx = me.getX() - me.xOld, vz = me.getZ() - me.zOld;
        float speed = (float) Math.min(1, Math.sqrt(vx * vx + vz * vz) * 4), t = System.currentTimeMillis() % 1_000_000L / 1000f;
        boolean air = !me.onGround() && !me.isInWater(), first = mc.options.getCameraType().isFirstPerson();
        Matrix4f m = new Matrix4f().translate((float) (at.x - cam.x), (float) (at.y - cam.y), (float) (at.z - cam.z)).rotateY((float) Math.toRadians(-yaw));
        V.drawWorld(ctx, RenderTypes.debugQuads(), (pose, vc) -> dragon(pose, vc, m, t, speed, air, first, k));
        drawnAt = System.currentTimeMillis();
    }

    /** Looks along +z, y is up, blocks. */
    private static void dragon(PoseStack.Pose pose, VertexConsumer vc, Matrix4f base, float t, float speed, boolean air, boolean first, float k) {
        float step = t * 9, bob = air ? 0.05f * (float) Math.sin(t * 5) : 0.02f * speed * (float) Math.abs(Math.sin(step));
        Matrix4f m = new Matrix4f(base).translate(0, 0.62f + bob, 0);
        box(pose, vc, m, -0.30f, -0.16f, -0.62f, 0.30f, 0.34f, 0.55f, SKIN, k);
        box(pose, vc, m, -0.24f, -0.21f, -0.56f, 0.24f, -0.16f, 0.50f, BELLY, k);
        for (int i = 0; i < 2; i++) box(pose, vc, m, -0.04f, 0.34f, -0.60f + i * 0.18f, 0.04f, 0.46f, -0.50f + i * 0.18f, BONE, k);
        // neck and head
        Matrix4f n = new Matrix4f(m).translate(0, 0.18f, 0.50f).rotateX(first ? -0.10f : -0.50f);
        for (int i = 0; i < 3; i++) {
            float w = 0.17f - 0.02f * i;
            box(pose, vc, n, -w, -w, 0, w, w, 0.27f, i == 1 ? DARK : SKIN, k);
            box(pose, vc, n, -0.03f, w, 0.08f, 0.03f, w + 0.09f, 0.18f, BONE, k);
            n.translate(0, 0, 0.25f).rotateX((first ? 0.03f : 0.13f) + 0.03f * (float) Math.sin(t * 1.7f + i)).rotateY(0.07f * (float) Math.sin(t * 1.1f + i * 0.8f));
        }
        n.rotateX(first ? 0.05f : 0.16f);
        box(pose, vc, n, -0.19f, -0.13f, 0, 0.19f, 0.19f, 0.34f, SKIN, k);
        box(pose, vc, n, -0.13f, -0.06f, 0.34f, 0.13f, 0.09f, 0.60f, DARK, k);
        box(pose, vc, new Matrix4f(n).translate(0, -0.06f, 0.10f).rotateX(0.10f + 0.06f * (float) Math.sin(t * 2.3f)), -0.12f, -0.06f, 0, 0.12f, 0, 0.47f, BELLY, k);
        for (int s = -1; s < 2; s += 2) {
            box(pose, vc, n, s * 0.195f - 0.012f, 0.05f, 0.18f, s * 0.195f + 0.012f, 0.13f, 0.27f, 0xFFE27A, 1);
            box(pose, vc, new Matrix4f(n).translate(s * 0.12f, 0.17f, 0.04f).rotateX(0.75f), -0.03f, 0, -0.03f, 0.03f, 0.24f, 0.03f, BONE, k);
            box(pose, vc, n, s * 0.07f - 0.02f, 0.09f, 0.52f, s * 0.07f + 0.02f, 0.12f, 0.57f, 0x2C1254, k);
            // wings: two bones with skin, they beat while you are in the air
            float beat = air ? 0.55f * (float) Math.sin(t * 9) : 0.10f * (float) Math.sin(t * 1.6f) + 0.55f;
            Matrix4f w = new Matrix4f(m).translate(s * 0.28f, 0.24f, 0.22f).rotateZ(s * beat).rotateY(s * (air ? 0.10f : 0.75f));
            side(pose, vc, w, s, 0, -0.03f, -0.03f, 0.72f, 0.03f, 0.04f, DARK, k);
            side(pose, vc, w, s, 0.02f, -0.012f, -0.62f, 0.72f, 0.012f, -0.03f, WING, k);
            w.translate(s * 0.72f, 0, 0).rotateZ(s * (air ? -0.45f * (float) Math.cos(t * 9) : -0.95f));
            side(pose, vc, w, s, 0, -0.025f, -0.03f, 0.66f, 0.025f, 0.03f, DARK, k);
            side(pose, vc, w, s, 0, -0.010f, -0.52f, 0.34f, 0.010f, -0.03f, WING, k);
            side(pose, vc, w, s, 0.34f, -0.010f, -0.32f, 0.62f, 0.010f, -0.03f, WING, k);
            // legs
            for (int f = 0; f < 2; f++) {
                float sw = air ? 0.9f : 0.55f * speed * (float) Math.sin(step + (f == 0 ? 0 : Math.PI) + (s > 0 ? Math.PI : 0));
                Matrix4f l = new Matrix4f(m).translate(s * 0.25f, -0.06f, f == 0 ? 0.36f : -0.42f).rotateX(sw);
                box(pose, vc, l, -0.10f, -0.32f, -0.11f, 0.10f, 0.08f, 0.11f, SKIN, k);
                l.translate(0, -0.30f, 0).rotateX(air ? 0.5f : -Math.max(0, sw) * 0.5f);
                box(pose, vc, l, -0.08f, -0.22f, -0.08f, 0.08f, 0, 0.08f, DARK, k);
                box(pose, vc, l, -0.10f, -0.26f, -0.08f, 0.10f, -0.20f, 0.17f, BONE, k);
            }
        }
        // tail
        Matrix4f q = new Matrix4f(m).translate(0, 0.12f, -0.60f).rotateX(0.18f);
        for (int i = 0; i < 6; i++) {
            float w = 0.17f - 0.024f * i;
            box(pose, vc, q, -w, -w, -0.27f, w, w, 0, (i & 1) == 0 ? SKIN : DARK, k);
            box(pose, vc, q, -0.025f, w, -0.18f, 0.025f, w + 0.07f, -0.08f, BONE, k);
            q.translate(0, 0, -0.25f).rotateY(0.16f * (float) Math.sin(t * 2.1f - i * 0.6f)).rotateX(-0.05f + 0.04f * (float) Math.sin(t * 1.4f - i * 0.5f));
        }
        box(pose, vc, q, -0.16f, -0.015f, -0.24f, 0.16f, 0.015f, 0, WING, k);
    }

    private static void side(PoseStack.Pose pose, VertexConsumer vc, Matrix4f m, int s, float x0, float y0, float z0, float x1, float y1, float z1, int col, float k) {
        box(pose, vc, m, Math.min(x0 * s, x1 * s), y0, z0, Math.max(x0 * s, x1 * s), y1, z1, col, k);
    }
    private static void box(PoseStack.Pose pose, VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int col, float k) {
        BoxPen.box(pose, vc, m, x0, y0, z0, x1, y1, z1, col, k);
    }
}