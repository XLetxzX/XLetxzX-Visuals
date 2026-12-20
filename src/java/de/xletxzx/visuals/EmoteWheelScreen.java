package de.xletxzx.visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The emote wheel (key K, Owner jar): 8 places around a circle. Point at one with the mouse - your skin in the middle
 * shows it - and click to play it. An empty place opens the wardrobe to pick an emote for it; right click empties
 * a place. "Wardrobe" opens all emotes.
 */
final class EmoteWheelScreen extends Screen {
    EmoteWheelScreen() { super(Component.literal("Emote wheel")); }

    private final long opened = System.currentTimeMillis();
    private int hover = -1;

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Ui.begin(g, font, mx, my);
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 160f);
        open = 1f - (1f - open) * (1f - open);
        // no dark background: the game stays fully visible (user 2026-12-20)
        int cx = width / 2, cy = height / 2 - 8;
        int ring = Math.round(Math.min(110, Math.min(width, height) / 2 - 40) * (0.85f + 0.15f * open));
        int slotR = Math.max(20, ring / 4 + 4);
        int outer = ring + slotR + 8;

        // which place the mouse points at
        double dx = mx - cx, dy = my - cy, dist = Math.sqrt(dx * dx + dy * dy);
        hover = -1;
        if (dist > ring * 0.45 && dist < outer + 20) {
            double step = 360.0 / Emotes.WHEEL, ang = Math.toDegrees(Math.atan2(dy, dx)) + 90 + step / 2;
            hover = (int) Math.floorMod((long) Math.floor(ang / step), (long) Emotes.WHEEL);
        }

        // the disc
        boolean centreHv = dist <= ring * 0.45;

        int inner = Math.round(ring * 0.42f);
        List<String> w = Emotes.wheel();
        for (int i = 0; i < Emotes.WHEEL; i++) {
            double a = Math.toRadians(i * 360.0 / Emotes.WHEEL - 90);
            int sx = cx + (int) Math.round(Math.cos(a) * ring), sy = cy + (int) Math.round(Math.sin(a) * ring);
            Config.EmoteDef d = Emotes.byId(w.get(i));
            boolean hv = i == hover;
            float grow = Ui.anim(Ui.key("whl", i, 0), hv ? 1f : 0f, 16f);
            int r = Math.round(slotR * (1f + 0.14f * grow));
            Ui.rrect(sx - r, sy - r, r * 2, r * 2, r, hv ? Ui.alpha(Ui.mix(0xFF1B1E2C, Ui.accent(), 0.35f), 240) : 0xF0161925);
            Ui.border(sx - r, sy - r, r * 2, r * 2, hv ? Ui.accent() : 0x30FFFFFF);
            if (d == null) {
                // empty place: nothing in it (the + is in the middle of the wheel)
            } else {   // the name (no emojis - user 2026-12-20), two lines when it is long
                String nm = d.name;
                int sp = nm.indexOf(' ');
                if (Ui.w(nm) > r * 2 - 6 && sp > 0) {
                    Ui.textC(Ui.fit(nm.substring(0, sp), r * 2 - 6), sx, sy - 9, hv ? 0xFFFFFFFF : 0xFFC9CBDA);
                    Ui.textC(Ui.fit(nm.substring(sp + 1), r * 2 - 6), sx, sy + 1, hv ? 0xFFFFFFFF : 0xFFC9CBDA);
                } else Ui.textC(Ui.fit(nm, r * 2 - 6), sx, sy - 4, hv ? 0xFFFFFFFF : 0xFFC9CBDA);
            }
            Ui.textC(String.valueOf(i + 1), sx + r - 4, sy - r + 1, 0x66FFFFFF);
        }

        // the middle: a + that opens all emotes (the wardrobe)
        Config.EmoteDef hd = hover >= 0 ? Emotes.byId(w.get(hover)) : null;
        float cg = Ui.anim(Ui.key("whlc", 0, 0), centreHv ? 1f : 0f, 16f);
        int ci = Math.round(inner * 0.62f * (1f + 0.12f * cg));
        Ui.rrect(cx - ci, cy - ci, ci * 2, ci * 2, ci, centreHv ? Ui.alpha(Ui.mix(0xFF1B1E2C, Ui.accent(), 0.35f), 240) : 0xE0161925);
        Ui.border(cx - ci, cy - ci, ci * 2, ci * 2, centreHv ? Ui.accent() : 0x40FFFFFF);
        Ui.fill(cx - 7, cy - 1, 14, 3, centreHv ? 0xFFFFFFFF : 0xFFB8BACB);
        Ui.fill(cx - 1, cy - 7, 3, 14, centreHv ? 0xFFFFFFFF : 0xFFB8BACB);

        // the name under the wheel + help + wardrobe
        int ty = cy + outer + 10;
        String title = centreHv ? "All emotes" : hover < 0 ? "Point at an emote" : hd == null ? "Empty place - click to choose an emote" : hd.name;
        Ui.textC(title, cx, ty, hover >= 0 ? 0xFFFFFFFF : Ui.muted());
        Ui.textC("click = play   right click = empty the place   + = all emotes", cx, ty + 12, Ui.muted());
        if (centreHv && Ui.pressed) { Ui.pressed = false; V.setScreen(minecraft, new EmoteScreen(null)); return; }

        // clicks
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
