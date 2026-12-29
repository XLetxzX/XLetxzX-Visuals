package de.xletxzx.visuals;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Has the launcher or another mod an own start screen? Then ours (XTitleScreen) goes off by itself (user 2026-12-29).
 *  1. clients that are known for one (Lunar, Feather, Badlion, LabyMod ...; NoRisk has none, checked 2026-12-29) and mods made only for that
 *  2. every other mod: its changes to Minecraft's title screen are read - one that stops it or opens something else instead
 *  3. while playing: a screen that is a title screen of its own, or one that comes up twice right after ours, unasked
 * Config.titleAuto switches all of it off: then ours is always shown.
 */
public final class TitleGuard {
    private TitleGuard() {}

    private static String found;   // null = not looked yet, "" = nobody

    /** Show our title screen? */
    public static boolean on() {
        Config c = Config.get();
        return c.cleanTitle && (!c.titleAuto || who().isEmpty());
    }

    /** On in the settings, but somebody else has a start screen. */
    static boolean madeRoom() {
        Config c = Config.get();
        return c.cleanTitle && c.titleAuto && !who().isEmpty();
    }

    /** Name of the launcher or mod with its own start screen, "" = none. */
    static String who() {
        if (found == null) {
            found = "";
            try { found = look(); } catch (Throwable t) { System.err.println("[XLetxzX] start screens: " + t); }
            if (!found.isEmpty()) System.out.println("[XLetxzX] own start screen of: " + found);
        }
        return found;
    }

