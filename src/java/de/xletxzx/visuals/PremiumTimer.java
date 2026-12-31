package de.xletxzx.visuals;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * The timer in the Settings (user 2026-12-31): how long the role "Premium" still runs, with rolling numbers down to the second.
 * Premium is for 3 months, the Discord bot knows the end and the online server sends the time left (Config.dcPremiumUntil).
 * Drawn only while the Settings page is open, so it costs nothing in the game.
 */
public final class PremiumTimer {
    private PremiumTimer() {}

    private static final long SEC = 1000L, MIN = 60 * SEC, HOUR = 60 * MIN, DAY = 24 * HOUR;
    /** The bar is full with 3 months left. */
    private static final long FULL = 92 * DAY;
    /** Only in the Owner jar: an example, because the owner's Premium has no end. */
    private static final long DEMO = System.currentTimeMillis() + 89 * DAY + 23 * HOUR + 59 * MIN;
    private static final String[] UNITS = {"Days", "Hours", "Min", "Sec"};
    private static final int LILAC = 0xFFD9A0FF, GOLD = 0xFFFFC857, RED = 0xFFFF5A6A;

    private static long dateOf;
    private static String date = "";

    /** Draws the card at x / y and returns its height (0 = this player has nothing to see here). */
    public static int draw(GuiGraphics g, Font font, int x, int y, int w) {
        Config c = Config.get();
        long now = System.currentTimeMillis(), end = c.dcPremiumUntil;
        boolean demo = OnlineCounter.ownerBuild();
        if (demo) end = DEMO;
        else if (end == 0 || !c.dcLinked) return 0;                       // no Premium, or the server does not know the time
        else if (end < 0 && !c.dcPremium) return 0;
        else if (end > 0 && now - end > 14 * DAY) return 0;               // over for a long time
        if (end < 0) return note(g, font, x, y, w, "Premium", "Your Premium has no end.", LILAC, now);
        long left = end - now;
        if (left <= 0) return note(g, font, x, y, w, "Premium is over", "5 euro for 3 more months: just open a General Support ticket on our Discord.", RED, now);

        int col = left < DAY ? RED : left < 7 * DAY ? GOLD : LILAC, h = 84;
        card(g, x, y, w, h, col, now);
        Emoji.draw(g, "gem", x + 7, y + 5, 12);
        g.drawString(font, Component.literal(Tr.t("Premium")), x + 23, y + 7, 0xFFFFFFFF, false);
        String r = Tr.t(demo ? "Preview" : "Time left");
        g.drawString(font, Component.literal(r), x + w - 8 - font.width(r), y + 7, demo ? GOLD : 0xFF9A9AB4, false);

        int gap = 4, bw = (w - 16 - 3 * gap) / 4, by = y + 21, bh = 36;
        long[] v = {left / DAY, left / HOUR % 24, left / MIN % 60, left / SEC % 60};
        long before = left + SEC;                                         // what stood here one second ago
        long[] o = {before / DAY, before / HOUR % 24, before / MIN % 60, before / SEC % 60};
        float age = (SEC - 1 - left % SEC) / 320f;                        // 0 - 1: the numbers roll in the first third of a second
        for (int i = 0; i < 4; i++) {
            int bx = x + 8 + i * (bw + gap);
            XTitleScreen.round(g, bx, by, bw, bh, 5, 0x5A000000, false);
            XTitleScreen.round(g, bx, by, bw, bh, 5, alpha(col, i == 3 ? 70 + (int) (90 * Math.max(0f, 1f - age)) : 60), true);
            number(g, font, v[i], o[i], bx + bw / 2f, by + 5, age);
            String u = Tr.t(UNITS[i]);
            g.drawString(font, Component.literal(u), bx + (bw - font.width(u)) / 2, by + 25, 0xFF9A9AB4, false);
        }

        // how much of the 3 months is left, with a light that runs over it
        int px = x + 8, py = y + 62, pw = w - 16;
        XTitleScreen.round(g, px, py, pw, 4, 2, 0x40FFFFFF, false);
        int fw = Math.max(4, (int) (pw * Math.min(1.0, left / (double) FULL)));
        XTitleScreen.round(g, px, py, fw, 4, 2, col, false);
        int sx = (int) (now % 2600 / 2600f * (fw + 28)) - 14;
        for (int i = -7; i <= 7; i++) if (sx + i > 0 && sx + i < fw - 1) g.fill(px + sx + i, py + 1, px + sx + i + 1, py + 3, (int) (170 * (1 - Math.abs(i) / 8f)) << 24 | 0xFFFFFF);

        if (dateOf != end) { dateOf = end; date = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").format(Instant.ofEpochMilli(end).atZone(ZoneId.systemDefault())); }
        String s = Tr.t("Ends on") + " " + date;
        if (font.width(s) > w - 12) s = date;
        g.drawString(font, Component.literal(s), x + (w - font.width(s)) / 2, y + 71, 0xFFB8B8CC, false);
        return h;
    }

    /** Two digits (or three for the days), each one rolls up only when it changes. */
    private static void number(GuiGraphics g, Font font, long now, long old, float cx, int y, float age) {
        String a = now < 10 ? "0" + now : String.valueOf(now), b = old < 10 ? "0" + old : String.valueOf(old);
        int dw = font.width("0"), n = a.length();
        float p = Math.min(1f, Math.max(0f, age)), e = 1f - (1f - p) * (1f - p) * (1f - p);
        g.pose().pushMatrix();
        g.pose().translate((float) Math.round(cx - n * dw), (float) y);
        g.pose().scale(2f, 2f);
        for (int i = 0; i < n; i++) {
            char d = a.charAt(i), q = b.length() == n ? b.charAt(i) : d;
            int x = i * dw + (dw - font.width(String.valueOf(d))) / 2;
            if (d == q || e >= 1f) { g.drawString(font, Component.literal(String.valueOf(d)), x, 0, 0xFFFFFFFF, false); continue; }
            digit(g, font, q, x, -5f * e, 1f - e);
            digit(g, font, d, x, 5f * (1f - e), e);
        }
        g.pose().popMatrix();
    }

    private static void digit(GuiGraphics g, Font font, char c, int x, float dy, float vis) {
        int al = (int) (255 * vis);
        if (al < 12) return;                                              // nearly invisible text would be drawn solid
        g.pose().pushMatrix();
        g.pose().translate(0f, dy);
        g.drawString(font, Component.literal(String.valueOf(c)), x, 0, al << 24 | 0xFFFFFF, false);
        g.pose().popMatrix();
    }

    /** A small card with one text. */
    private static int note(GuiGraphics g, Font font, int x, int y, int w, String title, String text, int col, long now) {
        var lines = font.split(Component.literal(Tr.t(text)), w - 16);
        int h = 26 + lines.size() * 10;
        card(g, x, y, w, h, col, now);
        Emoji.draw(g, "gem", x + 7, y + 5, 12);
        g.drawString(font, Component.literal(Tr.t(title)), x + 23, y + 7, 0xFFFFFFFF, false);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x + 8, y + 21 + i * 10, 0xFFCCCCDD, false);
        return h;
    }

    private static void card(GuiGraphics g, int x, int y, int w, int h, int col, long now) {
        float breath = 0.5f + 0.5f * (float) Math.sin(now % 3600 / 3600.0 * Math.PI * 2);
        XTitleScreen.round(g, x, y, w, h, 7, 0x8C0C0E16, false);
        XTitleScreen.round(g, x, y, w, h, 7, alpha(col, 12), false);
        XTitleScreen.round(g, x, y, w, h, 7, alpha(col, 90 + (int) (80 * breath)), true);
    }

    private static int alpha(int col, int a) { return Math.max(0, Math.min(255, a)) << 24 | (col & 0xFFFFFF); }
}
