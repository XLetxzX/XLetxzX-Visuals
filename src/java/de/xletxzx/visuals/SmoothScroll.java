package de.xletxzx.visuals;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

/**
 * Extras > Smooth Scroll (user 2026-12-31): one notch of the mouse wheel is not one jump any more, the way is spread
 * over the next frames (fast at first, then softer). For the pages of our menu and for Minecraft's own lists
 * (SmoothListMixin). Places that scroll in whole rows: Glide. Switched off, everything moves exactly as before.
 */
public final class SmoothScroll {
    private SmoothScroll() {}

    /** One list that is still gliding. */
    static final class Run {
        double left, rest;       // way still to go / part of a point that was not moved yet
        final boolean whole;     // our pages count in whole points, Minecraft's lists do not
        DoubleConsumer move;
        Run(boolean whole) { this.whole = whole; }

        void add(double way) {
            if (left != 0 && Math.signum(way) != Math.signum(left)) { left = 0; rest = 0; }   // other direction: turn round at once
            left += way;
        }

        /** Moves on by dt seconds. true = arrived. The sum of all steps is always the whole way. */
        boolean step(double dt) {
            double s = left * (1 - Math.exp(-dt * 16)), min = 45 * dt;   // never slower than 45 points a second: no crawling at the end
            if (Math.abs(s) < min) s = Math.signum(left) * min;
            boolean end = Math.abs(s) >= Math.abs(left);
            if (end) s = left;
            left -= s;
            if (!whole) { move.accept(s); return end; }
            rest += s;
            long n = end ? Math.round(rest) : (long) rest;
            rest -= n;
            if (n != 0) move.accept(n);
            return end;
        }
    }

    private static final Map<Object, Run> RUNS = new LinkedHashMap<>();
    private static final Mouse.Poll LEFT = new Mouse.Poll(0);
    private static final boolean OTHER = FabricLoader.getInstance().isModLoaded("smoothscroll");   // that mod already does Minecraft's lists
    private static java.lang.ref.WeakReference<Object> shown = new java.lang.ref.WeakReference<>(null);
    private static boolean held;
    private static long last;

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (shown.get() != screen) { shown = new java.lang.ref.WeakReference<>(screen); RUNS.clear(); }   // only another screen stops it, not a rebuilt one
            ScreenEvents.afterRender(screen).register((sc, g, mx, my, dt) -> frame());
        });
    }

    public static boolean on() {
        return Config.get().smooth.on;
    }
    public static boolean lists() { return on() && !OTHER; }

    /** A page of our menu was scrolled by d points; move gets the points of every step. */
    public static void page(String id, double d, IntConsumer move) {
        if (!on()) { move.accept((int) d); return; }
        add(id, d, true, v -> move.accept((int) v));
    }

    /** One of Minecraft's lists. */
    public static void list(Object list, double way, DoubleConsumer move) { add(list, way, false, move); }

    private static void add(Object id, double way, boolean whole, DoubleConsumer move) {
        if (way == 0) return;
        if (RUNS.isEmpty()) { last = System.nanoTime(); held = true; }   // held: only a new click stops it
        Run r = RUNS.computeIfAbsent(id, k -> new Run(whole));
        r.move = move;
        r.add(way);
    }

    private static void frame() {
        if (RUNS.isEmpty()) return;   // nothing glides: no work at all
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - last) / 1e9);
        last = now;
        boolean d = LEFT.down();
        if (d && !held) RUNS.clear();   // a click stops it: another page opens or the scroll bar is pulled
        held = d;
        for (Map.Entry<Object, Run> e : new ArrayList<>(RUNS.entrySet())) {
            if (e.getValue().step(dt)) RUNS.remove(e.getKey(), e.getValue());
        }
    }
}
