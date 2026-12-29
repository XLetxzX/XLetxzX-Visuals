package de.xletxzx.visuals.menu;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * XLetxzX menu: open with the "Open menu" key (Right Shift). All keys of the mod live in their own
 * category "XLetxzX Visual´s" under Options > Controls > Key Binds and can be changed there.
 */
public class XLetxzXVisualsMenu implements ClientModInitializer {
    public static final String MOD_ID = "xletxzx";
    private static KeyMapping openKey, zoomKey, zoom2Key, popResetKey, emoteKey, freelookKey;
    private static boolean prevTitleKey = true;
    private static boolean zoomMigrated;

    /** Human readable name of the current menu key. */
    static String keyName() {
        try { return openKey.getTranslatedKeyMessage().getString(); } catch (Throwable t) { return "?"; }
    }

    /** Binds the menu key (same as changing it in Controls) and saves the options. */
    static void rebind(int code) {
        try {
            openKey.setKey(InputConstants.Type.KEYSYM.getOrCreate(code));
            KeyMapping.resetMapping();
            net.minecraft.client.Minecraft.getInstance().options.save();
        } catch (Throwable t) {
            System.err.println("[XLetxzX] rebind failed: " + t);
        }
    }

    // ---- Settings > Keybinds: every key of the mod with an explanation
    /** All keys of the mod. */
    static java.util.List<KeyMapping> keys() {
        java.util.List<KeyMapping> l = new java.util.ArrayList<>();
        for (KeyMapping k : new KeyMapping[]{openKey, emoteKey, zoomKey, zoom2Key, freelookKey, popResetKey}) if (k != null) l.add(k);
        return l;
    }

    /** What the key does, in simple words. */
    static String about(KeyMapping k) {
        if (k == openKey) return "Opens this menu.";
        if (k == emoteKey) return "Opens the emote wheel in the game.";
        if (k == zoomKey) return "Hold it to see far away.";
        if (k == zoom2Key) return "A second zoom with its own strength.";
        if (k == freelookKey) return "Hold it to look around while you walk straight on.";
        return "Sets the counted totem pops back to 0.";
    }

    /** Another key binding of the game on the same key (null = none). */
    static String usedBy(KeyMapping k) {
        if (k.isUnbound()) return null;
        for (KeyMapping o : net.minecraft.client.Minecraft.getInstance().options.keyMappings)
            if (o != k && k.same(o)) return net.minecraft.network.chat.Component.translatable(o.getName()).getString();
        return null;
    }

    /** code: the new key, 0 = the key it had at first, -1 = no key. */
    static void setKey(KeyMapping k, int code) {
        try {
            k.setKey(code == 0 ? k.getDefaultKey() : code < 0 ? InputConstants.UNKNOWN : InputConstants.Type.KEYSYM.getOrCreate(code));
            KeyMapping.resetMapping();
            net.minecraft.client.Minecraft.getInstance().options.save();
        } catch (Throwable t) {
            System.err.println("[XLetxzX] key change failed: " + t);
        }
    }

    /** All keys of the mod as text, one line each: name=key (for "Reset back"). */
    static String keysText() {
        StringBuilder s = new StringBuilder();
        for (KeyMapping k : keys()) s.append(k.getName()).append('=').append(k.saveString()).append('\n');
        return s.toString();
    }

    /** Sets the keys from keysText() again. */
    static void useKeys(String text) {
        try {
            for (String l : text.split("\n")) {
                int i = l.indexOf('=');
                if (i > 0) for (KeyMapping k : keys()) if (k.getName().equals(l.substring(0, i))) k.setKey(InputConstants.getKey(l.substring(i + 1).trim()));
            }
            KeyMapping.resetMapping();
            net.minecraft.client.Minecraft.getInstance().options.save();
        } catch (Throwable t) {
            System.err.println("[XLetxzX] keys could not be brought back: " + t);
        }
    }

    /** Mods and launchers that open their own menu with Right Shift ("" = none of them is there). */
    private static final String SHIFT_MODS = shiftMods();

    private static String shiftMods() {
        StringBuilder s = new StringBuilder();
        for (net.fabricmc.loader.api.ModContainer m : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods()) {
            String id = m.getMetadata().getId();
            if (id.equals("oneconfig") || id.equals("meteor-client") || id.contains("anubis") || id.equals("nrcclient") || id.equals("axiom")
                || id.equals("feather") || id.startsWith("feather-") || id.equals("labymod") || id.equals("liquidbounce")) s.append(id).append(' ');
        }
        // clients that are no Fabric mod: they are part of the start line or of the classes
        String line = (System.getProperty("minecraft.launcher.brand", "") + " " + System.getProperty("sun.java.command", "") + " "
            + System.getProperty("java.class.path", "")).toLowerCase(java.util.Locale.ROOT);
        String[][] clients = {
            {"lunar", "lunarclient", "moonsworth", "com/moonsworth/lunar/genesis/Genesis.class"},
            {"feather", ".feather", "digitalingot", "net/digitalingot/feather/Feather.class"},
            {"badlion", "badlion", "badlion", "net/badlion/client/Client.class"},
            {"labymod", "labymod", "labymod", "net/labymod/api/Laby.class"}};
        for (String[] c : clients) {
            if (s.indexOf(c[0]) >= 0) continue;
            boolean there = line.contains(c[1]) || line.contains(c[2]);
            try { there |= XLetxzXVisualsMenu.class.getClassLoader().getResource(c[3]) != null; } catch (Throwable ignored) {}
            if (there) s.append(c[0]).append(' ');
        }
        return s.toString();
    }

