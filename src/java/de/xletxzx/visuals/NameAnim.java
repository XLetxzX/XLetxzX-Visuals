package de.xletxzx.visuals;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Extras > Animated Names: your own name drawn letter by letter in colours that move all the time (a wave through
 * as many colours as you like) - above your head (F5) and in the tab list. Only the name itself is painted; rank /
 * clan text of the server around it keeps its own colours.
 *
 * FPS: the painted name is made at most 25 times a second and only when something changed; every other frame gets
 * the same finished text back (no new objects, no colour maths).
 */
public final class NameAnim {
    private NameAnim() {}

    public static final String[] STYLES = {"Wave", "Rainbow", "Pulse", "Shine", "Bounce", "Static"};
    public static final String[] DIRS = {"Right", "Left"};
    /** {name, colours...} - quick colour sets */
    public static final Object[][] PRESETS = {
        {"Gold", new int[]{0xFFB8860B, 0xFFFFE27A, 0xFFFFF6C8}},
        {"Fire", new int[]{0xFFFF2B1F, 0xFFFF8A1F, 0xFFFFD23D}},
        {"Ocean", new int[]{0xFF0F4BFF, 0xFF2BA8FF, 0xFF3DF2FF}},
        {"Candy", new int[]{0xFFFF4FD8, 0xFFFF9BD5, 0xFF9B6BFF}},
        {"Aurora", new int[]{0xFF3DF2A0, 0xFF3DB8FF, 0xFFB07CFF}},
        {"Sunset", new int[]{0xFFFF3B6B, 0xFFFF8A3D, 0xFFFFD23D}},
        {"Toxic", new int[]{0xFF19B83A, 0xFFB6FF3D}},
        {"Ice", new int[]{0xFF6EC8FF, 0xFFFFFFFF}},
        {"Blood", new int[]{0xFF5A000C, 0xFFFF2B3D}},
        {"Night", new int[]{0xFF2B1A8F, 0xFF4A2BFF, 0xFFFF4FD8}},
        {"Mint", new int[]{0xFF00C9A7, 0xFFC4FCEF}},
        {"Galaxy", new int[]{0xFF6A00FF, 0xFFFF00C8, 0xFF00E5FF, 0xFFFFFFFF}},
        {"Rainbow", new int[]{0xFFFF3B3B, 0xFFFF9A2E, 0xFFFFE93D, 0xFF3DDC5A, 0xFF3D8BFF, 0xFFB45CFF}}};

    public static final int MAX_COLS = 6;

    public static Config.Names cfg() { return Config.get().names; }

    /** The owner (Owner jar) and players with the role "Premium" can make an animated name; everyone with the mod sees it. */
    public static boolean canUse() { return OnlineCounter.ownerBuild() || premium(); }

    /** This account is linked and has the Discord role "Premium" (user 2026-12-24): all animated names, all overlays, Premium textures. */
    public static boolean premium() {
        Config c = Config.get();
        return c.dcPremium && c.dcLinked && (c.dcPremiumUntil <= 0 || System.currentTimeMillis() < c.dcPremiumUntil);   // 3 months, then it is over
    }

    /** The answer of the online server. Whoever had the Member name on keeps it as the first animated name. */
    static void setPremium(boolean on) {
        Config c = Config.get();
        if (on == c.dcPremium) return;
        c.dcPremium = on;
        if (on && !OnlineCounter.ownerBuild() && c.names.member && !c.names.anim) { setMember(c.names); c.names.anim = true; }
    }

    /** The things for the role "Linked" (Member name, Linked textures) can be used: linked players and the owner. */
    public static boolean unlocked() { return canUse() || linked(); }

    /** This account is linked with our Discord (the online server says so, see OnlineCounter). */
    public static boolean linked() { return Config.get().dcLinked; }

    /** "Member" (user 2026-12-24): a gradient from light grey to nearly black that glides slowly to one side and back
     *  (all letters together, no wave, no jumping). Nothing can be changed. */
    static final int[] MEMBER_COLS = {0xFFDADCE0, 0xFF85888F, 0xFF33353B};
    private static final Config.Names MEMBER = new Config.Names();
    static { MEMBER.anim = true; setMember(MEMBER); }

    /** Gives these settings the look "Member" (the owner can pick it too). */
    static void setMember(Config.Names n) {
        n.animStyle = 5; n.animColors = true; n.animMove = false; n.animBold = false; n.animItalic = false;
        n.animCols = new ArrayList<>();
        for (int c : MEMBER_COLS) n.animCols.add(c);
    }

