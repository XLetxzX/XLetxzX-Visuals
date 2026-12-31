package de.xletxzx.visuals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One simple explanation for every Extras page: under the cards and at the top of the open page. */
final class ExtrasInfo {
    private ExtrasInfo() {}

    private static final Map<Integer, String> TEXT = new HashMap<>();
    static {
        TEXT.put(ExtrasPanel.HUD, "Small displays on your screen: FPS, CPS, ping, coordinates and more. Switch one on, or click its card to change colour, size and place. In the open chat you can move them and change their size with the mouse wheel.");
        TEXT.put(ExtrasPanel.ARMORT, "Shows your armour and how long it lasts, and warns you before a piece breaks.");
        TEXT.put(ExtrasPanel.WAYPOINTS, "Marks places in the world with a name and distance, so you find them again. Can also mark where you died.");
        TEXT.put(ExtrasPanel.SPOTIFY, "Shows the song you hear on Spotify, and the lyrics if you want.");
        TEXT.put(ExtrasPanel.DURA, "Protects your tools: an item that is almost broken cannot be used any more.");
        TEXT.put(ExtrasPanel.SCORE, "Replaces the server's scoreboard on the right with your own one.");
        TEXT.put(ExtrasPanel.CPVP, "For crystal PvP: smaller totem pop, less fire on your screen, fewer effects.");
        TEXT.put(ExtrasPanel.HAND, "Makes the items, shield and totem in your hand smaller, so you see more.");
        TEXT.put(ExtrasPanel.GLOWH, "Gives the item in your hand a glowing outline. Can also make placed blocks and crystals glow.");
        TEXT.put(ExtrasPanel.POP, "Shows above a player's head how many totems they have used.");
        TEXT.put(ExtrasPanel.CHAMS, "When a player uses a totem, a coloured ghost stays at that spot for a moment.");
        TEXT.put(ExtrasPanel.SHIELD, "Colours your shield, so you see at once if it is ready.");
        TEXT.put(ExtrasPanel.SFIX, "Shows other players' shields correctly: up only while they really block.");
        TEXT.put(ExtrasPanel.HIT, "Changes the red colour of players and mobs you hit to any colour you like.");
        TEXT.put(ExtrasPanel.CHIT, "Items swing in your hand like in Minecraft 1.8 or in Bedrock Edition. Only the look changes, not your damage.");
        TEXT.put(ExtrasPanel.CROSS, "Replaces the cross in the middle of the screen. Pick a shape, size and colour.");
        TEXT.put(ExtrasPanel.VIEWMODEL, "Moves the hand and the item you hold to another place on your screen.");
        TEXT.put(ExtrasPanel.OPAC, "Makes things see-through: fire, water, pumpkin, hotbar or single items.");
        TEXT.put(ExtrasPanel.ITEMHL, "Marks important items in your inventory, so you find potions, apples and totems faster.");
        TEXT.put(ExtrasPanel.BLOCK, "Changes the thin line around the block you look at: colour, thickness and filling.");
        TEXT.put(ExtrasPanel.SKY, "Shows the sky of your sky packs. Switch one on and look up - you need no other mod.");
        TEXT.put(ExtrasPanel.LINK, "Link your Minecraft account with our Discord. You get the role Linked there.");
TEXT.put(ExtrasPanel.CCODE, "Type in the code of a creator and get their icon. With the role Linked you can apply for your own code.");
        TEXT.put(ExtrasPanel.PERF, "More FPS with one click: Low, Middle or Hard. Below you can switch every single thing on and off.");
        TEXT.put(ExtrasPanel.ISCALE, "Make items bigger or smaller: on the ground, in the hotbar and in the inventory. For all items or for each one on its own.");
        TEXT.put(ExtrasPanel.SWINGSP, "Make your hand swing slower or faster and see more with a bigger FOV. Only the look changes, not your damage.");
        TEXT.put(ExtrasPanel.CSKY, "Beautiful skies for day and night. Click one and it is in your world - you need no pack for it.");
        TEXT.put(ExtrasPanel.DROPS, "Changes how items on the ground look, and makes valuable ones glow.");
        TEXT.put(ExtrasPanel.PHYS, "Items lie flat on the ground instead of floating and spinning.");
        TEXT.put(ExtrasPanel.PARTS, "Hides particles you do not want to see. That can also give you more FPS.");
        TEXT.put(ExtrasPanel.SHADE, "Every side of a block, player or item is equally bright, without shading.");
        TEXT.put(ExtrasPanel.FULLB, "Makes everything bright, also at night and in caves.");
        TEXT.put(ExtrasPanel.BLUR, "Makes fast movement look softer.");
        TEXT.put(ExtrasPanel.SATU, "Makes the colours of the game stronger or weaker.");
        TEXT.put(ExtrasPanel.FONTS, "Changes the writing in the game and in this menu.");
        TEXT.put(ExtrasPanel.COS, "Capes, wings, hats, pets and weapons. Only you can see them.");
        TEXT.put(ExtrasPanel.EMOTES, "Your player dances, waves or claps. Open the wheel in the game with the emote key and click an emote. Walking for half a second stops it. Players with the mod near you see it too, and you see theirs.");
        TEXT.put(ExtrasPanel.WAVY, "Capes move like real cloth when you walk, jump or turn.");
        TEXT.put(ExtrasPanel.ICONT, "Choose the icon of the mod: star, or star with hat.");
        TEXT.put(ExtrasPanel.SMOOTH, "Turn the mouse wheel and everything glides softly instead of jumping. Clicks and items still react at once.");
        TEXT.put(ExtrasPanel.MTRAIL, "A glowing line follows your mouse in the menus. Pick any colour you like, or rainbow.");
        TEXT.put(ExtrasPanel.AURA, "Leaves particles behind you while you walk. Only you see them.");
        TEXT.put(ExtrasPanel.NEA, "More natural movements, for example when eating, climbing or rowing a boat.");
        TEXT.put(ExtrasPanel.NICK, "Shows you with another name. Only you see it, others still see your real name.");
        TEXT.put(ExtrasPanel.NAMES, "Shows your own name above your head when you press F5.");
        TEXT.put(ExtrasPanel.ANAMES, NameAnim.canUse() ? "Your name in moving colours above your head and in the tab list." : "Your name in a clean grey and black gradient, for everybody with the role \"Linked\".");
        TEXT.put(ExtrasPanel.EFFECTS, "Plays an effect when someone dies, uses a totem or is hit with a mace.");
        TEXT.put(ExtrasPanel.SOUNDS, "Replaces the sounds for hits and other moments with ones you pick.");
        TEXT.put(ExtrasPanel.CHATK, "One key sends a message or command, for example Z sends /home.");
        TEXT.put(ExtrasPanel.CHATH, "Shows small heads and the mod icon in front of chat messages.");
        TEXT.put(ExtrasPanel.SCHAT, "Extra chat windows, for example one only for private messages.");
        TEXT.put(ExtrasPanel.DISC, "Asks again before you leave a server, so you never leave by accident.");
        TEXT.put(ExtrasPanel.SHULK, "Look into a shulker box without placing it. You choose the keys in the key binds of Minecraft.");
        TEXT.put(ExtrasPanel.INVSEE, "Counts the items of a player when you use /invsee. For servers where you may use that command.");
        TEXT.put(ExtrasPanel.ZOOM, "Hold the zoom key to see far away. Use the mouse wheel to zoom further.");
        TEXT.put(ExtrasPanel.FREELOOK, "Hold the Freelook key to look around while you keep walking straight on.");
        TEXT.put(ExtrasPanel.GAMES, "Auctions, giveaways and small games in the chat for you and other players.");
        TEXT.put(ExtrasPanel.FEATURES, "Small switches: no view bobbing, no speed effect while sprinting, sliding buttons.");
        TEXT.put(ExtrasPanel.TWEAKS, "See more in first person: lower fire, shield and totem, hide your own armour, or make yourself invisible - only for you.");
        TEXT.put(ExtrasPanel.DROPT, "Locks items you pick, so you cannot throw them away by accident.");
        TEXT.put(ExtrasPanel.CLEANF3, "Makes the F3 screen tidy and easier to read.");
    }

