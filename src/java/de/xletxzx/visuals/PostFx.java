package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Motion blur and colour saturation through a vanilla post-effect chain. */
public final class PostFx {
    private PostFx() {}

    private static boolean ours;
    //#if MC >= 26.3
    //$$ /** The effect for the next frames, null = none (PostFxMixin hands it to Minecraft). */
    //$$ public static Identifier want;
    //#endif
    private static boolean failed;
    //#if MC < 1.21.5
    //$$ // 1.21.4 cannot keep a picture for the next frame inside an effect: the mod keeps it and runs the effect itself
    //$$ private static final Identifier HIST = Identifier.withDefaultNamespace("hist");
    //$$ private static final com.mojang.blaze3d.resource.CrossFrameResourcePool POOL = new com.mojang.blaze3d.resource.CrossFrameResourcePool(3);
    //$$ private static com.mojang.blaze3d.pipeline.RenderTarget hist;
    //$$ private static Identifier want;
    //$$ private static int drawn;
    //$$
    //$$ private static void forget() { if (hist != null) { hist.destroyBuffers(); hist = null; } }
    //$$
    //$$ /** Called when the world and the hand are drawn (PostFxOldMixin). */
    //$$ public static void draw() {
    //$$     if (failed || want == null) return;
    //$$     try {
    //$$         Minecraft mc = Minecraft.getInstance();
    //$$         com.mojang.blaze3d.pipeline.RenderTarget main = mc.getMainRenderTarget();
    //$$         net.minecraft.client.renderer.PostChain chain = mc.getShaderManager().getPostChain(want, java.util.Set.of(net.minecraft.client.renderer.PostChain.MAIN_TARGET_ID, HIST));
    //$$         if (chain == null) throw new IllegalStateException("effect file missing");
    //$$         if (hist != null && (hist.width != main.width || hist.height != main.height)) forget();
    //$$         if (hist == null) {
    //$$             hist = new com.mojang.blaze3d.pipeline.TextureTarget(main.width, main.height, false);
    //$$             hist.setClearColor(0f, 0f, 0f, 0f);   // empty = nothing to mix in yet
    //$$             hist.clear();
    //$$         }
    //$$         com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    //$$         com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
    //$$         com.mojang.blaze3d.systems.RenderSystem.resetTextureMatrix();
    //$$         var frame = new com.mojang.blaze3d.framegraph.FrameGraphBuilder();
    //$$         var t = new java.util.HashMap<Identifier, com.mojang.blaze3d.resource.ResourceHandle<com.mojang.blaze3d.pipeline.RenderTarget>>();
    //$$         t.put(net.minecraft.client.renderer.PostChain.MAIN_TARGET_ID, frame.importExternal("main", main));
    //$$         t.put(HIST, frame.importExternal("hist", hist));
    //$$         chain.addToFrame(frame, main.width, main.height, new net.minecraft.client.renderer.PostChain.TargetBundle() {
    //$$             @Override public void replace(Identifier id, com.mojang.blaze3d.resource.ResourceHandle<com.mojang.blaze3d.pipeline.RenderTarget> h) { t.put(id, h); }
    //$$             @Override public com.mojang.blaze3d.resource.ResourceHandle<com.mojang.blaze3d.pipeline.RenderTarget> get(Identifier id) { return t.get(id); }
    //$$         });
    //$$         frame.execute(POOL);
    //$$         POOL.endFrame();
    //$$         main.bindWrite(true);
    //$$         drawn++;
    //$$     } catch (Throwable e) {
    //$$         failed = true;
    //$$         Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    //$$         System.out.println("[XLetxzX Visual´s] post effects disabled: " + e);
    //$$     }
    //$$ }
    //#endif

    static void tick(Minecraft mc) {
        if (failed || mc.level == null || mc.gameRenderer == null) return;
        try {
            Config.Post p = Config.get().post;
            boolean menu = V.screen(mc) != null;
            boolean fast = mc.player != null && (mc.player.isSprinting() || mc.player.isFallFlying() || mc.player.getAbilities().flying);
            int b = p.blurOn && (p.blurMenus || !menu) && (!p.blurFast || fast) && !Ego.hidden(ExtrasPanel.BLUR) ? Math.max(0, Math.min(5, p.blur)) : 0;
            int s = p.satOn && (p.satMenus || !menu) && !Ego.hidden(ExtrasPanel.SATU) ? Math.max(0, Math.min(8, p.sat)) : 4;
            //#if MC >= 26.3
            //$$ want = b == 0 && s == 4 ? null : Identifier.fromNamespaceAndPath("xletxzx_visuals", "fx_b" + b + "_s" + s);
            //#elif MC < 1.21.5
            //$$ want = b == 0 && s == 4 ? null : Identifier.fromNamespaceAndPath("xletxzx_visuals", "fx_b" + b + "_s" + s);
            //$$ if (b == 0) forget();
            //#else
            Identifier cur = mc.gameRenderer.currentPostEffect();
            if (b == 0 && s == 4) {
                if (ours) { mc.gameRenderer.clearPostEffect(); ours = false; }
                return;
            }
            Identifier want = Identifier.fromNamespaceAndPath("xletxzx_visuals", "fx_b" + b + "_s" + s);
            if (!want.equals(cur)) {
                ((de.xletxzx.visuals.mixin.GameRendererAccess) (Object) mc.gameRenderer).xletxzx$setPost(want);
                ours = true;
            }
            //#endif
        } catch (Throwable t) {
            failed = true;
            System.out.println("[XLetxzX Visual´s] post effects disabled: " + t);
        }
    }
}
