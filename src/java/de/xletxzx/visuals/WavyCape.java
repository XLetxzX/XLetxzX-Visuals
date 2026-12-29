package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Wavy capes - real cloth physics like the Modrinth mod "Wavey Capes" (own code, nothing copied): every cape is a
 * chain of 16 pieces hanging at your back (Cloth). Gravity pulls it down; when you walk, jump, fall or turn, the cloth
 * stays behind in the world and swings after you. Drawn in 16 strips with the normal cape picture (64 x 32).
 * Works in every Minecraft version since 2026-12-28. Hook: WavyCapeMixin (CapeLayer).
 */
public final class WavyCape {
    private WavyCape() {}

    private static final int N = Cloth.N;   // pieces / strips
    private static final double FAR = 64 * 64;

    private static boolean told;
    /** Written into the log once, not with every picture. */
    public static void failed(Throwable t) { if (!told) { told = true; System.err.println("[XLetxzX] wavy cape failed: " + t); } }

    static Config.WavyCape cfg() { return Config.get().wavy; }

    public static boolean use(AvatarRenderState st) {
        Config.WavyCape c = cfg();
        return c.on && st.distanceToCameraSq < FAR && (c.others || SelfArmor.isMine(st) || me(st));
    }

    private static boolean me(AvatarRenderState st) {
        net.minecraft.client.player.LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.getId() == st.id;
    }

