package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Extras > Games: how the auction and the giveaway look. One small card at the top of the screen while one of them runs
 * (also the picture on the page), the list of players and the chat message. Everything is set on the page itself,
 * there is no extra window (user 2026-12-24, again 2026-12-28). Auction and giveaway have their own design.
 */
public final class GameView {
    private GameView() {}

    static final int W = 190, H = 40;
    /** main colour (state, money), highlight (first place, time bar), tint of the card */
    static final int[][] THEMES = {
        {0xFFFF4D6A, 0xFFFFD24A, 0xFF3A0A14},
        {0xFF4D8DFF, 0xFF7FE3FF, 0xFF0A1838},
        {0xFFB04DFF, 0xFFFF9BF0, 0xFF1E0A34},
        {0xFF3DDC84, 0xFFE8FF6A, 0xFF0A2816},
        {0xFFFF8A3D, 0xFFFFE07A, 0xFF34200A},
        {0xFFE8E8F0, 0xFFFFFFFF, 0xFF101114},
        {0, 0, 0},   // mod colour
    };
    static final String[] THEME_NAMES = {"Red", "Blue", "Purple", "Green", "Orange", "White", "Mod colour"};
    private static long lastAd;

    static boolean de() {
        try { String c = Minecraft.getInstance().options.languageCode; return c != null && c.startsWith("de"); } catch (Throwable t) { return false; }
    }
    static String L(String en, String de) { return de() ? de : en; }

    // ---------------------------------------------------------------- what is going on
    static Auction.State state(boolean ga) { return ga ? Giveaway.state : Auction.state; }
    static boolean runs(boolean ga) { return state(ga) == Auction.State.RUNNING; }
    static long left(boolean ga) { return ga ? Giveaway.left() : Auction.left(); }
    static ItemStack item(boolean ga) { return ga ? Giveaway.item : Auction.item; }
    /** Highest bidder / drawn winner, or null. */
    static String first(boolean ga) { return ga ? Giveaway.winner : Auction.leader(); }
    static String time(long left) { return String.format("%02d:%02d", left / 60000, (left / 1000) % 60); }
    static String me() { return Minecraft.getInstance().getUser().getName(); }

    // ---------------------------------------------------------------- design
    static Config.GameLook look(boolean ga) {
        Config.Auction a = Config.get().auction;
        Config.GameLook l = ga ? a.gaLook : a.look;
        if (l == null) {   // first start with own designs: take the look of the old window
            l = new Config.GameLook();
            l.theme = a.theme; l.opacity = a.opacity; l.round = a.round; l.heads = a.heads; l.hud = a.hud;
            if (ga) a.gaLook = l; else a.look = l;
        }
        return l;
    }

    static int[] colours(int theme) {
        int t = Math.max(0, Math.min(THEMES.length - 1, theme));
        if (t < THEMES.length - 1) return THEMES[t];
        int a = 0xFF000000 | Ui.accent();
        return new int[]{a, Ui.mix(a, 0xFFFFFFFF, 0.45f), Ui.mix(0xFF0B0C12, a, 0.25f)};
    }

    // ---------------------------------------------------------------- the card on the screen
    static boolean shown(boolean ga) {
        if (!look(ga).hud) return false;
        if (runs(ga)) return true;
        // the winner stays for ten seconds
        long end = ga ? Giveaway.endAt : Auction.endAt;
        return state(ga) == Auction.State.ENDED && !runs(!ga) && System.currentTimeMillis() - end < 10_000;
    }

    /** {x, y, w, h} on the screen. */
    static int[] rect(boolean ga, int sw, int sh) {
        Config.GameLook l = look(ga);
        int w = W * l.size / 100, h = H * l.size / 100;
        int x = l.x < 0 ? (sw - w) / 2 : Math.max(0, Math.min(sw - w, l.x));
        return new int[]{x, Math.max(0, Math.min(sh - h, l.y)), w, h};
    }

    public static void hud(GuiGraphics g) {
        if (Auction.state == Auction.State.OFF && Giveaway.state == Auction.State.OFF) return;
        Minecraft mc = Minecraft.getInstance();
        if (V.hideGui(mc)) return;
        GuiGraphics oldG = Ui.g;
        net.minecraft.client.gui.Font oldF = Ui.font;
        Ui.g = g; Ui.font = mc.font;
        try {
            for (boolean ga : new boolean[]{false, true}) if (shown(ga)) {
                int[] r = rect(ga, g.guiWidth(), g.guiHeight());
                card(ga, r[0], r[1], look(ga).size / 100f, false);
            }
        } finally { Ui.g = oldG; Ui.font = oldF; }
    }

