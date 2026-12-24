package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Extras > Games > Giveaway: you give away the item in your hand. Whoever pays you 1 dollar or more with /pay is in
 * (user 2026-12-24, before: a word in the chat), everybody once. At the end the mod draws a random winner.
 */
public final class Giveaway {
    private Giveaway() {}

    public static Auction.State state = Auction.State.OFF;
    public static ItemStack item = ItemStack.EMPTY;
    public static long endAt, durationMs;
    public static final Set<String> PLAYERS = new LinkedHashSet<>();
    public static String winner;
    public static long lastJoin;

    public static boolean begin(Minecraft mc) {
        if (mc.player == null) return false;
        ItemStack h = mc.player.getMainHandItem();
        if (h == null || h.isEmpty()) return false;
        item = h.copy();
        durationMs = Math.max(10, Config.get().auction.gaSeconds) * 1000L;
        endAt = System.currentTimeMillis() + durationMs;
        PLAYERS.clear();
        winner = null;
        lastJoin = 0;
        state = Auction.State.RUNNING;
        return true;
    }

    /** Ends now and draws the winner. */
    public static void end() {
        if (state != Auction.State.RUNNING) return;
        state = Auction.State.ENDED;
        endAt = System.currentTimeMillis();
        draw();
        Auction.ping(Minecraft.getInstance(), true);
    }

    /** A (new) random winner out of everyone who joined. */
    public static void draw() {
        List<String> l = new ArrayList<>(PLAYERS);
        if (l.size() > 1 && winner != null) l.remove(winner);   // draw again = somebody else
        winner = l.isEmpty() ? null : l.get(new java.util.Random().nextInt(l.size()));
    }

    public static void tick() {
        if (state == Auction.State.RUNNING && System.currentTimeMillis() >= endAt) end();
    }

    public static long left() { return state == Auction.State.RUNNING ? Math.max(0, endAt - System.currentTimeMillis()) : 0; }

    /** Every chat line goes through here: a payment to you of at least 1 dollar = this player is in. */
    public static void onChat(String raw) {
        if (state != Auction.State.RUNNING || raw == null || raw.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Auction.Found f = Auction.parse(raw, Auction.onlineNames(mc), mc.player.getGameProfile().name());
        if (f != null && f.amount >= 1) join(f.name);
    }

    static void join(String name) {
        if (PLAYERS.add(name)) { lastJoin = System.currentTimeMillis(); Auction.ping(Minecraft.getInstance(), false); }
    }
}
