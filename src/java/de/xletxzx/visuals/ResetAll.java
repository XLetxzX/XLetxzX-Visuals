package de.xletxzx.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Settings > "Reset all": the whole mod like on the first start (settings, HUD, textures, waypoints, presets), and
 * "Reset back": everything like it was before. The keys and the look of the menu are reset by the menu itself
 * (MenuScreen.resetAll). What was there before is kept in a backup folder in the config folder; if that does not work
 * nothing is reset. A backup that was brought back is renamed, so the next "Reset back" takes the one before it.
 */
final class ResetAll {
    private static final String BACKUP = "xletxzx_backup_", USED = "xletxzx_restored_", SAFETY = "xletxzx_before_back_";

    private ResetAll() {}

    private static Path config() { return FabricLoader.getInstance().getConfigDir(); }

    /** keys = the keys of the mod as text (made by the menu), only kept for "Reset back". */
    static boolean run(String keys) {
        boolean textures = textures();
        try {
            backup(BACKUP, keys);
        } catch (Exception e) {
            System.err.println("[XLetxzX] Reset all stopped, no backup possible: " + e);
            return false;
        }
        PopCounter.reset();
        PacksPanel.discard();
        Config.resetAll();
        Waypoints.resetAll();
        Presets.deleteAll();
        PacksPanel.syncMix();
        if (textures) Tweaks.rebuild(true);   // back to the textures of Minecraft / your packs
        System.out.println("[XLetxzX] everything was reset");
        return true;
    }

    /** The newest backup of "Reset all" that was not brought back yet, null = none. */
    static Path latest() {
        try (Stream<Path> s = Files.list(config())) {
            return s.filter(p -> p.getFileName().toString().startsWith(BACKUP) && Files.exists(p.resolve(Config.file().getFileName().toString())))
                .max(java.util.Comparator.comparing(p -> p.getFileName().toString())).orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * "Reset back". Returns the keys of the backup as text, null = did not work and nothing was changed.
     * Waypoints and presets made after the reset stay, too.
     */
    static String back(String keysNow) {
        Path dir = latest();
        if (dir == null) return null;
        Config main;
        de.xletxzx.visuals.menu.Config menu;
        String keys;
        List<Waypoints.Wp> later = new ArrayList<>(Waypoints.cfg().list);
        boolean textures = textures();
        try {
            // read everything first: only when all of it is fine something is changed
            main = Config.fromJson(Files.readString(dir.resolve(Config.file().getFileName().toString())));
            menu = de.xletxzx.visuals.menu.Config.read(Files.readString(dir.resolve(de.xletxzx.visuals.menu.Config.file().getFileName().toString())));
            Path k = dir.resolve("keys.txt");
            keys = Files.exists(k) ? Files.readString(k) : "";
            if (main == null || menu == null) return null;
            backup(SAFETY, keysNow);
            Path wp = dir.resolve(Waypoints.file().getFileName().toString());
            if (Files.exists(wp)) Files.copy(wp, Waypoints.file(), StandardCopyOption.REPLACE_EXISTING);
            for (Path p : files(dir.resolve("presets"))) copy(p, Files.createDirectories(Presets.dir()));
        } catch (Exception e) {
            System.err.println("[XLetxzX] Reset back stopped: " + e);
            return null;
        }
        PacksPanel.discard();
        Config.bringBack(main);
        de.xletxzx.visuals.menu.Config.use(menu);
        Waypoints.reload(later);
        Presets.refresh();
        PacksPanel.syncMix();
        if (textures || textures()) Tweaks.rebuild(true);
        try {
            Files.move(dir, dir.resolveSibling(USED + dir.getFileName().toString().substring(BACKUP.length())));
        } catch (Exception e) {
            System.err.println("[XLetxzX] Backup could not be renamed: " + e);
        }
        System.out.println("[XLetxzX] everything from before the reset is back");
        return keys;
    }

    /** Does the mod change any texture right now? */
    private static boolean textures() {
        return !PacksPanel.currentMix().isEmpty() || !Config.get().mix.isEmpty() || Tweaks.any(Config.get().tweaks);
    }

    /** Copies all settings, keys, waypoints and presets into a new folder. */
    private static void backup(String prefix, String keys) throws Exception {
        Config.save();
        de.xletxzx.visuals.menu.Config.save();
        Waypoints.save();
        String time = new java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new java.util.Date());
        // made under another name first: a half finished backup is never found by latest()
        Path tmp = config().resolve("xletxzx_tmp_" + time), dir = config().resolve(prefix + time);
        Files.createDirectories(tmp);
        for (Path f : new Path[]{Config.file(), de.xletxzx.visuals.menu.Config.file(), Waypoints.file()}) copy(f, tmp);
        Files.writeString(tmp.resolve("keys.txt"), keys == null ? "" : keys);
        for (Path p : files(Presets.dir())) copy(p, Files.createDirectories(tmp.resolve("presets")));
        Files.move(tmp, dir);
    }

    private static List<Path> files(Path dir) throws Exception {
        List<Path> l = new ArrayList<>();
        if (Files.isDirectory(dir)) try (Stream<Path> s = Files.list(dir)) { s.filter(Files::isRegularFile).forEach(l::add); }
        return l;
    }

    private static void copy(Path f, Path dir) throws Exception {
        if (Files.exists(f)) Files.copy(f, dir.resolve(f.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
    }
}
