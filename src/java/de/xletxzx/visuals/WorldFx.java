package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Cosmetics > World (2026-12-28): own weather (heavy rain with splashes and far lightning, a blizzard with frost on the screen)
 * and the cyberspace look (dark blocks with shining lines). Only a picture on your own screen: the real weather stays as it is.
 * It rains and snows only where the sky is open, and nothing is drawn through walls.
 */
final class WorldFx {
    private WorldFx() {}

    private static final int R = 17, N = R * 2 + 1;
    private static final int[] ground = new int[N * N];   // first free height of every column
    private static int gx, gz, drops, made, faces;
    private static long looked, last;
    private static float open;
    private static Level of;

    static void render(Object ctx) {
        Config.Cosmetics c = Config.get().cos;
        boolean rain = "rain".equals(c.weather), snow = "snow".equals(c.weather);
        if (!rain && !snow) drops = 0;
        if (!rain && !snow && !c.cyber || !PremiumThings.can()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Vec3 cam = V.camPos(mc), look = mc.player.getViewVector(V.partial(mc));
        boolean cut = mc.options.getCameraType().isFirstPerson();
        if (c.cyber) {
            search(mc.level, cam);
            if (count > 0) V.drawWorld(ctx, BoxPen.soft(), (pose, vc) -> grid(pose, vc, cam, look, cut));
        }
        if (rain || snow) {
            heights(mc.level, cam);
            float day = 0.30f + 0.70f * mc.level.getMaxLocalRawBrightness(BlockPos.containing(cam.x, Math.max(cam.y, at(cam.x, cam.z)), cam.z)) / 15f;
            long now = System.currentTimeMillis();
            float step = Math.min(1, (now - last) / 700f);
            last = now;
            boolean out = at(cam.x, cam.z) <= cam.y + 1.2 && !mc.player.isUnderWater();
            open += Math.max(-step, Math.min(step, (out ? 1 : 0) - open));
            float far = Math.min(60, mc.options.renderDistance().get() * 12);
            V.drawWorld(ctx, BoxPen.soft(), (pose, vc) -> {
                made = 0;
                haze(pose, vc, snow, day, c.weatherPower / 100f);
                if (rain) { bolt(pose, vc, far); rain(pose, vc, cam, day, c.weatherPower / 100f); }
                else flakes(pose, vc, cam, day, c.weatherPower / 100f);
                drops = made;   // drawn later in the frame since 26.3
            });
        }
    }

    // ---------------------------------------------------------------- where the sky is open
    private static void heights(Level level, Vec3 cam) {
        long now = System.currentTimeMillis();
        int x = (int) Math.floor(cam.x) - R, z = (int) Math.floor(cam.z) - R;
        if (of == level && x == gx && z == gz && now - looked < 600) return;
        of = level; gx = x; gz = z; looked = now;
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) ground[j * N + i] = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + i, z + j);
    }

    private static int at(double x, double z) {
        int i = (int) Math.floor(x) - gx, j = (int) Math.floor(z) - gz;
        return i < 0 || j < 0 || i >= N || j >= N ? Integer.MAX_VALUE : ground[j * N + i];
    }

    private static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFFFF) / (float) 0x1000000;
    }
    /** A place that repeats every "size" blocks, seen from the camera: -size/2 .. size/2. */
    private static double wrap(double v, double size) { v %= size; return (v < 0 ? v + size : v) - size / 2; }

    // ---------------------------------------------------------------- rain
    private static final double SIDE = 30, HIGH = 18;

    private static void rain(PoseStack.Pose pose, VertexConsumer vc, Vec3 cam, float day, float power) {
        double t = System.currentTimeMillis() % 1_000_000L / 1000.0;
        int n = (int) (1500 * power);
        float wx = -0.16f, wz = 0.09f;
        for (int i = 0; i < n; i++) {
            double v = 19 + 6 * hash(i, 4);
            double x = wrap(hash(i, 1) * SIDE + wx * v * t - cam.x, SIDE), y = wrap(hash(i, 2) * HIGH - v * t - cam.y, HIGH), z = wrap(hash(i, 3) * SIDE + wz * v * t - cam.z, SIDE);
            double d = Math.sqrt(x * x + z * z);
            if (d > SIDE / 2 || d < 0.4) continue;
            int g = at(cam.x + x, cam.z + z);
            if (g == Integer.MAX_VALUE) continue;
            double under = g - (cam.y + y);
            float a = (float) (1 - d / (SIDE / 2));
            if (under > 0) {   // it has just hit the ground: a small splash
                if (under < 3) splash(pose, vc, (float) x, (float) (g - cam.y + 0.03), (float) z, (float) under / 3, a, day);
                continue;
            }
            float len = 0.55f + 0.5f * hash(i, 5), ax = -wx * len, az = -wz * len, w = 0.006f + 0.0012f * (float) d;
            float sx = (float) (len * z - az * y), sz = (float) (ax * y - len * x), q = (float) Math.sqrt(sx * sx + sz * sz);
            if (q < 1e-4f) continue;
            sx = sx / q * w; sz = sz / q * w;
            int low = BoxPen.alpha(BoxPen.shade(0xFFD6E2F2, day), 0.55f * a), up = BoxPen.alpha(BoxPen.shade(0xFFD6E2F2, day), 0.04f * a);
            float px = (float) x, py = (float) y, pz = (float) z;
            BoxPen.soft(pose, vc, px - sx, py, pz - sz, low); BoxPen.soft(pose, vc, px + sx, py, pz + sz, low);
            BoxPen.soft(pose, vc, px + sx - ax, py + len, pz + sz - az, up); BoxPen.soft(pose, vc, px - sx - ax, py + len, pz - sz - az, up);
            made++;
        }
    }

    /** A ring on the ground that grows and four drops that jump up. */
    private static void splash(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, float u, float a, float day) {
        float r = 0.03f + 0.13f * u, w = 0.012f, h = 0.10f * (float) Math.sin(Math.PI * u);
        int col = BoxPen.alpha(BoxPen.shade(0xFFE6F0FA, day), 0.55f * a * (1 - u));
        for (int k = 0; k < 4; k++) {
            float cx = k == 0 ? 1 : k == 2 ? -1 : 0, cz = k == 1 ? 1 : k == 3 ? -1 : 0, dx = -cz, dz = cx, e = r * 0.72f;
            BoxPen.soft(pose, vc, x + cx * r - dx * e, y, z + cz * r - dz * e, col); BoxPen.soft(pose, vc, x + cx * r + dx * e, y, z + cz * r + dz * e, col);
            BoxPen.soft(pose, vc, x + cx * (r + w) + dx * e, y, z + cz * (r + w) + dz * e, col); BoxPen.soft(pose, vc, x + cx * (r + w) - dx * e, y, z + cz * (r + w) - dz * e, col);
            float jx = x + (cx + dx) * r * 0.6f, jz = z + (cz + dz) * r * 0.6f;
            BoxPen.soft(pose, vc, jx - 0.01f, y + h, jz, col); BoxPen.soft(pose, vc, jx + 0.01f, y + h, jz, col);
            BoxPen.soft(pose, vc, jx + 0.01f, y + h + 0.025f, jz, col); BoxPen.soft(pose, vc, jx - 0.01f, y + h + 0.025f, jz, col);
        }
    }

    /** Far away lightning every few seconds. It comes and goes softly, the screen never flashes. */
    private static void bolt(PoseStack.Pose pose, VertexConsumer vc, float far) {
        double t = System.currentTimeMillis() % 10_000_000L / 1000.0;
        int k = (int) (t / 11);
        float u = (float) (t - k * 11 - 6 * hash(k, 71)) / 0.7f;
        if (u < 0 || u > 1 || open < 0.5f) return;
        float a = (float) Math.sin(Math.PI * u) * open, dir = hash(k, 72) * 6.283f, sx = -(float) Math.cos(dir), sz = (float) Math.sin(dir), x = (float) Math.sin(dir) * far, z = (float) Math.cos(dir) * far, s = far / 60;
        float off = 0, y = 46 * s;
        for (int i = 0; i < 12; i++) {
            float no = off + (hash(k * 31 + i, 73) - 0.5f) * 8 * s, ny = y - 3.6f * s, w = (0.22f - 0.012f * i) * s;
            strip(pose, vc, x + sx * off, y, z + sz * off, x + sx * no, ny, z + sz * no, sx, sz, w * 5, BoxPen.alpha(0x9FB4FF, 0.16f * a));
            strip(pose, vc, x + sx * off, y, z + sz * off, x + sx * no, ny, z + sz * no, sx, sz, w, BoxPen.alpha(0xF4F7FF, 0.95f * a));
            if (i == 4 || i == 7) {   // a branch
                float bo = no + (hash(k * 31 + i, 74) - 0.5f) * 18 * s;
                strip(pose, vc, x + sx * no, ny, z + sz * no, x + sx * bo, ny - 5 * s, z + sz * bo, sx, sz, w * 0.6f, BoxPen.alpha(0xE4EAFF, 0.7f * a));
            }
            off = no; y = ny;
        }
    }
    private static void strip(PoseStack.Pose pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float sx, float sz, float w, int col) {
        BoxPen.soft(pose, vc, x0 - sx * w, y0, z0 - sz * w, col); BoxPen.soft(pose, vc, x0 + sx * w, y0, z0 + sz * w, col);
        BoxPen.soft(pose, vc, x1 + sx * w, y1, z1 + sz * w, col); BoxPen.soft(pose, vc, x1 - sx * w, y1, z1 - sz * w, col);
    }

    // ---------------------------------------------------------------- blizzard
    private static void flakes(PoseStack.Pose pose, VertexConsumer vc, Vec3 cam, float day, float power) {
        double t = System.currentTimeMillis() % 1_000_000L / 1000.0;
        int n = (int) (1900 * power), white = BoxPen.shade(0xFFF6FAFF, day);
        for (int i = 0; i < n; i++) {
            double v = 6 + 5 * hash(i, 14), p = i * 0.7 + t * 2.4;
            double x = wrap(hash(i, 11) * SIDE + v * t + 0.35 * Math.sin(p) - cam.x, SIDE), y = wrap(hash(i, 12) * HIGH - v * 0.36 * t + 0.25 * Math.cos(p * 0.8) - cam.y, HIGH), z = wrap(hash(i, 13) * SIDE + v * 0.45 * t - cam.z, SIDE);
            double d = Math.sqrt(x * x + y * y + z * z), flat = Math.sqrt(x * x + z * z);
            if (flat > SIDE / 2 || d < 0.7) continue;
            int g = at(cam.x + x, cam.z + z);
            if (g == Integer.MAX_VALUE || cam.y + y < g) continue;
            float s = 0.012f + 0.03f * hash(i, 15), rx = (float) (-z / flat) * s, rz = (float) (x / flat) * s;
            float ux = (float) (-x * y / (d * flat)) * s, uy = (float) (flat / d) * s, uz = (float) (-z * y / (d * flat)) * s, px = (float) x, py = (float) y, pz = (float) z;
            int col = BoxPen.alpha(white, 0.92f * (float) Math.min(1, (SIDE / 2 - flat) / 4));
            BoxPen.soft(pose, vc, px - rx, py, pz - rz, col); BoxPen.soft(pose, vc, px - ux, py - uy, pz - uz, col);
            BoxPen.soft(pose, vc, px + rx, py, pz + rz, col); BoxPen.soft(pose, vc, px + ux, py + uy, pz + uz, col);
            made++;
        }
    }

    /** Fog out of thin round walls around you, the far ones first. Only under the open sky. */
    private static void haze(PoseStack.Pose pose, VertexConsumer vc, boolean snow, float day, float power) {
        if (open < 0.02f) return;
        int rgb = BoxPen.shade(snow ? 0xFFE9EFF5 : 0xFF6A7482, day);
        float[] ring = {46, 34, 25, 18, 12};
        for (int k = 0; k < ring.length; k++) {
            float r = ring[k], a = (snow ? 0.30f : 0.17f) * open * (0.4f + 0.6f * power) * (k == 4 ? 0.55f : 1);
            float[] y = {-r * 0.8f, r * 0.25f, r * 0.7f, r * 1.3f}, al = {a, a, a * 0.75f, a * 0.25f};
            for (int i = 0; i < 20; i++) {
                double p = Math.PI * 2 * i / 20, q = Math.PI * 2 * (i + 1) / 20;
                float x0 = (float) Math.cos(p) * r, z0 = (float) Math.sin(p) * r, x1 = (float) Math.cos(q) * r, z1 = (float) Math.sin(q) * r;
                for (int j = 0; j < 3; j++) {
                    int c0 = BoxPen.alpha(rgb, al[j]), c1 = BoxPen.alpha(rgb, al[j + 1]);
                    BoxPen.soft(pose, vc, x0, y[j], z0, c0); BoxPen.soft(pose, vc, x1, y[j], z1, c0); BoxPen.soft(pose, vc, x1, y[j + 1], z1, c1); BoxPen.soft(pose, vc, x0, y[j + 1], z0, c1);
                }
            }
        }
    }

    private static Identifier frost;
    private static final int FW = 320, FH = 180;

    /** Ice at the edges of the screen while the blizzard is on and you stand outside. */
    static void hud(net.minecraft.client.gui.GuiGraphics g) {
        Config.Cosmetics c = Config.get().cos;
        if (!"snow".equals(c.weather) || !c.frost || !PremiumThings.can() || open < 0.05f || Minecraft.getInstance().level == null) return;
        if (frost == null) {
            NativeImage img = new NativeImage(FW, FH, false);
            for (int y = 0; y < FH; y++) for (int x = 0; x < FW; x++) {
                float ex = Math.min(x, FW - 1 - x) / (float) FH, ey = Math.min(y, FH - 1 - y) / (float) FH, edge = Math.min(ex, ey) + 0.35f * Math.max(0, 0.25f - Math.abs(ex - ey)) * 0;
                edge = (float) Math.sqrt(1 / (1 / (ex * ex + 1e-4f) + 1 / (ey * ey + 1e-4f)));
                float px = x / 17f, py = y / 17f, a = 9, b = 9;   // ice plates: the two nearest points
                int ix = (int) px, iy = (int) py;
                for (int j = -1; j < 2; j++) for (int i = -1; i < 2; i++) {
                    float dx = ix + i + hash(ix + i + 50, 81 + (iy + j) * 7) - px, dy = iy + j + hash(ix + i + 50, 82 + (iy + j) * 7) - py, d = (float) Math.sqrt(dx * dx + dy * dy);
                    if (d < a) { b = a; a = d; } else if (d < b) b = d;
                }
                float in = Math.max(0, 1 - edge / 0.20f), crack = Math.max(0, 1 - (b - a) * 9);
                img.setPixel(x, y, BoxPen.alpha(0xF2F8FF, in * (0.20f + 0.22f * a + 0.55f * crack)));
            }
            frost = Identifier.fromNamespaceAndPath("xletxzx_visuals", "cosmetics/frost");
            Minecraft.getInstance().getTextureManager().register(frost, new DynamicTexture(() -> "xletxzx frost", img));
        }
        int w = g.guiWidth(), h = g.guiHeight();
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, frost, 0, 0, 0f, 0f, w, h, w, h, w, h, BoxPen.alpha(0xFFFFFF, open));
    }

    // ---------------------------------------------------------------- cyberspace
    private static final int CR = 17, CU = 11, CD = 8, CW = CR * 2 + 3, CH = CU + CD + 3, MOST = 5200;
    private static final boolean[] full = new boolean[CW * CW * CH];
    private static final int[] face = new int[MOST];   // x | z << 6 | y << 12 | side << 18
    private static int count, bx, by, bz;
    private static long scanned;
    private static Level cof;

    private static int cell(int x, int y, int z) { return (y * CW + z) * CW + x; }

    /** Which sides of the blocks around you can be seen? Only after some steps or about once a second. */
    private static void search(Level level, Vec3 cam) {
        long now = System.currentTimeMillis();
        int x0 = (int) Math.floor(cam.x) - CR - 1, y0 = (int) Math.floor(cam.y) - CD - 1, z0 = (int) Math.floor(cam.z) - CR - 1;
        if (cof == level && now - scanned < 900 && Math.abs(x0 - bx) < 3 && Math.abs(y0 - by) < 3 && Math.abs(z0 - bz) < 3) return;
        cof = level; scanned = now; bx = x0; by = y0; bz = z0; count = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 0; y < CH; y++) for (int z = 0; z < CW; z++) for (int x = 0; x < CW; x++) {
            p.set(x0 + x, y0 + y, z0 + z);
            BlockState st = level.getBlockState(p);
            full[cell(x, y, z)] = !st.isAir() && (st.isCollisionShapeFullBlock(level, p) || !st.getFluidState().isEmpty());
        }
        for (int ring = 0; ring <= CR && count < MOST - 6; ring++)   // the near ones first
            for (int z = CR + 1 - ring; z <= CR + 1 + ring; z++) for (int x = CR + 1 - ring; x <= CR + 1 + ring; x++) {
                if (Math.max(Math.abs(x - CR - 1), Math.abs(z - CR - 1)) != ring) continue;
                for (int y = 1; y < CH - 1 && count < MOST - 6; y++) {
                    if (!full[cell(x, y, z)]) continue;
                    int at = x | z << 6 | y << 12;
                    if (!full[cell(x - 1, y, z)]) face[count++] = at;
                    if (!full[cell(x + 1, y, z)]) face[count++] = at | 1 << 18;
                    if (!full[cell(x, y - 1, z)]) face[count++] = at | 2 << 18;
                    if (!full[cell(x, y + 1, z)]) face[count++] = at | 3 << 18;
                    if (!full[cell(x, y, z - 1)]) face[count++] = at | 4 << 18;
                    if (!full[cell(x, y, z + 1)]) face[count++] = at | 5 << 18;
                }
            }
    }

    private static void grid(PoseStack.Pose pose, VertexConsumer vc, Vec3 cam, Vec3 look, boolean cut) {
        faces = 0;
        float ox = (float) (bx - cam.x), oy = (float) (by - cam.y), oz = (float) (bz - cam.z), t = System.currentTimeMillis() % 100_000L / 1000f;
        for (int i = 0; i < count; i++) {
            int f = face[i], s = f >> 18, ax = s >> 1, sg = (s & 1) == 0 ? -1 : 1;
            float x = ox + (f & 63), y = oy + (f >> 12 & 63), z = oz + (f >> 6 & 63), mx = x + 0.5f, my = y + 0.5f, mz = z + 0.5f;
            float to = (ax == 0 ? mx : ax == 1 ? my : mz) + 0.5f * sg;
            if (to * sg > 0) continue;   // the back of the block
            if (cut && mx * look.x + my * look.y + mz * look.z < -1) continue;
            float d = (float) Math.sqrt(mx * mx + my * my + mz * mz), fade = Math.min(1, Math.max(0, (CR - d) / 5));
            if (fade <= 0) continue;
            float e = (0.004f + d * 0.0012f) * sg, at = (ax == 0 ? x : ax == 1 ? y : z) + (sg > 0 ? 1 : 0) + e, u = ax == 0 ? y : x, v = ax == 2 ? y : z;
            area(pose, vc, ax, at, u, v, u + 1, v + 1, BoxPen.alpha(0x05040C, 0.93f * fade));
            float w = 0.010f + d * 0.0021f, glow = 0.62f + 0.38f * (float) Math.sin(d * 0.8f - t * 3);   // a soft wave of light runs outwards
            int col = BoxPen.alpha(SkyArt.mix(0xF4F0FF, 0x7C5CFF, d / CR), fade * glow);
            at += e * 0.6f;
            area(pose, vc, ax, at, u, v, u + 1, v + w, col);
            area(pose, vc, ax, at, u, v + w, u + w, v + 1, col);
            if (d < 9) { area(pose, vc, ax, at, u, v + 1 - w, u + 1, v + 1, col); area(pose, vc, ax, at, u + 1 - w, v + w, u + 1, v + 1 - w, col); }
            faces++;
        }
    }

    /** A flat rectangle across the axis ax (0 = x, 1 = y, 2 = z). */
    private static void area(PoseStack.Pose pose, VertexConsumer vc, int ax, float at, float u0, float v0, float u1, float v1, int col) {
        for (int k = 0; k < 4; k++) {
            float u = k == 0 || k == 3 ? u0 : u1, v = k < 2 ? v0 : v1;
            if (ax == 0) BoxPen.soft(pose, vc, at, u, v, col); else if (ax == 1) BoxPen.soft(pose, vc, u, at, v, col); else BoxPen.soft(pose, vc, u, v, at, col);
        }
    }
}