    private static int ocTicks;
    private static final int RIGHT_SHIFT = GLFW.GLFW_KEY_RIGHT_SHIFT;
    private static boolean tellKey;

    /**
     * Right Shift belongs to somebody else, too (OneConfig even removes it from us): the menu gets a free key, O if nobody
     * has it. Every reason counts only once and a key somebody picked is never touched, so Right Shift can be set again.
     */
    private static void freeMenuKey(net.minecraft.client.Minecraft client) {
        if (++ocTicks >= 60 && ocTicks % 20 == 0 && client.player != null) {
            Config c = Config.get();
            if (!SHIFT_MODS.isEmpty() && !SHIFT_MODS.equals(c.menuKeyCheckedFor)) {
                c.menuKeyCheckedFor = SHIFT_MODS;
                Config.save();
                if (openKey.isUnbound() || menuKeyCode() == RIGHT_SHIFT) moveMenuKey();
                tellKey = true;   // told once, so everybody finds the menu
            } else if (openKey.isUnbound()) {
                if (learn("removed")) moveMenuKey();   // a mod or client we do not know took the key away
            } else if (menuKeyCode() == RIGHT_SHIFT) {
                for (KeyMapping o : client.options.keyMappings) if (o != openKey && openKey.same(o)) { if (learn("key:" + o.getName())) moveMenuKey(); break; }
            }
        }
        watchShift(client);
        if (tellKey && client.player != null) {
            tellKey = false;
            de.xletxzx.visuals.V.msg(client.player, net.minecraft.network.chat.Component.literal(
                "XLetxzX Visual\u00b4s: " + Core.tr("Open the menu with this key:") + " " + openKey.getTranslatedKeyMessage().getString()), false);
        }
    }

    private static int menuKeyCode() { return KeyBindingHelper.getBoundKeyOf(openKey).getValue(); }

    private static void moveMenuKey() {
        for (int code : new int[]{GLFW.GLFW_KEY_O, GLFW.GLFW_KEY_J, GLFW.GLFW_KEY_U, GLFW.GLFW_KEY_RIGHT_CONTROL}) {
            setKey(openKey, code);
            if (usedBy(openKey) == null) break;
        }
        tellKey = true;
    }

    /** True the first time this reason comes up. */
    static boolean learn(String reason) {
        Config c = Config.get();
        if (c.menuKeyLearned == null) c.menuKeyLearned = new java.util.LinkedHashSet<>();
        if (!c.menuKeyLearned.add(reason)) return false;
        Config.save();
        return true;
    }

    private static boolean shiftWas;
    private static int shiftWatch;

