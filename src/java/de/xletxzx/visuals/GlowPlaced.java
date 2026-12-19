package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Extras > Glow outline > Placed in the world: respawn anchors, end crystals and every picked block glow softly where
 * they are placed. The glow is a few soft shells around the thing, drawn WITH the depth test, so it is never seen
 * through walls. Blocks are searched every half second, only in chunk parts that can hold one of them. The glow of an end
 * crystal turns and tilts with its two glass cubes, like Minecraft draws them.
 */
final class GlowPlaced {
    private GlowPlaced() {}

    private static final int RANGE = 40;          // blocks around the camera
    private static final int LAYERS = 7;
    private static List<BlockPos> found = new ArrayList<>();
    private static final Map<BlockPos, String> KEY = new HashMap<>();
    private static long lastScan = -1;
    private static String lastSet = "";

    /** The blocks that may glow (from the picked item names). */
    private static Map<Block, String> blocks(java.util.Set<String> keys) {
        Map<Block, String> m = new HashMap<>();
        for (String k : keys) {
            try {
                net.minecraft.resources.Identifier id = k.contains(":") ? net.minecraft.resources.Identifier.parse(k)
                    : net.minecraft.resources.Identifier.withDefaultNamespace(k);
                Item it = BuiltInRegistries.ITEM.getValue(id);
                if (it instanceof BlockItem bi) m.put(bi.getBlock(), k);
            } catch (Throwable ignored) {}
        }
        return m;
    }