    static boolean isMember(Config.Names n) {
        if (n.animStyle != 5 || !n.animColors || n.animMove || n.animCols == null || n.animCols.size() != MEMBER_COLS.length) return false;
        for (int k = 0; k < MEMBER_COLS.length; k++) if (n.animCols.get(k) != MEMBER_COLS[k]) return false;
        return true;
    }

    static Config.Names memberLook() { return MEMBER; }

    /** "Member": where in the gradient a letter is (f 0..1 = its place in the name). Six seconds there and back. */
    private static double memberAt(double f, double t) {
        return 0.62 * f + 0.38 * (0.5 - 0.5 * Math.cos(t * Math.PI / 3));
    }

    /** The look of your own name right now, null = normal name. */
    static Config.Names selfCfg() {
        if (canUse()) return cfg().anim ? cfg() : null;
        return linked() && cfg().member ? MEMBER : null;
    }

    /** Your own name is painted. */
    public static boolean selfOn() { return selfCfg() != null; }

    /**
     * The animation settings for this player's name, or null = normal name. Yourself: your own settings (Owner jar).
     * The owner seen by others with the mod: the settings the owner's game sent to the online server.
     * Players with the role "Linked" who switched it on: the Member gradient.
     */
    public static Config.Names forPlayer(String name, boolean self) {
        if (self) return selfCfg();
        if (OnlineCounter.isOwnerName(name)) {
            Config.Names o = OnlineCounter.ownerAnim();
            return o != null && o.anim ? o : null;
        }
        Config.Names look = OnlineCounter.look(name);   // Premium players: what they made themselves
        if (look != null) return look;
        return OnlineCounter.isMember(name) ? MEMBER : null;
    }

    /** The colours of the wave (at least 2). */
    public static List<Integer> cols() { return cols(cfg()); }

    static List<Integer> cols(Config.Names c) {
        if (c.animCols == null) c.animCols = new ArrayList<>();
        if (c.animCols.size() < 2) { c.animCols.clear(); c.animCols.add(c.animC1); c.animCols.add(c.animC2); }
        return c.animCols;
    }

    /** f 0..1 around the colour circle (the last colour goes back into the first: no hard edge in the wave). */
    private static int ring(List<Integer> cs, double f) {
        int n = cs.size();
        f = f - Math.floor(f);
        double p = f * n;
        int a = (int) p % n, b = (a + 1) % n;
        double k = p - Math.floor(p);
        // 2026-12-21: straight blend (the old soft curve made the colours stand still in bands - not clean)
        return mix(cs.get(a), cs.get(b), k);
    }

    /** f 0..1 from the first to the last colour (no way back). */
    private static int line(List<Integer> cs, double f) {
        int n = cs.size();
        f = Math.max(0, Math.min(1, f)) * (n - 1);
        int a = Math.min(n - 2, (int) f);
        return mix(cs.get(a), cs.get(a + 1), f - a);
    }

    /**
     * Style "Wave" (user 2026-12-22): ONE soft wave runs over the name from one side to the other, a very short rest,
     * then it comes back from the other side. 0 = letter at rest, 1 = top of the wave. Letters and colours use the same
     * value, so they always belong together. Direction = the side it starts from.
     */
    static double crest(Config.Names c, int i, int n, double t) {
        double sp = Math.max(5, c.animSpeed) / 100.0;
        double run = 2.2 / sp, rest = 0.35 / sp;                 // seconds
        double half = Math.max(2.4, c.animWave / 2.0 + 1.4);     // letters from the top of the wave to its end
        double p = t % (2 * (run + rest));
        boolean back = p >= run + rest;
        if (back) p -= run + rest;
        if (p >= run) return 0;
        double head = -half + p / run * (n - 1 + 2 * half);      // starts and ends outside the name: no jump
        if (back != (c.animDir == 1)) head = n - 1 - head;
        double d = Math.abs(i - head) / half;
        return d >= 1 ? 0 : 0.5 + 0.5 * Math.cos(Math.PI * d);
    }