    /** The picture of the cape you wear (Minecraft's or the one of Cosmetics), null = none. */
    static Identifier myCape() {
        net.minecraft.client.player.LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.getSkin() == null) return null;
        //#if MC >= 1.21.9
        return p.getSkin().cape() == null ? null : p.getSkin().cape().texturePath();
        //#else
        //$$ return p.getSkin().capeTexture();
        //#endif
    }

    /** Why you would not see your cape right now, null = everything is fine. */
    static String missing() {
        net.minecraft.client.player.LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return null;
        if (myCape() == null) return "You wear no cape right now, so nothing can wave. Choose one here:";
        if (!p.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.CAPE)) return "Your cape is hidden: Minecraft Options > Skin Customization > Cape.";
        return null;
    }

    // ---------------------------------------------------------------- one cloth per player (and one more for the menus)
    private static final class Sim {
        final Cloth cloth = new Cloth();
        double wx, wy, wz;
        float yaw;
        long last;
    }

    private static final java.util.Map<Integer, Sim> SIMS = new java.util.HashMap<>();
    private static long lastClean;
    /** The page Wavy Capes shows your skin right now: there the cape flies as if you were walking. */
    static long showing;

    /** Moves the cloth of this player on (real time) and returns it. */
    private static Cloth step(AvatarRenderState st, int light) {
        long now = System.nanoTime();
        if (now - lastClean > 5_000_000_000L) { lastClean = now; SIMS.values().removeIf(s -> now - s.last > 10_000_000_000L); }
        // your skin in the inventory or in a menu looks somewhere else than you do in the world: it has its own cloth
        boolean menu = SelfArmor.isPreview(st) || light == 0xF000F0 && V.screen(Minecraft.getInstance()) != null;
        Sim s = SIMS.computeIfAbsent(menu ? ~st.id : st.id, k -> new Sim());
        float dt = (now - s.last) / 1.0e9f;
        if (dt < 0.0005f) return s.cloth;   // the same picture again (shadows, a second card): no second step
        double dxw = st.x - s.wx, dyw = st.y - s.wy, dzw = st.z - s.wz;
        float dYaw = (st.bodyRot - s.yaw) % 360f;
        if (dYaw > 180) dYaw -= 360;
        if (dYaw < -180) dYaw += 360;
        s.last = now; s.wx = st.x; s.wy = st.y; s.wz = st.z; s.yaw = st.bodyRot;
        // not seen for a moment or teleported: hangs down and starts again
        if (dt > 1f || dxw * dxw + dyw * dyw + dzw * dzw > 64) { s.cloth.reset(); return s.cloth; }
        Config.WavyCape c = cfg();
        double th = Math.toRadians(st.bodyRot);
        float right = (float) (dxw * -Math.cos(th) + dzw * -Math.sin(th));
        float back = (float) (dxw * Math.sin(th) + dzw * -Math.cos(th)), up = (float) dyw;
        if (menu) {
            right = up = 0;
            back = now - showing < 300_000_000L ? -3.2f * dt : 0;
            if (Math.abs(dYaw) > 25) dYaw = 0;   // several skins at once
        }
        float lean = Math.max(st.swimAmount * 1.5f, st.isCrouching ? 0.5f : 0f);
        s.cloth.move(dt, right, up, back, (float) Math.toRadians(dYaw), lean, Math.max(0, c.strength) / 100f, Math.max(10, c.speed) / 100f);
        return s.cloth;
    }

    /** Draws the cape. The pose stack is already at the body (Minecraft's body pose). */
    public static void draw(PoseStack ps, SubmitNodeCollector nodes, int light, AvatarRenderState st, Identifier tex) {
        Cloth s = step(st, light);
        ps.translate(0f, 0f, 2f / 16f);
        ps.mulPose(Axis.YP.rotationDegrees(180f));   // the cape box looks backwards (like Minecraft's)
        new CosmeticLayer.Out(nodes).geo(ps, RenderTypes.entityCutoutNoCull(tex), (pose, vc) -> strips(pose, vc, light, s));
    }

    /** The cape itself: 16 strips with outside, inside and edges. */
    static void strips(PoseStack.Pose pose, VertexConsumer vc, int light, Cloth s) {
        // body frame (x right, y up, z back, blocks) -> box space (x right, y down, z = -back, pixels)
        float[] y = new float[N + 1], z = new float[N + 1], xo = new float[N + 1], ny = new float[N + 1], nz = new float[N + 1];
        for (int i = 0; i <= N; i++) { y[i] = -s.dy[i] * 16f; z[i] = -s.dz[i] * 16f; xo[i] = s.dx[i] * 16f; }
        for (int i = 0; i <= N; i++) {
            int a = Math.max(0, i - 1), b = Math.min(N, i + 1);
            float dy = y[b] - y[a], dz = z[b] - z[a], d = (float) Math.sqrt(dy * dy + dz * dz);
            if (d < 1e-5f) { dy = 1; dz = 0; d = 1; }
            dy /= d; dz /= d;
            ny[i] = dz; nz[i] = -dy;   // the outside (behind you)
        }
        float len = 16f / N;
            for (int i = 0; i < N; i++) {
                float va = 1f + i * len, vb = 1f + (i + 1) * len;
                float l0 = -5f + xo[i], r0 = 5f + xo[i], l1 = -5f + xo[i + 1], r1 = 5f + xo[i + 1];
                float iy0 = y[i], iz0 = z[i], iy1 = y[i + 1], iz1 = z[i + 1];
                float oy0 = iy0 + ny[i], oz0 = iz0 + nz[i], oy1 = iy1 + ny[i + 1], oz1 = iz1 + nz[i + 1];
                // outside: what people behind you see (texture 1..11)
                quad(pose, vc, light, l0, oy0, oz0, r0, oy0, oz0, r1, oy1, oz1, l1, oy1, oz1, 1, va, 11, va, 11, vb, 1, vb, 0, ny[i], nz[i]);
                // inside: towards your back (texture 12..22)
                quad(pose, vc, light, r0, iy0, iz0, l0, iy0, iz0, l1, iy1, iz1, r1, iy1, iz1, 12, va, 22, va, 22, vb, 12, vb, 0, -ny[i], -nz[i]);
                // the two thin side edges
                quad(pose, vc, light, l0, iy0, iz0, l0, oy0, oz0, l1, oy1, oz1, l1, iy1, iz1, 0, va, 1, va, 1, vb, 0, vb, -1, 0, 0);
                quad(pose, vc, light, r0, oy0, oz0, r0, iy0, iz0, r1, iy1, iz1, r1, oy1, oz1, 11, va, 12, va, 12, vb, 11, vb, 1, 0, 0);
            }
            // top and bottom edges
            quad(pose, vc, light, -5f, y[0], z[0], 5f, y[0], z[0], 5f, y[0] + ny[0], z[0] + nz[0], -5f, y[0] + ny[0], z[0] + nz[0], 1, 0, 11, 0, 11, 1, 1, 1, 0, -1, 0);
            float lb = -5f + xo[N], rb = 5f + xo[N];
            quad(pose, vc, light, lb, y[N] + ny[N], z[N] + nz[N], rb, y[N] + ny[N], z[N] + nz[N], rb, y[N], z[N], lb, y[N], z[N], 11, 1, 21, 1, 21, 0, 11, 0, 0, 1, 0);
    }

    /** One four-cornered piece (pixel coordinates, texture pixels of the 64 x 32 cape picture). */
    private static void quad(PoseStack.Pose pose, VertexConsumer vc, int light,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
                             float au, float av, float bu, float bv, float cu, float cv, float du, float dv, float nx, float nyy, float nzz) {
        v(pose, vc, light, ax, ay, az, au, av, nx, nyy, nzz);
        v(pose, vc, light, bx, by, bz, bu, bv, nx, nyy, nzz);
        v(pose, vc, light, cx, cy, cz, cu, cv, nx, nyy, nzz);
        v(pose, vc, light, dx, dy, dz, du, dv, nx, nyy, nzz);
    }

    private static void v(PoseStack.Pose pose, VertexConsumer vc, int light, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        vc.addVertex(pose, x / 16f, y / 16f, z / 16f).setColor(-1).setUv(u / 64f, v / 32f)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
