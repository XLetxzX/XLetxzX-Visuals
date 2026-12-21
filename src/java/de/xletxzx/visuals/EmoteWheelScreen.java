package de.xletxzx.visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The emote wheel (key K, Owner jar): a ring of 9 segments around a "+" (all emotes). In every segment your own
 * skin does the emote, the name is written outside the ring. Point at a segment and click to play it; an empty
 * segment opens the wardrobe to choose one; right click empties it. Fully see-through background.
 */
final class EmoteWheelScreen extends Screen {
    EmoteWheelScreen() { super(Component.literal("Emote wheel")); }

    private final long opened = System.currentTimeMillis();
    private int hover = -1;

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }

    /** Fills the ring between r1 and r2, segment by segment (pixel rows), with a small gap between the segments. */
    private static void ring(GuiGraphics g, int cx, int cy, int r1, int r2, int n, int hov, float open) {
        double seg = Math.PI * 2 / n;
        int base = Ui.alpha(0xFF15171F, (int) (200 * open)), hovC = Ui.alpha(Ui.mix(0xFF2A2D3B, Ui.accent(), 0.22f), (int) (235 * open));
        int edge = Ui.alpha(Ui.accent(), (int) (255 * open)), rim = Ui.alpha(0xFF3A3D4C, (int) (190 * open));
        for (int y = -r2; y <= r2; y++) {
            int xo = (int) Math.floor(Math.sqrt((double) r2 * r2 - (double) y * y));
            int runStart = Integer.MIN_VALUE, runCol = 0;
            for (int x = -xo; x <= xo + 1; x++) {
                int col = 0;
                if (x <= xo) {
                    double r = Math.sqrt((double) x * x + (double) y * y);
                    if (r >= r1 && r <= r2) {
                        double a = Math.atan2(y, x) + Math.PI / 2 + seg / 2;   // 0 = top
                        a = a - Math.floor(a / (Math.PI * 2)) * Math.PI * 2;
                        int s = (int) (a / seg);
                        double off = a - s * seg, gap = 2.2 / r;           // ~2 px gap at every radius
                        if (off > gap && off < seg - gap) {
                            if (r > r2 - 2) col = rim;
                            else if (s == hov) col = r < r1 + 3 ? edge : hovC;
                            else col = base;
                        }
                    }
                }
                if (col != runCol || x > xo) {
                    if (runCol != 0 && runStart != Integer.MIN_VALUE) g.fill(cx + runStart, cy + y, cx + x, cy + y + 1, runCol);
                    runStart = x; runCol = col;
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Ui.begin(g, font, mx, my);
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
        open = 1f - (1f - open) * (1f - open);
        int n = Emotes.WHEEL;
        int cx = width / 2, cy = height / 2 + 4;
        int r2 = Math.round(Math.max(70, Math.min(118, Math.min(width, height) / 2 - 46)) * (0.9f + 0.1f * open));
        int r1 = Math.round(r2 * 0.5f);
        int inner = r1 - 7;

        // which segment the mouse points at (also outside the ring, in its direction)
        double dx = mx - cx, dy = my - cy, dist = Math.sqrt(dx * dx + dy * dy);
        boolean centreHv = dist <= inner;
        hover = -1;
        if (!centreHv && dist < r2 + 70) {
            double step = Math.PI * 2 / n, a = Math.atan2(dy, dx) + Math.PI / 2 + step / 2;
            a = a - Math.floor(a / (Math.PI * 2)) * Math.PI * 2;
            hover = (int) (a / step) % n;
        }

        ring(g, cx, cy, r1, r2, n, hover, open);

        // segments: your skin doing the emote, the name outside the ring
        List<String> w = Emotes.wheel();
        int box = Math.round((r2 - r1) * 0.92f);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(i * 360.0 / n - 90);
            double ca = Math.cos(a), sa = Math.sin(a);
            int sx = cx + (int) Math.round(ca * (r1 + r2) / 2.0), sy = cy + (int) Math.round(sa * (r1 + r2) / 2.0);
            Config.EmoteDef d = Emotes.byId(w.get(i));
            boolean hv = i == hover;
            if (d != null) EmoteScreen.skinPlays(d, opened + i * 173L, sx - box / 2, sy - box / 2, sx + box / 2, sy + box / 2, Math.max(10, box / 2 - 3));
            else { Ui.fill(sx - 5, sy - 1, 10, 2, hv ? 0xFFFFFFFF : 0x66FFFFFF); Ui.fill(sx - 1, sy - 5, 2, 10, hv ? 0xFFFFFFFF : 0x66FFFFFF); }
            // the name, outside the ring
            String nm = d == null ? "Empty" : d.name;
            int lx = cx + (int) Math.round(ca * (r2 + 12)), ly = cy + (int) Math.round(sa * (r2 + 12)) - 4;
            int col = hv ? 0xFFFFFFFF : d == null ? 0x80FFFFFF : 0xFFC6C9D6;
            if (ca > 0.35) Ui.text(nm, lx, ly, col);
            else if (ca < -0.35) Ui.textR(nm, lx, ly, col);
            else Ui.textC(nm, lx, ly + (sa < 0 ? -4 : 4), col);
        }

        // the middle: + = all emotes (the wardrobe)
        float cg = Ui.anim(Ui.key("whlc", 0, 0), centreHv ? 1f : 0f, 16f);
        int ci = Math.round(inner * (0.62f + 0.06f * cg));
        Ui.rrect(cx - ci, cy - ci, ci * 2, ci * 2, ci, Ui.alpha(centreHv ? Ui.mix(0xFF20232E, Ui.accent(), 0.3f) : 0xFF15171F, (int) (225 * open)));
        Ui.border(cx - ci, cy - ci, ci * 2, ci * 2, centreHv ? Ui.accent() : 0x40FFFFFF);
        int pc = centreHv ? 0xFFFFFFFF : 0xFFB8BACB;
        Ui.fill(cx - 7, cy - 1, 14, 3, pc);
        Ui.fill(cx - 1, cy - 7, 3, 14, pc);

        // title above, help below
        Ui.textC("EMOTES", cx, cy - r2 - 30, 0xFFFFFFFF);
        Ui.textC(centreHv ? "Choose the emotes of your wheel" : "click = play   right click = empty   + = choose your emotes", cx, cy + r2 + 28, 0x99FFFFFF);

        // clicks
        Config.EmoteDef hd = hover >= 0 ? Emotes.byId(w.get(hover)) : null;
        if (centreHv && Ui.pressed) { Ui.pressed = false; EmoteScreen s = new EmoteScreen(null); s.editWheel(); V.setScreen(minecraft, s); return; }
        if (Ui.pressed && hover >= 0) {
            Ui.pressed = false;
            if (hd != null) { Emotes.play(hd); V.setScreen(minecraft, null); }
            else { EmoteScreen s = new EmoteScreen(null); s.pickFor(hover); V.setScreen(minecraft, s); }
        } else if (Ui.rpressed && hover >= 0 && hd != null) {
            Ui.rpressed = false;
            Emotes.takeOffWheel(hd);
        }
    }
}