    /** The card. demo = the picture on the page while nothing runs. */
    static void card(boolean ga, int x, int y, float s, boolean demo) {
        Config.GameLook l = look(ga);
        int[] c = colours(l.theme);
        Minecraft mc = Minecraft.getInstance();
        Auction.State st = demo ? Auction.State.RUNNING : state(ga);
        long left = demo ? 42_000 : left(ga), dur = demo ? 60_000 : ga ? Giveaway.durationMs : Math.max(Auction.durationMs, Auction.endAt - Auction.startedAt);
        ItemStack it = item(ga);
        if (demo) {
            it = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
            // (26.x: without a world there are no items yet, then a symbol is drawn)
            if (it.isEmpty() && mc.player != null) it = V.stack(ga ? net.minecraft.world.item.Items.DIAMOND_BLOCK : net.minecraft.world.item.Items.NETHERITE_SWORD);
        }
        String who = demo ? ga ? null : me() : first(ga);
        int r = Math.max(0, Math.min(14, l.round));

        Ui.g.pose().pushMatrix();
        Ui.g.pose().translate(x, y);
        Ui.g.pose().scale(s, s);
        int back = Ui.alpha(Ui.mix(0xFF0B0C12, c[2], 0.6f), Math.max(15, Math.min(100, l.opacity)) * 255 / 100);
        if (s == 1f) Ui.rrect(0, 0, W, H, r, back); else Ui.pixRect(0, 0, W, H, r, back);
        ring(0, 0, W, H, r, Ui.alpha(c[0], 90));
        // item
        Ui.pixRect(6, 6, 24, 24, Math.min(6, r), 0x40000000);
        ring(6, 6, 24, 24, Math.min(6, r), 0x30FFFFFF);
        if (it != null && !it.isEmpty()) {
            Ui.g.renderItem(it, 10, 10);
            Ui.g.renderItemDecorations(Ui.font, it, 10, 10);
        } else Emoji.draw(Ui.g, ga ? "gift" : "hammer", 10, 10, 16);
        // time
        String t = st == Auction.State.ENDED ? L("ENDED", "VORBEI") : time(left);
        int tw = st == Auction.State.ENDED ? Ui.w(t) : Math.round(Ui.w(t) * 1.5f);
        int tc = st == Auction.State.ENDED ? 0xFF3DDC84 : left < 10_000 ? 0xFFFF5C5C : 0xFFFFFFFF;
        if (st == Auction.State.ENDED) Ui.text(t, W - 7 - tw, 14, tc);
        else {
            Ui.g.pose().pushMatrix();
            Ui.g.pose().translate(W - 7 - tw, 12);
            Ui.g.pose().scale(1.5f, 1.5f);
            Ui.text(t, 0, 0, tc);
            Ui.g.pose().popMatrix();
        }
        // name of the item, below it who leads
        int tx = 36, room = W - 7 - tw - 6 - tx;
        Ui.text(Ui.fit(it == null || it.isEmpty() ? (ga ? "Giveaway" : L("Auction", "Auktion")) : it.getHoverName().getString(), room), tx, 8, 0xFFFFFFFF);
        if (who != null) {
            if (l.heads) { head(who, tx, 20, 8); tx += 11; room -= 11; }
            String money = ga ? "" : Auction.money(demo ? 67_000 : Auction.highest());
            int mw = money.isEmpty() ? 0 : Ui.w(money) + 4;
            String n = Ui.fit(who, Math.max(12, room - mw));
            Ui.text(n, tx, 20, c[1]);
            if (mw > 0) Ui.text(money, tx + Ui.w(n) + 4, 20, c[0]);
        } else {
            int n = demo ? 12 : Giveaway.PLAYERS.size();
            Ui.text(Ui.fit(ga ? st == Auction.State.ENDED ? L("Nobody joined", "Keiner war dabei") : n + L(n == 1 ? " player" : " players", " dabei")
                : st == Auction.State.ENDED ? L("No winner", "Kein Gewinner") : L("No bid yet", "Noch kein Gebot"), room), tx, 20, c[1]);
        }
        // time bar
        Ui.fill(6, 34, W - 12, 2, 0x30FFFFFF);
        float f = st == Auction.State.RUNNING && dur > 0 ? Math.min(1f, left / (float) dur) : 0f;
        if (f > 0) Ui.fill(6, 34, Math.max(1, Math.round((W - 12) * f)), 2, c[1]);
        Ui.g.pose().popMatrix();
    }

