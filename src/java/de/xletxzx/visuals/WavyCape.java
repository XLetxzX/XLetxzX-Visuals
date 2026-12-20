//#file MC >= 1.21.9 && MC < 26.1
package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Wavy capes - real cloth physics like the Modrinth mod "Wavey Capes" (own code, nothing copied): every cape is a
 * chain of 16 pieces hanging at your back. Gravity pulls it down; when you walk, jump, fall or turn, the cloth stays
 * behind in the world and swings after you. Drawn in 16 strips with the normal cape picture (64 x 32).
 * Hook: WavyCapeMixin (CapeLayer.submit).
 */
public final class WavyCape {
    private WavyCape() {}

    private static final int N = 16;   // pieces / strips

    static Config.WavyCape cfg() { return Config.get().wavy; }

    public static boolean use(AvatarRenderState st) {
        Config.WavyCape c = cfg();
        return c.on && (c.others || SelfArmor.isMine(st));
    }

    // ---------------------------------------------------------------- cloth physics (one chain of points per player)
    /** One cape: N+1 points in the player's body frame (x = to the right, y = up, z = behind you), in blocks. */
    private static final class Sim {
        final float[] x = new float[N + 1], y = new float[N + 1], z = new float[N + 1];
        final float[] ox = new float[N + 1], oy = new float[N + 1], oz = new float[N + 1];
        double wx, wy, wz;
        float yaw;
        long last, seen;
        boolean fresh = true;
    }

    private static final java.util.Map<Integer, Sim> SIMS = new java.util.HashMap<>();
    private static long lastClean;

    /** Moves the cloth of this player one step (real time) and returns it. */
    private static Sim step(AvatarRenderState st) {
        long now = System.nanoTime();
        if (now - lastClean > 5_000_000_000L) { lastClean = now; SIMS.values().removeIf(s -> now - s.seen > 10_000_000_000L); }
        Sim s = SIMS.computeIfAbsent(st.id, k -> new Sim());
        s.seen = now;
        float seg = 1f / N;   // 16 px = 1 block, in N pieces
        if (s.fresh) {   // start: hanging straight down, a little behind the back
            for (int i = 0; i <= N; i++) { s.x[i] = s.ox[i] = 0; s.y[i] = s.oy[i] = -i * seg; s.z[i] = s.oz[i] = 0.02f * i * seg; }
            s.wx = st.x; s.wy = st.y; s.wz = st.z; s.yaw = st.bodyRot; s.last = now; s.fresh = false;
            return s;
        }
        float dt = Math.min(0.05f, (now - s.last) / 1.0e9f);
        if (dt < 0.0005f) return s;   // the same frame again (armour, menu): no second step
        s.last = now;
        Config.WavyCape c = cfg();
        float k = Math.max(0, c.strength) / 100f;
        // how far the player moved / turned since the last step, in the body frame
        double dxw = st.x - s.wx, dyw = st.y - s.wy, dzw = st.z - s.wz;
        s.wx = st.x; s.wy = st.y; s.wz = st.z;
        if (dxw * dxw + dyw * dyw + dzw * dzw > 16) { s.fresh = true; return s; }   // teleport: start again
        double th = Math.toRadians(st.bodyRot);
        float right = (float) (dxw * -Math.cos(th) + dzw * -Math.sin(th));
        float back = (float) (dxw * Math.sin(th) + dzw * -Math.cos(th));
        float up = (float) dyw;
        float dYaw = st.bodyRot - s.yaw;
        while (dYaw > 180) dYaw -= 360;
        while (dYaw < -180) dYaw += 360;
        s.yaw = st.bodyRot;
        float cs = (float) Math.cos(Math.toRadians(dYaw)), sn = (float) Math.sin(Math.toRadians(dYaw));
        float g = 9.0f, damp = 0.985f;
        float sp = Math.max(10, c.speed) / 100f;
        float windT = st.ageInTicks * 0.08f * sp;
        for (int i = 1; i <= N; i++) {
            // the cloth stays where it was in the world: in the body frame it moves the other way (k = how much)
            float px = s.x[i] - right * k, py = s.y[i] - up * k, pz = s.z[i] - back * k;
            float rx = px * cs + pz * sn, rz = -px * sn + pz * cs;   // you turned: it swings to the other side
            px = px + (rx - px) * k;
            pz = pz + (rz - pz) * k;
            // Verlet: keep going (with a little air drag) + gravity + a soft breeze
            float vx = (s.x[i] - s.ox[i]) * damp, vy = (s.y[i] - s.oy[i]) * damp, vz = (s.z[i] - s.oz[i]) * damp;
            s.ox[i] = px; s.oy[i] = py; s.oz[i] = pz;
            float f = i / (float) N;
            float breeze = (float) Math.sin(windT + i * 0.45f) * 0.35f * f * sp;
            s.x[i] = px + vx;
            s.y[i] = py + vy - g * dt * dt;
            s.z[i] = pz + vz + breeze * dt * dt;
        }
        // keep every piece the same length; the cloth cannot go into your back or fly too far to the side
        for (int it = 0; it < 6; it++) {
            s.x[0] = 0; s.y[0] = 0; s.z[0] = 0;
            for (int i = 1; i <= N; i++) {
                float dx = s.x[i] - s.x[i - 1], dy = s.y[i] - s.y[i - 1], dz = s.z[i] - s.z[i - 1];
                float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d < 1e-6f) { dx = 0; dy = -1; dz = 0; d = 1; }
                float m = seg / d;
                s.x[i] = s.x[i - 1] + dx * m; s.y[i] = s.y[i - 1] + dy * m; s.z[i] = s.z[i - 1] + dz * m;
                if (s.z[i] < 0.01f) s.z[i] = 0.01f;
                s.x[i] = Math.max(-0.6f, Math.min(0.6f, s.x[i]));
            }
        }
        return s;
    }

    /** Draws the cape. The pose stack is already at the body (Minecraft's body pose). */
    public static void draw(PoseStack ps, SubmitNodeCollector nodes, int light, AvatarRenderState st, Identifier tex) {
        Sim s = step(st);
        ps.translate(0f, 0f, 2f / 16f);
        ps.mulPose(Axis.YP.rotationDegrees(180f));   // the cape box looks backwards (like Minecraft's)
        // body frame (x right, y up, z back, blocks) -> box space (x right, y down, z = -back, pixels)
        float[] y = new float[N + 1], z = new float[N + 1], xo = new float[N + 1], ny = new float[N + 1], nz = new float[N + 1];
        for (int i = 0; i <= N; i++) { y[i] = -s.y[i] * 16f; z[i] = -s.z[i] * 16f; xo[i] = s.x[i] * 16f; }
        for (int i = 0; i <= N; i++) {
            int a = Math.max(0, i - 1), b = Math.min(N, i + 1);
            float dy = y[b] - y[a], dz = z[b] - z[a], d = (float) Math.sqrt(dy * dy + dz * dz);
            if (d < 1e-5f) { dy = 1; dz = 0; d = 1; }
            dy /= d; dz /= d;
            ny[i] = dz; nz[i] = -dy;   // the outside (behind you)
        }
        float len = 16f / N;
        nodes.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(tex), (pose, vc) -> {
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
            quad(pose, vc, light, lb, y[N] + ny[N], z[N] + nz[N], rb, y[N] + ny[N], z[N] + nz[N], rb, y[N], z[N], lb, y[N], z[N], 11, 0, 21, 0, 21, 1, 11, 1, 0, 1, 0);
        });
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