    static String of(int tab) { return TEXT.getOrDefault(tab, ""); }

    /** The (translated) text in lines that fit into max. */
    static List<String> wrap(String s, int max) {
        s = Tr.t(s);
        // measuring every word in every frame costs FPS: the lines are kept for a second
        long now = System.currentTimeMillis();
        if (now - keptAt > 1000 || KEPT.size() > 50) { KEPT.clear(); keptAt = now; }
        String key = max + ":" + s;
        List<String> kept = KEPT.get(key);
        if (kept == null) KEPT.put(key, kept = split(s, max));
        return kept;
    }

    private static final Map<String, List<String>> KEPT = new HashMap<>();
    private static long keptAt;

    private static List<String> split(String s, int max) {
        List<String> out = new ArrayList<>();
        String line = "";
        for (String word : s.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && Ui.w(next) > max) { out.add(line); line = word; } else line = next;
        }
        if (!line.isEmpty()) out.add(line);
        return out;
    }

    /** Box with the explanation at the top of a page. Returns the y below it. */
    static int box(int tab, int x, int y, int w) {
        String s = of(tab);
        if (s.isEmpty()) return y;
        List<String> lines = wrap(s, w - 34);
        int h = Math.max(20, lines.size() * 10 + 10);
        Ui.rrect(x, y, w, h, Ui.corner(4), Ui.alpha(Ui.accent(), 34));
        Emoji.draw(Ui.g, "bulb", x + 7, y + h / 2f - 6, 12);
        int ty = y + (h - lines.size() * 10) / 2 + 1;
        for (String l : lines) { Ui.text(l, x + 26, ty, 0xFFE2E5F0); ty += 10; }
        return y + h + 6;
    }
}
