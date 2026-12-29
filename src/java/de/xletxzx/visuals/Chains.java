package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cosmetics > World > Chains (2026-12-28): whoever you hit is wrapped in iron chains for a moment, two chains go to your hands.
 * That is only a picture on your own screen. Really holding a mob is something the server decides, so it only
 * happens in your own closed singleplayer world (hold), never on a server and never with players.
 */
final class Chains {
    private Chains() {}

    private static final long STAY = 2600, GROW = 380, FADE = 350;
    private static final int MOST = 4;
    /** How many links were drawn the last time. */
    private static int drawn;

    private static final class Bound { long since, last; }
    private static final Map<Integer, Bound> BOUND = new LinkedHashMap<>();
    /** Mobs the own world holds: id -> {x, z, until}. Written by the game, read by the thread of the own world. */
    private static final Map<Integer, double[]> HELD = new ConcurrentHashMap<>();

    /** From the attack event. */
    static void hit(Entity e) {
        Config.Cosmetics c = Config.get().cos;
        if (!c.chains || !PremiumThings.can() || !(e instanceof LivingEntity)) return;
        long now = System.currentTimeMillis();
        Bound b = BOUND.get(e.getId());
        if (b == null) {
            BOUND.put(e.getId(), b = new Bound());
            b.since = now;
            if (BOUND.size() > MOST) BOUND.remove(BOUND.keySet().iterator().next());
        }
        b.last = now;
        if (c.chainHold && e instanceof net.minecraft.world.entity.Mob && alone()) {
            double[] old = HELD.get(e.getId());
            HELD.put(e.getId(), new double[]{old == null ? e.getX() : old[0], old == null ? e.getZ() : old[1], now + STAY});
        }
    }

    /** Your own world and nobody else can join it. */
    static boolean alone() {
        var s = Minecraft.getInstance().getSingleplayerServer();
        return s != null && !s.isPublished();
    }

    /** Every tick of the own world. */
    static void hold(net.minecraft.server.MinecraftServer server) {
        if (HELD.isEmpty()) return;
        if (server.isPublished() || server.isDedicatedServer()) { HELD.clear(); return; }
        long now = System.currentTimeMillis();
        for (Map.Entry<Integer, double[]> h : HELD.entrySet()) {
            double[] at = h.getValue();
            if (now > at[2]) { HELD.remove(h.getKey()); continue; }
            for (var level : server.getAllLevels()) {
                if (!(level.getEntity(h.getKey()) instanceof net.minecraft.world.entity.Mob m) || !m.isAlive()) continue;
                if (Math.abs(m.getX() - at[0]) > 6 || Math.abs(m.getZ() - at[1]) > 6) { HELD.remove(h.getKey()); break; }   // teleported away
                m.getNavigation().stop();
                m.setDeltaMovement(0, Math.min(0, m.getDeltaMovement().y), 0);
                m.setPos(at[0], m.getY(), at[1]);
            }
        }
    }

    // ---------------------------------------------------------------- drawing
    private record Link(float x, float y, float z, float dx, float dy, float dz, boolean turned, int light, int alpha) {}

