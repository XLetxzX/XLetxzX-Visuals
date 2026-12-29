package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Cosmetics > World > Mobs (2026-12-28): mobs out of glass or as skeletons. The boxes of every model are drawn in another way,
 * so it fits every animal and monster. Only on your own screen, never for players, never for invisible mobs, not through walls.
 */
public final class MobLook {
    private MobLook() {}

    private static final Map<Object, float[]> MARK = Collections.synchronizedMap(new WeakHashMap<>());
    static long drawnAt;

    private static String kind() { Config c = Config.get(); return c == null || c.cos == null || c.cos.mobs == null || !PremiumThings.can() ? "" : c.cos.mobs; }

    /** After the state of a mob was filled: remember how bright it stands there. The game may use the state again for others. */
    public static void mark(Object state, LivingEntity e) {
        if (kind().isEmpty() || !(e instanceof Mob) || e.isInvisible() || Bridge.menuPreview) { if (!MARK.isEmpty()) MARK.remove(state); return; }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        MARK.put(state, new float[]{0.32f + 0.68f * mc.level.getMaxLocalRawBrightness(net.minecraft.core.BlockPos.containing(e.getX(), e.getEyeY(), e.getZ())) / 15f, (float) Math.sqrt(e.distanceToSqr(mc.player))});
    }

    public static boolean on(LivingEntityRenderState st) { return !MARK.isEmpty() && !kind().isEmpty() && !st.isInvisible && MARK.containsKey(st); }

    private record Side(float[] p, int col) {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void draw(LivingEntityRenderState st, EntityModel model, PoseStack ps, SubmitNodeCollector nodes) {
        float[] mk = MARK.get(st);
        if (mk == null) return;
        boolean glass = kind().equals("glass"), near = mk[1] < 22;
        model.setupAnim(st);
        List<Side> l = new ArrayList<>();
        float k = mk[0];
        int hurt = st.hasRedOverlay ? 1 : 0;
        model.root().visit(new PoseStack(), (pose, path, i, c) -> {
            if (path.endsWith("hat") || path.contains("jacket") || path.contains("sleeve") || path.contains("pants") || path.contains("saddle") || path.contains("bridle") || path.contains("chest") && !path.contains("body")) return;
            float[] b = {c.minX / 16f, c.minY / 16f, c.minZ / 16f, c.maxX / 16f, c.maxY / 16f, c.maxZ / 16f};
            if (glass) glass(l, pose.pose(), b, k, near, hurt); else bones(l, pose.pose(), b, k, path, near, hurt);
        });
        if (l.isEmpty()) return;
        new CosmeticLayer.Out(nodes).geo(ps, glass ? BoxPen.soft() : RenderTypes.debugQuads(), (pose, vc) -> {
            for (Side s : l) for (int i = 0; i < 12; i += 3)
                if (glass) BoxPen.soft(pose, vc, s.p[i], s.p[i + 1], s.p[i + 2], s.col); else vc.addVertex(pose, s.p[i], s.p[i + 1], s.p[i + 2]).setColor(s.col);
        });
        drawnAt = System.currentTimeMillis();
    }

    private static Vector3f v(Matrix4f m, float x, float y, float z) { return m.transformPosition(new Vector3f(x, y, z)); }

    /** Clear sides with a bright frame. */
    private static void glass(List<Side> l, Matrix4f m, float[] b, float k, boolean near, int hurt) {
        int pane = BoxPen.shade(hurt > 0 ? 0xFFFF9C9C : 0xFFBFE9EE, k), rim = BoxPen.shade(hurt > 0 ? 0xFFFFD0D0 : 0xFFF2FDFF, k);
        for (int f = 0; f < 6; f++) {
            int ax = f >> 1, u = ax == 0 ? 1 : 0, w = ax == 2 ? 1 : 2;
            float at = b[ax + ((f & 1) == 0 ? 0 : 3)], u0 = b[u], u1 = b[u + 3], w0 = b[w], w1 = b[w + 3], e = Math.min(0.028f, Math.min(u1 - u0, w1 - w0) * 0.3f);
            flat(l, m, ax, at, u0, w0, u1, w1, BoxPen.alpha(pane, 0.24f + (f == 3 ? 0.06f : 0)));
            if (!near || e <= 0.002f) continue;
            int c = BoxPen.alpha(rim, 0.62f);
            flat(l, m, ax, at, u0, w0, u1, w0 + e, c); flat(l, m, ax, at, u0, w1 - e, u1, w1, c);
            flat(l, m, ax, at, u0, w0 + e, u0 + e, w1 - e, c); flat(l, m, ax, at, u1 - e, w0 + e, u1, w1 - e, c);
        }
    }

    private static void flat(List<Side> l, Matrix4f m, int ax, float at, float u0, float w0, float u1, float w1, int col) {
        float[] p = new float[12];
        for (int i = 0; i < 4; i++) {
            float u = i == 0 || i == 3 ? u0 : u1, w = i < 2 ? w0 : w1;
            Vector3f q = ax == 0 ? v(m, at, u, w) : ax == 1 ? v(m, u, at, w) : v(m, u, w, at);
            p[i * 3] = q.x; p[i * 3 + 1] = q.y; p[i * 3 + 2] = q.z;
        }
        l.add(new Side(p, col));
    }

