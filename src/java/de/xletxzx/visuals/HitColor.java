package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;

import java.lang.reflect.Field;

/** Changes the color of the flash that entities get when they are hit (the vanilla red hurt overlay). */
public final class HitColor {
    private HitColor() {}
    //#if MC >= 26.4
    //$$ private static DynamicTexture own;
    //$$ /** Our picture, null = Minecraft's. */
    //$$ public static com.mojang.renderpearl.api.textures.GpuTextureView view;
    //#endif

    private static String applied = "";
    private static Field texField;

    static void tick(Minecraft mc) {
        Config.Hit h = Config.get().hit;
        boolean use = h.on && !Ego.hidden(ExtrasPanel.HIT);
        int tone = Tone.c(ExtrasPanel.HIT, (Math.max(0, Math.min(255, h.opacity * 255 / 100)) << 24) | ((h.rainbow ? Ui.hsv((float) ((System.currentTimeMillis() / 4000.0 * h.speed / 100.0) % 1.0), 0.85f, 1f) : h.color) & 0xFFFFFF));
        String sig = use ? String.valueOf(tone) : "off";
        if (sig.equals(applied)) return;
        try {
            OverlayTexture ot = mc.gameRenderer.overlayTexture();
            if (ot == null) return;
            //#if MC >= 26.4
            //$$ // Minecraft's own picture cannot be written any more: ours is given instead (OverlayPictureMixin), off = Minecraft's
            //$$ if (!use) { view = null; applied = sig; return; }
            //$$ if (own == null) own = new DynamicTexture(() -> "XLetxzX hit color", 16, 16, false);
            //$$ // top half = hit, bottom half = the white flash
            //$$ for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
            //$$     own.getPixels().setPixel(x, y, y < 8 ? tone : ARGB.white((int) ((1f - x / 15f * 0.75f) * 255f)));
            //$$ own.upload();
            //$$ view = own.textureView();
            //$$ applied = sig;
            //#else
            if (texField == null) {
                for (Field f : OverlayTexture.class.getDeclaredFields()) {
                    if (f.getType() == DynamicTexture.class) { f.setAccessible(true); texField = f; break; }
                }
            }
            if (texField == null) { applied = sig; return; }
            DynamicTexture tex = (DynamicTexture) texField.get(ot);
            NativeImage img = tex.getPixels();
            if (img == null) return;
            int col;
            if (use) {
                col = tone;
            } else {
                col = ARGB.color(178, 255, 0, 0);
            }
            for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) img.setPixel(x, y, col);
            tex.upload();
            applied = sig;
            //#endif
        } catch (Throwable t) {
            System.err.println("[XLetxzX] Hit color failed: " + t);
            applied = sig;
        }
    }
}