    static void render(Object ctx) {
        if (BOUND.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !Config.get().cos.chains || !PremiumThings.can()) { BOUND.clear(); return; }
        long now = System.currentTimeMillis();
        float part = V.partial(mc);
        Vec3 cam = V.camPos(mc);
        List<Link> links = new ArrayList<>();
        var it = BOUND.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Bound> en = it.next();
            Bound b = en.getValue();
            Entity e = mc.level.getEntity(en.getKey());
            if (e == null || !e.isAlive() || now - b.last > STAY + FADE) { it.remove(); continue; }
            if (e.isInvisible()) continue;   // never shows where an invisible player is
            float grow = Math.min(1, (now - b.since) / (float) GROW), fade = 1 - Math.max(0, (now - b.last - STAY) / (float) FADE);
            wrap(links, e, e.getPosition(part), cam, grow, (int) (255 * fade), mc.level.getMaxLocalRawBrightness(e.blockPosition().above()));
            hands(links, mc, e, part, cam, grow, (int) (255 * fade));
        }
        drawn = links.size();
        if (links.isEmpty()) return;
        V.drawWorld(ctx, RenderTypes.debugQuads(), (pose, vc) -> { for (Link l : links) link(pose, vc, l); });
    }

    /** Three rounds of chain around the body, one after the other. */
    private static void wrap(List<Link> out, Entity e, Vec3 p, Vec3 cam, float grow, int alpha, int light) {
        float r = Math.min(2.2f, e.getBbWidth() * 0.66f + 0.10f), h = e.getBbHeight();
        int per = Math.max(16, Math.min(60, Math.round(r * 2 * (float) Math.PI / 0.135f)));
        for (int k = 0; k < 3; k++) {
            float base = h * (0.38f + 0.17f * k), show = Math.min(1, Math.max(0, grow * 3 - k));
            for (int i = 0; i < per * show; i++) {
                double a = Math.PI * 2 * i / per + k * 2.1;
                float tilt = h * 0.045f * (k == 1 ? -1 : 1), y = base + tilt * (float) Math.sin(a), rr = r * (1 + 0.03f * (float) Math.sin(a * 5 + k));
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                out.add(new Link((float) (p.x - cam.x) + ca * rr, (float) (p.y - cam.y) + y, (float) (p.z - cam.z) + sa * rr, -sa * rr, tilt * ca, ca * rr, (i & 1) == 0, light, alpha));
            }
        }
    }

    /** Two hanging chains from the body to your hands. */
    private static void hands(List<Link> out, Minecraft mc, Entity e, float part, Vec3 cam, float grow, int alpha) {
        var me = mc.player;
        Vec3 to = e.getPosition(part).add(0, e.getBbHeight() * 0.55, 0), look = me.getViewVector(part), from = me.getPosition(part);
        if (from.distanceToSqr(to) > 100) return;
        double len = Math.max(1e-3, Math.sqrt(look.x * look.x + look.z * look.z)), rx = -look.z / len, rz = look.x / len;
        boolean first = mc.options.getCameraType().isFirstPerson();
        int light = mc.level.getMaxLocalRawBrightness(me.blockPosition().above());
        for (int s = -1; s < 2; s += 2) {
            Vec3 a = first ? cam.add(look.x * 0.55 + rx * 0.42 * s, look.y * 0.55 - 0.42, look.z * 0.55 + rz * 0.42 * s) : from.add(rx * 0.42 * s, me.getBbHeight() * 0.42, rz * 0.42 * s);
            double dx = to.x - a.x, dy = to.y - a.y, dz = to.z - a.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz), free = d - e.getBbWidth() * 0.6;
            if (free < 0.3) continue;
            int n = (int) Math.min(70, free / 0.135);
            double sag = 0.10 * d;
            for (int i = 0; i < n * grow; i++) {
                double u = (i + 0.5) / n * free / d;
                out.add(new Link((float) (a.x + dx * u - cam.x), (float) (a.y + dy * u - 4 * sag * u * (1 - u) - cam.y), (float) (a.z + dz * u - cam.z),
                    (float) dx, (float) (dy - 4 * sag * (1 - 2 * u)), (float) dz, (i & 1) == 0, light, alpha));
            }
        }
    }

    /** One link: a long ring made of four bars; every second one is turned by a quarter. */
    private static void link(PoseStack.Pose pose, VertexConsumer vc, Link l) {
        float len = (float) Math.sqrt(l.dx * l.dx + l.dy * l.dy + l.dz * l.dz);
        if (len < 1e-5f) return;
        float ax = l.dx / len, ay = l.dy / len, az = l.dz / len;                       // along the chain
        float bx = az, by = 0, bz = -ax, q = (float) Math.sqrt(bx * bx + bz * bz);      // to the side
        if (q < 1e-3f) { bx = 1; bz = 0; q = 1; }
        bx /= q; bz /= q;
        float cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx;   // up
        if (l.turned) { float x = bx, y = by, z = bz; bx = cx; by = cy; bz = cz; cx = -x; cy = -y; cz = -z; }
        float k = 0.30f + 0.70f * Math.max(0, Math.min(15, l.light)) / 15f;
        float L = 0.100f, W = 0.045f, T = 0.016f;
        for (int s = -1; s < 2; s += 2) {
            bar(pose, vc, l, bx * W * s, by * W * s, bz * W * s, ax, ay, az, L, bx, by, bz, T, cx, cy, cz, T, k);
            bar(pose, vc, l, ax * (L - T) * s, ay * (L - T) * s, az * (L - T) * s, ax, ay, az, T, bx, by, bz, W - T, cx, cy, cz, T, k);
        }
    }

    private static final int[][] FACE = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    /** A small box with the half sizes la, lb, lc along the directions a, b, c. */
    private static void bar(PoseStack.Pose pose, VertexConsumer vc, Link l, float ox, float oy, float oz, float ax, float ay, float az, float la,
                            float bx, float by, float bz, float lb, float cx, float cy, float cz, float lc, float k) {
        float mx = l.x + ox, my = l.y + oy, mz = l.z + oz;
        for (int f = 0; f < 6; f++) {
            int s = (f & 1) == 0 ? -1 : 1;   // face to a-, a+, b-, b+, c-, c+
            float nx = f < 2 ? ax * s : f < 4 ? bx * s : cx * s, ny = f < 2 ? ay * s : f < 4 ? by * s : cy * s, nz = f < 2 ? az * s : f < 4 ? bz * s : cz * s;
            float shade = k * (0.66f + 0.26f * ny + 0.10f * nx - 0.06f * nz);
            int col = l.alpha << 24 | Math.min(255, (int) (150 * shade)) << 16 | Math.min(255, (int) (156 * shade)) << 8 | Math.min(255, (int) (170 * shade));
            for (int i : FACE[f]) {
                float a = (i & 4) == 0 ? -la : la, b = (i & 2) == 0 ? -lb : lb, c = (i & 1) == 0 ? -lc : lc;
                vc.addVertex(pose, mx + ax * a + bx * b + cx * c, my + ay * a + by * b + cy * c, mz + az * a + bz * b + cz * c).setColor(col);
            }
        }
    }
}