    // ---------------------------------------------------------------- list on the page
    /** Everybody who paid, best first (at most ten rows). Returns the y below. */
    static int list(boolean ga, int x, int y, int w) {
        Config.GameLook l = look(ga);
        int[] c = colours(l.theme);
        List<String[]> rows = new ArrayList<>();   // name, right text, "low" = below the start price
        if (ga) for (String n : Giveaway.PLAYERS) rows.add(new String[]{n, "", ""});
        else {
            List<Map.Entry<String, Long>> bids = new ArrayList<>(Auction.bids().entrySet());
            bids.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
            for (Map.Entry<String, Long> e : bids) rows.add(new String[]{e.getKey(), Auction.money(e.getValue()), e.getValue() < Auction.start ? "low" : ""});
        }
        String first = first(ga);
        if (first != null) rows.sort((a, b) -> Boolean.compare(b[0].equals(first), a[0].equals(first)));   // (the order of the others stays)
        String sum = ga ? rows.size() + L(rows.size() == 1 ? " player" : " players", " Spieler") : L("Earned ", "Einnahmen ") + Auction.money(Auction.earnings());
        Ui.text(ga ? L("Who is in", "Wer dabei ist") : L("Bids", "Gebote"), x, y, Ui.text());
        Ui.textR(sum, x + w, y, c[1]);
        y += 13;
        if (rows.isEmpty()) {
            Ui.text(ga ? runs(true) ? L("Waiting for \"", "Warte auf \"") + Giveaway.keyword() + L("\" in the chat ...", "\" im Chat ...") : L("Nobody joined", "Keiner war dabei")
                : runs(false) ? L("Waiting for the first /pay ...", "Warte auf das erste /pay ...") : L("Nobody paid", "Keiner hat bezahlt"), x, y, Ui.muted());
            return y + 16;
        }
        boolean flash = System.currentTimeMillis() - (ga ? Giveaway.lastJoin : Auction.lastPay) < 600;
        for (int i = 0; i < rows.size() && i < 10; i++) {
            String[] e = rows.get(i);
            boolean top = e[0].equals(first), low = "low".equals(e[2]);
            Ui.rrect(x, y, w, 17, 4, top ? Ui.alpha(c[1], flash ? 70 : 38) : 0x12FFFFFF);
            int tx = x + 6;
            if (l.heads) { head(e[0], tx, y + 3, 11); tx += 16; }
            Ui.text(Ui.fit(e[0] + (low ? L("  (below the start price)", "  (unter dem Startpreis)") : top && !runs(ga) ? L("  - winner", "  - Gewinner") : ""), x + w - 10 - Ui.w(e[1]) - tx), tx, y + 5, top ? c[1] : low ? Ui.muted() : 0xFFFFFFFF);
            if (!e[1].isEmpty()) Ui.textR(e[1], x + w - 6, y + 5, top ? c[0] : 0xFFE8E8F0);
            y += 19;
        }
        if (rows.size() > 10) { Ui.text("+ " + (rows.size() - 10) + L(" more", " weitere"), x, y + 1, Ui.muted()); y += 12; }
        return y + 4;
    }

