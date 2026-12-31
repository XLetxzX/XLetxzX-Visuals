package de.xletxzx.visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The emote menu (key K): every emote as a card - click = play, right click = favourite, pen = change it.
 * Changing a built-in emote makes your own copy ("My emotes"); there every frame can be posed with sliders.
 */
final class EmoteScreen extends Screen {
    private final Screen parent;
    private final long opened = System.currentTimeMillis();
    private Config.EmoteDef sel;
    private long selAt = System.currentTimeMillis(), lastClick;

    EmoteScreen() { this(null); }
    /** parent = the XLetxzX menu when opened from Extras > Emotes (Back goes there, Play goes into the game). */
    EmoteScreen(Screen parent) { super(Component.literal("Emotes")); this.parent = parent; }

    /** Your skin in a box, playing this emote (loops). */
    static void skinPlays(Config.EmoteDef d, long start, int x0, int y0, int x1, int y1, int scale) {
        Emotes.preview(d, start);
        try {
            if (!Previews.skin(x0, y0, x1, y1, scale, net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.item.ItemStack.EMPTY, false))
                Previews.figure((x0 + x1) / 2, y0 + 4, y1 - y0 - 8);
        } finally {
            Emotes.preview(null, 0);
        }
    }

    private void playAndClose(Config.EmoteDef d) {
        Emotes.play(d);
        V.setScreen(minecraft, null);   // straight into the game, so you see yourself
    }

    private static int cat = 0;
    private String q = "";
    private int scroll, maxScroll;
    private Config.EmoteDef edit;
    private int frame = 0, part = 2;
    private boolean nameFocus;

    /** emojis you can pick for the bubble above your head ("L" = a big green L, "" = none) */
    private static final String[] EMOJIS = {"smile", "laugh", "cry", "angry", "love", "wow", "sleep", "think", "cool", "thumbsup", "thumbsdown",
        "heart", "fire", "skull", "sparkles", "star", "crown", "note", "dance", "hand", "ghost", "bolt", "gift", "cape", "bird", "water", "L", ""};

    @Override public boolean isPauseScreen() { return false; }