    /**
     * Mods and clients nobody knows here: when Right Shift was just pressed or let go and something else than Minecraft or
     * this mod opens, Right Shift is theirs.
     */
    private static void watchShift(net.minecraft.client.Minecraft client) {
        if (menuKeyCode() != RIGHT_SHIFT) { shiftWatch = 0; return; }
        long w = de.xletxzx.visuals.V.window(client);
        boolean down = w != 0 && client.isWindowActive() && GLFW.glfwGetKey(w, RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        net.minecraft.client.gui.screens.Screen s = de.xletxzx.visuals.V.screen(client);
        boolean foreign = s != null && foreign(s.getClass().getName());
        if (down != shiftWas) shiftWatch = 5;   // a quarter of a second
        shiftWas = down;
        if (shiftWatch > 0) {
            shiftWatch--;
            boolean overlay = s == null && client.player != null && wasGrabbed && client.isWindowActive() && !client.mouseHandler.isMouseGrabbed();
            if (foreign && wasOurs || overlay) {
                shiftWatch = 0;
                if (learn(overlay ? "overlay" : "screen:" + s.getClass().getName())) moveMenuKey();
            }
        }
        wasOurs = s == null || s instanceof TitleScreen || s.getClass().getName().startsWith("de.xletxzx.");
        wasGrabbed = s == null && client.mouseHandler.isMouseGrabbed();
    }

    /** One tick ago: in the game, on the title screen or in our own menu / with the mouse caught by the game. */
    private static boolean wasOurs, wasGrabbed;

    /** A screen that is neither from Minecraft nor from this mod. */
    static boolean foreign(String cls) {
        return !cls.startsWith("net.minecraft.") && !cls.startsWith("com.mojang.") && !cls.startsWith("de.xletxzx.");
    }


    private static volatile boolean openFromCommand;

    @Override
    public void onInitializeClient() {
        Config.load();
        MenuScreen.snapshotMods();
        //#if MC >= 1.21.9
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        //#else
        //$$ String cat = "key.categories.xletxzx";
        //#endif
        // OneConfig (in every OneClient profile) opens its own menu with Right Shift and removes that key from all other mods,
        // Meteor and Anubis use Right Shift too
        openKey = KeyBindingHelper.registerKeyBinding(!SHIFT_MODS.isEmpty()
            ? new KeyMapping("key.xletxzx.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, cat)
            : new KeyMapping("key.xletxzx.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xletxzx.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, cat));
        zoom2Key = KeyBindingHelper.registerKeyBinding(new KeyMapping(   // not bound at first
                "key.xletxzx.zoom2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        // not bound at first - choose your key in Controls > Key Binds > XLetxzX Visual´s
        popResetKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xletxzx.popreset", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        // Freelook: hold Left Alt to look around (changeable in Key Binds)
        freelookKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xletxzx.freelook", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, cat));
        Core.call("setFreelookMapping", freelookKey);   // the Freelook page can change it too
        // Emotes (everybody since 2026-12-22): K opens the emote wheel - changeable in Controls > Key Binds like every key
        emoteKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xletxzx.emotes", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, cat));
        Core.call("setEmoteMapping", emoteKey);
        // Shulker Box Tooltip: Shift = look inside, Alt + Shift = every slot, Ctrl = hold the window
        de.xletxzx.visuals.ShulkerTip.viewKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xletxzx.shulker", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_SHIFT, cat));
        de.xletxzx.visuals.ShulkerTip.fullKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xletxzx.shulkerfull", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, cat));
        de.xletxzx.visuals.ShulkerTip.lockKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xletxzx.shulkerlock", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, cat));
        // chat command /XLetxzXVisuals opens the menu (only exactly this spelling)
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("XLetxzXVisuals")
                .executes(c -> { openFromCommand = true; return 1; })));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // opened one tick later, after the chat has closed itself
            if (openFromCommand && !(de.xletxzx.visuals.V.screen(client) instanceof net.minecraft.client.gui.screens.ChatScreen)) {
                openFromCommand = false;
                de.xletxzx.visuals.V.setScreen(client, new MenuScreen(null));
            }
            int code = KeyBindingHelper.getBoundKeyOf(openKey).getValue();
            Core.call("setMenuKey", code);
            migrateZoomKey(client);
            freeMenuKey(client);
            Core.call("setZoomState", zoomKey.isDown(), zoomKey.getTranslatedKeyMessage().getString());
            Core.call("setZoom2State", zoom2Key.isDown(), zoom2Key.getTranslatedKeyMessage().getString());
            while (popResetKey.consumeClick()) Core.call("resetPopCounter");
            while (emoteKey.consumeClick()) Core.call("openEmotes");
            Core.call("freelookKey", freelookKey.isDown());
            while (openKey.consumeClick()) {
                if (de.xletxzx.visuals.V.screen(client) == null) de.xletxzx.visuals.V.setScreen(client, new MenuScreen(null));
            }
            // also on the title screen
            long w = de.xletxzx.visuals.V.window(client);
            boolean down = w != 0 && code > 0 && GLFW.glfwGetKey(w, code) == GLFW.GLFW_PRESS;
            if (down && !prevTitleKey && de.xletxzx.visuals.V.screen(client) instanceof TitleScreen t) de.xletxzx.visuals.V.setScreen(client, new MenuScreen(t));
            prevTitleKey = down;
        });
    }

    /**
     * Older versions stored the zoom key in the mod config. Once, take that key over into the
     * Minecraft key binding (only if the binding is still on its default).
     */
    private static void migrateZoomKey(net.minecraft.client.Minecraft client) {
        if (zoomMigrated) return;
        zoomMigrated = true;
        try {
            int old = Core.num("zoomKey");
            boolean isDefault = zoomKey.isDefault();
            if (isDefault && old > 0 && old != GLFW.GLFW_KEY_C) {
                zoomKey.setKey(InputConstants.Type.KEYSYM.getOrCreate(old));
                KeyMapping.resetMapping();
                client.options.save();
            }
            // only ONCE ever: forget the old key, so a key you set later in Controls is never changed again
            if (old != GLFW.GLFW_KEY_C) Core.call("clearOldZoomKey");
        } catch (Throwable t) {
            System.err.println("[XLetxzX] zoom key migration failed: " + t);
        }
    }
}
