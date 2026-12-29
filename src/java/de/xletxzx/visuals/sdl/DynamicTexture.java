//#file MC >= 26.4
package de.xletxzx.visuals.sdl;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Minecraft 26.4 has new texture classes, the old DynamicTexture is gone. This class has the same name and the same
 * methods, so the rest of the mod stays as it is (swaps.txt of 26.4 points here). It is its own provider: a reload of
 * the resource packs keeps the picture, only taking it out of the texture manager (or replacing it) frees it.
 */
public class DynamicTexture implements TextureProvider<TextureProvider.IntermediaryResources, TextureHandle>, TextureHandle, AutoCloseable {
    private static final TextureProvider.IntermediaryResources NOTHING = () -> {};

    protected GpuSampler sampler;
    private TextureResources res;
    private NativeImage pixels;
    private volatile boolean reloading;

    public DynamicTexture(Supplier<String> label, NativeImage img) {
        pixels = img;
        res = TextureResources.from2dImage(label, img);
        sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
    }

    public DynamicTexture(Supplier<String> label, int w, int h, boolean clear) { this(label, new NativeImage(w, h, clear)); }

    public NativeImage getPixels() { return pixels; }

    public void upload() {
        if (res != null && pixels != null) pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), res.texture());
    }

    @Override public void close() {
        if (res != null) { res.close(); res = null; }
        if (pixels != null) { pixels.close(); pixels = null; }
    }

    // the picture itself
    @Override public GpuTextureView textureView() { return res.textureView(); }
    @Override public GpuSampler sampler() { return sampler; }

    // what the texture manager asks for; a reload is always: prepareState, releaseTexture, createTexture
    @Override public TextureProvider.IntermediaryResources prepareState(ResourceManager rm, Identifier id) { reloading = true; return NOTHING; }
    @Override public TextureProvider.IntermediaryResources missingState() { return NOTHING; }
    @Override public TextureHandle createTexture(TextureProvider.IntermediaryResources r, Identifier id) { reloading = false; return this; }
    @Override public void dumpContents(Identifier id, Path dir, TextureHandle h) {}
    @Override public void releaseTexture(TextureHandle h) { if (!reloading) close(); }
}
