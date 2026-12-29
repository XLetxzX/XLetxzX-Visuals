package de.xletxzx.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Coloured areas and boxes in space, used by the weather, the dragon and the looks of the mobs. */
final class BoxPen {
    private BoxPen() {}

    /** See-through and always bright; it does not hide what is drawn later (water, clouds). */
    static RenderType soft() { return RenderTypes.entityTranslucentEmissive(Cosmetics3D.white()); }

    static void soft(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, int argb) {
        vc.addVertex(pose, x, y, z).setColor(argb).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0, 1, 0);
    }

    static int alpha(int rgb, float a) { return (int) (255 * Math.max(0, Math.min(1, a))) << 24 | rgb & 0xFFFFFF; }

    static int shade(int argb, float k) {
        return argb & 0xFF000000 | Math.min(255, (int) ((argb >> 16 & 255) * k)) << 16 | Math.min(255, (int) ((argb >> 8 & 255) * k)) << 8 | Math.min(255, (int) ((argb & 255) * k));
    }

    /** The corners of the six sides; corner = x bit 4, y bit 2, z bit 1. */
    static final int[][] FACE = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    /** A full box (for debugQuads), moved by m, with simple light from above. */
    static void box(PoseStack.Pose pose, VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, float light) {
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) c[i] = m.transformPosition(new Vector3f((i & 4) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 1) == 0 ? z0 : z1));
        for (int f = 0; f < 6; f++) {
            int s = (f & 1) == 0 ? -1 : 1;
            Vector3f n = m.transformDirection(new Vector3f(f < 2 ? s : 0, f > 1 && f < 4 ? s : 0, f > 3 ? s : 0)).normalize();
            int col = shade(0xFF000000 | rgb, light * (0.74f + 0.22f * n.y + 0.07f * n.x - 0.05f * n.z));
            for (int i : FACE[f]) vc.addVertex(pose, c[i].x, c[i].y, c[i].z).setColor(col);
        }
    }
}