    /** Nothing here: backdrop() draws the see-through background. */
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Ui.begin(g, font, mx, my);
        backdrop(g, mx, my);
        if (edit == null) list(); else editor();
    }

    // ================================================================ the see-through look (user 2026-12-23: clean and transparent)
    private static final int GREY = 0xFFC9CBDA, PLATE = 0x14FFFFFF, PLATE_HOVER = 0x26FFFFFF, EDGE = 0x1EFFFFFF, FIELD = 0x40000000;
    //#if MC >= 1.21.6 && MC < 26.1
    private static final int PANEL = 0x700B0D16;
    private static final boolean CUT = true;    // a card at the edge shows its part of the skin
    //#else
    //$$ private static final int PANEL = 0xB80B0D16;   // no blur here: a little darker, so the text stays easy to read
    //$$ private static final boolean CUT = false;
    //#endif

    /** The game stays visible behind the page, softly blurred so that nothing of it disturbs the text. */
    private void backdrop(GuiGraphics g, int mx, int my) {
        if (minecraft.level == null) XTitleScreen.background(g, width, height, mx, my, System.currentTimeMillis());
        else if (Config.get().perf.level != 1) V.blur(g);   // Low: no blur (costs FPS on weak PCs)
        g.fill(0, 0, width, height, 0x38000000);
    }

    /** Dark glass with a thin round line. */
    private static void glass(int x, int y, int w, int h, int r, int fill, int line) {
        Ui.rrect(x, y, w, h, r, fill);
        XTitleScreen.round(Ui.g, x, y, w, h, r, line, true);
    }

    // ================================================================ list
    private List<Config.EmoteDef> shown() {
        List<Config.EmoteDef> out = new ArrayList<>();
        String f = q.trim().toLowerCase(java.util.Locale.ROOT);
        for (Config.EmoteDef d : Emotes.all()) {
            String c = Emotes.catOf(d);
            boolean fav = Emotes.cfg().favs.contains(d.id);
            boolean inCat = cat == 0 || (cat == 1 ? fav : Emotes.CATS[cat].equals(c));
            if (inCat && (f.isEmpty() || d.name.toLowerCase(java.util.Locale.ROOT).contains(f) || c.toLowerCase(java.util.Locale.ROOT).contains(f))) out.add(d);
        }
        return out;
    }

    // wheel: -1 = normal; 0..7 = "pick an emote for this wheel place" (from the wheel); choosing = the place picker is open
    private int pickSlot = -1;
    private boolean choosing;

    void pickFor(int slot) { pickSlot = slot; }

    /** Opened with the + of the wheel: all 9 places at the top - pick a place, then the emote for it. */
    private boolean wheelEdit, pickHere;   // pickHere: a free place of the small wheel was clicked, this screen stays open
    private int wheelHover = -1;
    void editWheel() { wheelEdit = true; pickSlot = 0; }

    private void list() {
        int pw = Math.min(width - 16, 900), ph = height - 16, px = (width - pw) / 2, py = 8;
        glass(px, py, pw, ph, Ui.corner(8), PANEL, 0x2CFFFFFF);
        Config.EmoteCfg c = Emotes.cfg();
        List<Config.EmoteDef> l = shown();

        // ---- top bar: title, groups, search, new
        int tx = px + 12;
        if (parent != null) { if (Ui.button("<", tx, py + 9, 18, 18, false)) { onClose(); return; } tx += 24; }
        Ui.text("Emotes", tx, py + 14, 0xFFFFFFFF);
        tx += Ui.w("Emotes") + 16;
        int sw = 150, sx = px + pw - 12 - 54 - 8 - sw;
        for (int i = 0; i < Emotes.CATS.length; i++) {
            int bw = Ui.w(Emotes.CATS[i]) + 16;
            if (tx + bw > sx - 8) break;
            if (Ui.button(Emotes.CATS[i], tx, py + 9, bw, 18, cat == i)) { cat = i; scroll = 0; }
            tx += bw + 4;
        }
        glass(sx, py + 9, sw, 18, 6, FIELD, q.isEmpty() ? EDGE : Ui.alpha(Ui.accent(), 160));
       boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
        Ui.text(q.isEmpty() ? "Search" : Ui.fit(q, sw - 20) + (caret ? "_" : ""), sx + 9, py + 14, q.isEmpty() ? GREY : Ui.text());
        if (Ui.button("+ New", px + pw - 12 - 54, py + 9, 54, 18, false)) { open(Emotes.copy(null)); return; }
        Ui.fill(px + 10, py + 34, pw - 20, 1, 0x18FFFFFF);

        // ---- right: your skin plays the chosen emote, buttons, the wheel
        int rw = Math.min(230, pw / 3), rx = px + pw - rw - 12, ry = py + 44, rh = ph - 54;
        if (sel == null || !Emotes.all().contains(sel)) { sel = l.isEmpty() ? null : l.get(0); selAt = System.currentTimeMillis(); }
        glass(rx, ry, rw, rh, 8, PLATE, EDGE);
        if (sel != null) {
            int wheelH = 92, sh = rh - 112 - wheelH;
            skinPlays(sel, selAt, rx + 2, ry + 6, rx + rw - 2, ry + sh, Math.max(20, sh / 2 - 6));
            int by = ry + sh + 8;
            Ui.text(Ui.fit(sel.name, rw - 50), rx + 12, by + 4, 0xFFFFFFFF);
            boolean fav = c.favs.contains(sel.id);
            if (Ui.button(fav ? "*" : "+*", rx + rw - 30, by, 20, 16, fav)) { if (!c.favs.remove(sel.id)) c.favs.add(sel.id); Config.save(); }
            by += 22;
            if (Ui.button("Play", rx + 10, by, rw - 20, 20, true)) { playAndClose(sel); return; }
            by += 24;
            int slot = Emotes.wheelSlot(sel), hw = (rw - 24) / 2, hc = hw;
            String put = choosing ? "Pick a place below" : slot >= 0 ? "On the wheel (" + (slot + 1) + ")" : "Put on the wheel";
            hw = Math.max(hw, Math.min(rw - 24 - Ui.w("Change") - 12, Ui.w(put) + 14)); hc = rw - 24 - hw;   // long texts get more room
            if (Ui.button(put, rx + 10, by, hw, 18, choosing || slot >= 0)) {
                if (slot >= 0 && !choosing) Emotes.takeOffWheel(sel); else choosing = !choosing;
            }
            if (Ui.button("Change", rx + 14 + hw, by, hc, 18, false)) { open(Emotes.isCustom(sel) ? sel : Emotes.copy(sel)); return; }
            // the wheel: 8 small places - click one to put the chosen emote there
            int wcx = rx + rw / 2, wcy = ry + rh - wheelH / 2 - 6, wr = 30;
            Config.EmoteDef over = wheelHover < 0 ? null : Emotes.byId(Emotes.wheel().get(wheelHover));
            wheelHover = -1;
            Ui.textC(choosing ? "Click a place" : over != null ? Ui.fit(over.name, rw - 16) : Tr.t("Your wheel") + " (" + Bridge.emoteKeyName() + ")", wcx, wcy - wr - 23, choosing ? Ui.accent() : 0xFFC9CBDA);   // above the places, not between them
            List<String> w = Emotes.wheel();
            for (int i = 0; i < Emotes.WHEEL; i++) {
                double a = Math.toRadians(i * 360.0 / Emotes.WHEEL - 90);
                int sx2 = wcx + (int) Math.round(Math.cos(a) * (wr + 6)), sy2 = wcy + (int) Math.round(Math.sin(a) * wr);
                Config.EmoteDef d = Emotes.byId(w.get(i));
                boolean hv = Ui.hover(sx2 - 9, sy2 - 9, 18, 18), mine = d == sel;
                Ui.rrect(sx2 - 9, sy2 - 9, 18, 18, 9, mine ? Ui.alpha(Ui.accent(), 200) : hv ? 0x48FFFFFF : 0x20FFFFFF);
                if (hv) wheelHover = i;
                if (i == pickSlot) XTitleScreen.round(Ui.g, sx2 - 9, sy2 - 9, 18, 18, 9, Ui.accent(), true);
                if (choosing) XTitleScreen.round(Ui.g, sx2 - 9, sy2 - 9, 18, 18, 9, Ui.alpha(Ui.accent(), 160), true);
                Ui.textC(d != null ? String.valueOf(i + 1) : "+", sx2, sy2 - 4, mine || hv ? 0xFFFFFFFF : d != null ? 0xFFB8BACB : 0x80FFFFFF);
                if (hv && Ui.pressed) {
                    Ui.pressed = false;
                    if (choosing) { Emotes.putOnWheel(sel, i); choosing = false; }
                    else if (wheelEdit) pickSlot = i;
                    else if (d != null) { sel = d; selAt = System.currentTimeMillis(); if (pickHere) { pickHere = false; pickSlot = -1; } }   // a place with an emote: your skin plays it
                    else if (pickHere && pickSlot == i) { pickHere = false; pickSlot = -1; }   // the same free place again: never mind
                    else if (pickHere || pickSlot < 0) { pickHere = true; pickSlot = i; }      // a free place: now click an emote for it
                    else pickSlot = i;
                }
            }
        }

        // ---- left: the emotes
        int lx = px + 12, lw = rx - lx - 12, gy = py + 44;
        if (wheelEdit) {
            // all 9 places of the wheel: click a place, then the emote for it (it jumps on to the next place)
            Ui.text("Your wheel - click a place, then an emote for it", lx, gy + 2, GREY);
            if (Ui.button("Done", lx + lw - 56, gy - 2, 56, 16, true)) { V.setScreen(minecraft, new EmoteWheelScreen()); return; }
            gy += 18;
            List<String> wl = Emotes.wheel();
            int n = Emotes.WHEEL, gap = 4, bw = (lw - gap * (n - 1)) / n;
            for (int i = 0; i < n; i++) {
                int bx = lx + i * (bw + gap);
                Config.EmoteDef d = Emotes.byId(wl.get(i));
                boolean selP = i == pickSlot, hv = Ui.hover(bx, gy, bw, 30);
                glass(bx, gy, bw, 30, 6, selP ? Ui.alpha(Ui.accent(), 90) : hv ? PLATE_HOVER : PLATE, selP ? Ui.accent() : EDGE);
                Ui.textC(String.valueOf(i + 1), bx + bw / 2, gy + 4, selP ? 0xFFFFFFFF : GREY);
                Ui.textC(Ui.fit(d == null ? "Empty" : d.name, bw - 6), bx + bw / 2, gy + 17, d == null ? 0x80FFFFFF : 0xFFE6E8F0);
                if (hv && Ui.pressed) { Ui.pressed = false; pickSlot = i; }
                if (hv && Ui.rpressed && d != null) { Ui.rpressed = false; Emotes.takeOffWheel(d); }
            }
            gy += 36;
        } else if (pickSlot >= 0) {
            Ui.rrect(lx, gy, lw, 20, 5, Ui.alpha(Ui.accent(), 60));
            Ui.text("Pick an emote for wheel place " + (pickSlot + 1), lx + 8, gy + 6, 0xFFFFFFFF);
            gy += 26;
        }
        int gh = py + ph - gy - 26;
        int cw = 92, chh = 120, cols = Math.max(1, (lw + 8) / (cw + 8));
        int gx = lx + (lw - (cols * (cw + 8) - 8)) / 2;
        int rows = (l.size() + cols - 1) / cols;
        maxScroll = Math.max(0, rows * (chh + 8) - gh);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        Ui.clip(lx - 2, gy, lw + 4, gh);
        if (l.isEmpty()) Ui.textC(cat == 6 ? "No own emotes yet - press + New or Change." : "Nothing found.", lx + lw / 2, gy + 20, GREY);
        List<String> wh = Emotes.wheel();
        for (int i = 0; i < l.size(); i++) {
            Config.EmoteDef d = l.get(i);
            int x = gx + (i % cols) * (cw + 8), y = gy + (i / cols) * (chh + 8) - scroll;
            if (y + chh < gy || y > gy + gh) continue;
            boolean hv = Ui.hover(x, y, cw, chh) && Ui.my >= gy && Ui.my < gy + gh, on = d == sel;
            float lift = Ui.anim(Ui.key("emc" + d.id, x, 0), hv ? 1f : 0f, 14f);
            int yy = y - Math.round(lift * 2);
            glass(x, yy, cw, chh, 8, on ? Ui.alpha(Ui.accent(), 54) : hv ? PLATE_HOVER : PLATE, on ? Ui.accent() : hv ? 0x50FFFFFF : EDGE);
            if (CUT ? yy + chh - 24 > gy && yy + 12 < gy + gh : yy >= gy && yy + chh <= gy + gh) {
                skinPlays(d, opened + i * 211L, x + 3, yy + 5, x + cw - 3, yy + chh - 24, 40);
            }
            Ui.textC(Ui.fit(d.name, cw - 8), x + cw / 2, yy + chh - 16, on || hv ? 0xFFFFFFFF : 0xFFE2E4EE);
            if (c.favs.contains(d.id)) Ui.rrect(x + 5, yy + 5, 6, 6, 3, 0xFFFFC83D);   // favourite: small gold dot
            int ws = wh.indexOf(d.id);
            if (ws >= 0) { Ui.rrect(x + 4, yy + chh - 38, 14, 11, 3, Ui.alpha(Ui.accent(), 210)); Ui.textC(String.valueOf(ws + 1), x + 11, yy + chh - 36, 0xFFFFFFFF); }
            if (hv && Ui.pressed) {
                Ui.pressed = false;
                if (wheelEdit) { Emotes.putOnWheel(d, pickSlot); pickSlot = (pickSlot + 1) % Emotes.WHEEL; sel = d; selAt = System.currentTimeMillis(); Ui.unclip(); return; }
                if (pickHere) { Emotes.putOnWheel(d, pickSlot); pickHere = false; pickSlot = -1; sel = d; selAt = System.currentTimeMillis(); Ui.unclip(); return; }
                if (pickSlot >= 0) { Emotes.putOnWheel(d, pickSlot); Ui.unclip(); V.setScreen(minecraft, new EmoteWheelScreen()); return; }
                long now = System.currentTimeMillis();
                if (on && now - lastClick < 350) { Ui.unclip(); playAndClose(d); return; }   // double click = play
                lastClick = now;
                if (!on) { sel = d; selAt = now; choosing = false; }
            }
            if (hv && Ui.rpressed) { Ui.rpressed = false; if (!c.favs.remove(d.id)) c.favs.add(d.id); Config.save(); }
        }
        Ui.unclip();

        // ---- bottom: two small switches
        int oy = py + ph - 20;
        if (Ui.toggle(lx, oy, c.frontView)) { c.frontView = !c.frontView; Config.save(); }
        Ui.text("Front camera", lx + 28, oy + 2, 0xFFE2E4EE);
        int ox = lx + 40 + Ui.w("Front camera");
        if (Ui.toggle(ox, oy, c.bubble)) { c.bubble = !c.bubble; Config.save(); }
        Ui.text("Emoji above my head", ox + 28, oy + 2, 0xFFE2E4EE);
        String hint = "click = choose   double click = play   right click = favourite";
        int used = ox + 28 + Ui.w("Emoji above my head") + (Emotes.active() ? 68 : 12);
        if (lx + lw - Ui.w(hint) > used) Ui.textR(hint, lx + lw, oy + 2, 0xB0FFFFFF);   // only when there is room
        if (Emotes.active() && Ui.button("Stop", ox + 40 + Ui.w("Emoji above my head"), oy - 3, 44, 16, false)) Emotes.stop();
    }
    private void open(Config.EmoteDef d) { edit = d; sel = d; selAt = System.currentTimeMillis(); frame = 0; part = 2; nameFocus = false; cat = 6; }

    // ================================================================ editor (own emotes)
    private void editor() {
        Config.EmoteDef d = edit;
        int pw = Math.min(width - 20, 620), ph = height - 20, px = (width - pw) / 2, py = 10;
        glass(px, py, pw, ph, Ui.corner(8), PANEL, 0x2CFFFFFF);
        if (Ui.button("< Back", px + 8, py + 8, 56, 16, false)) { done(); return; }
        Ui.text("Change emote", px + 72, py + 12, Ui.text());
        if (Ui.button("Test", px + pw - 120, py + 8, 50, 16, true)) { Config.save(); playAndClose(d); return; }
        if (Ui.button("Delete", px + pw - 64, py + 8, 56, 16, false)) {
            Emotes.cfg().custom.remove(d); Emotes.cfg().favs.remove(d.id); Config.save(); edit = null; return;
        }
        // your skin playing what you are making (changes show at once)
        int pvw = 110, pvx = px + pw - pvw - 10, pvy = py + 30, pvh = Math.min(170, ph - 40);
        glass(pvx, pvy, pvw, pvh, 6, PLATE, EDGE);
        skinPlays(d, selAt, pvx + 2, pvy + 4, pvx + pvw - 2, pvy + pvh - 4, Math.max(20, pvh / 2 - 8));
        int x = px + 12, w = pw - 24 - pvw - 10, y = py + 34;
        // name
        Ui.text("Name", x, y + 4, GREY);
        glass(x + 50, y, w - 50, 16, 5, FIELD, nameFocus ? Ui.alpha(Ui.accent(), 220) : EDGE);
        boolean caret = nameFocus && (System.currentTimeMillis() / 500) % 2 == 0;
        Ui.text(d.name + (caret ? "_" : ""), x + 55, y + 4, Ui.text());
        if (Ui.pressed && Ui.hover(x + 50, y, w - 50, 16)) { nameFocus = true; Ui.pressed = false; }
        else if (Ui.pressed) nameFocus = false;
        y += 22;
        // emoji
        Ui.text("Emoji", x, y + 4, GREY);
        int ei = java.util.Arrays.asList(EMOJIS).indexOf(d.emoji == null ? "" : d.emoji);
        if (Ui.button("<", x + 50, y, 16, 16, false)) { ei = (Math.max(0, ei) + EMOJIS.length - 1) % EMOJIS.length; d.emoji = EMOJIS[ei]; }
        if (d.emoji != null && Emoji.has(d.emoji)) Emoji.draw(Ui.g, d.emoji, x + 72, y - 1, 18);
        else Ui.text(d.emoji == null || d.emoji.isEmpty() ? "none" : d.emoji, x + 74, y + 4, 0xFF3DDC5A);
        if (Ui.button(">", x + 96, y, 16, 16, false)) { ei = (ei + 1) % EMOJIS.length; d.emoji = EMOJIS[ei]; }
        if (Ui.toggle(x + 130, y + 2, d.loop)) d.loop = !d.loop;
        Ui.text("Repeat until I move", x + 158, y + 4, GREY);
        y += 22;
        d.ms = Ui.slider("emoms", "Length", String.format(java.util.Locale.ROOT, "%.1f s", d.ms / 1000f), x, y, w, Math.max(d.loop ? 300 : Emotes.MIN_MS, d.ms), d.loop ? 300 : Emotes.MIN_MS, 15000);
        y += 30;

        // frames
        List<float[]> fr = d.frames;
        frame = Math.max(0, Math.min(fr.size() - 1, frame));
        Ui.text("Frames", x, y + 4, GREY);
        int fx = x + 50;
        for (int i = 0; i < fr.size(); i++) {
            if (Ui.button(String.valueOf(i + 1), fx, y, 18, 16, frame == i)) frame = i;
            fx += 21;
        }
        if (fr.size() < 12 && Ui.button("+", fx + 4, y, 18, 16, false)) {
            float[] cur = fr.get(frame).clone();
            float t0 = cur[0], t1 = frame + 1 < fr.size() ? fr.get(frame + 1)[0] : 1f;
            if (frame + 1 >= fr.size()) { fr.get(frame)[0] = Math.max(0f, t0 - (t0 - (frame > 0 ? fr.get(frame - 1)[0] : 0f)) / 2f); cur[0] = 1f; }
            else cur[0] = (t0 + t1) / 2f;
            fr.add(frame + 1, cur);
            frame++;
        }
        if (fr.size() > 2 && Ui.button("-", fx + 26, y, 18, 16, false)) { fr.remove(frame); frame = Math.max(0, frame - 1); fr.get(0)[0] = 0f; fr.get(fr.size() - 1)[0] = 1f; }
        y += 22;
        float[] f = fr.get(frame);
        if (frame > 0 && frame < fr.size() - 1) {
            int lo = Math.round(fr.get(frame - 1)[0] * 100) + 1, hi = Math.round(fr.get(frame + 1)[0] * 100) - 1;
            int v = Ui.slider("emot", "When in the emote", Math.round(f[0] * 100) + " %", x, y, w, Math.round(f[0] * 100), Math.min(lo, hi), Math.max(lo, hi));
            f[0] = v / 100f;
            y += 30;
        } else { Ui.text(frame == 0 ? "First frame (start)" : "Last frame (end)", x, y + 2, GREY); y += 16; }

        // body part + sliders
        int bx = x;
        for (int i = 0; i < Emotes.PARTS.length; i++) {
            int bw = Ui.w(Emotes.PARTS[i]) + 12;
            if (bx + bw > x + w) { bx = x; y += 20; }
            if (Ui.button(Emotes.PARTS[i], bx, y, bw, 16, part == i)) part = i;
            bx += bw + 4;
        }
        y += 22;
        if (part == 6) {
            int j = Math.round(f[Emotes.JUMP + 1] == Emotes.KEEP ? 0 : f[Emotes.JUMP + 1]);
            f[Emotes.JUMP + 1] = Ui.slider("emoj", "Up / down", (-j) + " px", x, y, w, j, -16, 16);
            y += 30;
        } else {
            String[] ax = {"Forward / back", "Turn", "Sideways"};
            boolean keep = f[1 + part * 3] == Emotes.KEEP && f[2 + part * 3] == Emotes.KEEP && f[3 + part * 3] == Emotes.KEEP;
            for (int a = 0; a < 3; a++) {
                int idx = 1 + part * 3 + a;
                int v = f[idx] == Emotes.KEEP ? 0 : Math.round(f[idx]);
                int nv = Ui.slider("emoa" + a, ax[a], f[idx] == Emotes.KEEP ? "normal" : v + "°", x, y, w, v, -180, 180);
                if (nv != v) {   // touching one slider takes this part out of Minecraft's own pose
                    for (int b = 0; b < 3; b++) if (f[1 + part * 3 + b] == Emotes.KEEP) f[1 + part * 3 + b] = 0f;
                    f[idx] = nv;
                }
                y += 28;
            }
            if (Ui.button(keep ? "Normal Minecraft pose (on)" : "Back to the normal Minecraft pose", x, y, w, 16, keep))
                for (int b = 0; b < 3; b++) f[1 + part * 3 + b] = Emotes.KEEP;
            y += 22;
        }
        Ui.text("Tip: \"Test\" plays it - the emote key and the pen bring you back here.", x, Math.min(y + 4, py + ph - 14), GREY);
    }

    private void done() { Config.save(); edit = null; nameFocus = false; }

    // ================================================================ input
    private void typed(String s) {
        if (edit != null) { if (nameFocus && edit.name.length() < 32) edit.name += s; }
        else if (q.length() < 32) { q += s; scroll = 0; }
    }

    private boolean back() {
        if (edit != null && nameFocus && !edit.name.isEmpty()) { edit.name = edit.name.substring(0, edit.name.length() - 1); return true; }
        if (edit == null && !q.isEmpty()) { q = q.substring(0, q.length() - 1); scroll = 0; return true; }
        return false;
    }

    private boolean key(int key) {
        if (key == GLFW.GLFW_KEY_BACKSPACE) return back();
        if (key == GLFW.GLFW_KEY_ESCAPE && edit != null) { done(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER && edit != null) { nameFocus = false; return true; }
        return false;
    }

    //#if MC >= 1.21.9
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent e) { return key(e.key()) || super.keyPressed(e); }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent e) {
        if (Character.isISOControl(e.codepoint())) return false;
        typed(new String(Character.toChars(e.codepoint())));
        return true;
    }
    //#else
    //$$ @Override
    //$$ public boolean keyPressed(int key, int scan, int mods) { return key(key) || super.keyPressed(key, scan, mods); }
    //$$
    //$$ @Override
    //$$ public boolean charTyped(char c, int mods) {
    //$$     if (Character.isISOControl(c)) return false;
    //$$     typed(String.valueOf(c));
    //$$     return true;
    //$$ }
    //#endif

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (edit == null) SmoothScroll.page("emotes", sy * 24, v -> scroll = Math.max(0, Math.min(maxScroll, scroll - v)));
        return true;
    }

    @Override
    public void onClose() {
        if (edit != null) Config.save();
        if (parent != null) V.setScreen(minecraft, parent); else super.onClose();
    }
}
