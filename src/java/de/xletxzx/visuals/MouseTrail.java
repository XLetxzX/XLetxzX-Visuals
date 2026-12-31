package de.xletxzx.visuals;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Extras > Mouse Trail (user 2026-12-30): a glowing line with small stars behind the mouse, in menus only - every colour is possible. */
final class MouseTrail {
    private MouseTrail() {}

    static final String[] WHERE = {"Start screen", "Menus", "Everywhere"};
    static final String[] COLOURS = {"One colour", "Two colours", "Rainbow"};

    private static final TrailPath PATH = new TrailPath(), SHOW = new TrailPath();
    private static final Random RND = new Random();
    private static Identifier line, star, dot;
    private static boolean broken;
    private static long last;

    /** A small star that falls off the line. */
    private static final class Spark { float x, y, vx, vy, age, life, size, at; }
    private static final List<Spark> SPARKS = new ArrayList<>();
    private static float walked;

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
            ScreenEvents.afterRender(screen).register((sc, g, mx, my, dt) -> {
                if (broken) return;
                try { draw(sc, g); } catch (Throwable t) { broken = true; System.err.println("[XLetxzX] mouse trail: " + t); }
            }));
    }

    /** On this screen? The page of the trail itself always shows it, so every change is seen at once. */
    private static boolean here(Screen s, Config.MTrail c) {
        if (!c.on) return false;
        if (c.where == 2 || s instanceof TitleScreen) return true;
        if (s instanceof de.xletxzx.visuals.menu.MenuScreen && ExtrasPanel.tab == ExtrasPanel.MTRAIL && !ExtrasPanel.home) return true;
        return c.where == 1 && !(s instanceof AbstractContainerScreen<?>) && !(s instanceof ChatScreen);
    }

    private static void draw(Screen s, GuiGraphics g) {
        Config.MTrail c = Config.get().mtrail;
        Minecraft mc = Minecraft.getInstance();
        if (!here(s, c) || V.overlay(mc) != null) { PATH.clear(); SPARKS.clear(); last = 0; return; }
        long now = System.currentTimeMillis();
        float dt = last == 0 ? 0 : (now - last) / 1000f;
        if (dt > 0.3f) { PATH.clear(); SPARKS.clear(); }   // another screen was open
        dt = Math.min(0.1f, dt);
        last = now;
        // the exact place of the mouse, not rounded to whole points (else the line gets stairs)
        var win = mc.getWindow();
        //#if MC >= 26.1
        //$$ float mx = (float) mc.mouseHandler.getScaledXPos(win), my = (float) mc.mouseHandler.getScaledYPos(win);
        //#else
        float mx = (float) (mc.mouseHandler.xpos() * win.getGuiScaledWidth() / Math.max(1, win.getScreenWidth()));
        float my = (float) (mc.mouseHandler.ypos() * win.getGuiScaledHeight() / Math.max(1, win.getScreenHeight()));
        //#endif
        float went = PATH.add(mx, my, now);
        if (went > s.width * 0.7f) { PATH.clear(); PATH.add(mx, my, now); went = 0; }   // Minecraft moved the mouse, not the player
        PATH.build(mx, my, now, life(c), 72);
        if (c.stars) sparks(g, c, mx, my, went, dt, now); else SPARKS.clear();
        paint(g, PATH, c, now);
    }

    /** How long the line is seen, in milliseconds. */
    private static float life(Config.MTrail c) { return 420f * c.length / 100f; }

    /** Colour at a place of the line: 0 = at the mouse, 1 = its end. */
    static int colour(Config.MTrail c, float at, long now) {
        if (c.mode == 2) return Ui.hsv((float) ((now / 1000.0 * 0.25 * c.speed / 100.0 + at * 0.45) % 1.0), 0.62f, 1f);
        return 0xFF000000 | (c.mode == 1 ? Ui.mix(0xFF000000 | c.color, 0xFF000000 | c.color2, Math.min(1f, at * 1.15f)) : c.color) & 0xFFFFFF;
    }

    /** The line: a wide soft glow and a thin bright one on top, both get thinner and fade out to the end. */
    static void paint(GuiGraphics g, TrailPath p, Config.MTrail c, long now) {
        if (p.n < 2 || !pictures()) return;
        if (c.glow) glow(g, p, c, now);
        {
            for (int k = p.n - 2; k >= 0; k--) {
                float x0 = p.px[k + 1], y0 = p.py[k + 1], dx = p.px[k] - x0, dy = p.py[k] - y0, len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len < 0.01f) continue;
                float at = (p.age[k] + p.age[k + 1]) / 2f, left = Math.max(0, 1f - at);
                int col = colour(c, at, now), a = (int) (255 * (float) Math.pow(left, 1.35));
                if (a < 3) continue;
                float w = 3.6f * c.width / 100f * (0.25f + 0.75f * left)
                    * (float) Math.sqrt(Math.min(1f, (k + 0.4f) * len / 9f));   // round at the mouse, not cut off
                col = Ui.mix(col, 0xFFFFFFFF, 0.5f * left);
                g.pose().pushMatrix();
                g.pose().translate(x0, y0);
                g.pose().rotate((float) Math.atan2(dy, dx));
                g.pose().scale(len / 8f, w / 64f);
                g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, line, 0, -32, 0f, 0f, 8, 64, 8, 64, 8, 64, Ui.alpha(col, a));
                g.pose().popMatrix();
            }
        }
    }

    /** The soft light around the line: many round dots over each other (stripes next to each other had small dark cracks between them). */
    private static void glow(GuiGraphics g, TrailPath p, Config.MTrail c, long now) {
        float all = 0;
        for (int k = 1; k < p.n; k++) all += (float) Math.hypot(p.px[k] - p.px[k - 1], p.py[k] - p.py[k - 1]);
        float done = 0, next = 0;
        for (int k = 1; k < p.n; k++) {
            float dx = p.px[k] - p.px[k - 1], dy = p.py[k] - p.py[k - 1], len = (float) Math.hypot(dx, dy);
            while (len > 0 && next <= done + len) {
                float t = (next - done) / len, at = p.age[k - 1] + (p.age[k] - p.age[k - 1]) * t, left = Math.max(0, 1f - at);
                float w = 15f * c.width / 100f * (0.25f + 0.75f * left), step = Math.max(Math.max(1f, w * 0.22f), all / 130f);
                float a = 0.40f * (float) Math.pow(left, 1.35);
                a = 1f - (float) Math.pow(1f - a, Math.min(1f, step / (w * 0.42f)));   // the same light, no matter how close the dots are
                dot(g, p.px[k - 1] + dx * t, p.py[k - 1] + dy * t, w, Ui.alpha(colour(c, at, now), Math.round(255 * a)));
                next += step;
            }
            done += len;
        }
    }

    private static void sparks(GuiGraphics g, Config.MTrail c, float mx, float my, float went, float dt, long now) {
        walked += went;
        while (walked > 16f) {
            walked -= 16f;
            if (SPARKS.size() >= 50) { walked = 0; break; }
            Spark s = new Spark();
            float back = RND.nextFloat() * went;   // somewhere on the way since the last picture
            int k = PATH.n < 2 ? 0 : Math.min(PATH.n - 1, Math.round(back / 3f));
            s.x = (PATH.n < 2 ? mx : PATH.px[k]) + RND.nextFloat() * 6 - 3;
            s.y = (PATH.n < 2 ? my : PATH.py[k]) + RND.nextFloat() * 6 - 3;
            s.vx = RND.nextFloat() * 14 - 7; s.vy = RND.nextFloat() * 10 - 6;
            s.life = 0.5f + RND.nextFloat() * 0.7f; s.size = 3f + RND.nextFloat() * 4f; s.at = RND.nextFloat();
            SPARKS.add(s);
        }
        if (!pictures()) return;
        for (int i = SPARKS.size() - 1; i >= 0; i--) {
            Spark s = SPARKS.get(i);
            s.age += dt;
            if (s.age >= s.life) { SPARKS.remove(i); continue; }
            s.vy += 26f * dt; s.x += s.vx * dt; s.y += s.vy * dt;
            float t = s.age / s.life, z = s.size * (0.6f + 0.4f * c.width / 100f) * (float) Math.sin(Math.PI * Math.min(1f, 0.25f + t * 0.75f));
            star(g, s.x, s.y, z, Ui.alpha(Ui.mix(colour(c, s.at, now), 0xFFFFFFFF, 0.35f), (int) (255 * (1 - t))));
        }
    }

    /** A star with four points / a soft round dot, x and y = the middle (the start screen uses them too). */
    static void star(GuiGraphics g, float x, float y, float size, int col) { pic(g, true, x, y, size, col); }
    static void dot(GuiGraphics g, float x, float y, float size, int col) { pic(g, false, x, y, size, col); }
    private static void pic(GuiGraphics g, boolean points, float x, float y, float size, int col) {
        if (size < 0.3f || (col >>> 24) < 3 || !pictures()) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 32f, size / 32f);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, points ? star : dot, -16, -16, 0f, 0f, 32, 32, 32, 32, 32, 32, col);
        g.pose().popMatrix();
    }

    /** The picture on the page: the line flies in a loop, with the settings of the player. */
    static void demo(GuiGraphics g, int x, int y, int w, int h) {
        Config.MTrail c = Config.get().mtrail;
        long now = System.currentTimeMillis();
        float life = life(c), cx = x + w / 2f, cy = y + h / 2f, rx = Math.min(w * 0.40f, 150), ry = h * 0.30f;
        SHOW.clear();
        for (int k = 40; k >= 1; k--) {
            long t = now - (long) (life * k / 40f);
            SHOW.add(cx + rx * (float) Math.sin(t / 620.0), cy + ry * (float) Math.sin(t / 310.0), t);
        }
        float mx = cx + rx * (float) Math.sin(now / 620.0), my = cy + ry * (float) Math.sin(now / 310.0);
        SHOW.build(mx, my, now, life, 72);
        paint(g, SHOW, c, now);
        if (c.stars && pictures()) for (int i = 0; i < 9; i++) {
            float t = ((now + i * 137L) % 1100) / 1100f;
            int k = Math.min(SHOW.n - 1, i * Math.max(1, SHOW.n) / 9);
            if (k >= 0) star(g, SHOW.px[k] + (i * 37 % 13) - 6, SHOW.py[k] + (i * 53 % 9) - 4 + t * 9, (3 + i % 4) * (float) Math.sin(Math.PI * t), Ui.alpha(Ui.mix(colour(c, i / 9f, now), 0xFFFFFFFF, 0.35f), (int) (230 * (1 - t))));
        }
    }

    /** Both white pictures (they get their colour when they are drawn): a soft stripe and a star with four points. */
    private static boolean pictures() {
        if (star != null) return true;
        com.mojang.blaze3d.platform.NativeImage a = new com.mojang.blaze3d.platform.NativeImage(8, 64, true), b = new com.mojang.blaze3d.platform.NativeImage(32, 32, true), e = new com.mojang.blaze3d.platform.NativeImage(32, 32, true);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 8; x++) a.setPixel(x, y, (Math.round(255 * stripe(y)) << 24) | 0xFFFFFF);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            b.setPixel(x, y, (Math.round(255 * point(x, y)) << 24) | 0xFFFFFF);
            e.setPixel(x, y, (Math.round(255 * round(x, y)) << 24) | 0xFFFFFF);
        }
        line = Identifier.fromNamespaceAndPath("xletxzx", "dyn/trail_line");
        Identifier st = Identifier.fromNamespaceAndPath("xletxzx", "dyn/trail_star");
        Minecraft.getInstance().getTextureManager().register(line, new DynamicTexture(() -> "xletxzx trail", a));
        Minecraft.getInstance().getTextureManager().register(st, new DynamicTexture(() -> "xletxzx star", b));
        dot = Identifier.fromNamespaceAndPath("xletxzx", "dyn/trail_dot");
        Minecraft.getInstance().getTextureManager().register(dot, new DynamicTexture(() -> "xletxzx dot", e));
        star = st;
        return true;
    }

    /** How bright a row of the stripe is: full in the middle, soft to both edges. */
    private static float stripe(int y) { float d = Math.abs(y + 0.5f - 32) / 32f, v = 1 - d * d; return v * v * v; }

    private static float round(int x, int y) { double dx = (x + 0.5 - 16) / 16, dy = (y + 0.5 - 16) / 16; float v = (float) Math.max(0, 1 - dx * dx - dy * dy); return v * v * v; }

    private static float point(int x, int y) {
        double dx = Math.abs(x + 0.5 - 16) / 16, dy = Math.abs(y + 0.5 - 16) / 16;
        return (float) Math.min(1, Math.max(0, 1 - Math.sqrt(dx) - Math.sqrt(dy)) * 2.6 + Math.max(0, 1 - Math.hypot(dx, dy) * 2.2) * 0.45);
    }
}