    /** One box of the model becomes a skull, ribs or a bone. */
    private static void bones(List<Side> l, Matrix4f m, float[] b, float k, String path, boolean near, int hurt) {
        int bone = hurt > 0 ? 0xFF9A8A : 0xE4E0D2, dark = 0x1A1816, dim = BoxPen.shade(0xFF000000 | bone, 0.80f);
        float x = b[3] - b[0], y = b[4] - b[1], z = b[5] - b[2], big = Math.max(x, Math.max(y, z)), small = Math.min(x, Math.min(y, z));
        boolean head = path.contains("head") && small > 0.22f;
        if (head) {
            part(l, m, b, 0.05f, 0.04f, 0.05f, 0.95f, 0.80f, 0.95f, bone, k);
            part(l, m, b, 0.14f, 0.80f, 0.02f, 0.86f, 0.97f, 0.62f, dim, k);
            if (!near) return;
            for (int s = 0; s < 2; s++) part(l, m, b, s == 0 ? 0.16f : 0.60f, 0.36f, 0.01f, s == 0 ? 0.40f : 0.84f, 0.60f, 0.06f, dark, k);
            part(l, m, b, 0.45f, 0.62f, 0.02f, 0.55f, 0.72f, 0.06f, dark, k);
            for (int i = 0; i < 4; i++) part(l, m, b, 0.22f + i * 0.155f, 0.78f, -0.01f, 0.24f + i * 0.155f, 0.92f, 0.03f, dark, k);
            return;
        }
        if (big < 0.20f) { part(l, m, b, 0.1f, 0.1f, 0.1f, 0.9f, 0.9f, 0.9f, bone, k); return; }
        int ax = big == y ? 1 : big == z ? 2 : 0, u = ax == 0 ? 1 : 0, w = ax == 2 ? 1 : 2;
        float len = b[ax + 3] - b[ax], wu = b[u + 3] - b[u], ww = b[w + 3] - b[w];
        if (Math.min(wu, ww) > 0.23f && Math.max(wu, ww) > 0.36f) {   // a body: the spine and ribs around it
            int n = near ? Math.max(3, Math.min(8, Math.round(len / 0.16f))) : 3;
            along(l, m, b, ax, u, w, 0, 0.40f, w == 1 || w == 2 && ax == 1 ? 0.80f : 0.02f, 1, 0.60f, w == 1 || w == 2 && ax == 1 ? 0.98f : 0.20f, dim, k);
            float th = 0.055f / len, tu = 0.055f / wu, tw = 0.055f / ww;
            for (int i = 0; i < n; i++) {
                float a = (i + 0.5f) / n - th / 2, in = 0.03f + 0.07f * Math.abs(i - (n - 1) / 2f) / n;
                along(l, m, b, ax, u, w, a, in, in, a + th, in + tu, 1 - in, bone, k); along(l, m, b, ax, u, w, a, 1 - in - tu, in, a + th, 1 - in, 1 - in, bone, k);
                along(l, m, b, ax, u, w, a, in, in, a + th, 1 - in, in + tw, bone, k); along(l, m, b, ax, u, w, a, in, 1 - in - tw, a + th, 1 - in, 1 - in, bone, k);
            }
            return;
        }
        float end = Math.min(0.24f, 0.10f / len);   // a long bone with a knob at both ends
        along(l, m, b, ax, u, w, end * 0.6f, 0.34f, 0.34f, 1 - end * 0.6f, 0.66f, 0.66f, bone, k);
        along(l, m, b, ax, u, w, 0, 0.18f, 0.18f, end, 0.82f, 0.82f, dim, k);
        along(l, m, b, ax, u, w, 1 - end, 0.18f, 0.18f, 1, 0.82f, 0.82f, dim, k);
    }

    private static void along(List<Side> l, Matrix4f m, float[] b, int ax, int u, int w, float a0, float u0, float w0, float a1, float u1, float w1, int col, float k) {
        float[] q = new float[6];
        q[ax] = a0; q[u] = u0; q[w] = w0; q[ax + 3] = a1; q[u + 3] = u1; q[w + 3] = w1;
        part(l, m, b, q[0], q[1], q[2], q[3], q[4], q[5], col, k);
    }

    /** A box inside the box b, given in parts of its size (0 - 1). In a model y goes down. */
    private static void part(List<Side> l, Matrix4f m, float[] b, float x0, float y0, float z0, float x1, float y1, float z1, int col, float k) {
        float[] f = {x0, y0, z0, x1, y1, z1};
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) c[i] = v(m, at(b, 0, (i & 4) == 0 ? f[0] : f[3]), at(b, 1, (i & 2) == 0 ? f[1] : f[4]), at(b, 2, (i & 1) == 0 ? f[2] : f[5]));
        for (int s = 0; s < 6; s++) {
            int g = (s & 1) == 0 ? -1 : 1;
            Vector3f n = m.transformDirection(new Vector3f(s < 2 ? g : 0, s > 1 && s < 4 ? g : 0, s > 3 ? g : 0)).normalize();
            float[] p = new float[12];
            for (int i = 0; i < 4; i++) { Vector3f q = c[BoxPen.FACE[s][i]]; p[i * 3] = q.x; p[i * 3 + 1] = q.y; p[i * 3 + 2] = q.z; }
            l.add(new Side(p, BoxPen.shade(0xFF000000 | col, k * (0.76f - 0.20f * n.y + 0.07f * n.x - 0.06f * n.z))));
        }
    }
    private static float at(float[] b, int i, float t) { return b[i] + (b[i + 3] - b[i]) * t; }
}