package de.xletxzx.visuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Online counter. Only when the player allowed it (Settings > Protection): at game start and then every
 * 20 seconds while the game is open, the Minecraft name and the mod version are sent to the counter. Switching it off removes the name.
 * The owner (with the owner key in the local config) can see how many players are online and who.
 */
public final class OnlineCounter {
    private OnlineCounter() {}

    static final String URL = "https://xletxzx-online.xletxzx-xletxzx.workers.dev";
    static final String VERSION = "2.0";
    /** every 20 s "I am still here" - the server counts you as offline 60 s after the last one ("live" versions) */
    // 2026-12-20: the free Cloudflare plan allows 100,000 requests a day for ALL players together - 5 s pings and a
    // 1 s owner list used 67,000 by the afternoon. Now: ping every 30 s (the server counts you online for 60 s),
    // owner list every 10 s, mod-icon check every 30 s.
    // 2026-12-20 evening (user, limit reached): EVERYTHING only every 3 minutes - ping, owner list and mod-icon check.
    // The ping no longer says " live", so the server counts you online for 10 minutes after the last one.
    private static final long PING_MS = 3 * 60 * 1000L, OWNER_MS = 3 * 60 * 1000L;
    private static boolean inWorld;
    /** true from the first report after the game started until the game is closed */
    private static volatile boolean reported;

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    private static final AtomicBoolean busy = new AtomicBoolean();
    private static volatile long lastPing, lastOwner;
    private static volatile int online = -1, total = -1, allTime = -1;
    private static volatile List<String> names = new ArrayList<>();

    static void tick(Minecraft mc) {
        try { CreatorCodes.tick(); } catch (Throwable ignored) {}
        Config.Privacy p = Config.get().privacy;
        long now = System.currentTimeMillis();
        boolean world = mc.player != null && mc.level != null;
        // 2026-12-21 (user): joining a world sends NOTHING extra - report and mod-icon check stay in their 3-minute rhythm
        inWorld = world;
        lookAgain(mc.isWindowActive(), now);
        if (linkTries > 0 && now > linkAt) { linkTries--; linkAt = now + 35_000; checkLink(mc.getUser().getName()); }
        try { sendOwnerAnim(); } catch (Throwable ignored) {}
        try { emoteTick(mc); } catch (Throwable ignored) {}
        // online from the moment Minecraft is started (also in the main menu) until the game is closed
        if (p.online && now - lastPing > PING_MS) {
            lastPing = now;
            String name = mc.getUser().getName();
            String icon = ModLogo.key();   // which mod icon you picked: everybody with the mod sees it next to your name
            String look = (Config.get().dcLinked ? ",\"member\":" + memberOn() : "") + (NameAnim.premium() && !ownerBuild() ? ",\"look\":" + lookJson() : "");
            if (!async(() -> { if (ping("{\"name\":\"" + clean(name) + "\",\"version\":\"" + VERSION + " " + Updater.mcVersion() + "\",\"icon\":\"" + icon + "\",\"all\":true,\"list\":" + p.list + look + "}")) reported = true; else retrySoon(); })) lastPing = 0;   // busy: try again next tick
        }
    }

    // 2026-12-21 (user): leaving a world or closing the game sends NOTHING (no /bye) - the server shows you offline
    // by itself a few minutes after the last 3-minute report (Cloudflare request limit).