    private static String look() {
        String clients = clients();
        if (!clients.isEmpty()) return pretty(clients.trim().split(" ")[0]);
        for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
            String id = m.getMetadata().getId().toLowerCase(Locale.ROOT);
            if (titleMod(id)) return m.getMetadata().getName();
        }
        Set<String> seen = Config.get().titleSeen;
        if (seen != null) for (String cls : seen) if (exists(cls)) return modOf(cls);
        String m = scan(TitleScreen.class, false);
        //#if MC >= 26.1
        //$$ return m.isEmpty() ? scan(net.minecraft.client.gui.Gui.class, true) : m;
        //#else
        return m.isEmpty() ? scan(net.minecraft.client.Minecraft.class, true) : m;
        //#endif
    }

    /** Clients that are no Fabric mod: they are part of the start line or of the classes. Names with a space behind each, "" = none. */
    public static String clients() {
        StringBuilder s = new StringBuilder();
        String line = (System.getProperty("minecraft.launcher.brand", "") + " " + System.getProperty("sun.java.command", "") + " "
            + System.getProperty("java.class.path", "")).toLowerCase(Locale.ROOT);
        String[][] all = {
            {"lunar", "lunarclient", "moonsworth", "com/moonsworth/lunar/genesis/Genesis.class"},
            {"feather", ".feather", "digitalingot", "net/digitalingot/feather/Feather.class"},
            {"badlion", "badlion", "badlion", "net/badlion/client/Client.class"},
            {"labymod", "labymod", "labymod", "net/labymod/api/Laby.class"}};
        for (String[] c : all) {
            boolean there = line.contains(c[1]) || line.contains(c[2]);
            try { there |= TitleGuard.class.getClassLoader().getResource(c[3]) != null; } catch (Throwable ignored) {}
            if (there) s.append(c[0]).append(' ');
        }
        return s.toString();
    }

    private static String pretty(String id) {
        switch (id) {
            case "lunar": return "Lunar Client";
            case "feather": return "Feather";
            case "badlion": return "Badlion";
            default: return "LabyMod";
        }
    }

    /** Fabric mods that are known for an own start screen, or that say so in their name. */
    static boolean titleMod(String id) {
        if (id.equals("fancymenu") || id.equals("liquidbounce") || id.equals("labymod") || id.equals("feather") || id.startsWith("feather-")) return true;
        String n = id.replace("-", "").replace("_", "");
        return n.contains("custommainmenu") || n.contains("custommenu") || n.contains("customtitle") || n.contains("bettertitle") || n.contains("bettermainmenu") || n.contains("modernmainmenu");
    }

    private static boolean exists(String cls) {
        try { Class.forName(cls, false, TitleGuard.class.getClassLoader()); return true; } catch (Throwable t) { return false; }
    }

    private static String modOf(String cls) {
        String path = cls.replace('.', '/') + ".class";
        for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
            try { if (m.findPath(path).isPresent()) return m.getMetadata().getName(); } catch (Throwable ignored) {}
        }
        return cls.substring(cls.lastIndexOf('.') + 1);
    }

    // ------------------------------------------------ what other mods do with the title screen

    /** The mod whose change to this class shows another start screen, "" = none. */
    private static String scan(Class<?> target, boolean setScreen) {
        Set<String> mixins = new LinkedHashSet<>();
        try {
            for (Method m : target.getDeclaredMethods()) for (Annotation a : m.getDeclaredAnnotations()) {
                if (!a.annotationType().getName().endsWith(".MixinMerged")) continue;
                mixins.add(String.valueOf(a.annotationType().getMethod("mixin").invoke(a)));
            }
        } catch (Throwable t) { System.err.println("[XLetxzX] start screens, " + target.getSimpleName() + ": " + t); }
        for (String x : mixins) {
            if (x.startsWith("de.xletxzx.") || x.startsWith("net.fabricmc.")) continue;
            try (InputStream in = TitleGuard.class.getClassLoader().getResourceAsStream(x.replace('.', '/') + ".class")) {
                if (in != null && takesOver(in.readAllBytes(), setScreen)) return modOf(x);
            } catch (Throwable ignored) {}
        }
        return "";
    }

    private static final List<String> OPEN = List.of("init", "method_25426", "render", "method_25394", "extractRenderState", "<init>", "tick", "method_25393");
    private static final List<String> SET = List.of("setScreen", "method_1507");

    /**
     * Reads one mixin. Into the title screen: it stops init / render or opens a start screen of its own there (a button that opens
     * something does not count, that is a method of its own). Into setScreen: it knows the title screen and changes what opens.
     */
    static boolean takesOver(byte[] mixin, boolean setScreen) {
        ClassNode c = new ClassNode();
        new ClassReader(mixin).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        for (MethodNode m : c.methods) {
            List<AnnotationNode> an = new ArrayList<>();
            if (m.visibleAnnotations != null) an.addAll(m.visibleAnnotations);
            if (m.invisibleAnnotations != null) an.addAll(m.invisibleAnnotations);
            boolean hooks = false, changes = false;
            for (AnnotationNode a : an) {
                if (a.desc.endsWith("/Overwrite;")) { if (!setScreen && (m.name.equals("init") || m.name.equals("method_25426") || m.name.startsWith("render") || m.name.equals("method_25394"))) return true; continue; }
                if (!hits(a, setScreen ? SET : OPEN)) continue;
                hooks = true;
                changes |= a.desc.endsWith("/ModifyVariable;");
            }
            if (!hooks) continue;
            boolean title = false, stops = false, opens = false, own = false;
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof TypeInsnNode t) {
                    title |= t.desc.endsWith("/TitleScreen") || t.desc.endsWith("/class_442");
                    own |= i.getOpcode() == Opcodes.NEW && ownTitle(t.desc);
                }
                else if (i instanceof MethodInsnNode k && i.getOpcode() != Opcodes.INVOKESTATIC) {
                    stops |= k.name.equals("cancel") && k.owner.endsWith("/CallbackInfo");
                    opens |= SET.contains(k.name);
                } else if (i instanceof org.objectweb.asm.tree.LdcInsnNode l && l.cst instanceof org.objectweb.asm.Type t)
                    title |= t.getInternalName().endsWith("/TitleScreen") || t.getInternalName().endsWith("/class_442");
            }
            // only opening something is not enough: update messages do that too (TierTagger)
            if (setScreen ? title && own && (changes || stops || opens) : stops || opens && own) return true;
        }
        return false;
    }

    /** Does this class sound like a start screen of a mod? */
    private static boolean ownTitle(String cls) {
        if (cls.startsWith("net/minecraft/")) return false;
        // only its own name: a message inside "TitleScreenMixin" is called TitleScreenMixin$1
        String n = cls.substring(Math.max(cls.lastIndexOf('/'), cls.lastIndexOf('$')) + 1).toLowerCase(Locale.ROOT);
        return n.contains("title") || n.contains("mainmenu") || n.contains("homescreen") || n.contains("startscreen");
    }

    /** Is one of these methods in "method = ..." of the annotation? */
    private static boolean hits(AnnotationNode a, List<String> names) {
        if (a.values == null) return false;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!"method".equals(a.values.get(i))) continue;
            Object v = a.values.get(i + 1);
            for (Object o : v instanceof List<?> l ? l : List.of(v)) {
                String s = String.valueOf(o);                       // "init", "init()V" or "Lnet/minecraft/...;init()V"
                int e = s.indexOf('('), b = s.lastIndexOf(';', e < 0 ? s.length() : e);
                String n = s.substring(b + 1, e < 0 ? s.length() : e).replace("*", "").trim();
                if (names.contains(n)) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------ what happens while the game runs

    private static long opened;       // our title screen was opened (0 = already looked at)
    private static String last = "";  // the screen that came up right after it

    /** Our title screen opens now. */
    public static void opened() { opened = System.currentTimeMillis(); }

    /** Every tick: which screen is open? */
    static void watch(Screen s) {
        if (s == null || !Config.get().titleAuto) return;
        String n = s.getClass().getName();
        if (n.startsWith("net.minecraft.") || n.startsWith("com.mojang.") || n.startsWith("de.xletxzx.")) return;
        if (s instanceof TitleScreen) { learn(n); return; }
        if (opened == 0) return;
        long ago = System.currentTimeMillis() - opened;
        opened = 0;
        if (ago > 500) return;             // the player opened it
        if (n.equals(last)) learn(n);      // the second time in a row: that is no welcome message
        last = n;
    }

    private static void learn(String cls) {
        Config c = Config.get();
        if (c.titleSeen == null) c.titleSeen = new LinkedHashSet<>();
        if (c.titleSeen.add(cls)) { Config.save(); System.out.println("[XLetxzX] own start screen: " + cls); }
        if (who().isEmpty()) found = modOf(cls);
    }
}