    // ---------------------------------------------------------------- chat
    /** One chat message about the auction / giveaway (not more than one every 4 seconds). Returns the text for the small message box. */
    static String advertise(boolean ga) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (now - lastAd < 4000) return L("Wait a moment", "Warte kurz");
        ItemStack it = item(ga);
        String item = it.isEmpty() ? "?" : it.getHoverName().getString() + (it.getCount() > 1 ? " x" + it.getCount() : "");
        long left = left(ga);
        String time = (left / 60000) + ":" + String.format("%02d", (left / 1000) % 60), msg, me = me(), w = first(ga);
        if (ga) msg = runs(true)
            ? L("[Giveaway] " + item + " | Write \"" + Giveaway.keyword() + "\" in the chat to join | " + time + " left", "[Giveaway] " + item + " | Schreib \"" + Giveaway.keyword() + "\" in den Chat zum Mitmachen | noch " + time)
            : w == null ? L("[Giveaway] " + item + " - nobody joined", "[Giveaway] " + item + " - keiner hat mitgemacht")
            : L("[Giveaway] " + w + " won " + item + "! GG", "[Giveaway] " + w + " hat " + item + " gewonnen! GG");
        else if (runs(false)) msg = L("[Auction] " + item + " | " + (w == null ? "Start price " + Auction.money(Auction.start) : "Highest bid " + Auction.money(Auction.highest()) + " (" + w + ")")
                + " | Bid: /pay " + me + " from " + Auction.money(Auction.nextMin()) + " | " + time + " left",
            "[Auktion] " + item + " | " + (w == null ? "Startpreis " + Auction.money(Auction.start) : "Höchstgebot " + Auction.money(Auction.highest()) + " (" + w + ")")
                + " | Bieten: /pay " + me + " ab " + Auction.money(Auction.nextMin()) + " | noch " + time);
        else msg = w == null ? L("[Auction] " + item + " - no winner", "[Auktion] " + item + " - kein Gewinner")
            : L("[Auction] " + w + " won " + item + " for " + Auction.money(Auction.highest()) + "! GG", "[Auktion] " + w + " hat " + item + " für " + Auction.money(Auction.highest()) + " gewonnen! GG");
        if (msg.length() > 250) msg = msg.substring(0, 250);
        try {
            if (mc.getConnection() == null) return L("Join a server first", "Geh erst auf einen Server");
            mc.getConnection().sendChat(msg);
            lastAd = now;
            return L("Sent in the chat", "Im Chat gesendet");
        } catch (Throwable t) { return L("Could not send it", "Konnte nicht gesendet werden"); }
    }

    static String command(String c) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() != null) { mc.getConnection().sendCommand(c); return "/" + c; }
        } catch (Throwable ignored) {}
        return L("Join a server first", "Geh erst auf einen Server");
    }

    // ---------------------------------------------------------------- drawing
    /** Thin rounded outline (1 px). */
    static void ring(int x, int y, int w, int h, int r, int col) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r <= 1) { Ui.border(x, y, w, h, col); return; }
        Ui.fill(x + r, y, w - 2 * r, 1, col);
        Ui.fill(x + r, y + h - 1, w - 2 * r, 1, col);
        Ui.fill(x, y + r, 1, h - 2 * r, col);
        Ui.fill(x + w - 1, y + r, 1, h - 2 * r, col);
        int prev = r;
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            int end = Math.max(dx + 1, prev), len = end - dx;
            Ui.fill(x + dx, y + i, len, 1, col);
            Ui.fill(x + w - end, y + i, len, 1, col);
            Ui.fill(x + dx, y + h - 1 - i, len, 1, col);
            Ui.fill(x + w - end, y + h - 1 - i, len, 1, col);
            prev = dx;
        }
    }

    /** Face of a player (skin of the tab list, your own skin also without a server, else a plain head). */
    static void head(String name, int x, int y, int s) {
        net.minecraft.resources.Identifier tex = null;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() != null) {
                net.minecraft.client.multiplayer.PlayerInfo p = mc.getConnection().getPlayerInfo(name);
                if (p == null && name.startsWith(".")) p = mc.getConnection().getPlayerInfo(name.substring(1));
                if (p != null) tex = V.skinTexture(p.getSkin());
            }
            if (tex == null && name.equals(me())) {
                String own = Bridge.skinInfo();
                if (own != null) tex = net.minecraft.resources.Identifier.parse(own.substring(0, own.indexOf('|')));
            }
        } catch (Throwable ignored) {}
        if (tex == null) {
            Ui.fill(x, y, s, s, 0xFFB98A6A);
            Ui.fill(x, y, s, Math.max(1, s / 4), 0xFF3B2414);
            int e = Math.max(1, s / 8);
            Ui.fill(x + e, y + s / 2, e * 2, e, 0xFFFFFFFF);
            Ui.fill(x + s - 3 * e, y + s / 2, e * 2, e, 0xFFFFFFFF);
            Ui.fill(x + 2 * e, y + s / 2, e, e, 0xFF4A3A8A);
            Ui.fill(x + s - 3 * e, y + s / 2, e, e, 0xFF4A3A8A);
            return;
        }
        Ui.g.pose().pushMatrix();
        Ui.g.pose().translate(x, y);
        Ui.g.pose().scale(s / 8f, s / 8f);
        Ui.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, 0, 0, 8, 8, 8, 8, 64, 64);
        Ui.g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, 0, 0, 40, 8, 8, 8, 64, 64);
        Ui.g.pose().popMatrix();
    }
}