    // ---- Home > Playtime: who plays the most with the mod. Comes with the answer to the 3-minute report, no extra request.
    private static volatile String[] board;
    private static volatile long ownMs;
    private static volatile long answerAt;   // when the times came: from then on your own time counts on by itself
    private static boolean boardRead;
    /** Never null: right after the start the list of the last time is shown until the server answers (works without internet too). */
    static String[] board() {
        if (!boardRead) {
            boardRead = true;
            try { if (board == null && java.nio.file.Files.exists(boardFile())) readBoard(java.nio.file.Files.readString(boardFile()), false); } catch (Throwable ignored) {}
        }
        String[] b = board;
        if (b == null) return new String[0];
        long more = sinceAnswer();
        if (more < 60_000) return b;
        String me = clean(Minecraft.getInstance().getUser().getName()) + "\t";
        String[] r = b.clone();
        for (int i = 0; i < r.length; i++) if (r[i].startsWith(me)) r[i] = me + (Long.parseLong(r[i].substring(me.length())) + more);
        return r;
    }
    static long ownMs() { return ownMs + sinceAnswer(); }
    /** Your time since the last answer (the server counts at most the 3 minutes between two reports, so not more here). */
    private static long sinceAnswer() { return answerAt == 0 ? 0 : Math.max(0, Math.min(PING_MS, System.currentTimeMillis() - answerAt)); }
    private static java.nio.file.Path boardFile() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("xletxzx_playtime.json"); }

    /** The report. False = the server was not reached at all. */
    private static boolean ping(String json) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(URL + "/ping"))
                .timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json")
                .header("User-Agent", "XLetxzX-Visuals/" + VERSION)
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).build();
            HttpResponse<String> r = CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() == 200) readBoard(r.body(), true);
            return true;
        } catch (Exception e) { return false; }
    }

    static void readBoard(String body, boolean fresh) {
        try {
            if (body == null || !body.startsWith("{")) return;   // an older server only says "ok"
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            List<String> l = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("top")) {
                String n = clean(e.getAsJsonObject().get("name").getAsString());
                if (!n.isEmpty() && l.size() < 1000) l.add(n + "\t" + Math.max(0, e.getAsJsonObject().get("ms").getAsLong()));
            }
            ownMs = o.has("ms") ? Math.max(0, o.get("ms").getAsLong()) : 0;
            board = l.toArray(new String[0]);
            if (fresh && Config.get().privacy.online) {
                answerAt = System.currentTimeMillis();
                try { java.nio.file.Files.writeString(boardFile(), body); } catch (Exception ignored) {}   // for the next start
            }
        } catch (Exception ignored) {}   // the last list stays
    }

    private static int retries;
    /**
     * The first report of this game start did not reach the server (no internet yet): again in 15 s, at most 5 times,
     * so somebody who only plays for a moment is counted too. An answer of the server (also an error) is never
     * repeated early - so this costs no extra Cloudflare requests.
     */
    private static void retrySoon() {
        if (!reported && retries++ < 5) lastPing = System.currentTimeMillis() - PING_MS + 15_000;
    }

    /** Called when the player switches the counter off: their name is removed right away. */
    static void forget() {
        board = null;
        ownMs = 0;
        answerAt = 0;
        try { java.nio.file.Files.deleteIfExists(boardFile()); } catch (Exception ignored) {}
        try {
            String name = Minecraft.getInstance().getUser().getName();
            Thread t = new Thread(() -> post("/forget", "{\"name\":\"" + clean(name) + "\"}"), "XLetxzX-Online-Forget");
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) {}
        lastPing = 0;
    }

    /** Called when the player switches the counter on: report at once instead of in 20 seconds. */
    static void pingSoon() { lastPing = 0; }

    private static String ownerKey = "";
    private static long ownerRead;

    /** The owner key lives in its own file, only on the owner's PC: config/xletxzx_owner.key */
    private static String ownerKey() {
        long now = System.currentTimeMillis();
        if (now - ownerRead > 30_000) {
            ownerRead = now;
            try {
                java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("xletxzx_owner.key");
                ownerKey = java.nio.file.Files.exists(f) ? java.nio.file.Files.readString(f).trim() : "";
            } catch (Exception e) {
                ownerKey = "";
            }
        }
        return ownerKey;
    }

    /**
     * Only the Owner build of the mod contains the file xletxzx_owner_build.txt. The normal build never shows
     * the online list, even if someone copies the key file.
     */
    private static final boolean OWNER_BUILD = OnlineCounter.class.getResource("/xletxzx_owner_build.txt") != null;

    static boolean ownerBuild() { return OWNER_BUILD; }

    static boolean isOwner() { return OWNER_BUILD && !ownerKey().isEmpty(); }

    /** Number online (owner only, refreshed in the background every minute), -1 = unknown. */
    static int online() {
        if (!isOwner()) return -1;
        // (the normal build never asks the server for the list)
        long now = System.currentTimeMillis();
        if (now - lastOwner > OWNER_MS) {
            lastOwner = now;
            String key = ownerKey();
            async(() -> fetchOnline(key));
        }
        return online;
    }

    static int total() { return total; }

    /** Everyone who ever played with the mod (server number, -1 = the server does not know it yet). */
    static int allTime() { return allTime; }

    static List<String> names() { return names; }

    private static void fetchOnline(String key) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(URL + "/online"))
                .timeout(Duration.ofSeconds(8)).header("X-Owner-Key", key)
                .header("User-Agent", "XLetxzX-Visuals/" + VERSION).GET().build();
            HttpResponse<String> r = CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() != 200) { online = -1; return; }
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            List<String> n = new ArrayList<>();
            JsonArray a = o.getAsJsonArray("names");
            if (a != null) for (JsonElement e : a) n.add(e.getAsString());
            names = n;
            total = o.has("total") ? o.get("total").getAsInt() : -1;
            allTime = o.has("alltime") ? o.get("alltime").getAsInt() : -1;
            online = o.has("online") ? o.get("online").getAsInt() : n.size();
        } catch (Exception e) {
            online = -1;
        }
    }

    /** False = the server was not reached at all. */
    private static boolean post(String path, String json) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(URL + path))
                .timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json")
                .header("User-Agent", "XLetxzX-Visuals/" + VERSION)
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).build();
            CLIENT.send(req, HttpResponse.BodyHandlers.discarding());
            return true;
        } catch (Exception e) { return false; }
    }

    private static boolean async(Runnable r) {
        if (!busy.compareAndSet(false, true)) return false;
        Thread t = new Thread(() -> { try { r.run(); } finally { busy.set(false); } }, "XLetxzX-Online");
        t.setDaemon(true);
        t.start();
        return true;
    }

    // ---------------------------------------------------------------- linked with our Discord (role "Linked")
    /** Players on your server with the role "Linked" who switched the Member gradient on: lower case -> name. */
    private static volatile java.util.Map<String, String> members = java.util.Map.of();
    private static volatile int linkTries;
    private static volatile long linkAt;

    static boolean isMember(String name) { return name != null && Config.get().privacy.icons && members.containsKey(name.toLowerCase(java.util.Locale.ROOT)); }
    static java.util.Collection<String> members() { return Config.get().privacy.icons ? members.values() : java.util.List.of(); }

    /** Extras > Link was used: ask a few times (not longer) whether the bot has linked this account, so the page opens soon. */
    static void linkSoon() { linkAt = System.currentTimeMillis() + 12_000; linkTries = 4; }

    /**
     * A linked player comes back to the game window (maybe from Discord, after !unlink): ask once, at most every minute,
     * so everything of the role is gone at once and not only after the 3-minute check. Others never ask extra.
     */
    private static boolean wasActive = true;
    private static long lookedAt;
    private static void lookAgain(boolean active, long now) {
        boolean back = active && !wasActive;
        wasActive = active;
        if (!back || !Config.get().dcLinked || linkTries > 0 || now - lookedAt < 60_000) return;
        lookedAt = now; linkAt = now + 3_000; linkTries = 1;
    }

    /** "link" in an answer of /check = this account is linked. An older server does not say it: nothing changes. */
    private static void readLink(JsonObject o) {
        if (!o.has("link")) return;
        boolean l = o.get("link").getAsBoolean();
        if (l) linkTries = 0;
        boolean pr = l && o.has("premium") && o.get("premium").getAsBoolean();
        // the time left of Premium: saved as a time of this PC, small differences (slow internet) change nothing
        long left = l && o.has("premiumLeft") ? o.get("premiumLeft").getAsLong() : -2, had = Config.get().dcPremiumUntil, now = System.currentTimeMillis();
        long end = left == -1 ? -1 : left > 0 ? now + left : left == 0 && had > 0 && had <= now ? had : left == 0 ? now : !pr && had > 0 && had <= now ? had : 0;
        long until = end > 0 && had > 0 && Math.abs(end - had) < 3000 ? had : end;
        if (l == Config.get().dcLinked && pr == Config.get().dcPremium && until == had) return;
        Minecraft.getInstance().execute(() -> { Config.get().dcLinked = l; Config.get().dcPremiumUntil = until; NameAnim.setPremium(pr); Config.save(); PacksPanel.linkChanged(); });
    }

    private static void checkLink(String name) {
        String n = clean(name);
        Thread t = new Thread(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(URL + "/check"))
                    .timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json")
                    .header("User-Agent", "XLetxzX-Visuals/" + VERSION)
                    .POST(HttpRequest.BodyPublishers.ofString("{\"names\":[],\"me\":\"" + n + "\"}", StandardCharsets.UTF_8)).build();
                HttpResponse<String> r = CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (r.statusCode() == 200) readLink(JsonParser.parseString(r.body()).getAsJsonObject());
            } catch (Exception ignored) {}
        }, "XLetxzX-LinkCheck");
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------- mod icon next to names
    /** Names (lower case) of players on your server who use XLetxzX Visual´s (and allowed the online counter). */
    private static volatile java.util.Set<String> modUsers = java.util.Set.of();
    private static long lastCheck;
    private static volatile boolean loggedOnce;
    private static final AtomicBoolean checking = new AtomicBoolean();

    /** Lower case name -> number of the mod icon this player picked (Extras > Icon). */
    private static volatile java.util.Map<String, Integer> icons = java.util.Map.of();
    /** The mod icon of a player: yourself what you picked, others what they picked, nothing sent (older versions of the mod) = normal star without hat (user 2026-12-24). */
    static int iconOf(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (name == null || name.equalsIgnoreCase(mc.getUser().getName()) || mc.player != null && name.equalsIgnoreCase(mc.player.getGameProfile().name())) return ModLogo.now();
        return icons.getOrDefault(name.toLowerCase(java.util.Locale.ROOT), 0);
    }

    public static boolean isModUser(String name) {
        return name != null && Config.get().privacy.icons && modUsers.contains(name.toLowerCase(java.util.Locale.ROOT));
    }

    /** Every 20 s: asks which players of the tab list use the mod (only their names are sent, nothing is stored). */
    static void checkUsers(Minecraft mc) {
        if (!Config.get().privacy.icons || mc.getConnection() == null) return;
        long now = System.currentTimeMillis();
        if (now - lastCheck < 180_000) return;   // every 3 minutes (Cloudflare request limit, see PING_MS)
        lastCheck = now;
        // yourself and the players you can see first (many servers put fake entries into the tab list),
        // then the tab list
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        if (mc.player != null) set.add(clean(mc.player.getGameProfile().name()));
        if (mc.level != null) for (net.minecraft.world.entity.player.Player p : mc.level.players()) set.add(clean(p.getGameProfile().name()));
        for (net.minecraft.client.multiplayer.PlayerInfo pi : mc.getConnection().getOnlinePlayers()) {
            if (set.size() >= 300) break;
            set.add(clean(pi.getProfile().name()));
        }
        List<String> names = new ArrayList<>();
        for (String n : set) if (n.length() >= 3) names.add(n);
        if (names.isEmpty() || !checking.compareAndSet(false, true)) return;
        String me = clean(mc.getUser().getName());
        Thread t = new Thread(() -> {
            try {
                // asked in packs of 90 names (the database allows only 100 values per question)
                java.util.Set<String> s = new java.util.HashSet<>();
                java.util.Map<String, String> mem = new java.util.HashMap<>();
                java.util.Map<String, Integer> ics = new java.util.HashMap<>();
                java.util.Map<String, JsonObject> lks = new java.util.HashMap<>();
                boolean ok = true;
                for (int from = 0; from < names.size(); from += 90) {
                    List<String> part = names.subList(from, Math.min(names.size(), from + 90));
                    StringBuilder sb = new StringBuilder("{\"names\":[");
                    for (int i = 0; i < part.size(); i++) { if (i > 0) sb.append(','); sb.append('"').append(part.get(i)).append('"'); }
                    sb.append("],\"me\":\"").append(me).append("\"}");
                    HttpRequest req = HttpRequest.newBuilder(URI.create(URL + "/check"))
                        .timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json")
                        .header("User-Agent", "XLetxzX-Visuals/" + VERSION)
                        .POST(HttpRequest.BodyPublishers.ofString(sb.toString(), StandardCharsets.UTF_8)).build();
                    HttpResponse<String> r = CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                    if (r.statusCode() == 200) {
                        JsonObject body = JsonParser.parseString(r.body()).getAsJsonObject();
                        JsonArray a = body.getAsJsonArray("users");
                        if (a != null) for (JsonElement e : a) s.add(e.getAsString().toLowerCase(java.util.Locale.ROOT));
                        readOwnerAnim(body.get("anim"));
                        readLink(body);
                        readIcons(body, ics);
                        if (body.has("looks") && body.get("looks").isJsonObject()) for (java.util.Map.Entry<String, JsonElement> e : body.getAsJsonObject("looks").entrySet())
                            if (e.getValue().isJsonObject()) lks.put(e.getKey().toLowerCase(java.util.Locale.ROOT), e.getValue().getAsJsonObject());
                        JsonArray ms = body.getAsJsonArray("members");
                        if (ms != null) for (JsonElement e : ms) { String m = clean(e.getAsString()); if (m.length() >= 3) mem.put(m.toLowerCase(java.util.Locale.ROOT), m); }
                    } else {
                        ok = false;
                        System.out.println("[XLetxzX] mod icons: server answered " + r.statusCode());
                    }
                }
                if (ok || !s.isEmpty()) {
                    if (!s.equals(modUsers) || !loggedOnce) System.out.println("[XLetxzX] mod icons: " + s.size() + " of " + names.size() + " players use XLetxzX Visual´s");
                    loggedOnce = true;
                    modUsers = s;
                    members = mem;
                    icons = ics;
                    setLooks(lks);
                }
            } catch (Exception e) {
                System.out.println("[XLetxzX] mod icons: check failed - " + e);
            } finally {
                checking.set(false);
            }
        }, "XLetxzX-Icons");
        t.setDaemon(true);
        t.start();
    }

    /** "icons" in an answer of /check: {"Name":"kai"}. An older server does not send it. */
    static void readIcons(JsonObject o, java.util.Map<String, Integer> to) {
        if (!o.has("icons") || !o.get("icons").isJsonObject()) return;
        for (java.util.Map.Entry<String, JsonElement> e : o.getAsJsonObject("icons").entrySet())
            to.put(e.getKey().toLowerCase(java.util.Locale.ROOT), ModLogo.byKey(e.getValue().getAsString()));
    }

    // ---------------------------------------------------------------- emotes: everybody with the mod sees them (user 2026-12-24)
    /** One after the other, so "over" never arrives before "starts". */
    private static final java.util.concurrent.ExecutorService EMOTE_OUT = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "XLetxzX-Emote"); t.setDaemon(true); return t;
    });

    /** Tell the server which emote plays now (or {"on":false}). The owner with his key, everybody else only with the online counter on. */
    static void sendEmote(JsonObject o) {
        if (o == null) return;
        boolean owner = isOwner();
        if (!owner) {
            if (!Config.get().privacy.online) return;
            o.addProperty("name", clean(Minecraft.getInstance().getUser().getName()));
        }
        String key = owner ? ownerKey() : "", j = o.toString();
        EMOTE_OUT.execute(() -> {
            try {
                HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(URL + "/emote"))
                    .timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json")
                    .header("User-Agent", "XLetxzX-Visuals/" + VERSION);
                if (owner) b.header("X-Owner-Key", key);
                CLIENT.send(b.POST(HttpRequest.BodyPublishers.ofString(j, StandardCharsets.UTF_8)).build(), HttpResponse.BodyHandlers.discarding());
            } catch (Exception ignored) {}
        });
    }

    private static volatile long emoteNext;
    private static volatile String emoteSig = "";
    private static final AtomicBoolean emoteBusy = new AtomicBoolean();

    /**
     * Only while somebody with the mod is near you (64 blocks): your emote goes out, and the server is asked what the others
     * play. The server answers when something changes or after 20 s, so this costs about 3 requests a minute (Cloudflare limit)
     * and an emote is still seen after about a second.
     */
    static void emoteTick(Minecraft mc) {
        Config.Privacy p = Config.get().privacy;
        java.util.LinkedHashSet<String> ask = new java.util.LinkedHashSet<>();
        if (mc.level != null && mc.player != null)
            for (net.minecraft.world.entity.player.Player o : mc.level.players()) {
                if (o == mc.player || o.distanceToSqr(mc.player) > 64 * 64) continue;
                String n = o.getGameProfile().name();
                if (!p.icons || isModUser(n) || isOwnerName(n)) ask.add(clean(n).toLowerCase(java.util.Locale.ROOT));
            }
        if (!ask.isEmpty() && !isOwner()) Emotes.sendOnce();
        if (!p.icons || ask.isEmpty()) { Emotes.setRemotes(java.util.Map.of()); emoteSig = ""; return; }
        long now = System.currentTimeMillis();
        if (now < emoteNext || !emoteBusy.compareAndSet(false, true)) return;
        // everybody with the mod on this server, so somebody who comes near in the next 20 s is already in the question
        for (String n : modUsers) if (ask.size() < 60) ask.add(clean(n));
        ask.remove(clean(mc.getUser().getName()).toLowerCase(java.util.Locale.ROOT));
        JsonObject q = new JsonObject();
        JsonArray a = new JsonArray();
        for (String n : ask) if (n.length() >= 3 && a.size() < 60) a.add(n);
        String known = emoteSig;
        q.add("names", a); q.addProperty("sig", known);
        String j = q.toString();
        Thread t = new Thread(() -> {
            long wait = 60_000;   // an older server or an error: not again at once
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(URL + "/emotes"))
                    .timeout(Duration.ofSeconds(35)).header("Content-Type", "application/json")
                    .header("User-Agent", "XLetxzX-Visuals/" + VERSION)
                    .POST(HttpRequest.BodyPublishers.ofString(j, StandardCharsets.UTF_8)).build();
                HttpResponse<String> r = CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (r.statusCode() != 200 || !r.body().startsWith("{")) return;
                JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
                String sig = o.get("sig").getAsString();
                Emotes.setRemotes(readEmotes(o.getAsJsonObject("emotes")));
                emoteSig = sig;
                wait = sig.equals(known) && System.currentTimeMillis() - now < 10_000 ? 10_000 : 250;   // answered too early without news
            } catch (Exception e) {
                wait = 15_000;
            } finally {
                emoteNext = System.currentTimeMillis() + wait;
                emoteBusy.set(false);
            }
        }, "XLetxzX-EmotePoll");
        t.setDaemon(true);
        t.start();
    }

    /** {"name": {id, ms, loop, age, frames?}} -> name -> emote. An emote this version does not know is left out. */
    static java.util.Map<String, Emotes.Remote> readEmotes(JsonObject o) {
        java.util.Map<String, Emotes.Remote> m = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, JsonElement> e : o.entrySet()) {
            try {
                JsonObject one = e.getValue().getAsJsonObject();
                Config.EmoteDef d = Emotes.fromServer(one);
                if (d != null) m.put(e.getKey().toLowerCase(java.util.Locale.ROOT), new Emotes.Remote(d, System.currentTimeMillis() - Math.max(0, one.get("age").getAsLong())));
            } catch (Exception ignored) {}
        }
        return m;
    }
    // ---------------------------------------------------------------- the owner's animated name
    /** The owner's animated name settings as everyone with the mod sees them (from /check), null = none. */
    private static volatile Config.Names ownerAnim;
    private static String ownerAnimJson = "";
    private static String sentAnim = null;
    private static long lastAnimSend;

    public static Config.Names ownerAnim() { return ownerAnim; }

    private static void readOwnerAnim(JsonElement e) {
        try {
            if (e == null || e.isJsonNull() || !e.isJsonObject()) { ownerAnim = null; ownerAnimJson = ""; return; }
            String j = e.toString();
            if (j.equals(ownerAnimJson)) return;   // unchanged: keep the same object (the name cache stays valid)
            JsonObject o = e.getAsJsonObject();
            Config.Names n = namesOf(o);
            ownerAnim = n.anim ? n : null;
            ownerAnimJson = j;
        } catch (Exception ex) {
            ownerAnim = null;
        }
    }

    // ---------------------------------------------------------------- what Premium players look like (user 2026-12-24)
    /** Name in lower case -> the animated name this player made. */
    private static volatile java.util.Map<String, Config.Names> looks = java.util.Map.of();
    static java.util.Map<String, Config.Names> looks() { return Config.get().privacy.icons ? looks : java.util.Map.of(); }
    /** The animated name of this Premium player, null = none. */
    static Config.Names look(String name) { return name == null || looks.isEmpty() || !Config.get().privacy.icons ? null : looks.get(name.toLowerCase(java.util.Locale.ROOT)); }

    static void setLooks(java.util.Map<String, JsonObject> lks) {
        java.util.Map<String, Config.Names> m = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, JsonObject> e : lks.entrySet()) {
            try { Config.Names n = namesOf(e.getValue()); if (n.anim) m.put(e.getKey(), n); } catch (Exception ignored) {}
        }
        looks = m;
    }

    /** Others with an older version only know the Member name: they see it when a Premium player picked exactly that one. */
    private static boolean memberOn() {
        Config.Names n = Config.get().names;
        return NameAnim.premium() ? n.anim && NameAnim.isMember(n) : n.member;
    }

    /** The settings of an animated name as they come from the online server. */
    static Config.Names namesOf(JsonObject o) {
            Config.Names n = new Config.Names();
            n.anim = o.has("on") && o.get("on").getAsBoolean() && (!o.has("name") || o.get("name").getAsBoolean());
            n.animStyle = o.has("style") ? o.get("style").getAsInt() : 0;
            n.animSpeed = o.has("speed") ? o.get("speed").getAsInt() : 100;
            n.animWave = o.has("wave") ? o.get("wave").getAsInt() : 10;
            n.animDir = o.has("dir") ? o.get("dir").getAsInt() : 0;
            n.animHeight = o.has("height") ? o.get("height").getAsInt() : 2;
            n.animColors = !o.has("colors") || o.get("colors").getAsBoolean();
            n.animMove = o.has("move") && o.get("move").getAsBoolean();
            n.animBold = o.has("bold") && o.get("bold").getAsBoolean();
            n.animItalic = o.has("italic") && o.get("italic").getAsBoolean();
            n.animTab = !o.has("tab") || o.get("tab").getAsBoolean();
            JsonArray cs = o.getAsJsonArray("cols");
            if (cs != null && cs.size() >= 2) {
                n.animCols = new ArrayList<>();
                for (int i = 0; i < Math.min(6, cs.size()); i++) n.animCols.add(cs.get(i).getAsInt());
            }
            return n;
    }

    /** Owner only: sends the animated name settings when they changed (so others with the mod see them). */
    private static void sendOwnerAnim() {
        if (!isOwner()) return;
        long now = System.currentTimeMillis();
        if (now - lastAnimSend < 3000) return;
        String j = lookJson();
        if (j.equals(sentAnim)) return;
        lastAnimSend = now;
        String key = ownerKey();
        Thread t = new Thread(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(URL + "/anim"))
                    .timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json").header("X-Owner-Key", key)
                    .header("User-Agent", "XLetxzX-Visuals/" + VERSION)
                    .POST(HttpRequest.BodyPublishers.ofString(j, StandardCharsets.UTF_8)).build();
                if (CLIENT.send(req, HttpResponse.BodyHandlers.discarding()).statusCode() == 200) sentAnim = j;
            } catch (Exception ignored) {}
        }, "XLetxzX-Anim");
        t.setDaemon(true);
        t.start();
    }

    /** Your animated name (and overlay) for the others: the owner sends it at once, Premium players with the 3-minute report. */
    static String lookJson() {
        Config.Names c = Config.get().names;
        JsonObject o = new JsonObject();
        o.addProperty("on", c.anim);
        if (c.anim) {
            o.addProperty("style", c.animStyle); o.addProperty("speed", c.animSpeed); o.addProperty("wave", c.animWave);
            o.addProperty("dir", c.animDir); o.addProperty("height", c.animHeight); o.addProperty("colors", c.animColors);
            o.addProperty("move", c.animMove); o.addProperty("bold", c.animBold); o.addProperty("italic", c.animItalic);
            o.addProperty("tab", c.animTab);
            JsonArray cs = new JsonArray();
            for (int v : NameAnim.cols()) cs.add(v);
            o.add("cols", cs);
        }
        return o.toString();
    }

    /** The mod's owner (Minecraft name). Only this player gets the golden head - everyone with the mod sees it. */
    static final String OWNER_NAME = "xletxzx";

    public static boolean isOwnerName(String name) {
        return name != null && name.equalsIgnoreCase(OWNER_NAME);
    }

    /** Name (or message) with the icon of this player in front. */
    public static net.minecraft.network.chat.MutableComponent withIcon(net.minecraft.network.chat.Component name, String player) {
        return net.minecraft.network.chat.Component.empty().append(icon(player)).append(name);
    }

    /** Tab list: the icon sits one pixel further left (right at the player's head), the name stays where it is. */
    public static net.minecraft.network.chat.MutableComponent withTabIcon(net.minecraft.network.chat.Component name, String player) {
        return net.minecraft.network.chat.Component.empty().append(
            net.minecraft.network.chat.Component.literal("").withStyle(icon(player).getStyle())).append(name);
    }

    /** The mod icon of this player as a little letter, ready to put in front of a name. */
    public static net.minecraft.network.chat.MutableComponent icon(String player) {
        return net.minecraft.network.chat.Component.literal("").withStyle(net.minecraft.network.chat.Style.EMPTY
            .withColor(0xFFFFFF).withFont(de.xletxzx.visuals.V.font(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("xletxzx", de.xletxzx.visuals.ModLogo.font(iconOf(player))))));
    }

    /** Minecraft names are letters, digits and _ only. */
    private static String clean(String s) {
        return s == null ? "" : s.replaceAll("[^A-Za-z0-9_]", "");
    }
}