    private static void scan(Minecraft mc, Map<Block, String> want) {
        List<BlockPos> out = new ArrayList<>();
        KEY.clear();
        if (want.isEmpty()) { found = out; return; }
        Vec3 cam = V.camPos(mc);
        int cx = ((int) Math.floor(cam.x)) >> 4, cz = ((int) Math.floor(cam.z)) >> 4, r = (RANGE >> 4) + 1;
        for (int ix = cx - r; ix <= cx + r; ix++) for (int iz = cz - r; iz <= cz + r; iz++) {
            LevelChunk ch = mc.level.getChunkSource().getChunk(ix, iz, false);
            if (ch == null) continue;
            LevelChunkSection[] secs = ch.getSections();
            for (int si = 0; si < secs.length; si++) {
                LevelChunkSection s = secs[si];
                if (s == null || s.hasOnlyAir() || !s.maybeHas(st -> want.containsKey(st.getBlock()))) continue;
                int by = ch.getSectionYFromSectionIndex(si) << 4;
                if (Math.abs(by + 8 - cam.y) > RANGE + 8) continue;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    String k = want.get(s.getBlockState(x, y, z).getBlock());
                    if (k == null) continue;
                    BlockPos p = new BlockPos((ix << 4) + x, by + y, (iz << 4) + z);
                    out.add(p);
                    KEY.put(p, k);
                    if (out.size() > 400) { found = out; return; }   // never too much
                }
            }
        }
        found = out;
    }

    /** Colour of this item: its own look from the picked list above, else the colour of Glow outline. */
    private static int colour(Config.GlowH g, String key) {
        Config.GlowItem it = g.items == null ? null : g.items.get(key);
        if (it != null && it.own) {
            int c = it.rainbow ? Ui.hsv((float) ((System.currentTimeMillis() / 1000.0 * it.speed / 250.0) % 1.0), 0.75f, 1f) : it.color;
            return Tone.rgb(ExtrasPanel.GLOWH, c) & 0xFFFFFF;
        }
        return GlowHands.now(g, 0) & 0xFFFFFF;
    }

    static void render(Object ctx) {
        Config.GlowH g = Config.get().glowH;
        if (g == null || !g.world || g.worldItems == null || g.worldItems.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long tick = mc.level.getGameTime();
        String set = String.join(",", g.worldItems);
        if (tick - lastScan >= 10 || tick < lastScan || !set.equals(lastSet)) {
            lastScan = tick; lastSet = set;
            try { scan(mc, blocks(g.worldItems)); } catch (Throwable e) { found = new ArrayList<>(); }
        }
        boolean crystals = g.worldItems.contains("end_crystal");
        if (found.isEmpty() && !crystals) return;
        Vec3 cam = V.camPos(mc);
        double now = System.currentTimeMillis() / 1000.0;
        float pulse = g.worldPulse ? 0.75f + 0.25f * (float) Math.sin(now * 2.6) : 1f;
        float size = g.worldSize / 100f, power = g.worldPower / 100f * pulse;
        List<BlockPos> blocks = found;
        V.drawWorld(ctx, RenderTypes.debugQuads(), (pose, vc) -> {
            for (BlockPos p : blocks) {
                if (p.distToCenterSqr(cam) > RANGE * RANGE) continue;
                if (!g.worldItems.contains(KEY.getOrDefault(p, ""))) continue;
                int col = colour(g, KEY.get(p));
                glow(vc, pose, p.getX() + 0.5 - cam.x, p.getY() + 0.5 - cam.y, p.getZ() + 0.5 - cam.z, 0.5f, null, size, power, col);
            }
            if (!crystals) return;
            int col = colour(g, "end_crystal");
            for (Entity e : mc.level.entitiesForRendering()) {
                if (!(e instanceof EndCrystal c) || e.distanceToSqr(cam) > RANGE * RANGE) continue;
                // like Minecraft draws the crystal: scale 2, up 1.5 + bob, turned around Y, then tilted 60 degrees
                float t = c.time + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                float s = (float) Math.sin(t * 0.2f) / 2f + 0.5f;
                double bob = (s * s + s) * 0.4;
                float k = (float) Math.sin(Math.PI / 4);
                org.joml.Quaternionf tilt = new org.joml.Quaternionf().setAngleAxis((float) Math.PI / 3f, k, 0f, k);
                org.joml.Quaternionf outer = new org.joml.Quaternionf().rotateY((float) Math.toRadians(t * 3f)).mul(tilt);
                org.joml.Quaternionf inner = new org.joml.Quaternionf(outer).mul(tilt).rotateY((float) Math.toRadians(t * 3f));
                double gx = c.getX() - cam.x, gy = c.getY() + 0.6 + bob - cam.y, gz = c.getZ() - cam.z;
                glow(vc, pose, gx, gy, gz, 0.5f, outer, size, power, col);              // outer glass
                glow(vc, pose, gx, gy, gz, 0.4375f, inner, size * 0.6f, power * 0.7f, col);   // inner glass
            }
        });
    }

    /** Soft glow: a few shells around the centre, the outer ones fainter. half = half size, spin = turn around Y in degrees. */
    private static void glow(VertexConsumer vc, PoseStack.Pose pose, double cx, double cy, double cz, float half, org.joml.Quaternionf rot,
                             float size, float power, int rgb) {
        for (int i = 0; i < LAYERS; i++) {
            float f = i / (float) (LAYERS - 1);
            float h = half + 0.006f + f * 0.16f * size;
            int a = (int) (255 * power * 0.42f * Math.pow(1f - f, 1.7));
            if (a <= 2) continue;
            box(vc, pose, cx, cy, cz, h, rot, (Math.min(255, a) << 24) | rgb);
        }
    }

    private static void box(VertexConsumer vc, PoseStack.Pose pose, double cx, double cy, double cz, float h,
                            org.joml.Quaternionf rot, int col) {
        org.joml.Vector3f q = new org.joml.Vector3f();
        float[][][] faces = {
            {{h, -h, -h}, {h, h, -h}, {h, h, h}, {h, -h, h}},
            {{-h, -h, h}, {-h, h, h}, {-h, h, -h}, {-h, -h, -h}},
            {{-h, h, -h}, {-h, h, h}, {h, h, h}, {h, h, -h}},
            {{-h, -h, h}, {-h, -h, -h}, {h, -h, -h}, {h, -h, h}},
            {{h, -h, h}, {h, h, h}, {-h, h, h}, {-h, -h, h}},
            {{-h, -h, -h}, {-h, h, -h}, {h, h, -h}, {h, -h, -h}},
        };
        for (float[][] f : faces) for (float[] v : f) {
            q.set(v[0], v[1], v[2]);
            if (rot != null) rot.transform(q);
            vc.addVertex(pose, (float) (q.x + cx), (float) (q.y + cy), (float) (q.z + cz)).setColor(col);
        }
    }
}
