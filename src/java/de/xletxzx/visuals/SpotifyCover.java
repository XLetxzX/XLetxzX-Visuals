package de.xletxzx.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Draws the picture of the running song in the Spotify HUD. It is made exactly as big as it is on the screen and lies
 * exactly on the screen pixels, so one picture pixel is always one screen pixel: as sharp as the screen can show it.
 */
final class SpotifyCover {
    private SpotifyCover() {}

    private record Key(SpotifyService.Cover cover, int px) {}

    /** The last few pictures; an old one is only thrown away when it is surely not on the screen any more. */
    private static final Map<Key, Identifier> CACHE = new LinkedHashMap<>(16, 0.75f, true);
    private static int counter;

    /** False = there is no picture for this song. */
    static boolean draw(GuiGraphics g, SpotifyService.Info info, int x, int y, int size) {
        SpotifyService.Cover c = SpotifyService.cover(info);
        if (c == null) return false;
        // m = size of one HUD point, s = screen pixels of one HUD point
        float m = g.pose().m00(), tx = g.pose().m20(), ty = g.pose().m21(), gs = (float) Minecraft.getInstance().getWindow().getGuiScale(), s = m * gs;
        if (!(s > 0)) return false;
        int want = Math.max(1, Math.round(size * s)), px = Math.max(8, Math.min(1024, want));
        Key k = new Key(c, px);
        Identifier id = CACHE.get(k);
        if (id == null) {
            if (CACHE.containsKey(k)) return false;   // could not be made: not again every frame
            id = make(c.img, px);
            CACHE.put(k, id);
            Iterator<Identifier> it = CACHE.values().iterator();
            while (CACHE.size() > 6 && it.hasNext()) {
                Identifier old = it.next();
                it.remove();
                if (old != null) { try { Minecraft.getInstance().getTextureManager().release(old); } catch (Throwable ignored) {} }
            }
            if (id == null) return false;
        }
        g.pose().pushMatrix();
        g.pose().translate((Math.round((tx + x * m) * gs) / gs - tx) / m, (Math.round((ty + y * m) * gs) / gs - ty) / m);   // on whole screen pixels
        g.pose().scale(want / (px * s), want / (px * s));
        g.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0f, 0f, px, px, px, px, px, px, Tone.c(0xFFFFFFFF));
        g.pose().popMatrix();
        return true;
    }

    private static Identifier make(BufferedImage src, int px) {
        try {
            BufferedImage im = square(src);
            int a = im.getWidth();
            int[] out = EmojiPixels.scale(im.getRGB(0, 0, a, a, null, 0, a), a, px);   // Lanczos: keeps edges and writing sharp
            NativeImage img = new NativeImage(px, px, true);
            for (int y = 0; y < px; y++) for (int x = 0; x < px; x++) img.setPixel(x, y, out[y * px + x]);
            Identifier id = Identifier.fromNamespaceAndPath("xletxzx", "spotify/cover" + (counter++));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "xletxzx song cover", img));
            return id;
        } catch (Throwable e) {
            System.err.println("[XLetxzX] Song cover failed: " + e);
            return null;
        }
    }

    /** The middle as a square (videos are wide), without the see-through edge and logo some Spotify versions add. */
    private static BufferedImage square(BufferedImage b) {
        int w = b.getWidth(), h = b.getHeight();
        if (w == 300 && h == 300 && (b.getRGB(8, 117) >>> 24) == 0 && (b.getRGB(291, 117) >>> 24) == 0) return b.getSubimage(33, 0, 234, 234);
        int s = Math.min(w, h);
        return b.getSubimage((w - s) / 2, (h - s) / 2, s, s);
    }
}