    /** The colour of letter i of n letters at time t (seconds). */
    static int color(Config.Names c, List<Integer> cs, int i, int n, double t) {
        double sp = Math.max(5, c.animSpeed) / 100.0;   // 100 % = normal
        double wave = Math.max(2, c.animWave);           // letters per wave
        double dir = c.animDir == 1 ? -1 : 1;
        double tt = t * sp;
        switch (c.animStyle) {
            case 1: {   // clean rainbow (2026-12-21): the whole rainbow fits over the name, clear colours, runs smoothly
                double per = 300.0 / Math.max(6, n);             // red ... violet over the name
                double h = (i * per - dir * tt * 35.0) / 360.0;   // slow and calm (user 2026-12-21): one round in ~10 s
                return 0xFF000000 | java.awt.Color.HSBtoRGB((float) (h - Math.floor(h)), 0.78f, 1f);
            }
            case 2:     // the whole name goes through all colours together
                return ring(cs, tt * 0.35);
            case 3: {   // first colour, a light shine (last colour) sweeps over it
                double span = n + wave;
                double head = ((tt * 12) % (span + 6)) - wave / 2;
                if (dir < 0) head = n - 1 - head;
                double d = Math.abs(i - head) / (wave / 3);
                double f = d < 1 ? 1 - d : 0;
                return mix(cs.get(0), cs.get(cs.size() - 1), f * f * (3 - 2 * f));
            }
            case 4: {   // bounce: the colours slide from the first to the last and back
                double f = 0.5 + 0.5 * Math.sin((i / wave) * Math.PI * 2 - dir * tt * 3.0);
                return line(cs, f);
            }
            case 5:     // static gradient over the name, no movement
                if (isMember(c)) return line(cs, memberAt(n <= 1 ? 0 : i / (double) (n - 1), t));
                return line(cs, n <= 1 ? 0 : i / (double) (n - 1));
            default:    // wave (2026-12-22): calm first colour, the crest of the wave shines up to the last colour
                return line(cs, crest(c, i, n, t));
        }
    }

    /** Paints a plain text with the animation (new text every call - use paintCached for things drawn every frame). */
    public static MutableComponent paint(String s, Style base) { return paint(s, base, cfg()); }

    static MutableComponent paint(String s, Style base, Config.Names c) {
        List<Integer> cs = cols(c);
        MutableComponent out = Component.empty();
        double t = System.currentTimeMillis() / 1000.0;
        int n = s.codePointCount(0, s.length());
        Style st0 = base;
        if (c.animBold) st0 = st0.withBold(true);
        if (c.animItalic) st0 = st0.withItalic(true);
        int h = c.animMove ? Math.max(0, Math.min(4, c.animHeight)) : 0;
        int i = 0;
        for (int k = 0; k < s.length(); ) {
            int cp = s.codePointAt(k);
            Style st = letter(st0, cp, i, n, t, c, cs, h);
            out.append(Component.literal(new String(Character.toChars(cp))).setStyle(st));
            k += Character.charCount(cp);
            i++;
        }
        return out;
    }

    /** The style of letter i of n (code point cp): colour + how high it stands. h = height of the wave in pixels, 0 = no movement. */
    private static Style letter(Style st0, int cp, int i, int n, double t, Config.Names c, List<Integer> cs, int h) {
        Style st = c.animColors ? st0.withColor(TextColor.fromRgb(color(c, cs, i, n, t) & 0xFFFFFF)) : st0;   // style off: own colour
        // letters go up and down in a wave: the same Minecraft letters, drawn 1 - 4 pixels lower (fonts xletxzx:wave1-4)
        if (h > 0 && cp < 128 && (Character.isLetterOrDigit(cp) || cp == '_')) {
            double sp = Math.max(5, c.animSpeed) / 100.0, wave = Math.max(2, c.animWave), dir = c.animDir == 1 ? -1 : 1;
            // style "Wave": the letters rise with the wave in quarter pixels (fonts xletxzx:rise1-16, GlyphRiseMixin)
            int up = c.animStyle == 0 ? (int) Math.round(crest(c, i, n, t) * h * 4) : 0;
            if (up > 0) st = st.withFont(RISE[up]);
            int d = c.animStyle == 0 ? 0
                : c.animStyle == 1
                // style "Rainbow": the letters go up and down slowly and calmly (0.55 apart, one round every ~4.5 s)
                ? (int) Math.round((0.5 - 0.5 * Math.sin(t * 500.0 / 360.0 * sp - dir * i * 0.55)) * h)
                : (int) Math.round((0.5 - 0.5 * Math.sin(i / wave * Math.PI * 2 - dir * t * sp * 4.0)) * h);
            if (d > 0) st = st.withFont(WAVE[d]);
        }
        return st;
    }

