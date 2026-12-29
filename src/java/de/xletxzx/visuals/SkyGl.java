package de.xletxzx.visuals;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
//#if MC >= 26.3
//$$ import com.mojang.renderpearl.api.buffers.GpuBuffer;
//$$ import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
//$$ import com.mojang.renderpearl.api.commands.RenderPass;
//#elif MC >= 1.21.8
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
//#endif
//#if MC >= 1.21.8
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Vector3f;
import org.joml.Vector4f;
//#endif

/** Draws shapes with a picture into the sky, for every Minecraft version (used by Custom Sky and the sky packs). */
public final class SkyGl {
    private SkyGl() {}

    /** How a picture is mixed with the sky behind it. */
    static final int ALPHA = 0, ADD = 1, SUBTRACT = 2, MULTIPLY = 3, DODGE = 4, BURN = 5, SCREEN = 6, OVERLAY = 7;
    private static final String[][] FACTORS = {
        {"SRC_ALPHA", "ONE_MINUS_SRC_ALPHA"}, {"SRC_ALPHA", "ONE"}, {"ONE_MINUS_DST_COLOR", "ZERO"}, {"DST_COLOR", "ONE_MINUS_SRC_ALPHA"},
        {"ONE", "ONE"}, {"ZERO", "ONE_MINUS_SRC_COLOR"}, {"ONE", "ONE_MINUS_SRC_COLOR"}, {"DST_COLOR", "SRC_COLOR"}};

    interface Fill { void fill(VertexConsumer b); }

    /** A finished shape on the graphics card (squares with position, picture place and colour). */
    static final class Mesh {
        final int quads;
        //#if MC >= 1.21.8
        private final GpuBuffer buffer;
        private Mesh(GpuBuffer buffer, int quads) { this.buffer = buffer; this.quads = quads; }
        //#else
        //$$ private final com.mojang.blaze3d.vertex.VertexBuffer buffer;
        //$$ private Mesh(com.mojang.blaze3d.vertex.VertexBuffer buffer, int quads) { this.buffer = buffer; this.quads = quads; }
        //#endif
        void close() { buffer.close(); }
    }

