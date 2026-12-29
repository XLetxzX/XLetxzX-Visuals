package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Cosmetics > World > Mirror Water (2026-12-28): the Custom Sky is mirrored in lakes and seas. No shader: a thin sheet lies on
 * the open water around you, and for every corner it is worked out which place of the sky you would see there (with soft waves).
 * Corners are shared, water behind you is left out, the search for water runs only now and then, so it costs little.
 */
final class MirrorWater {
    private MirrorWater() {}

    private static final int R = 36, N = R * 2, C = N + 1;
    private static final float NONE = Float.NaN;
    private static final float[] top = new float[N * N];                       // height of the water per block, NaN = none
    private static final float[] cu = new float[C * C], cv = new float[C * C], ch = new float[C * C], ca = new float[C * C];
    private static final int[] stamp = new int[C * C];
    private static int frame, ox, oz, count;
    private static long searched, drawnAt;
    private static Level of;

    static boolean on() { return Config.get().cos.mirror && PremiumThings.can() && CustomSky.on(); }

    static void render(Object ctx) {
        if (!on() || !CustomSky.active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.player.isUnderWater()) return;
        Vec3 cam = V.camPos(mc);
        search(mc.level, cam);
        if (count == 0) return;
        Vec3 look = mc.player.getViewVector(V.partial(mc));
        // the camera looks the other way in F5 from the front: there nothing is left out
        boolean cut = mc.options.getCameraType().isFirstPerson();
        var pic = CustomSky.shown >= 0 && !SkyArt.scene(CustomSky.shown) && CustomSky.night() > 0.5f ? CustomSky.NIGHT : CustomSky.DAY;
        V.drawWorld(ctx, RenderTypes.entityTranslucent(pic), (pose, vc) -> sheet(pose, vc, cam, look, cut));
    }

    /** Where is open water around you? Only after some steps or once a second. */
    private static void search(Level level, Vec3 cam) {
        long now = System.currentTimeMillis();
        int cx = (int) Math.floor(cam.x), cz = (int) Math.floor(cam.z);
        if (of == level && now - searched < 1000 && Math.abs(cx - R - ox) < 4 && Math.abs(cz - R - oz) < 4) return;
        of = level; searched = now; ox = cx - R; oz = cz - R; count = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            float h = NONE;
            int dx = i - R, dz = j - R;
            if (dx * dx + dz * dz < R * R) {
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, ox + i, oz + j) - 1;
                p.set(ox + i, y, oz + j);
                if (level.getBlockState(p).is(Blocks.WATER) && level.getFluidState(p).isSource()) { h = y + 0.905f; count++; }
            }
            top[j * N + i] = h;
        }
    }

    private static void sheet(PoseStack.Pose pose, VertexConsumer vc, Vec3 cam, Vec3 look, boolean cut) {
        frame++;
        drawnAt = System.currentTimeMillis();
        float t = System.currentTimeMillis() % 1_000_000L / 1000f, waves = Config.get().cos.mirrorWaves / 100f, power = Config.get().cos.mirrorPower / 100f, turn = SkyDraw.turn();
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            float h = top[j * N + i];
            if (h != h || h > cam.y - 0.05) continue;
            double mx = ox + i + 0.5 - cam.x, mz = oz + j + 0.5 - cam.z, my = h - cam.y;
            if (cut && mx * look.x + my * look.y + mz * look.z < -1.5) continue;
            int a = corner(i, j, h, cam, t, waves, turn), b = corner(i, j + 1, h, cam, t, waves, turn), c = corner(i + 1, j + 1, h, cam, t, waves, turn), d = corner(i + 1, j, h, cam, t, waves, turn);
            float u0 = cu[a];
            point(pose, vc, a, i, j, h, cam, u0, power);
            point(pose, vc, b, i, j + 1, h, cam, u0, power);
            point(pose, vc, c, i + 1, j + 1, h, cam, u0, power);
            point(pose, vc, d, i + 1, j, h, cam, u0, power);
        }
    }

    /** Which place of the sky picture is mirrored in this corner. Worked out once per picture. */
    private static int corner(int i, int j, float h, Vec3 cam, float t, float waves, float turn) {
        int k = j * C + i;
        if (stamp[k] == frame && ch[k] == h) return k;
        stamp[k] = frame; ch[k] = h;
        double wx = ox + i, wz = oz + j;
        float x = (float) (wx - cam.x), y = (float) (h - cam.y), z = (float) (wz - cam.z), len = Math.max(0.01f, (float) Math.sqrt(x * x + y * y + z * z));
        x /= len; y /= len; z /= len;
        // soft waves: three that cross each other, smaller far away
        float px = (float) (wx % 6283.0), pz = (float) (wz % 6283.0), s = 0.085f * waves / (1 + len * 0.05f);
        float w1 = (float) Math.cos(px * 0.9f + pz * 0.35f + t * 1.25f), w2 = (float) Math.cos(-px * 0.45f + pz * 1.15f + t * 1.6f), w3 = (float) Math.cos(px * 1.9f - pz * 1.5f + t * 2.3f);
        float nx = -s * (0.9f * w1 - 0.45f * w2 + 0.8f * w3), nz = -s * (0.35f * w1 + 1.15f * w2 - 0.6f * w3), nl = 1 / (float) Math.sqrt(nx * nx + 1 + nz * nz), ny = nl;
        nx *= nl; nz *= nl;
        float dot = x * nx + y * ny + z * nz, rx = x - 2 * dot * nx, ry = Math.max(0.012f, Math.min(1, y - 2 * dot * ny)), rz = z - 2 * dot * nz;
        double u = (Math.atan2(rx, rz) - turn) / (Math.PI * 2);
        cu[k] = (float) (u - Math.floor(u));
        cv[k] = (float) (1 - Math.asin(ry) / (Math.PI / 2)) * 0.8f;   // the sky above you has 4/5 of the picture (SkyDraw.ballPoint)
        float flat = 1 + y, edge = Math.min(1, Math.max(0, (R - (float) Math.hypot(wx - cam.x, wz - cam.z)) / 8f));   // flat look = strong mirror, like real water
        ca[k] = (0.58f + 0.40f * flat * flat) * edge;
        return k;
    }

    private static void point(PoseStack.Pose pose, VertexConsumer vc, int k, int i, int j, float h, Vec3 cam, float u0, float power) {
        float u = cu[k];
        if (u - u0 > 0.5f) u = 0; else if (u0 - u > 0.5f) u = 1;   // the picture starts again here: stay on one side
        int a = (int) (255 * Math.max(0, Math.min(1, ca[k] * power)));
        vc.addVertex(pose, (float) (ox + i - cam.x), (float) (h - cam.y), (float) (oz + j - cam.z)).setColor(a << 24 | 0xDCE4EE)
            .setUv(u, Math.max(0.0005f, cv[k])).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0, 1, 0);
    }
}