    // ---------------------------------------------------------------- chat (2026-12-22)
    private static final int[] NONE = {};
    /** finished chat line -> {start of the name, whose name, ...}; looked up once per line, forgotten with the line */
    private static final Map<net.minecraft.util.FormattedCharSequence, int[]> CHAT = new java.util.WeakHashMap<>();
    private static String chatNames = "";
    private record Who(String name, Config.Names look) {}
    private static List<Who> who = List.of();
    private static long whoAt;

    /** Whose names are painted in the chat: yourself, the owner and the players with the Member gradient. */
    private static List<Who> who() {
        long now = System.currentTimeMillis();
        if (now - whoAt < 250) return who;
        whoAt = now;
        List<Who> l = new ArrayList<>();
        Config.Names me = selfCfg(), owner = OnlineCounter.ownerBuild() ? null : OnlineCounter.ownerAnim();
        String my = net.minecraft.client.Minecraft.getInstance().getUser().getName();
        if (me != null && my != null && !my.isEmpty()) l.add(new Who(my, me));
        if (owner != null && owner.anim) l.add(new Who(OnlineCounter.OWNER_NAME, owner));
        for (Map.Entry<String, Config.Names> e : OnlineCounter.looks().entrySet())
            if (l.size() < 60 && !e.getKey().equalsIgnoreCase(my) && !OnlineCounter.isOwnerName(e.getKey())) l.add(new Who(e.getKey(), e.getValue()));
        for (String m : OnlineCounter.members())
            if (l.size() < 60 && !m.equalsIgnoreCase(my) && !OnlineCounter.isOwnerName(m) && OnlineCounter.look(m) == null) l.add(new Who(m, MEMBER));
        StringBuilder sb = new StringBuilder();
        for (Who w : l) sb.append(w.name).append('\n');
        if (!sb.toString().equals(chatNames)) { CHAT.clear(); chatNames = sb.toString(); }
        return who = l;
    }

    /**
     * A line of the chat, called by GuiMessageLineMixin every time it is drawn: the names of who() in it are painted,
     * for everybody with the mod. Lines without such a name come back unchanged. The width stays the same (no bold here),
     * so line breaks and clicks still fit; at most 2 pixels high, so it never runs into the line above.
     */
    public static net.minecraft.util.FormattedCharSequence chatLine(net.minecraft.util.FormattedCharSequence line) {
        try {
            if (line == null) return null;
            final List<Who> names = who();
            if (names.isEmpty()) return line;
            int[] found = CHAT.get(line);
            if (found == null) CHAT.put(line, found = find(line, names));
            if (found.length == 0) return line;
            final int[] at = found;
            final double t = System.currentTimeMillis() / 1000.0;
            return sink -> {
                final int[] pos = {0};
                return line.accept((index, style, cp) -> {
                    int p = pos[0]++;
                    for (int k = 0; k < at.length; k += 2) {
                        Who w = names.get(at[k + 1]);
                        int n = w.name.length();
                        if (p < at[k] || p >= at[k] + n) continue;
                        Config.Names c = w.look;
                        return sink.accept(index, letter(style, cp, p - at[k], n, t, c, cols(c), c.animMove ? Math.max(0, Math.min(2, c.animHeight)) : 0), cp);
                    }
                    return sink.accept(index, style, cp);
                });
            };
        } catch (Throwable e) {
            return line;
        }
    }

    private static int[] find(net.minecraft.util.FormattedCharSequence line, List<Who> names) {
        StringBuilder sb = new StringBuilder();
        line.accept((index, style, cp) -> { sb.append(cp < 0x10000 ? (char) cp : ' '); return true; });   // one char per letter
        String s = sb.toString();
        List<Integer> l = new ArrayList<>();
        for (int w = 0; w < names.size(); w++) for (int p : find(s, names.get(w).name)) { l.add(p); l.add(w); }
        return l.isEmpty() ? NONE : l.stream().mapToInt(Integer::intValue).toArray();
    }
    /** Where the name stands in the line as a whole word ("XLetxzX2" is somebody else). */
    private static int[] find(String s, String name) {
        List<Integer> l = new ArrayList<>();
        for (int k = 0; k + name.length() <= s.length(); k++) {
            if (!s.regionMatches(true, k, name, 0, name.length())) continue;
            int e = k + name.length();
            if (k > 0 && word(s.charAt(k - 1)) || e < s.length() && word(s.charAt(e))) continue;
            l.add(k);
            k = e - 1;
        }
        return l.isEmpty() ? NONE : l.stream().mapToInt(Integer::intValue).toArray();
    }