    static Mesh mesh(String name, int quads, Fill f) {
        //#if MC >= 1.21.8
        try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(quads * 4 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            //#if MC >= 26.3
            //$$ BufferBuilder b = new BufferBuilder(bytes, com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            //#elif MC >= 26.1
            //$$ BufferBuilder b = new BufferBuilder(bytes, com.mojang.blaze3d.PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            //#else
            BufferBuilder b = new BufferBuilder(bytes, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            //#endif
            f.fill(b);
            try (MeshData d = b.buildOrThrow()) {
                return new Mesh(RenderSystem.getDevice().createBuffer(() -> "xletxzx " + name, GpuBuffer.USAGE_VERTEX, d.vertexBuffer()), quads);
            }
        }
        //#else
        //$$ return new Mesh(com.mojang.blaze3d.vertex.VertexBuffer.uploadStatic(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
        //$$     DefaultVertexFormat.POSITION_TEX_COLOR, f::fill), quads);
        //#endif
    }

    /** How the camera is turned right now (own copy). */
    static Matrix4f view() {
        //#if MC >= 26.1
        //$$ return RenderSystem.getModelViewMatrixCopy();
        //#else
        return new Matrix4f(RenderSystem.getModelViewMatrix());
        //#endif
    }

    /** A picture that was just registered: soft instead of square pixels (newer versions say it while drawing). */
    static void smooth(net.minecraft.client.renderer.texture.AbstractTexture t, boolean repeat) {
        //#if MC < 1.21.11
        //$$ t.setFilter(true, false);
        //$$ t.setClamp(!repeat);
        //#endif
    }

    //#if MC >= 26.3
    //$$ /** 26.3 draws the whole sky in one go; nothing new may be made meanwhile, so everything is prepared before. */
    //$$ public static RenderPass pass;
    //#endif

    //#if MC >= 26.4
    //$$ private static RenderPipelines.SkyParameters END;
    //#endif
    //#if MC >= 26.3
    //$$ private static final com.mojang.renderpearl.api.pipeline.RenderPipeline[] PIPES = new com.mojang.renderpearl.api.pipeline.RenderPipeline[FACTORS.length];
    //$$ private static com.mojang.renderpearl.api.pipeline.RenderPipeline pipe(int blend) {
    //#if MC >= 26.4
    //$$     if (blend == ALPHA) return RenderPipelines.sky(END != null ? END : (END = new RenderPipelines.SkyParameters(net.minecraft.client.renderer.SkyRenderer.SkyElement.END_SKY)));
    //#else
    //$$     if (blend == ALPHA) return RenderPipelines.END_SKY;
    //#endif
    //$$     if (PIPES[blend] == null) PIPES[blend] = com.mojang.renderpearl.api.pipeline.RenderPipeline.builder()
    //$$         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.GLOBALS)
    //$$         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)
    //$$         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS)
    //$$         .withLocation(Identifier.fromNamespaceAndPath("xletxzx_visuals", "pipeline/sky" + blend))
    //$$         .withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color")
    //$$         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.SAMPLER0)
    //$$         .withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(new com.mojang.renderpearl.api.pipeline.BlendFunction(
    //$$             com.mojang.renderpearl.api.pipeline.BlendFactor.valueOf(FACTORS[blend][0]), com.mojang.renderpearl.api.pipeline.BlendFactor.valueOf(FACTORS[blend][1]))))
    //$$         .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
    //$$         .withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS).build();
    //$$     return PIPES[blend];
    //$$ }
    //#elif MC >= 26.1
    //$$ private static final com.mojang.blaze3d.pipeline.RenderPipeline[] PIPES = new com.mojang.blaze3d.pipeline.RenderPipeline[FACTORS.length];
    //$$ private static com.mojang.blaze3d.pipeline.RenderPipeline pipe(int blend) {
    //$$     if (blend == ALPHA) return RenderPipelines.END_SKY;
    //$$     if (PIPES[blend] == null) PIPES[blend] = com.mojang.blaze3d.pipeline.RenderPipeline.builder()
    //$$         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.GLOBALS)
    //$$         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.MATRICES_PROJECTION)
    //$$         .withLocation(Identifier.fromNamespaceAndPath("xletxzx_visuals", "pipeline/sky" + blend))
    //$$         .withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color")
    //$$         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.SAMPLER0)
    //$$         .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(new com.mojang.blaze3d.pipeline.BlendFunction(
    //$$             com.mojang.blaze3d.platform.BlendFactor.valueOf(FACTORS[blend][0]), com.mojang.blaze3d.platform.BlendFactor.valueOf(FACTORS[blend][1]))))
    //$$         .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
    //$$         .withPrimitiveTopology(com.mojang.blaze3d.PrimitiveTopology.QUADS).build();
    //$$     return PIPES[blend];
    //$$ }
    //#elif MC >= 1.21.8
    private static final com.mojang.blaze3d.pipeline.RenderPipeline[] PIPES = new com.mojang.blaze3d.pipeline.RenderPipeline[FACTORS.length];
    private static com.mojang.blaze3d.pipeline.RenderPipeline pipe(int blend) {
        if (blend == ALPHA) return RenderPipelines.END_SKY;   // position + picture + colour, see-through, behind everything
        if (PIPES[blend] == null) PIPES[blend] = com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withUniform("DynamicTransforms", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withLocation(Identifier.fromNamespaceAndPath("xletxzx_visuals", "pipeline/sky" + blend))
            .withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0")
            .withBlend(new com.mojang.blaze3d.pipeline.BlendFunction(com.mojang.blaze3d.platform.SourceFactor.valueOf(FACTORS[blend][0]),
                com.mojang.blaze3d.platform.DestFactor.valueOf(FACTORS[blend][1])))
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS).build();
        return PIPES[blend];
    }
    //#endif

    /** 26.3: before the sky is opened - what will be drawn in it. */
    static void ready(int quads, int blend) {
        //#if MC >= 26.3
        //$$ RenderSystem.getSequentialBuffer(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS).getBuffer(quads * 6);
        //#if MC < 26.4
        //$$ RenderSystem.getCompiledPipeline(pipe(blend));
        //#endif
        //#endif
    }

    /** repeat = the picture goes on at its left and right edge. */
    static void draw(Matrix4f m, Mesh mesh, Identifier tex, boolean repeat, float r, float g, float b, float a, int blend) {
        Minecraft mc = Minecraft.getInstance();
        //#if MC >= 1.21.8
        var t = mc.getTextureManager().getTexture(tex);
        Vector4f color = new Vector4f(r, g, b, a);
        int n = mesh.quads * 6;
        //#endif
        //#if MC >= 26.3
        //$$ GpuBufferSlice tr = RenderSystem.getDynamicUniforms().writeTransform(m, color, new Vector3f(), new Matrix4f());
        //$$ var idx = RenderSystem.getSequentialBuffer(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS);
        //$$ var cache = RenderSystem.getSamplerCache();
        //$$ var linear = com.mojang.renderpearl.api.textures.FilterMode.LINEAR;
        //$$ GpuBuffer ib = idx.getBuffer(n);
        //$$ RenderPass p = pass;
        //#if MC >= 26.4
        //$$ p.setPipeline(RenderSystem.getCompiledPipeline(pipe(blend), p.activeSubpass()));
        //#else
        //$$ p.setPipeline(RenderSystem.getCompiledPipeline(pipe(blend)));
        //#endif
        //$$ RenderSystem.bindDefaultUniforms(p);
        //$$ p.setUniform("DynamicTransforms", tr);
        //$$ p.setUniform("Sampler0", t.getTextureView(), repeat ? cache.getRepeat(linear) : cache.getClampToEdge(linear));
        //$$ p.setVertexBuffer(0, mesh.buffer.slice());
        //$$ p.setIndexBuffer(ib, idx.type());
        //$$ p.drawIndexed(n, 1, 0, 0, 0);
        //#elif MC >= 26.1
        //$$ GpuBufferSlice tr = RenderSystem.getDynamicUniforms().writeTransform(m, color, new Vector3f(), new Matrix4f());
        //$$ var idx = RenderSystem.getSequentialBuffer(com.mojang.blaze3d.PrimitiveTopology.QUADS);
        //$$ var cache = RenderSystem.getSamplerCache();
        //$$ var linear = com.mojang.blaze3d.textures.FilterMode.LINEAR;
        //$$ GpuBuffer ib = idx.getBuffer(n);
        //$$ var target = mc.gameRenderer.mainRenderTarget();
        //$$ try (RenderPass p = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "xletxzx sky",
        //$$         target.getColorTextureView(), java.util.Optional.empty(), target.getDepthTextureView(), java.util.OptionalDouble.empty())) {
        //$$     p.setPipeline(pipe(blend));
        //$$     RenderSystem.bindDefaultUniforms(p);
        //$$     p.setUniform("DynamicTransforms", tr);
        //$$     p.bindTexture("Sampler0", t.getTextureView(), repeat ? cache.getRepeat(linear) : cache.getClampToEdge(linear));
        //$$     p.setVertexBuffer(0, mesh.buffer.slice());
        //$$     p.setIndexBuffer(ib, idx.type());
        //$$     p.drawIndexed(n, 1, 0, 0, 0);
        //$$ }
        //#elif MC >= 1.21.8
        //#if MC >= 1.21.11
        GpuBufferSlice tr = RenderSystem.getDynamicUniforms().writeTransform(m, color, new Vector3f(), new Matrix4f());
        //#else
        //$$ GpuBufferSlice tr = RenderSystem.getDynamicUniforms().writeTransform(m, color, new Vector3f(), new Matrix4f(), 0f);
        //#endif
        RenderSystem.AutoStorageIndexBuffer idx = RenderSystem.getSequentialBuffer(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS);
        GpuBuffer ib = idx.getBuffer(n);
        try (RenderPass p = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "xletxzx sky",
                mc.getMainRenderTarget().getColorTextureView(), java.util.OptionalInt.empty(), mc.getMainRenderTarget().getDepthTextureView(), java.util.OptionalDouble.empty())) {
            p.setPipeline(pipe(blend));
            RenderSystem.bindDefaultUniforms(p);
            p.setUniform("DynamicTransforms", tr);
            //#if MC >= 1.21.11
            var cache = RenderSystem.getSamplerCache();
            var linear = com.mojang.blaze3d.textures.FilterMode.LINEAR;
            p.bindTexture("Sampler0", t.getTextureView(), repeat ? cache.getRepeat(linear) : cache.getClampToEdge(linear));
            //#else
            //$$ p.bindSampler("Sampler0", t.getTextureView());
            //#endif
            p.setVertexBuffer(0, mesh.buffer);
            p.setIndexBuffer(ib, idx.type());
            p.drawIndexed(0, 0, n, 1);
        }
        //#else
        //$$ var shader = RenderSystem.setShader(net.minecraft.client.renderer.CoreShaders.POSITION_TEX_COLOR);
        //$$ if (shader == null) return;
        //$$ RenderSystem.setShaderTexture(0, tex);
        //$$ RenderSystem.enableBlend();
        //$$ RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.valueOf(FACTORS[blend][0]),
        //$$     com.mojang.blaze3d.platform.GlStateManager.DestFactor.valueOf(FACTORS[blend][1]));
        //$$ RenderSystem.depthMask(false);
        //$$ RenderSystem.enableDepthTest();
        //$$ RenderSystem.setShaderColor(r, g, b, a);
        //$$ try {
        //$$     mesh.buffer.bind();
        //$$     mesh.buffer.drawWithShader(m, RenderSystem.getProjectionMatrix(), shader);
        //$$     com.mojang.blaze3d.vertex.VertexBuffer.unbind();
        //$$ } finally {   // Minecraft goes on as if nothing happened
        //$$     RenderSystem.setShaderColor(1, 1, 1, 1);
        //$$     RenderSystem.depthMask(true);
        //$$     RenderSystem.disableDepthTest();
        //$$     RenderSystem.defaultBlendFunc();
        //$$     RenderSystem.disableBlend();
        //$$ }
        //#endif
    }
}
