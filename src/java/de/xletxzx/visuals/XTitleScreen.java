package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * The clean XLetxzX Visual´s title screen: big animated title instead of the Minecraft logo,
 * below it Singleplayer, Multiplayer, Mods and a bit lower Options and Quit (dark glass with a thin line, Minecraft's
 * own font and words, so they are right in every language - user 2026-12-30); your head left of Singleplayer opens the
 * XLetxzX menu; Discord bottom right, a dark sky with stars (StarSky). Your skin stands left, your name and a thin line below it. No copyright, no language / accessibility icons.
 * The name is fixed; its colour: the small colour button bottom left.
 */
public class XTitleScreen extends TitleScreen {
    static final String DISCORD = "https://discord.gg/kwnCPZ4YKe";
    static final Identifier ICON = Identifier.fromNamespaceAndPath("xletxzx", "icon.png");
    static final Identifier DC = Identifier.fromNamespaceAndPath("xletxzx", "discord.png");
    /** Title and button fonts, one for every GUI scale (1 - 4): drawn exactly in screen pixels, so no jagged letters. */
    private static final Style[] TITLES = new Style[5], BTNS = new Style[5], NAMES = new Style[5];
    static {
        for (int i = 1; i <= 4; i++) {
            TITLES[i] = Style.EMPTY.withFont(de.xletxzx.visuals.V.font(Identifier.fromNamespaceAndPath("xletxzx", "titlehd" + i)));
            BTNS[i] = Style.EMPTY.withFont(de.xletxzx.visuals.V.font(Identifier.fromNamespaceAndPath("xletxzx", "btnhd" + i)));
            NAMES[i] = Style.EMPTY.withFont(de.xletxzx.visuals.V.font(Identifier.fromNamespaceAndPath("xletxzx", "namehd" + i)));
        }
    }
    /** Screen pixels per GUI point. */
    static int gs() { return Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale())); }
    /** The title text - fixed, it cannot be changed. */
    static final String NAME = "XLETXZX VISUAL´S";
    private Component letter(int i) { return Component.literal(String.valueOf(NAME.charAt(i))).withStyle(TITLES[titleFont]); }
    static final String[] ANIMS = {"None", "Wave", "Rainbow", "Glow pulse", "Typewriter", "Bounce in", "Shine"};

    long opened;
    boolean prevDown = true;
    private final Map<String, Float> hov = new HashMap<>();
    long last;

    public XTitleScreen() { super(); }

    private static boolean swapFailed;

    /**
     * Safety net for TitleSwapMixin: Minecraft's own title screen is open although ours is switched on (e.g. another mod
     * opened it in its own way) - then ours is shown now.
     */
    static void ensure(Minecraft mc) {
        TitleGuard.watch(de.xletxzx.visuals.V.screen(mc));
        if (swapFailed || !TitleGuard.on()) return;
        Screen s = de.xletxzx.visuals.V.screen(mc);
        if (s == null || s.getClass() != TitleScreen.class) return;   // the start screen of another mod stays (user 2026-12-29)
        try {
            TitleGuard.opened();
            de.xletxzx.visuals.V.setScreen(mc, new XTitleScreen());
            System.out.println("[XLetxzX] title screen: " + s.getClass().getName() + " replaced");
        } catch (Throwable t) {
            swapFailed = true;   // never again and again
            System.err.println("[XLetxzX] title screen could not be shown: " + t);
        }
    }

    @Override
    protected void init() {
        long now = System.currentTimeMillis();
        prevDown = true;   // a click that is still held from the screen before does not count here
        if (V.overlay(Minecraft.getInstance()) != null) {   // the game starts: everything is there at once, nothing slides in or comes later
            opened = now - 700;
        } else if (now - last > 400) opened = now;          // only when it really opens, not when the window gets another size
        last = now;
    }

    // your skin is loaded from the internet: it is shown when it is there, not Steve first (after 3 seconds in any case)
    private static boolean skinSeen;
    private long skinAt;

    @Override
    public void tick() {}

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    static float ease(float t) { t = Math.max(0, Math.min(1, t)); return 1 - (float) Math.pow(1 - t, 3); }

    /** Smooth 0..1 hover value per element (slides in and out). */
    private float hv(String id, boolean on, float dt) {
        float v = hov.getOrDefault(id, 0f);
        v += ((on ? 1f : 0f) - v) * Math.min(1f, dt * 12f);
        hov.put(id, v);
        return v;
    }

    static Component btn(String s) { return Component.literal(Tr.t(s)).withStyle(BTNS[Math.min(4, gs())]); }

    static Config.Title cfg() {
        Config.Title t = Config.get().title;
        if (t == null) { t = new Config.Title(); Config.get().title = t; }
        if (t.ver < 5) {   // clean black / white look: white title, white buttons, no animation
            t.anim = 0; t.line = false; t.bg = 0; t.text = NAME; t.rainbow = false; t.useAccent = false;
            t.color1 = t.color2 = t.button = 0xFFFFFFFF; t.ver = 5; Config.save();
        }
        if (t.ver < 6) { t.color2 = t.color1; t.rainbow2 = t.rainbow; t.ver = 6; Config.save(); }   // each word has its own colour now
        if (t.ver < 7) {   // user 2026-12-30: stars, the title in gold and white, the skin left - once for everybody
            if (t.bg == 0) t.bg = 3;
            if (t.skin == 1) t.skin = 2;
            t.gold = true; t.ver = 7; Config.save();
        }
        return t;
    }
    static int accent() { return 0xFF000000 | (Config.get().accent & 0xFFFFFF); }
    /** Colour of the buttons (hover fill, bar, borders). */
    static int btnColor() { Config.Title t = cfg(); return t.gold ? GOLD : t.useAccent ? accent() : 0xFF000000 | t.button; }

    static final int GOLD = 0xFFFFC23C;

    private final Mouse.Poll mouse = new Mouse.Poll(0);

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        float in = ease((now - opened) / 700f);   // everything slides in when the screen opens
        Config.Title tc = cfg();

        drawBackground(g, width, height, tc, mx, my, now, dt);

        boolean d = mouse.down();
        boolean click = d && !prevDown && now - opened > 200 && V.overlay(mc) == null;   // not through the loading screen
        prevDown = d;

        // ---------------- layout: the wide title near the top, the buttons in the middle of the screen
        float ts = fitTitle();
        boolean small = height < 250;
        boolean mods = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("modmenu");
        int bw = 200, bh = small ? 18 : 20, gap = small ? 3 : 4, extra = small ? 5 : 12, rows = mods ? 4 : 3, block = rows * bh + (rows - 1) * gap + extra;
        int top = Math.max(10, (int) (height * 0.15f));
        int under = top + Math.round(26 * ts) + 8;                             // below the title
        int by = Math.max(under + (small ? 12 : 22), (height - block) / 2 + 16);
        // low window: everything moves up a little, so Quit Game stays visible
        int up = Math.max(0, by + block + 8 - height);
        top += (int) ((1 - in) * -14) - up;
        by -= up;
        int cx = width / 2, a = (int) (in * 255);
        String act = null;

        // big clean title over a bit more than half of the width, always at a size where the letters are sharp
        int ty = top + Math.round(18 * ts);
        g.pose().pushMatrix();
        g.pose().translate(cx, ty);
        g.pose().scale(ts, ts);
        drawTitle(g, tc, (mx - cx) / ts, (my - ty) / ts, now, dt, in);
        g.pose().popMatrix();

        // ---------------- buttons: Singleplayer, Multiplayer, Mods (no Realms: user 2026-12-31), a bit lower Options and Quit Game next to each other
        int bx = cx - bw / 2, y = by + (int) ((1 - in) * 30);
        if (glass(g, "menu.singleplayer", "Singleplayer", bx, y, bw, bh, a, mx, my, click, dt)) act = "Singleplayer";
        // your head left of Singleplayer, as high as the button, no box: opens the XLetxzX menu; it grows a little under the mouse
        float hs = Math.max(1, bh * gs() / 8) * 8f / gs();                     // whole screen pixels, so its squares stay even
        float hx = bx - 8 - hs, hy = y + (bh - hs) / 2f;
        boolean hh = mx >= hx - 2 && mx < hx + hs + 2 && my >= y && my < y + bh;
        float hsc = hs * (1f + 0.14f * hv("head", hh, dt));
        g.pose().pushMatrix();
        g.pose().translate(Math.round((hx + (hs - hsc) / 2f) * gs()) / (float) gs(), Math.round((hy + (hs - hsc) / 2f) * gs()) / (float) gs());
        g.pose().scale(hsc / 256f, hsc / 256f);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, de.xletxzx.visuals.ModLogo.icon(), 0, 0, 0f, 0f, 256, 256, 256, 256, 256, 256, Ui.alpha(0xFFFFFFFF, a));
        g.pose().popMatrix();
        if (hh && click) act = "Mod";
        y += bh + gap;
        if (glass(g, "menu.multiplayer", "Multiplayer", bx, y, bw, bh, a, mx, my, click, dt)) act = "Multiplayer";
        y += bh + gap;
        if (mods) {
            if (glass(g, "modmenu.title", "Mods", bx, y, bw, bh, a, mx, my, click, dt)) act = "Mods";
            Emoji.draw(g, "gem", bx + bw - 14, y + (bh - 8) / 2f, 8, Ui.alpha(0xFFFFFFFF, a));
            y += bh + gap;
        }
        y += extra;
        int half = (bw - gap) / 2;
        if (glass(g, "menu.options", "Options", bx, y, half, bh, a, mx, my, click, dt)) act = "Options";
        if (glass(g, "menu.quit", "Quit Game", bx + bw - half, y, half, bh, a, mx, my, click, dt)) act = "Quit Game";

        // ---------------- your own skin next to the buttons: it waves, walks on the spot, cheers and looks at the mouse
        if (tc.skin != 0 && !skinSeen && (Bridge.skinReady() || now - opened > 3000)) {
            skinSeen = true;
            if (V.overlay(mc) == null) skinAt = now;
        }
        if (tc.skin != 0 && skinSeen) {
            float sin = Math.min(in, ease((now - skinAt) / 600f));
            boolean right = tc.skin == 1;
            int ax = right ? cx + bw / 2 + 14 : 14, aw = (right ? width - 14 : (int) hx - 14) - ax;   // free room beside the buttons
            int ay = Math.max(8, top + Math.round(26 * ts) + 4 + up), ah = height - 44 - ay;            // below the title, above the corner buttons
            int sh = Math.min(ah - 20, Math.min(300, (int) (aw * 1.05f)));                              // 20: your name below it
            if (sh >= 70) {
                int scx = ax + aw / 2, sw = Math.min(aw, sh), sy0 = ay + Math.max(0, (ah - sh - 20) / 2) - Math.min(10, sh / 16) + (int) ((1 - sin) * 30);
                boolean over = mx >= scx - sh / 5 && mx < scx + sh / 5 && my >= sy0 && my < sy0 + sh;
                if (over && click && !colOpen) skinFrom = now - 200;   // a click: waves again
                float look = (mx - scx) / (float) width, lookY = (my - (sy0 + sh * 0.2f)) / (float) height;
                skinYaw += (look * 55f - skinYaw) * Math.min(1f, dt * 6f);
                skinPitch += (lookY - skinPitch) * Math.min(1f, dt * 6f);
                long sinceClick = now - skinFrom;
                if (skinFrom == 0) { skinFrom = now; sinceClick = 0; }
                float turn = skinYaw + (right ? -14f : 14f), hx2 = Math.max(-0.5f, Math.min(0.5f, skinPitch * 0.9f)), hy2 = Math.max(-0.7f, Math.min(0.7f, (float) Math.toRadians(-skinYaw * 0.6f)));
                // only the player's own skin, no cape and no cosmetics (user 2026-12-31)
                boolean there = Bridge.drawSkin(g, scx - sw / 2, sy0, scx + sw / 2, sy0 + sh, -4f, turn, 0.84f, sinceClick / 1000f, hx2, hy2);
                if (there) {   // the feet are at 96 % of the box; the name below them like in the picture of the user (2026-12-31), but never on the corner buttons
                    int slide = (int) ((1 - sin) * 30), room = Math.min(aw, sh), side = Math.max(110, font.width(mc.getUser().getName()) + 60) / 2;
                    boolean free = right ? scx + side < width - 110 : scx - side > 70;       // room beside the corner buttons: it may go down to the edge
                    int ny = Math.min(sy0 - slide + Math.round(sh * 0.96f) + Math.max(10, Math.round(sh * 0.06f)), height - (free ? 20 : 50));
                    nameTag(g, mc.getUser().getName(), scx, ny + slide, room, (int) (sin * 255));
                }
            }
        }

        // ---------------- Discord bottom right
        Component dc = btn("Discord");
        int dw = 8 + 16 + 6 + font.width(dc) + 9, dh = 22;
        int dx = width - dw - 12, dy = height - dh - 12;
        boolean dhov = mx >= dx && mx < dx + dw && my >= dy && my < dy + dh;
        float dv = hv("discord", dhov, dt);
        int dxx = dx - Math.round(dv * 4);
        rr(g, dxx, dy, dw, dh, 6, Ui.alpha(0xFFFFFFFF, (int) ((15 + dv * 30) * in)));
        border(g, dxx, dy, dw, dh, 6, Ui.alpha(0xFFFFFFFF, (int) (dv * 146 * in)));   // the line only comes on hover
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DC, dxx + 8, dy + 5, 0f, 0f, 16, 12, 40, 30, 40, 30);
        g.drawString(font, dc, dxx + 8 + 16 + 6, dy + 7, Ui.alpha(0xFFFFFFFF, a), false);
        if (dhov && click) act = "Discord";

        // ---------------- small colour button bottom left: change the title colour right here
        int cs = 22, cx0 = 12, cy0 = height - cs - 12;
        boolean chov = mx >= cx0 && mx < cx0 + cs && my >= cy0 && my < cy0 + cs;
        float cv = Math.max(hv("colours", chov, dt), colOpen ? 1f : 0f);
        rr(g, cx0, cy0, cs, cs, 6, Ui.alpha(0xFFFFFFFF, (int) ((20 + cv * 30) * in)));
        border(g, cx0, cy0, cs, cs, 6, Ui.alpha(0xFFFFFFFF, (int) (cv * 96 * in)));
        int[] dots = {0xFFFF4A4A, 0xFFFFC84A, 0xFF3DD5FF, 0xFFB07CFF};
        for (int i = 0; i < 4; i++) {
            int qx = cx0 + 6 + (i % 2) * 6, qy = cy0 + 6 + (i / 2) * 6;
            rr(g, qx, qy, 4, 4, 2, Ui.alpha(Ui.mix(i == 0 ? 0xFFFFFFFF : i == 3 ? 0xFF6E6E6E : 0xFFB0B0B0, dots[i], cv), (int) ((170 + cv * 85) * in)));   // grey, the colours come on hover
        }
        if (chov && !colOpen) tip(g, "Title colour & your skin", mx, my);
        if (NewMarks.isNew("title2")) NewMarks.draw(g, cx0 + cs - 4, cy0 - 4);
        if (chov && click) { colOpen = !colOpen; bgOpen = false; click = false; NewMarks.see("title2"); }

        // ---------------- background button right of it: dark, your head, or one of your own pictures
        int bx0 = cx0 + cs + 6;
        boolean bhov = mx >= bx0 && mx < bx0 + cs && my >= cy0 && my < cy0 + cs;
        float bv = Math.max(hv("bgbtn", bhov, dt), bgOpen ? 1f : 0f);
        rr(g, bx0, cy0, cs, cs, 6, Ui.alpha(0xFFFFFFFF, (int) ((20 + bv * 30) * in)));
        border(g, bx0, cy0, cs, cs, 6, Ui.alpha(0xFFFFFFFF, (int) (bv * 96 * in)));
        pictureIcon(g, bx0 + 5, cy0 + 6, Ui.alpha(Ui.mix(0xFFB0B0B0, 0xFFFFFFFF, bv), (int) ((170 + bv * 85) * in)));
        if (bhov && !bgOpen) tip(g, "Background", mx, my);
        if (NewMarks.isNew("titlebg1")) NewMarks.draw(g, bx0 + cs - 4, cy0 - 4);
        if (bhov && click) { bgOpen = !bgOpen; colOpen = false; click = false; NewMarks.see("titlebg1"); }

        if (colOpen) act = colourPanel(g, tc, cx0, cy0 - 6, mx, my, click, a, act);
        if (bgOpen) bgPanel(g, tc, cx0, cy0 - 6, mx, my, click, a);

        if (hh && !colOpen) tip(g, "XLetxzX Visual´s", mx, my);
        if (act != null) run(mc, act);
    }

    /** Colours to pick with one click; the bar below them has every other colour. */
    static final int[] QUICK = {0xFFFFFF, 0xD0D0D0, 0x9A9A9A, 0xFFC84A, 0xFF8A3D, 0xFF4A4A, 0xFF4FA3, 0xB07CFF, 0x3DD5FF, 0x3DDC84};
    private static final String[] SIDES = {"XLetxzX", "Visual´s", "Both"};
    /** Number of letters of the first word: they have colour 1, the rest colour 2. */
    private static final int FIRST = NAME.indexOf(' ');
    private boolean colOpen;
    private long skinFrom;                 // when the movement of your skin started
    private float skinYaw, skinPitch;      // it turns softly to the mouse
    private int side;   // which word gets the colour: 0 = XLetxzX, 1 = Visual´s, 2 = both

    private void setColour(Config.Title tc, int rgb) {
        tc.gold = false;
        tc.useAccent = false;
        if (side != 1) { tc.color1 = tc.button = 0xFF000000 | rgb; tc.rainbow = false; }
        if (side != 0) { tc.color2 = 0xFF000000 | rgb; tc.rainbow2 = false; }
    }

    private boolean isColour(Config.Title tc, int rgb) {
        if (tc.gold) return false;
        boolean one = !tc.rainbow && (tc.color1 & 0xFFFFFF) == rgb, two = !tc.rainbow2 && (tc.color2 & 0xFFFFFF) == rgb;
        return side == 0 ? one : side == 1 ? two : one && two;
    }

    /** Small button of the colour panel. */
    private boolean chip(GuiGraphics g, String s, int x, int y, int w, boolean on, int mx, int my, boolean click, int a) {
        boolean h = mx >= x && mx < x + w && my >= y && my < y + 18;
        rr(g, x, y, w, 18, 5, Ui.alpha(on ? 0xFFE6E6E6 : h ? 0xFF2A2A2A : 0xFF1A1A1A, a));
        Component t = btn(s);
        float sc = Math.min(1f, (w - 6) / (float) Math.max(1, font.width(t)));   // longer words in other languages stay inside
        g.pose().pushMatrix();
        g.pose().translate(sc == 1f ? x + w / 2 - font.width(t) / 2 : x + 3, y + 5 + (1 - sc) * 4);
        g.pose().scale(sc, sc);
        g.drawString(font, t, 0, 0, Ui.alpha(on ? 0xFF0C0C0C : 0xFFFFFFFF, a), false);
        g.pose().popMatrix();
        return h && click;
    }

    /** Clean panel above the colour button (bottom edge at y): which word, colours, every colour, rainbow, reset. Returns act (unchanged). */
    private String colourPanel(GuiGraphics g, Config.Title tc, int x, int y, int mx, int my, boolean click, int a, String act) {
        int sw = 30, sh = 18, gp = 5, cols = 5, pad = 10;
        int pw = cols * sw + (cols - 1) * gp + pad * 2, fw = pw - pad * 2;
        int rows = (QUICK.length + cols - 1) / cols;
        int ph = pad + 12 + 18 + 8 + rows * (sh + gp) + 3 + 12 + 8 + 18 + 10 + 12 + 18 + pad;
        int py = y - ph;
        rr(g, x, py, pw, ph, 8, Ui.alpha(0xFF0C0C0C, (int) (a * 0.94f)));
        border(g, x, py, pw, ph, 8, Ui.alpha(0xFFFFFFFF, (int) (a * 0.10f)));
        int iy = py + pad;

        // ---- which word
        g.drawString(font, btn("Title colour"), x + pad, iy, Ui.alpha(0xFFA0A0A0, a), false);
        iy += 12;
        int tw = (fw - 2 * gp) / 3;
        for (int i = 0; i < 3; i++) if (chip(g, SIDES[i], x + pad + i * (tw + gp), iy, tw, side == i, mx, my, click, a)) side = i;
        iy += 18 + 8;

        // ---- quick colours
        for (int i = 0; i < QUICK.length; i++) {
            int sx = x + pad + (i % cols) * (sw + gp), sy = iy + (i / cols) * (sh + gp);
            boolean on = isColour(tc, QUICK[i]);
            boolean h = mx >= sx && mx < sx + sw && my >= sy && my < sy + sh;
            if (on || h) rr(g, sx - 2, sy - 2, sw + 4, sh + 4, 6, Ui.alpha(0xFFFFFFFF, (int) (a * (on ? 0.9f : 0.35f))));
            rr(g, sx, sy, sw, sh, 5, Ui.alpha(0xFF000000 | QUICK[i], a));
            if (h && click) { setColour(tc, QUICK[i]); Config.save(); }
        }
        iy += rows * (sh + gp) + 3;

        // ---- every other colour: click or pull along the bar
        for (int i = 0; i < fw; i++) g.fill(x + pad + i, iy, x + pad + i + 1, iy + 12, Ui.alpha(Ui.hsv(i / (float) fw, 0.62f, 1f), a));
        boolean bar = mx >= x + pad && mx < x + pad + fw && my >= iy - 1 && my < iy + 13;
        if (click && bar) barDrag = true;
        if (!prevDown && barDrag) { barDrag = false; Config.save(); }          // let go: saved
        if (barDrag) {
            int m = Math.max(0, Math.min(fw - 1, mx - x - pad));
            setColour(tc, Ui.hsv(m / (float) fw, 0.62f, 1f) & 0xFFFFFF);
            rr(g, x + pad + m - 2, iy - 2, 4, 16, 2, Ui.alpha(0xFFFFFFFF, a));
        }
        iy += 12 + 8;

        // ---- rainbow of the chosen word / the whole title in moving gold and white
        int bw2 = (fw - gp) / 2;
        boolean rb = !tc.gold && (side == 0 ? tc.rainbow : side == 1 ? tc.rainbow2 : tc.rainbow && tc.rainbow2);
        if (chip(g, "Rainbow", x + pad, iy, bw2, rb, mx, my, click, a)) {
            tc.gold = false;
            if (side != 1) tc.rainbow = !rb;
            if (side != 0) tc.rainbow2 = !rb;
            Config.save();
        }
        if (chip(g, "Gold", x + pad + bw2 + gp, iy, bw2, tc.gold, mx, my, click, a)) { tc.gold = true; Config.save(); }
        iy += 18 + 10;

        // ---- your skin beside the buttons
        g.drawString(font, btn("Your skin"), x + pad, iy, Ui.alpha(0xFFA0A0A0, a), false);
        iy += 12;
        String[] where = {"Off", "Left", "Right"};
        int[] val = {0, 2, 1};
        for (int i = 0; i < 3; i++) if (chip(g, where[i], x + pad + i * (tw + gp), iy, tw, tc.skin == val[i], mx, my, click, a)) { tc.skin = val[i]; Config.save(); }
        // a click anywhere else closes the panel
        if (click && !(mx >= x && mx < x + pw && my >= py && my < py + ph)) colOpen = false;
        return act;
    }
    private boolean barDrag;
    @Override
    //#if MC >= 1.21.9
    public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if ((colOpen || bgOpen) && e.key() == GLFW.GLFW_KEY_ESCAPE) { colOpen = false; bgOpen = false; return true; }
        return super.keyPressed(e);
    }
    //#else
    //$$ public boolean keyPressed(int key, int scan, int mods) {
    //$$     if ((colOpen || bgOpen) && key == GLFW.GLFW_KEY_ESCAPE) { colOpen = false; bgOpen = false; return true; }
    //$$     return super.keyPressed(key, scan, mods);
    //$$ }
    //#endif

    /**
     * Black and white background made from the mod itself: your head very big and very dark, it follows the mouse a
     * little, a few small squares float up, darker towards the edges. Nothing of the Minecraft world is drawn.
     */
    public static void background(GuiGraphics g, int w, int h, int mx, int my, long now) {
        g.fill(0, 0, w, h, 0xFF0A0A0A);
        int size = Math.max(w, h) + 24;
        float px = (mx / (float) Math.max(1, w) - 0.5f) * -14f, py = (my / (float) Math.max(1, h) - 0.5f) * -14f;
        g.pose().pushMatrix();
        g.pose().translate((w - size) / 2f + px, (h - size) / 2f + py);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, de.xletxzx.visuals.ModLogo.icon(), 0, 0, 0f, 0f, size, size, 256, 256, 256, 256, 0x1AFFFFFF);
        g.pose().popMatrix();
        g.fillGradient(0, 0, w, h / 2, 0xB0000000, 0x00000000);
        g.fillGradient(0, h / 2, w, h, 0x00000000, 0xC8000000);
        for (int i = 0; i < 28; i++) {
            int sz = 1 + i % 3;
            double speed = 5 + (i * 37 % 11);                                                     // points per second
            double yy = h + 6 - (now / 1000.0 * speed + i * 97) % (h + 12);
            double xx = (i * 173 % 1000) / 1000.0 * w + Math.sin(now / 2600.0 + i * 1.7) * 7;
            if (Math.abs(xx - w / 2.0) < 120) continue;                                           // never behind the buttons
            g.pose().pushMatrix();
            g.pose().translate((float) xx, (float) yy);
            g.fill(0, 0, sz, sz, ((14 + i * 29 % 34) << 24) | 0xFFFFFF);
            g.pose().popMatrix();
        }
    }

    // ---------------------------------------------------------------- background of the title screen (button bottom left)
    private boolean bgOpen;
    private java.util.List<String> bgList = java.util.List.of();
    private long bgListAt;

    /** The chosen background: clean dark, your head with floating squares, or your own picture (darkened, so the buttons stay easy to read). */
    private static void drawBackground(GuiGraphics g, int width, int height, Config.Title tc, int mx, int my, long now, float dt) {
        if (tc.bg == 3 && stars(g, width, height, mx, my, now, dt)) return;
        if (tc.bg == 1) { background(g, width, height, mx, my, now); return; }
        if (tc.bg == 2 && de.xletxzx.visuals.menu.BgImages.draw(g, tc.bgImage, 0, 0, width, height)) {
            g.fill(0, 0, width, height, 0x8C000000);
            g.fillGradient(0, height / 2, width, height, 0x00000000, 0xB4000000);   // darker at the bottom, where the buttons are
            return;
        }
        cleanBackground(g, width, height);
    }

    private static long menuLast;
    private static boolean menuBroken;

    /** Our background was drawn right now: no blur and no dark layer over it. */
    public static boolean menuJustDrawn() { return System.currentTimeMillis() - menuLast < 50; }

    /** The same background for Options, Mods and the other menus outside of a world (MenuSkyMixin). false: Minecraft draws its own one. */
    public static boolean menuBackground(GuiGraphics g) {
        if (menuBroken || !TitleGuard.on()) return false;
        try {
            Minecraft mc = Minecraft.getInstance();
            int w = g.guiWidth(), h = g.guiHeight();
            //#if MC >= 26.1
            //$$ int mx = (int) mc.mouseHandler.getScaledXPos(mc.getWindow()), my = (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
            //#else
            int mx = (int) (mc.mouseHandler.xpos() * w / Math.max(1, mc.getWindow().getScreenWidth())), my = (int) (mc.mouseHandler.ypos() * h / Math.max(1, mc.getWindow().getScreenHeight()));
            //#endif
            long now = System.currentTimeMillis();
            float dt = Math.min(0.1f, (now - menuLast) / 1000f);
            menuLast = now;
            drawBackground(g, w, h, cfg(), mx, my, now, dt);
            return true;
        } catch (Throwable t) {
            menuBroken = true;
            System.err.println("[XLetxzX] background of the menus: " + t);
            return false;
        }
    }

    // everything that stands still is one picture as big as the window; a new one only when the window has another size
    private static Identifier sky;
    private static int skyW, skyH, seenW, seenH;
    private static long seenAt, skySince;
    private static volatile boolean skyBroken, skyBusy;
    private static volatile com.mojang.blaze3d.platform.NativeImage skyMade;
    private static float moveX, moveY;

    /** Makes the picture when there is none yet or the window has another size - in the background, so nothing stands still meanwhile. */
    private static void sky(int width, int height, long now) {
        com.mojang.blaze3d.platform.NativeImage img = skyMade;
        if (img != null) {
            skyMade = null;
            Identifier id = Identifier.fromNamespaceAndPath("xletxzx", "dyn/title_sky");
            int iw = img.getWidth(), ih = img.getHeight();
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "xletxzx sky", img));
            sky = id; skyW = iw; skyH = ih;
            if (skySince == 0) skySince = now;
            skyBusy = false;
        }
        int s = gs(), e = StarSky.EDGE, w = (width + 2 * e) * s, h = (height + 2 * e) * s;
        if (w != seenW || h != seenH) { seenW = w; seenH = h; seenAt = now; }
        if (skyBusy || skyBroken || width < 1 || height < 1 || sky != null && (w == skyW && h == skyH || now - seenAt <= 300)) return;   // not again and again while the window is pulled
        skyBusy = true;
        Thread t = new Thread(() -> {
            try {
                int[] px = StarSky.bake(w, h, s);
                com.mojang.blaze3d.platform.NativeImage made = new com.mojang.blaze3d.platform.NativeImage(w, h, false);
                for (int y = 0, k = 0; y < h; y++) for (int x = 0; x < w; x++) made.setPixel(x, y, px[k++]);
                skyMade = made;
            } catch (Throwable x) {
                skyBroken = true;   // the plain dark one is shown
                System.err.println("[XLetxzX] stars: " + x);
            }
        }, "XLetxzX sky");
        t.setDaemon(true);
        t.start();
    }

    /** Is this sky the chosen background? Then the loading screen of Minecraft has it too. */
    public static boolean skyOn() {
        try {
            if (!TitleGuard.on()) return false;
            Config.Title t = cfg();
            return t.bg == 3 && !skyBroken || t.bg == 2 && !pictureBroken && t.bgImage != null && !t.bgImage.isEmpty();
        } catch (Throwable t) { return false; }
    }

    /** The sky on the loading screen: the same picture at the same place as on the start screen, so nothing jumps in between. a = 0..1. */
    public static void loadingSky(GuiGraphics g, float a) {
        long now = System.currentTimeMillis();
        if (cfg().bg == 2) { loadingPicture(g, a, now); return; }        try {
            sky(g.guiWidth(), g.guiHeight(), now);
            drawSky(g, g.guiWidth(), g.guiHeight(), now, a);
        } catch (Throwable t) {
            skyBroken = true;
            System.err.println("[XLetxzX] stars on the loading screen: " + t);
        }
    }

    private static boolean pictureBroken;
    private static long pictureSince;

    /** Your own picture on the loading screen, as dark as on the title screen; it is read next to the loading and comes softly. */
    private static void loadingPicture(GuiGraphics g, float a, long now) {
        int w = g.guiWidth(), h = g.guiHeight();
        try {
            String name = cfg().bgImage;
            boolean there = de.xletxzx.visuals.menu.BgImages.ready(name);
            if (there && pictureSince == 0) pictureSince = now;
            float in = there ? ease((now - pictureSince) / 600f) : 0;
            if (in < 1) g.fill(0, 0, w, h, Ui.alpha(0xFF08080C, (int) (a * 255)));
            if (!there) return;
            de.xletxzx.visuals.menu.BgImages.drawTinted(g, name, w, h, Ui.alpha(0xFF737373, (int) (a * in * 255)));   // 0x73 = what the dark layer (0x8C) leaves
            g.fillGradient(0, h / 2, w, h, 0x00000000, Ui.alpha(0xFF000000, (int) (a * in * 0xB4)));
        } catch (Throwable t) {
            pictureBroken = true;
            System.err.println("[XLetxzX] picture on the loading screen: " + t);
        }
    }

    private static void drawSky(GuiGraphics g, int width, int height, long now, float a) {
        float in = sky == null ? 0 : ease((now - skySince) / 600f);   // comes softly the first time
        if (in < 1) g.fill(0, 0, width, height, Ui.alpha(0xFF08080C, (int) (a * 255)));
        if (sky == null) return;
        int s = gs(), e = StarSky.EDGE, w = (width + 2 * e) * s, h = (height + 2 * e) * s;
        g.pose().pushMatrix();
        g.pose().scale(1f / s, 1f / s);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, sky, Math.round((moveX * 4 - e) * s), Math.round((moveY * 4 - e) * s), 0f, 0f, w, h, skyW, skyH, skyW, skyH, Ui.alpha(0xFFFFFFFF, (int) (a * in * 255)));
        g.pose().popMatrix();
        StarSky.live((star, x, y, size, c) -> { if (star) MouseTrail.star(g, x, y, size, c); else MouseTrail.dot(g, x, y, size, c); }, width, height, moveX * 8, moveY * 8, now, a * in);
    }

    /**
     * The same sky as the background of the menu, w x h from 0,0 on. It uses the picture of the start screen (made once), cut out
     * pixel by pixel so the stars stay sharp. tile = small picture in the list: the corner with the X of stars.
     */
    public static void menuSky(GuiGraphics g, int w, int h, float a, boolean tile) {
        long now = System.currentTimeMillis();
        float in = 0;
        if (!skyBroken) try {
            sky(g.guiWidth(), g.guiHeight(), now);
            in = sky == null ? 0 : ease((now - skySince) / 600f);
        } catch (Throwable t) { skyBroken = true; System.err.println("[XLetxzX] stars in the menu: " + t); }
        if (in < 1) g.fill(0, 0, w, h, Ui.alpha(0xFF08080C, (int) (a * 255)));
        if (sky == null || skyBroken) return;
        float px = g.pose().m00() * gs();                                                       // real pixels of one point here
        int edge = StarSky.EDGE * gs(), pw = skyW - 2 * edge, ph = skyH - 2 * edge;
        float k = Math.min(1f, Math.min(pw / (w * px), ph / (h * px)));                          // never more than the picture has
        int rw = Math.max(1, Math.round(w * px * k)), rh = Math.max(1, Math.round(h * px * k));
        int u = tile ? edge : (skyW - rw) / 2, v = tile ? edge : (skyH - rh) / 2;
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, sky, 0, 0, (float) u, (float) v, w, h, rw, rh, skyW, skyH, Ui.alpha(0xFFFFFFFF, (int) (a * in * 255)));
        StarSky.live((star, x, y, size, c) -> {
            float r = size / 2;
            if (x < r || y < r || x > w - r || y > h - r) return;                                 // nothing hangs over the edge of the menu
            if (star) MouseTrail.star(g, x, y, size, c); else MouseTrail.dot(g, x, y, size, c);
        }, w, h, 0, 0, now, a * in);
    }

    private static boolean stars(GuiGraphics g, int width, int height, int mx, int my, long now, float dt) {
        if (skyBroken) return false;
        try {
            sky(width, height, now);
            if (V.overlay(Minecraft.getInstance()) == null) {   // it follows the mouse a little, but stands still until the loading screen is gone
                float tx = (mx / (float) Math.max(1, width) - 0.5f) * -2f, ty = (my / (float) Math.max(1, height) - 0.5f) * -2f;
                moveX += (Math.max(-1, Math.min(1, tx)) - moveX) * Math.min(1f, dt * 4f);
                moveY += (Math.max(-1, Math.min(1, ty)) - moveY) * Math.min(1f, dt * 4f);
            }
            drawSky(g, width, height, now, 1f);
            return true;
        } catch (Throwable t) {
            skyBroken = true;   // the plain dark one is shown
            System.err.println("[XLetxzX] stars: " + t);
            return false;
        }
    }

    /** Your name below your skin: Minecraft's own letters, white with a shadow, no line (picture of the user, 2026-12-31). y = its top. */
    private void nameTag(GuiGraphics g, String name, int cx, int y, int room, int a) {
        int s = gs(), w = font.width(name);
        float sc = Math.min(1f, room / (float) Math.max(1, w));   // a long name in a small window
        g.pose().pushMatrix();
        g.pose().translate(Math.round((cx - w * sc / 2f) * s) / (float) s, y);
        g.pose().scale(sc, sc);
        g.drawString(font, name, 0, 0, Ui.alpha(0xFFFFFFFF, a), true);
        g.pose().popMatrix();
    }
    /** Small picture icon (frame, sun, hill) for the background button, 12 x 10. */
    private static void pictureIcon(GuiGraphics g, int x, int y, int c) {
        g.fill(x, y, x + 12, y + 1, c); g.fill(x, y + 9, x + 12, y + 10, c);
        g.fill(x, y, x + 1, y + 10, c); g.fill(x + 11, y, x + 12, y + 10, c);
        g.fill(x + 7, y + 2, x + 9, y + 4, c);                                   // sun
        for (int i = 0; i < 4; i++) g.fill(x + 2 + i, y + 8 - i, x + 9 - i, y + 9 - i, c);   // hill
    }

    /** Clean panel above the corner buttons (bottom edge at y): Dark / Head and your own pictures. */
    private void bgPanel(GuiGraphics g, Config.Title tc, int x, int y, int mx, int my, boolean click, int a) {
        long now = System.currentTimeMillis();
        if (now - bgListAt > 2000) { bgListAt = now; bgList = de.xletxzx.visuals.menu.BgImages.list(); }
        int pad = 10, gp = 5, fw = 170, pw = fw + pad * 2;
        int cols = 3, tw = (fw - (cols - 1) * gp) / cols, th = 34;
        int shown = Math.min(bgList.size(), 8), cells = shown + 1, rows = (cells + cols - 1) / cols;
        int ph = pad + 12 + 18 + 10 + 12 + rows * (th + gp) - gp + 8 + 18 + pad;
        int py = y - ph;
        rr(g, x, py, pw, ph, 8, Ui.alpha(0xFF0C0C0C, (int) (a * 0.94f)));
        border(g, x, py, pw, ph, 8, Ui.alpha(0xFFFFFFFF, (int) (a * 0.10f)));
        int iy = py + pad;

        g.drawString(font, btn("Background"), x + pad, iy, Ui.alpha(0xFFA0A0A0, a), false);
        iy += 12;
        int hw = (fw - 2 * gp) / 3;
        if (chip(g, "Stars", x + pad, iy, hw, tc.bg == 3, mx, my, click, a)) { tc.bg = 3; Config.save(); }
        if (chip(g, "Dark", x + pad + hw + gp, iy, hw, tc.bg == 0, mx, my, click, a)) { tc.bg = 0; Config.save(); }
        if (chip(g, "Head", x + pad + 2 * (hw + gp), iy, hw, tc.bg == 1, mx, my, click, a)) { tc.bg = 1; Config.save(); }
        iy += 18 + 10;

        g.drawString(font, btn("Your pictures"), x + pad, iy, Ui.alpha(0xFFA0A0A0, a), false);
        iy += 12;
        for (int i = 0; i < cells; i++) {
            int sx = x + pad + (i % cols) * (tw + gp), sy = iy + (i / cols) * (th + gp);
            boolean h = mx >= sx && mx < sx + tw && my >= sy && my < sy + th;
            if (i < shown) {
                String name = bgList.get(i);
                boolean on = tc.bg == 2 && name.equals(tc.bgImage);
                if (on || h) rr(g, sx - 2, sy - 2, tw + 4, th + 4, 6, Ui.alpha(0xFFFFFFFF, (int) (a * (on ? 0.9f : 0.35f))));
                if (!de.xletxzx.visuals.menu.BgImages.draw(g, name, sx, sy, tw, th)) rr(g, sx, sy, tw, th, 5, Ui.alpha(0xFF1A1A1A, a));
                if (h && click) { tc.bg = 2; tc.bgImage = name; Config.save(); }
            } else {   // add a picture from your PC
                rr(g, sx, sy, tw, th, 5, Ui.alpha(h ? 0xFF2A2A2A : 0xFF1A1A1A, a));
                Component p = btn("+ Add");
                g.drawString(font, p, sx + tw / 2 - font.width(p) / 2, sy + th / 2 - 4, Ui.alpha(0xFFFFFFFF, a), false);
                if (h && click) de.xletxzx.visuals.menu.BgImages.pick(files -> {
                    String last = null;
                    for (java.nio.file.Path f : files) { String s = de.xletxzx.visuals.menu.BgImages.importFile(f); if (s != null) last = s; }
                    if (last != null) { Config.Title t = cfg(); t.bg = 2; t.bgImage = last; Config.save(); bgListAt = 0; }
                });
            }
        }
        iy += rows * (th + gp) - gp + 8;
        if (chip(g, "Open folder", x + pad, iy, fw, false, mx, my, click, a)) {
            try { java.nio.file.Files.createDirectories(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("XLetxzX Backgrounds")); V.openPath(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("XLetxzX Backgrounds")); } catch (Throwable ignored) {}
        }
        // a click anywhere else closes the panel
        if (click && !(mx >= x && mx < x + pw && my >= py && my < py + ph)) bgOpen = false;
    }

    /** Title screen: one plain, very dark colour. No light, no head, no squares, nothing moves. */
    static void cleanBackground(GuiGraphics g, int w, int h) { g.fill(0, 0, w, h, 0xFF080808); }

    /** Extra space between the title letters (wide, clean look). */
    private static final int SPACING = 7;

    /** Set by fitTitle: which title font is used, and the space between the letters. */
    private int titleFont = 1, letterGap = SPACING;

    /**
     * Makes the title a bit more than half as wide as the window (56 %): one font size bigger when there is room, the rest is
     * letter spacing. Returns the scale for drawing it; font and scale fit together, so every letter stays sharp.
     */
    private float fitTitle() {
        int px = gs();
        float want = width * 0.56f;
        for (int big = 1; big >= 0; big--) {
            titleFont = Math.min(4, px + big);
            float sc = px >= 4 ? 1f : titleFont / (float) px;
            letterGap = 0;
            int letters = titleWidth();
            letterGap = 100;
            float perGap = (titleWidth() - letters) / 100f;                    // how much wider the title gets per point of spacing
            letterGap = Math.min(40, (int) ((want / sc - letters) / perGap));
            if (letterGap >= 6) return sc;
        }
        letterGap = 5;                                                         // narrow window: shrink it
        return Math.min(px >= 4 ? 1f : titleFont / (float) px, want / Math.max(1, titleWidth()));
    }

    /** Space after letter i: the ´ and the gap between the words are different, so everything looks even. */
    private int space(int i) {
        if (i >= NAME.length() - 1) return 0;
        char a = NAME.charAt(i), b = NAME.charAt(i + 1);
        return a == '´' || b == '´' ? Math.max(2, letterGap / 2 - 3) : a == ' ' || b == ' ' ? letterGap * 5 / 4 : letterGap;
    }

    private int titleWidth() {
        int w = 0;
        for (int i = 0; i < NAME.length(); i++) w += font.width(letter(i)) + space(i);
        return w;
    }

    /** Per letter: how far it is slid up by the mouse (0..1). */
    private final float[] lift = new float[NAME.length()];

    /**
     * The clean title: wide letter spacing, one colour, no shadow.
     * Move the mouse over it and the letters near the mouse slide up smoothly (always on - keep it).
     * Drawn around (0, 0) = top centre; mx / my are in the same (scaled) space.
     */
    private void drawTitle(GuiGraphics g, Config.Title tc, float mx, float my, long now, float dt, float in) {
        int alpha = (int) (in * 255);
        int tw = titleWidth();
        boolean over = mx >= -tw / 2f - 12 && mx <= tw / 2f + 12 && my >= -28 && my <= 18;
        int x = -tw / 2;
        for (int i = 0; i < NAME.length(); i++) {
            Component c = letter(i);
            int cw = font.width(c);
            float target = over ? Math.max(0f, 1f - Math.abs(mx - (x + cw / 2f)) / (32f + 2f * letterGap)) : 0f;
            lift[i] += (target - lift[i]) * Math.min(1f, dt * 10f);
            boolean one = i < FIRST;   // XLetxzX, then Visual´s
            int col = (one ? tc.rainbow : tc.rainbow2) ? Ui.hsv((float) (((now - opened) / 1000.0 * 0.06 + i * 0.03) % 1.0), 0.45f, 1f) : 0xFF000000 | (one ? tc.color1 : tc.color2);
            float shine = 0;
            if (tc.gold) {   // gold and white flow through the letters, now and then a light runs over them
                double t = (now - opened) / 1000.0;
                float f = (float) (0.5 + 0.5 * Math.sin(t * 1.5 - i * 0.42));
                shine = Math.max(0f, 1f - Math.abs(i - (float) ((t % 4.5) / 1.5 * (NAME.length() + 5) - 3)) / 2.4f);
                col = Ui.mix(Ui.mix(GOLD, 0xFFFFFFFF, f * f * (3 - 2 * f)), 0xFFFFFFFF, shine);
            }
            // slides in single screen pixels: smooth while it moves, sharp when it stands still
            int px = Math.max(gs(), titleFont);
            g.pose().pushMatrix();
            g.pose().translate(0f, Math.round(-lift[i] * 7f * px) / (float) px);
            g.drawString(font, c, x, 0, Ui.alpha(col, alpha), false);
            if (shine > 0.05f && NAME.charAt(i) != ' ') MouseTrail.star(g, x + cw - 2, -15, 15 * shine, Ui.alpha(0xFFFFF3D0, (int) (alpha * shine)));
            g.pose().popMatrix();
            x += cw + space(i);
        }
    }

    /**
     * One button: light glass, a thin line only under the mouse, a fill that slides in from the left, the text slides a little.
     * main = the important one: filled with the title colour. True when clicked.
     */
    boolean button(GuiGraphics g, String label, String id, int x, int y, int bw, int bh, int a, int mx, int my, boolean click, float dt, boolean open, boolean main) {
        if (a < 8) return false;
        boolean h = mx >= x && mx < x + bw && my >= y && my < y + bh;
        float v = Math.max(hv(id, h, dt), open ? 0.55f : 0f);
        int bc = btnColor(), text;
        int fw = Math.round(v * bw);
        if (main) {
            rr(g, x, y, bw, bh, 6, Ui.alpha(bc, (int) (a * 0.86f)));
            rr(g, x, y, bw, bh, 6, Ui.alpha(0xFFFFFFFF, (int) (a * 0.55f * v)));   // gets lighter as a whole: no edge in the middle of the button
            int lum = (((bc >> 16) & 255) * 3 + ((bc >> 8) & 255) * 6 + (bc & 255)) / 10;
            text = lum > 120 || v > 0.5f ? 0xFF0C0C0C : 0xFFFFFFFF;
        } else {
            rr(g, x, y, bw, bh, 6, Ui.alpha(0xFFFFFFFF, (int) (a * 0.06f)));
            if (fw > 1) rr(g, x, y, fw, bh, 6, Ui.alpha(bc, (int) (a * 0.16f * v)));
            border(g, x, y, bw, bh, 6, Ui.alpha(Ui.mix(0xFFFFFFFF, bc, v), (int) (a * v * 0.63f)));
            text = Ui.mix(0xFFDCDCDC, 0xFFFFFFFF, v);
        }
        Component t = btn(label);
        int tx = x + bw / 2 - font.width(t) / 2 + Math.round(v * 5);
        g.drawString(font, t, tx, y + (bh - 8) / 2, Ui.alpha(text, a), false);
        return h && click;
    }

    /**
     * Button of the start screen: dark glass, a thin warm line around it, white Minecraft letters with a shadow. Under the mouse
     * the line gets the colour of the buttons and the text slides a little. key = Minecraft's own word (right in every language).
     */
    private boolean glass(GuiGraphics g, String key, String id, int x, int y, int bw, int bh, int a, int mx, int my, boolean click, float dt) {
        if (a < 8) return false;
        boolean h = mx >= x && mx < x + bw && my >= y && my < y + bh;
        float v = hv(id, h, dt);
        rr(g, x, y, bw, bh, 5, Ui.alpha(Ui.mix(0xFF1A1511, 0xFF3A3028, v), (int) (a * 0.82f)));
        border(g, x, y, bw, bh, 5, Ui.alpha(Ui.mix(0xFF4C4238, btnColor(), v * 0.85f), a));
        Component t = Component.translatable(key);
        int tw = font.width(t), room = bw - 12 - (id.equals("Mods") ? 24 : 0);
        float sc = Math.min(1f, room / (float) Math.max(1, tw));   // a very long word is made smaller
        g.pose().pushMatrix();
        g.pose().translate(x + bw / 2f - tw * sc / 2f + Math.round(v * 4), y + (bh - 8 * sc) / 2f);
        g.pose().scale(sc, sc);
        g.drawString(font, t, 0, 0, Ui.alpha(Ui.mix(0xFFE4E0DC, 0xFFFFFFFF, v), a), true);
        g.pose().popMatrix();
        return h && click;
    }

    /** Big text in the title font with wide letters, centred at cx. */
    void bigText(GuiGraphics g, String s, int cx, int y, int color) {
        Style st = TITLES[Math.min(4, gs())];
        int w = -SPACING;
        for (int i = 0; i < s.length(); i++) w += font.width(Component.literal(s.substring(i, i + 1)).withStyle(st)) + SPACING;
        float sc = Math.min(1f, width * 0.9f / Math.max(1, w));
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(sc, sc);
        int x = -w / 2;
        for (int i = 0; i < s.length(); i++) {
            Component c = Component.literal(s.substring(i, i + 1)).withStyle(st);
            g.drawString(font, c, x, 0, color, false);
            x += font.width(c) + SPACING;
        }
        g.pose().popMatrix();
    }

    private void run(Minecraft mc, String act) {
        try {
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
        } catch (Throwable ignored) {}
        switch (act) {
            case "Singleplayer": de.xletxzx.visuals.V.setScreen(mc, new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(this)); break;
            case "Multiplayer":
                de.xletxzx.visuals.V.setScreen(mc, mc.options.skipMultiplayerWarning ? new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(this)
                    : new net.minecraft.client.gui.screens.multiplayer.SafetyScreen(this));
                break;
            case "Options": de.xletxzx.visuals.V.setScreen(mc, de.xletxzx.visuals.V.optionsScreen(this, mc)); break;
            case "Quit Game": mc.stop(); break;
            case "Mods": openByName("com.terraformersmc.modmenu.gui.ModsScreen", this); break;
            case "Mod": openModMenu(this); break;
            case "Discord": try { V.openUri(DISCORD); } catch (Throwable ignored) {} break;
            default: break;
        }
    }

    /** Opens the XLetxzX Visual´s menu (it goes back to parent when closed). */
    static void openModMenu(Screen parent) { openByName("de.xletxzx.visuals.menu.MenuScreen", parent); }

    private static void openByName(String cls, Screen parent) {
        try {
            for (var c : Class.forName(cls).getConstructors()) {
                if (c.getParameterCount() == 1) { de.xletxzx.visuals.V.setScreen(Minecraft.getInstance(), (Screen) c.newInstance(parent)); return; }
            }
        } catch (Throwable t) { System.err.println("[XLetxzX] could not open " + cls + ": " + t); }
    }

    // ---------------- small drawing helpers
    /** Rounded box, drawn in real screen pixels with soft corner edges (no stairs). */
    static void rr(GuiGraphics g, int x, int y, int w, int h, int r, int col) { round(g, x, y, w, h, r, col, false); }

    /** Thin rounded outline (one screen pixel up to GUI scale 3), same corners as rr. */
    static void border(GuiGraphics g, int x, int y, int w, int h, int r, int col) { round(g, x, y, w, h, r, col, true); }

    /** radius * 1000 + line width (0 = filled) -> white picture of the whole circle, radius * 2 pixels wide */
    private static final java.util.Map<Integer, Identifier> CORNERS = new java.util.HashMap<>();
    private static boolean cornersBroken;

    private static Identifier corners(int R, int T) {
        Identifier id = CORNERS.get(R * 1000 + T);
        if (id != null || cornersBroken || R > 200) return id;
        try {
            int D = 2 * R, in = R - T;
            com.mojang.blaze3d.platform.NativeImage img = new com.mojang.blaze3d.platform.NativeImage(D, D, true);
            for (int i = 0; i < R; i++) {
                double dy = R - i - 0.5, ex = R - Math.sqrt(Math.max(0, (double) R * R - dy * dy));
                int full = (int) Math.ceil(ex);
                int to = T == 0 || dy >= in ? R : Math.max(full + 1, (int) Math.round(R - Math.sqrt((double) in * in - dy * dy)));
                for (int k = 0; k < R; k++) {
                    int a = k >= full && k < to ? 255 : k == full - 1 ? (int) (255 * (full - ex)) : 0, px = (a << 24) | 0xFFFFFF;
                    img.setPixel(k, i, px); img.setPixel(D - 1 - k, i, px);
                    img.setPixel(k, D - 1 - i, px); img.setPixel(D - 1 - k, D - 1 - i, px);
                }
            }
            id = Identifier.fromNamespaceAndPath("xletxzx", "dyn/round_" + R + "_" + T);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "xletxzx round", img));
            CORNERS.put(R * 1000 + T, id);
            return id;
        } catch (Throwable t) {
            cornersBroken = true;   // drawn line by line as before
            System.err.println("[XLetxzX] round corners without pictures: " + t);
            return null;
        }
    }

    /** Rounded card that goes softly from one colour (top) to another one (bottom). Both colours without transparency. */
    public static void roundGrad(GuiGraphics g, int x, int y, int w, int h, int r, int top, int bottom) {
        if (w <= 0 || h <= 2 * r) { round(g, x, y, w, h, r, top, false); return; }
        round(g, x, y, w, 2 * r, r, top, false);
        round(g, x, y + h - 2 * r, w, 2 * r, r, bottom, false);
        float s = gs() * V.menuZoom;   // the same real pixels as round(), so the edges fit
        int x0 = Math.round(x * s), y0 = Math.round(y * s), x1 = Math.round((x + w) * s), y1 = Math.round((y + h) * s), R = Math.round(r * s);
        g.pose().pushMatrix();
        g.pose().scale(1f / s, 1f / s);
        g.fillGradient(x0, y0 + R, x1, y1 - R, top, bottom);
        g.pose().popMatrix();
    }

    public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int col, boolean ring) {
        if (w <= 0 || h <= 0 || (col >>> 24) == 0) return;
        float s = gs() * V.menuZoom;   // real screen pixels, also when the menu is drawn smaller
        int x0 = Math.round(x * s), y0 = Math.round(y * s), x1 = Math.round((x + w) * s), y1 = Math.round((y + h) * s);
        int R = Math.min(Math.round(r * s), Math.min(x1 - x0, y1 - y0) / 2), T = Math.max(1, (int) (s / 2)), in = R - T;
        g.pose().pushMatrix();
        g.pose().scale(1f / s, 1f / s);
        Identifier pic = R <= 0 ? null : corners(R, ring ? T : 0);
        if (pic != null) {   // FPS: 4 corners + 3 or 4 boxes instead of one line for every row of pixels
            int D = 2 * R;
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pic, x0, y0, 0f, 0f, R, R, R, R, D, D, col);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pic, x1 - R, y0, (float) R, 0f, R, R, R, R, D, D, col);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pic, x0, y1 - R, 0f, (float) R, R, R, R, R, D, D, col);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pic, x1 - R, y1 - R, (float) R, (float) R, R, R, R, R, D, D, col);
            int edge = ring ? Math.min(T, R) : R;
            if (x1 - x0 > D) {
                g.fill(x0 + R, y0, x1 - R, y0 + edge, col);
                g.fill(x0 + R, y1 - edge, x1 - R, y1, col);
            }
            if (y1 - y0 > D) {
                if (!ring) g.fill(x0, y0 + R, x1, y1 - R, col);
                else {
                    g.fill(x0, y0 + R, x0 + T, y1 - R, col);
                    g.fill(x1 - T, y0 + R, x1, y1 - R, col);
                }
            }
            g.pose().popMatrix();
            return;
        }
        for (int i = 0; i < R; i++) {
            double dy = R - i - 0.5, ex = R - Math.sqrt(Math.max(0, (double) R * R - dy * dy));
            int full = (int) Math.ceil(ex);
            int soft = Ui.alpha(col, (int) ((col >>> 24) * (full - ex)));
            // ring: how far the line reaches inwards in this row (-1 = the whole row belongs to it)
            int to = !ring || dy >= in ? -1 : Math.max(full + 1, (int) Math.round(R - Math.sqrt((double) in * in - dy * dy)));
            for (int k = 0; k < 2; k++) {
                int ry = k == 0 ? y0 + i : y1 - 1 - i;
                if (to < 0) g.fill(x0 + full, ry, x1 - full, ry + 1, col);
                else {
                    g.fill(x0 + full, ry, x0 + to, ry + 1, col);
                    g.fill(x1 - to, ry, x1 - full, ry + 1, col);
                }
                if (full > 0 && (soft >>> 24) > 0) {
                    g.fill(x0 + full - 1, ry, x0 + full, ry + 1, soft);
                    g.fill(x1 - full, ry, x1 - full + 1, ry + 1, soft);
                }
            }
        }
        if (!ring) g.fill(x0, y0 + R, x1, y1 - R, col);
        else {
            g.fill(x0, y0 + R, x0 + T, y1 - R, col);
            g.fill(x1 - T, y0 + R, x1, y1 - R, col);
        }
        g.pose().popMatrix();
    }
    private void tip(GuiGraphics g, String s, int mx, int my) {
        Component t = btn(s);
        int w = font.width(t) + 10;
        int x = Math.min(mx + 10, width - w - 2), y = my - 18;
        rr(g, x, y, w, 15, 4, 0xEE0C0E16);
        g.drawString(font, t, x + 5, y + 4, 0xFFFFFFFF, false);
    }
}