    private static boolean word(char ch) { return ch < 128 && (Character.isLetterOrDigit(ch) || ch == '_'); }

    //#if MC >= 1.21.9
    private static final net.minecraft.network.chat.FontDescription[] WAVE = new net.minecraft.network.chat.FontDescription[5], RISE = new net.minecraft.network.chat.FontDescription[17];
    //#else
    //$$ private static final net.minecraft.resources.Identifier[] WAVE = new net.minecraft.resources.Identifier[5], RISE = new net.minecraft.resources.Identifier[17];
    //#endif
    static { for (int d = 1; d <= 4; d++) WAVE[d] = V.font(net.minecraft.resources.Identifier.fromNamespaceAndPath("xletxzx", "wave" + d)); }
    static { for (int d = 1; d <= 16; d++) RISE[d] = V.font(net.minecraft.resources.Identifier.fromNamespaceAndPath("xletxzx", "rise" + d)); }

    // ---------------------------------------------------------------- cache (FPS)
    private static final int STEP_MS = 25;   // 40 new pictures a second (2026-12-21: smoother), still costs nearly nothing
    /** plain text + name -> {time step, settings, input, result} */
    private static final Map<String, Object[]> CACHE = new HashMap<>();

    private static int settingsKey(Config.Names c) {
        int h = c.animStyle * 31 + c.animSpeed;
        h = h * 31 + c.animWave;
        h = h * 31 + c.animDir;
        h = h * 31 + c.animHeight;        h = h * 31 + (c.animColors ? 1 : 0) + (c.animMove ? 2 : 0);
        h = h * 31 + (c.animBold ? 1 : 0) + (c.animItalic ? 2 : 0);
        return h * 31 + cols(c).hashCode();
    }

    /**
     * The same text, but the player's name in it is painted (rank / clan parts keep their style). When the name
     * is not in the text (nick ...), the whole text is painted. Made again at most every 40 ms.
     */
    public static Component apply(Component text, String name) { return apply(text, name, selfCfg()); }

    public static Component apply(Component text, String name, Config.Names c) {
        if (text == null || c == null) return text;
        try {
            boolean member = isMember(c), still = !member && (!c.animColors || c.animStyle == 5) && (!c.animMove || c.animHeight <= 0);
            long step = still ? 0 : System.currentTimeMillis() / (c.animStyle == 0 ? 12 : member ? 50 : STEP_MS);   // static + no wave: never again
            String plain = text.getString();
            String key = plain + "\u0000" + name;
            int sk = settingsKey(c);
            Object[] e = CACHE.get(key);
            if (e != null && (Long) e[0] == step && (Integer) e[1] == sk) return (Component) e[3];
            Component out = apply0(text, plain, name, c);
            if (CACHE.size() > 120) CACHE.clear();   // (many players can have the Member name)
            CACHE.put(key, new Object[]{step, sk, text, out});
            return out;
        } catch (Throwable t) {
            return text;
        }
    }

    private static Component apply0(Component text, String plain, String name, Config.Names c) {
        int at = name == null || name.isEmpty() ? -1 : plain.toLowerCase(java.util.Locale.ROOT).indexOf(name.toLowerCase(java.util.Locale.ROOT));
        if (at < 0) return paint(plain, Style.EMPTY, c);
        final int from = at, to = at + name.length();
        MutableComponent out = Component.empty();
        final int[] pos = {0};
        final StringBuilder nameBuf = new StringBuilder();
        final Style[] nameStyle = {Style.EMPTY};
        text.visit((style, str) -> {
            int s0 = pos[0], s1 = s0 + str.length();
            // part before the name, the name part, part after the name
            int a = Math.max(s0, Math.min(s1, from)), b = Math.max(s0, Math.min(s1, to));
            if (a > s0) out.append(Component.literal(str.substring(0, a - s0)).setStyle(style));
            if (b > a) {
                if (nameBuf.length() == 0) nameStyle[0] = style;
                nameBuf.append(str, a - s0, b - s0);
                if (b == to) out.append(paint(nameBuf.toString(), c.animColors ? nameStyle[0].withColor((TextColor) null) : nameStyle[0], c));
            }
            if (s1 > b) out.append(Component.literal(str.substring(b - s0)).setStyle(style));
            pos[0] = s1;
            return java.util.Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    static int mix(int a, int b, double f) {
        f = Math.max(0, Math.min(1, f));
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * f);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * f);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
