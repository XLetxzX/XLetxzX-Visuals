//#file MC >= 1.21.11 && MC < 26.1
package de.xletxzx.visuals;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.OptionalDouble;
import java.util.OptionalInt;

/** Draws the Custom Sky into the world: a ball with the picture, sharp stars, a round sun and moon (called by SkyMixin). */
public final class SkyDraw {
    private SkyDraw() {}

    private static final int SLICES = 64, STACKS = 32;
    private static final Identifier LIGHTS = Identifier.fromNamespaceAndPath("xletxzx", "sky/lights");
    private static final int LS = 256;            // sun, moon and star: three pictures next to each other
    private static GpuBuffer ball, sun, moon;
    private static final GpuBuffer[] stars = new GpuBuffer[2];
    private static final int[] starCount = new int[2];
    private static int starsOf = -1;
    private static boolean broken;

    public static void state(SkyRenderState s) {
        CustomSky.sunAngle = s.sunAngle;
        CustomSky.rain = 1 - s.rainBrightness;
    }

    /** Instead of Minecraft's sky. False = Minecraft draws its own one. */
    public static boolean sky() {
        if (broken || !CustomSky.on() || !CustomSky.prepare()) return false;
        try {
            if (ball == null) ball = ball();
            lights();
            if (starsOf != CustomSky.shown) {
                for (int n = 0; n < 2; n++) {
                    if (stars[n] != null) { stars[n].close(); stars[n] = null; }
                    stars[n] = stars(n);
                }
                starsOf = CustomSky.shown;
            }
            float night = CustomSky.night(), d = CustomSky.dim();
            // the sky turns very slowly, so the clouds move
            float turn = (float) (System.currentTimeMillis() % 86_400_000L / 1000.0 * 0.0018 % (Math.PI * 2));
            Matrix4f m = new Matrix4f(RenderSystem.getModelViewMatrix()).rotateY(turn);
            GpuSampler smooth = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
            if (night < 1) draw(m, ball, SLICES * STACKS, CustomSky.DAY, smooth, d, 1);
            if (night > 0) draw(m, ball, SLICES * STACKS, CustomSky.NIGHT, smooth, d, night);
            float sa = 1 - CustomSky.rain;
            for (int n = 0; n < 2; n++) {
                float a = Math.min(1, sa) * (n == 1 ? night : 1 - night);
                if (stars[n] != null && a > 0.01f) draw(m, stars[n], starCount[n], LIGHTS, smooth, 1, a);
            }
            CustomSky.drawn();
            return true;
        } catch (Throwable t) {
            broken = true;   // never crash the game because of a sky
            System.err.println("[XLetxzX] Custom Sky cannot be drawn: " + t);
            return false;
        }
    }

    /** Round sun and moon at the place where Minecraft has them. */
    public static void sunAndMoon(float sunAngle, float moonAngle) {
        if (broken) return;
        try {
            if (sun == null) { sun = light(0, 13f); moon = light(1, 9f); }
            GpuSampler smooth = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            float a = 1 - 0.85f * Math.max(0, Math.min(1, CustomSky.rain));
            // only above the horizon, and the moon only at night (user 2026-12-22: no moon by day)
            float s = a * step(-0.02f, 0.10f, (float) Math.cos(sunAngle)), m = a * step(-0.02f, 0.10f, (float) Math.cos(moonAngle)) * step(0.45f, 1f, CustomSky.night());
            if (s > 0.01f) draw(at(sunAngle), sun, 1, LIGHTS, smooth, 1, s);
            if (m > 0.01f) draw(at(moonAngle), moon, 1, LIGHTS, smooth, 1, m);
        } catch (Throwable t) {
            broken = true;
            System.err.println("[XLetxzX] Custom Sky cannot be drawn: " + t);
        }
    }

    private static Matrix4f at(float angle) {
        return new Matrix4f(RenderSystem.getModelViewMatrix()).rotateY((float) (-Math.PI / 2)).rotateX(angle);
    }

