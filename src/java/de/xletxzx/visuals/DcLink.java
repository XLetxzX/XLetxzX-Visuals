package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Extras > Link. The bot of the Discord server shows a code (/link). With it the game tells Minecraft's own
 * session server "this is me" - the same call as when joining a server, the login token goes only to Mojang. The bot
 * then asks the session server for the name and this code and gives the role. The login never goes through our own server;
 * the bot only tells it the Minecraft names of the linked players (Member gradient, OnlineCounter.readLink).
 */
public final class DcLink {
    private DcLink() {}

    /** What stands in the box of Extras > Link. */
    static String typed = "";

    /** 0 = nothing yet, 1 = working, 2 = done, 3 = did not work */
    private static volatile int state;
    private static volatile String text = "";

    public static int state() { return state; }
    public static String text() { return text; }

    /** The id both sides make out of the code. The bot does exactly the same (link-part.js). */
    static String serverId(String code) {
        try {
            StringBuilder sb = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-1").digest(("xletxzx-link:" + code).getBytes(StandardCharsets.UTF_8)))
                sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static String tidy(String code) { return code == null ? "" : code.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", ""); }

    private static void set(int s, String t) { text = t; state = s; }

    public static void link(String typed) {
        if (state == 1) return;
        String code = tidy(typed);
        if (code.length() != 8) { set(3, "The code has 8 letters and numbers. Write !link on our Discord to get one."); return; }
        Minecraft mc = Minecraft.getInstance();
        User user = mc.getUser();
        set(1, "Checking your Minecraft account ...");
        Thread t = new Thread(() -> {
            try {
                join(mc, user, code);
                System.out.println("[XLetxzX] Discord link: sent");
                OnlineCounter.linkSoon();
                set(2, "Sent! Look at Discord: the bot writes you a message when you are linked (a few seconds).");
            } catch (Throwable e) {
                String n = e.getClass().getSimpleName();
                System.out.println("[XLetxzX] Discord link: " + n);   // never the message, only the kind of error
                set(3, n.contains("Unavailable") ? "Minecraft's login server does not answer. Try again in a minute."
                    : "Minecraft did not accept your login. Close the game, start it again with your launcher and try once more.");
            }
        }, "XLetxzX-Link");
        t.setDaemon(true);
        t.start();
    }

    /** "This is me" for Minecraft's session server. */
    private static void join(Minecraft mc, User user, String code) throws Exception {
        //#if MC >= 1.21.9
        mc.services().sessionService().joinServer(user.getProfileId(), user.getAccessToken(), serverId(code));
        //#else
        //$$ mc.getMinecraftSessionService().joinServer(user.getProfileId(), user.getAccessToken(), serverId(code));
        //#endif
    }
}