    private static void draw(Matrix4f m, GpuBuffer mesh, int quads, Identifier tex, GpuSampler sampler, float bright, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        var t = mc.getTextureManager().getTexture(tex);
        GpuBufferSlice tr = RenderSystem.getDynamicUniforms().writeTransform(m, new Vector4f(bright, bright, bright, alpha), new Vector3f(), new Matrix4f());
        RenderSystem.AutoStorageIndexBuffer idx = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer ib = idx.getBuffer(quads * 6);
        try (RenderPass p = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "xletxzx sky",
                mc.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(), mc.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty())) {
            p.setPipeline(RenderPipelines.END_SKY);   // position + picture + colour, see-through, behind everything
            RenderSystem.bindDefaultUniforms(p);
            p.setUniform("DynamicTransforms", tr);
            p.bindTexture("Sampler0", t.getTextureView(), sampler);
            p.setVertexBuffer(0, mesh);
            p.setIndexBuffer(ib, idx.type());
            p.drawIndexed(0, 0, quads * 6, 1);
        }
    }

    // ---------------------------------------------------------------- shapes (made once)
    private interface Fill { void fill(BufferBuilder b); }

    private static GpuBuffer mesh(String name, int quads, Fill f) {
        try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(quads * 4 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            BufferBuilder b = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            f.fill(b);
            try (MeshData d = b.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(() -> "xletxzx " + name, GpuBuffer.USAGE_VERTEX, d.vertexBuffer());
            }
        }
    }

    private static GpuBuffer ball() {
        return mesh("sky ball", SLICES * STACKS, b -> {
            for (int j = 0; j < STACKS; j++) for (int i = 0; i < SLICES; i++) {   // seen from inside
                ballPoint(b, i + 1, j); ballPoint(b, i + 1, j + 1); ballPoint(b, i, j + 1); ballPoint(b, i, j);
            }
        });
    }

    private static void ballPoint(BufferBuilder b, int i, int j) {
        double a = i / (double) SLICES * Math.PI * 2, lat = Math.PI / 2 - j / (double) STACKS * Math.PI, r = Math.cos(lat) * 100;
        b.addVertex((float) (Math.sin(a) * r), (float) (Math.sin(lat) * 100), (float) (Math.cos(a) * r)).setUv(i / (float) SLICES, j / (float) STACKS).setColor(0xFFFFFFFF);
    }

    /** A flat picture in the direction d, size = degrees from its middle to its edge, pic = 0 sun, 1 moon, 2 star. */
    private static void flat(BufferBuilder b, Vector3f d, float size, int pic, int color) {
        Vector3f r = new Vector3f(d).cross(Math.abs(d.y) > 0.99f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0)).normalize(), u = new Vector3f(r).cross(d).normalize();
        float s = (float) Math.tan(Math.toRadians(size)) * 99;
        float e = 0.5f / (3 * LS), u0 = pic / 3f + e, u1 = (pic + 1) / 3f - e;
        int[][] k = {{-1, 1}, {-1, -1}, {1, -1}, {1, 1}};
        for (int[] q : k)
            b.addVertex(d.x * 99 + (r.x * q[0] + u.x * q[1]) * s, d.y * 99 + (r.y * q[0] + u.y * q[1]) * s, d.z * 99 + (r.z * q[0] + u.z * q[1]) * s)
                .setUv(q[0] < 0 ? u0 : u1, q[1] > 0 ? 0.002f : 0.998f).setColor(color);
    }

    private static GpuBuffer light(int pic, float size) {
        return mesh("sky light", 1, b -> flat(b, new Vector3f(0, 1, 0), size, pic, 0xFFFFFFFF));
    }

    private static GpuBuffer stars(int n) {
        int id = CustomSky.shown, all = Math.round(SkyArt.STARS * Math.min(1, SkyArt.starAmount(id, n == 1)));
        byte[] free = SkyArt.free(id);
        java.util.List<float[]> l = new java.util.ArrayList<>();
        for (int i = 0; i < all; i++) {
            float[] s = SkyArt.star(i);
            s[4] *= (free[i] & 255) / 255f;   // behind the clouds there are no stars
            if (s[4] > 0.03f) l.add(s);
        }
        starCount[n] = l.size();
        if (l.isEmpty()) return null;
        return mesh("sky stars", l.size(), b -> {
            for (float[] s : l) flat(b, new Vector3f(s[0], s[1], s[2]), s[3], 2, (int) (255 * Math.min(1, s[4])) << 24 | (int) s[5]);
        });
    }

    private static boolean lightsMade;

    /** The pictures of sun, moon and star, painted once. */
    private static void lights() {
        if (lightsMade) return;
        lightsMade = true;
        NativeImage img = new NativeImage(LS * 3, LS, false);
        for (int y = 0; y < LS; y++) for (int x = 0; x < LS; x++) {
            float u = (x + 0.5f) / LS * 2 - 1, v = (y + 0.5f) / LS * 2 - 1, d = (float) Math.sqrt(u * u + v * v), out = Math.max(0, 1 - d);
            // sun: bright disc with a wide soft shine
            float disc = step(0.25f, 0.225f, d), shine = out * out * out * 0.62f;
            img.setPixel(x, y, argb(Math.max(disc, shine), 0xFFE9B0, 0xFFFDF2, disc));
            // moon: disc with a few soft dark spots and a faint shine
            float md = step(0.36f, 0.335f, d), spots = 0;
            float[][] sp = {{-0.12f, -0.08f, 0.13f}, {0.10f, 0.05f, 0.10f}, {0.02f, -0.20f, 0.07f}, {-0.05f, 0.17f, 0.09f}, {0.20f, -0.12f, 0.06f}};
            for (float[] s : sp) spots = Math.max(spots, step(s[2], s[2] * 0.35f, (float) Math.hypot(u - s[0], v - s[1])));
            float edge = 1 - 0.18f * step(0.12f, 0.36f, d);
            int moonCol = SkyArt.mix(0xF4F6FF, 0xC3CBE2, spots * 0.75f);
            moonCol = SkyArt.mix(0x8E9AC0, moonCol, edge);
            img.setPixel(LS + x, y, argb(Math.max(md, out * out * out * 0.36f), 0xC4D2FF, moonCol, md));
            // star: soft dot
            float st = Math.min(1, (float) Math.exp(-d * d * 9) * 1.35f) * step(1f, 0.75f, d);
            img.setPixel(2 * LS + x, y, argb(st, 0xFFFFFF, 0xFFFFFF, 1));
        }
        Minecraft.getInstance().getTextureManager().register(LIGHTS, new DynamicTexture(() -> "xletxzx sky lights", img));
    }

    /** Soft step: 0 at a, 1 at b. */
    private static float step(float a, float b, float v) {
        v = Math.max(0, Math.min(1, (v - a) / (b - a)));
        return v * v * (3 - 2 * v);
    }

    private static int argb(float a, int far, int near, float k) {
        return (int) (255 * Math.max(0, Math.min(1, a))) << 24 | SkyArt.mix(far, near, k);
    }
}
