package de.xletxzx.visuals.menu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("xletxzx", "icon.png");
    private static final String VERSION = "2.0";
    private static final String DISCORD_URL = "https://discord.gg/kwnCPZ4YKe";

    private static final String[] TABS = {"HOME", "TXT", "EXTRAS"};
    private static final int[] TAB_PAGES = {0, 9, 1};
    private static final int HOME = 0, EXTRAS = 1, DESIGN = 2, CREDITS = 3, IMPORT = 4, SETTINGS = 5,
            MODLIST = 6, CHANGELOG = 7, PRESETS = 8, PACKS = 9, PRIVACY = 10, UPDATES = 11, SEARCH = 12, KEYS = 13;
    /** Update state the buttons of the Updates page were made for (they are rebuilt when it changes). */
    private int updShown = -1;
    private boolean applyShown;   // TXT: the "Apply" button at the bottom right is there
    private int dcRight;          // right edge of the Discord button (bottom left)

    // ---- Tuto (tutorial). Targets: 0 = centre panel, 1 = tabs, 2 = TXT tab, 3 = EXTRAS tab, 4 = look icon,
    //      5 = settings icon, 6 = HOME tab, 7 = tiles, 8 = presets icon, 9 = changelog icon, 10 = texture packs icon,
    //      11 = bottom bar
    // 2026-12-22: 8 short steps instead of 15 (players found the mod confusing) - the rest is explained on the pages themselves
    private static final String[][] TOUR = {
        {"Welcome to XLetxzX Visual´s", "This short tutorial shows you the most important things. Click Next to go on - you can skip it at any time."},
        {"Three pages", "HOME is the start page. In TXT you change textures. In EXTRAS you switch on everything else."},
        {"TXT - change textures", "Click an item, for example the sword, and pick how it should look. Then click Apply."},
        {"EXTRAS - find something", "Everything is sorted into 14 cards. Go left and right with the mouse wheel, the arrows or by pulling. Click a card to see the extras in it."},
        {"EXTRAS - switch something on", "Click a card to open it, then switch it on. Every page starts with a short explanation."},
        {"Settings", "Your language and all keys of the mod: Settings > Keybinds. More FPS: Extras > Performance."},
        {"You do not find something?", "Type it into the search below the icons at the top right. It finds every option of the mod."},
        {"Need help?", "Click Join Discord at the bottom and ask us. Have fun with XLetxzX Visual´s!"}
    };
    private static final int[] TOUR_TARGET = {0, 1, 2, 3, 3, 5, 5, 11};
    private int tourStep = -1;
    private boolean tourOffered;
    private String[] presetNames = new String[0], presetInfo = new String[0];

    private static final String[] LOOK_NAMES = {"Modern", "Minecraft", "Classic", "Glass", "Flat"};
    private static final String[] BG_NAMES = {
        "Winter night", "Gradient", "Dark", "Image",
        "Aurora", "Starfield", "Matrix rain", "Nether embers", "Ocean waves", "Cyber grid",
        "Bubbles", "Fireflies", "Rain", "Plasma", "Warp speed", "Snowfall", "Disco", "Pulse rings",
        "Meteors", "Sunset sky",
        "Midnight Blue", "Charcoal", "Forest", "Crimson", "Deep Ocean", "Sunset", "Violet Haze",
        "Mint", "Slate", "Sakura",
        "Christmas Night",
        // 31 - 40: Christmas (animated)
        "Santa's Sleigh", "Snowy Village", "Christmas Lights", "Candy Cane", "Gift Rain",
        "Northern Christmas", "Snow Globe", "Fireplace", "Golden Stars", "Christmas Tree",
        // 41 - 60: animated
        "Lava Lamp", "Galaxy", "Confetti", "Hearts", "Thunderstorm", "Neon Waves", "Pixel Pulse",
        "Clouds", "Sakura Petals", "Autumn Leaves", "Underwater", "Synthwave", "Ender Particles",
        "Nether Portal", "End Void", "Rainbow Flow", "Equalizer", "DNA Helix", "Fog", "Fireworks",
        // 61 - 67: no animation
        "Ice", "Gold", "Royal Purple", "Pure Black", "Christmas Red", "Christmas Green", "Peach",
        // 68: nothing at all - you see the game behind the menu
        "No background",
        // 69 - 78: themed (textures and small animations)
        "Stone", "Neon", "Oak Wood", "Ocean", "Nether", "Ender", "Emerald", "Gold", "Christmas", "Winter",
        // 79 - 86: strong colours
        "Red", "Orange", "Yellow", "Green", "Cyan", "Blue", "Purple", "Pink",
        // 87 - 92: Christmas lights and falling snowflakes
        "Lights Night", "Lights Red", "Lights Green", "Lights Blue", "Lights Purple", "Lights Gold",
        // 93 - 118: clean animated backgrounds
        "Midnight Glow", "Mesh Gradient", "Ocean Glow", "Sunrise Glow", "Mint Breeze",
        "Silk Waves", "Deep Sea Waves", "Rose Waves", "Floating Dust", "Constellation",
        "Northern Lights", "Nebula", "Light Beams", "Glass Grid", "Dot Pulse",
        "Ripple", "Bokeh Warm", "Bokeh Blue", "Quiet Snow", "Lava Glow",
        "Vapor Sun", "Star Drift", "Prism", "Monochrome", "Royal Gold", "Cyber Scan",
        // 119 - 130: see-through (you see the game behind the menu, softly tinted)
        "Clear Dark", "Clear Light", "Clear Blue", "Clear Purple", "Clear Red", "Clear Green",
        "Clear Fade", "Clear Vignette", "Clear Glow", "Clear Smoke", "Clear Gold", "Clear Pink",
        // 131: clean grey and white (user 2026-12-24)
        "Clean Grey White",
        // 132: dark winter night with icicles (user 2026-12-28)
        "Frost Night",
        // 133: the sky with stars of the start screen (user 2026-12-31)
        "Start screen"
    };
    private static final int NO_BG = 68;
    /** First see-through background (the game stays visible behind the menu). */
    private static final int CLEAR_BG = 119;
    /** {colour, strength 0-255} of the see-through backgrounds 119 - 130 */
    private static final int[][] CLEAR_COLS = {
        {0x000000, 120}, {0xFFFFFF, 46}, {0x0A2A6B, 110}, {0x2B0F4F, 110}, {0x4A0A10, 110}, {0x0A3A1A, 110},
        {0x000000, 0}, {0x000000, 0}, {0x000000, 60}, {0x1A1A22, 100}, {0x4A3500, 100}, {0x4A0F33, 100}
    };
    /** Bright grey and white silk; the second tile of the list. */
    private static final int SILVER = 131;
    /** Dark winter night with icicles; the third tile of the list. */
    private static final int FROST = 132;
    /** The sky of the start screen; the very first tile of the list. */
    private static final int STARS = 133;
    private static boolean isClear(int bg) { return bg == NO_BG || bg >= CLEAR_BG && bg < SILVER; }
    /** 79 - 86: strong colour gradients {top, bottom} */
    private static final int[][] COLOR_BG = {
        {0xFFFF3B3B, 0xFF7A0A0A}, {0xFFFF8C1A, 0xFF7A3300}, {0xFFFFD21F, 0xFF7A5A00}, {0xFF2EE064, 0xFF0A5E24},
        {0xFF1FE3FF, 0xFF00596E}, {0xFF3B74FF, 0xFF0B1F7A}, {0xFFA64BFF, 0xFF350A7A}, {0xFFFF4FB4, 0xFF7A0F52}
    };
    /** Order of the background tiles: "No background" comes last. */
    private static int bgOrder(int pos) {
        if (pos == 0) return STARS;
        if (pos == 1) return SILVER;
        if (pos == 2) return FROST;
        pos -= 3;
        if (pos < NO_BG) return pos;
        return pos == BG_NAMES.length - 4 ? NO_BG : pos + 1;
    }
    private static final int[][] STATIC_BG2 = {
        {0xFFBFE6FF, 0xFF4C8DC8}, {0xFFF6D365, 0xFF8A5A12}, {0xFF4B1D8F, 0xFF12052B}, {0xFF050505, 0xFF000000},
        {0xFFB3121F, 0xFF3A0508}, {0xFF1C7A3A, 0xFF062712}, {0xFFFFC8A8, 0xFFE07A6A}
    };
    // static gradients, index = background index - 20
    private static final int[][] STATIC_BG = {
        {0xFF0B1030, 0xFF1B2A6B}, {0xFF1A1A1F, 0xFF2E2E36}, {0xFF0B2A14, 0xFF1F5A2C},
        {0xFF2A0508, 0xFF6B1018}, {0xFF021A2E, 0xFF0B4A6B}, {0xFF2B1038, 0xFFFF8A4D},
        {0xFF1E1038, 0xFF5B3A9E}, {0xFF0B2A2A, 0xFF2FB38E}, {0xFF20252E, 0xFF4A5566},
        {0xFF3A1230, 0xFFFF9EC8}
    };
    private static final String[] THEME_NAMES = {
        "Purple Night", "Classic Christmas", "Snowy Winter", "Christmas Night", "Golden Christmas",
        "Aurora Glass", "Sunset", "Deep Ocean", "Nether", "The End", "Forest", "Candy",
        "Midnight", "Terminal", "Paper", "Vanilla"
    };
    // {accent color, background, look}
    private static final int[][] THEME_VALS = {
        {0xFF8A5CFF, 0, 0}, {0xFFE8433F, 0, 0}, {0xFF9FD3FF, 0, 3}, {0xFF3DDC84, 30, 0},
        {0xFFFFC857, 0, 0}, {0xFF5CFFC8, 1, 3}, {0xFFFF8A4D, 1, 4}, {0xFF3D8BFF, 1, 0},
        {0xFFFF4D5A, 2, 1}, {0xFFB36BFF, 2, 3}, {0xFF3DDC84, 0, 4}, {0xFFFF5CC8, 1, 0},
        {0xFF5C7CFF, 2, 0}, {0xFF39FF14, 2, 4}, {0xFF444444, 2, 2}, {0xFFAAAAAA, 2, 1}
    };

    // {display name, mod id} - click opens the mod settings
    private static final String[][] FPS_MODS = {
        {"Sodium", "sodium"}, {"Sodium Extra", "sodium-extra"}, {"Entity Culling", "entityculling"},
        {"More Culling", "moreculling"}, {"Dynamic FPS", "dynamic_fps"}, {"ImmediatelyFast", "immediatelyfast"},
        {"Lithium", "lithium"}, {"FerriteCore", "ferritecore"}, {"Krypton", "krypton"},
        {"Bobby", "bobby"}, {"Clumps", "clumps"}, {"Smooth Scroll", "smoothscroll"}
    };
    private static final String[][] VISUAL_MODS = {
        {"Skin Layers 3D", "skinlayers3d"}, {"Wavey Capes", "waveycapes"}, {"More Cosmetics", "morecosmetics"},
        {"Skyboxify", "skyboxify"}, {"LambDynamicLights", "lambdynlights"}, {"Item Physic", "itemphysic"},
        {"Natural Motion Blur", "naturalmotionblur"}, {"No Texture Rotations", "notexturerotations"},
        {"Block Highlight", "custom-block-highlight"}, {"Not Enough Animations", "notenoughanimations"},
        {"Zoomify", "zoomify"}, {"Freelook", "freelook"}, {"Gamma Utils", "gammautils"},
        {"Toggle Name Tags", "togglenametags"}, {"Creamy Keys", "creamykeys"}
    };
    private static final String[] CAT_NAMES = {"FPS & PERFORMANCE", "VISUALS"};
    private static final int[] CAT_COLORS = {0xFF3DDC84, 0xFF8A5CFF};
    private static final String[][][] CATS = {FPS_MODS, VISUAL_MODS};

    // Mods whose settings live inside the Sodium video settings screen
    private static final java.util.Set<String> SODIUM_PAGES = java.util.Set.of(
        "sodium", "sodium-extra", "moreculling", "bobby", "notexturerotations");

    // styled button record (drawn by us, clicked through an invisible vanilla button)
    private static class Btn {
        int x, y, w, h, kind, look;
        boolean glass;   // see-through look with a thin line
        int color;   // 0 = normal look, otherwise a coloured button (Updates page)
        String label;
        boolean selected;
        String emoji;    // own emoji in front of the text (tiles of the start page)
        net.minecraft.world.item.ItemStack icon;   // old GUI: item icon on a start page tile
        boolean gold;    // animated gold button ("Customize this menu")
    }

    private static final java.util.Set<String> startupMods = new java.util.HashSet<>();

    /** Remembers which jars were in the mods folder when the game started (to flag new ones after a rescan). */
    public static void snapshotMods() {
        try (java.util.stream.Stream<Path> st = Files.list(FabricLoader.getInstance().getGameDir().resolve("mods"))) {
            st.forEach(p -> startupMods.add(p.getFileName().toString()));
        } catch (Exception ignored) {
        }
    }

    private final List<Btn> btns = new ArrayList<>();
    private final int[] secY = new int[4];
    private int W, H, OX, OY;
    private int dScroll, dMax;
    private final de.xletxzx.visuals.Mouse.Poll mouse = new de.xletxzx.visuals.Mouse.Poll(0);
    private boolean listenKey;
    private int listenIdx = -1;            // Keybinds page: this key waits for a new one (-1 = none)
    private boolean designClick, designDown, mPrev;
    private String dragId = "";
    private int bgPage = 0;
    private float rawMx, rawMy;
    private final List<int[]> headers = new ArrayList<>();
    private List<String> modFiles = new ArrayList<>();
    private EditBox searchField;
    private EditBox linkField;
    private EditBox allSearch;             // under the icons at the top right: finds everything in the mod
    private String allQ = "";
    private int beforeSearch = HOME;       // page that comes back when the search is empty again
    private boolean searchEnter;
    private static Component lit(String s) { return Component.literal(Core.tr(s)); }
    private int tw(String s) { return font.width(Core.tr(s)); }
    private EditBox packSearch;
    private EditBox extrasCtx;
    private String ctxLastId = "";
    private static String packQuery = "";
    private static String texQuery = "";
    private String search = "";
    private int scroll = 0;
    private int maxScroll = 0;
    private int listTop = 0, listBottom = 0;
    private final Screen parent;
    private int page = HOME;
    private String note = "";
    private long noteUntil = 0;

    public MenuScreen(Screen parent) {
        super(lit("XLetxzX Visual´s"));
        this.parent = parent;
    }

    // ---- settings stored in the existing config fields: theme = theme index,
    // ---- background = look * 10 + background mode
    private static int themeAccent() { return THEME_VALS[Config.get().theme % THEME_VALS.length][0]; }

    /**
     * Button / accent colour: your own button colour if you chose one, otherwise (with "Menu matches background")
     * the colour of the chosen background or picture, otherwise the theme colour.
     */
    private static int accent() {
        Config c = Config.get();
        if (c.btnColor != 0) return 0xFF000000 | c.btnColor;
        if (c.matchBg) {
            int bc = hasBgImage() ? BgImages.color(c.bgImage) : BG_ACCENT[bgMode() % BG_ACCENT.length];
            if (bc != 0) return 0xFF000000 | bc;
        }
        return themeAccent();
    }

    /** True when the menu takes its colours from the background / your button colour. */
    private static boolean styled() {
        Config c = Config.get();
        if (c.btnColor != 0) return true;
        if (!c.matchBg) return false;
        return hasBgImage() ? BgImages.color(c.bgImage) != 0 : BG_ACCENT[bgMode() % BG_ACCENT.length] != 0;
    }

    private static int mixCol(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (a & 0xFF000000) | (r << 16) | (g << 8) | bl;
    }

    /** Own text colour (Settings > Colours & background): white and grey texts take it, coloured and dark ones stay. */
    private static int tc(int color) {
        int own = Config.get().textCol;
        if (own == 0) return color;
        int r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
        int hi = Math.max(r, Math.max(g, b)), lo = Math.min(r, Math.min(g, b));
        if (hi < 90 || hi - lo > 48) return color;
        float f = hi / 255f;
        return (color & 0xFF000000) | ((int) (((own >> 16) & 255) * f) << 16) | ((int) (((own >> 8) & 255) * f) << 8) | (int) ((own & 255) * f);
    }

    /**
     * A dark menu colour: your own panel colour if you chose one (a little lighter / darker, like the normal one),
     * else tinted with the accent when the menu matches the background.
     */
    private static int tint(int base, float t) {
        int own = Config.get().panelCol;
        if (own != 0) {
            int lum = ((base >> 16) & 255) + ((base >> 8) & 255) + (base & 255) - 0x65;   // 0x65 = brightness of a normal button
            int c = lum >= 0 ? mixCol(own, 0xFFFFFFFF, Math.min(0.4f, lum / 400f)) : mixCol(own, 0xFF000000, Math.min(0.6f, -lum / 110f));
            return (base & 0xFF000000) | (c & 0xFFFFFF);
        }
        return styled() ? mixCol(base, accent(), t) : base;
    }
    private static int ownLine(int c) { int l = Config.get().lineCol; return l == 0 ? c : (c & 0xFF000000) | (l & 0xFFFFFF); }
    /** Cards in lists (mods, updates). */
    private static int cCard(boolean hov) { return hov ? tint(0xFF1F2336, 0f) : tint(0xFF161926, 0f); }

    // the menu's dark colours (buttons, borders, panels) - tinted like the background
    private static int cBtn() { return tint(0xFF1C1F2E | 0, 0.16f); }
    private static int cBtnHov() { return tint(0xFF262A3C | 0, 0.26f); }
    private static int cBorder() { return ownLine(tint(0xFF3B4056 | 0, 0.42f)); }
    private static int cPanel() { return tint(0xDD0D0F1A | 0, 0.12f); }
    private static int cSel() { return tint(0xFF2A2250 | 0, 0.35f); }
    private static int cCalm() { return ownLine(tint(0xFF2E3246 | 0, 0.28f)); }
    private static int cFrame() { return ownLine(tint(0xFF2A2E44 | 0, 0.3f)); }

    /** Matching button colour of every background (0 = keep the theme colour). */
    private static final int[] BG_ACCENT = {
        0, 0, 0, 0,                                                                   // 0-3 classic: theme colour
        0x5CFFC8, 0x9FB4FF, 0x39FF14, 0xFF7A2E, 0x3DA5FF, 0xFF4FD8, 0x5CD6FF, 0xFFE066, 0x7FA8D6, 0xB36BFF,
        0x6FA8FF, 0xBFE6FF, 0xFF5CC8, 0x3DD5FF, 0xFF9A3D, 0xFF8A4D,                     // 4-19
        0x3D6BFF, 0x9A9AAA, 0x3DDC84, 0xFF4D5A, 0x2FA8E0, 0xFF8A4D, 0xA77BFF, 0x2FD3A0, 0x7A8BA6, 0xFF8CC0,   // 20-29
        0xE8433F,                                                                     // 30 Christmas Night
        0xE8433F, 0xFFC857, 0xE8433F, 0xFF4D6A, 0xFFC857, 0x3DDC84, 0x9FD3FF, 0xFF7A2E, 0xFFC857, 0x2FB35A,   // 31-40
        0xFF6A3D, 0xB36BFF, 0xFF5CC8, 0xFF4D7A, 0x9FB4FF, 0x3DFFE0, 0x5C7CFF, 0x7FC4FF, 0xFF9EC8, 0xFF9A2E,   // 41-50
        0x2FC4D6, 0xFF4FD8, 0xB36BFF, 0xA03DFF, 0xD6CC8A, 0xFF5C8A, 0x3DDC84, 0x3DD5FF, 0xAAB4C8, 0xFFC857,   // 51-60
        0x5CB8FF, 0xFFC857, 0x9A5CFF, 0xCCCCCC, 0xFF4D5A, 0x3DDC84, 0xFF9A7A,           // 61-67
        0,                                                                            // 68 no background
        0xA8AAB0, 0x00E5FF, 0xD9A066, 0x3DB4FF, 0xFF6A3D, 0xCC5CFF, 0x3DE07F, 0xFFD24A, 0xFF4D5A, 0xBFE6FF,   // 69-78 themed
        0xFF6B6B, 0xFFA64D, 0xFFE066, 0x5CF08A, 0x5CEEFF, 0x6B9BFF, 0xC28AFF, 0xFF85CC,                       // 79-86 colours
        0xFFD25A, 0xFF5A5A, 0x6BE08A, 0x5AB4FF, 0xB36BFF, 0xFFD25A,                                             // 87-92 lights
        0x7A8CFF, 0xFF7AC8, 0x3DD5C8, 0xFF9A5C, 0x5CE0A8, 0xB08CFF, 0x3D9BFF, 0xFF7A9A, 0xCFD8FF, 0x9FC4FF,     // 93-102 clean
        0x5CFFB4, 0xD36BFF, 0xFFE6A0, 0x7FD3FF, 0x5CC8FF, 0x5CB8FF, 0xFFB45C, 0x5C9BFF, 0xCFE6FF, 0xFF6A3D,     // 103-112
        0xFF6AC8, 0xBFD0FF, 0xC88CFF, 0xBBBBBB, 0xFFC857, 0x00E5FF,                                             // 113-118
        0, 0, 0, 0, 0x5CFFC8, 0x9FB4FF, 0x39FF14, 0xFF7A2E, 0x3DA5FF, 0xFF4FD8, 0x5CD6FF, 0xFFE066,             // 119-130 see-through
        0xC9CED8,                                                                                                // 131 grey white
        0xA9C6E6,                                                                                                // 132 frost night
        0xE8C27A                                                                                                 // 133 sky of the start screen
    };

    /** Button colours to choose from on the Look page (0 = automatic). */
    private static final int[] BTN_COLS = {0x8A5CFF, 0xE8433F, 0x3DDC84, 0x3D8BFF, 0xFFC857, 0xFF8A4D, 0xFF5CC8, 0x3DD5FF, 0x9FD3FF, 0xAAAAAA};
    private static int look() { return Math.floorMod(Config.get().background / 10, 5); }
    private static int bgMode() { return Math.floorMod(Config.get().bgIndex, BG_NAMES.length); }
    private static void setLook(int l) { Config.get().background = l * 10; Config.save(); }
    private static void setBg(int b) { Config.get().bgIndex = b; Config.get().bgImage = ""; Config.save(); }

    private static boolean hasBgImage() { String s = Config.get().bgImage; return s != null && !s.isEmpty(); }

    private static List<String> bgList = new ArrayList<>();
    private static long bgListAt;

    /** Own pictures in the folder (read again every 2 seconds, so new files show up by themselves). */
    private static List<String> bgImages() {
        long now = System.currentTimeMillis();
        if (now - bgListAt > 2000) { bgListAt = now; bgList = BgImages.list(); }
        return bgList;
    }

    private void importBgImages(List<Path> files) {
        String last = null;
        int n = 0;
        for (Path p : files) { String s = BgImages.importFile(p); if (s != null) { last = s; n++; } }
        if (last != null) {
            Config.get().bgImage = last;
            Config.save();
            bgListAt = 0;
            showNote(n == 1 ? "Background set: " + last : n + " pictures added - the last one is your background now.");
        } else if (!files.isEmpty()) showNote("Only pictures (PNG, JPG, BMP, GIF) can be used as background.");
    }

    private void showNote(String s) {
        note = de.xletxzx.visuals.Tr.clean(s);
        noteUntil = System.currentTimeMillis() + 5000;
    }

    private void openConfig(String name, String modId) {
        Minecraft mc = Minecraft.getInstance();
        if (!modId.equals("sodium") && !modId.equals("sodium-extra")) {
            try {
                Class<?> c = Class.forName("com.terraformersmc.modmenu.ModMenu");
                Object s = c.getMethod("getConfigScreen", String.class, Screen.class).invoke(null, modId, this);
                if (s instanceof Screen scr) {
                    de.xletxzx.visuals.V.setScreen(mc, scr);
                    return;
                }
            } catch (Throwable t) {
                System.err.println("[XLetxzX] config screen error for " + modId + ": " + t);
            }
        }
        if (SODIUM_PAGES.contains(modId)) {
            try {
                de.xletxzx.visuals.V.setScreen(mc, new VideoSettingsScreen(this, mc, mc.options));
                return;
            } catch (Throwable t) {
                System.err.println("[XLetxzX] video settings error: " + t);
            }
        }
        showNote(name + " has no in-game settings screen (config file only).");
    }

    /** Opens the vanilla keybind screen (the XLetxzX menu key is listed under "Miscellaneous"). */
    private void openKeybinds() {
        try {
            Minecraft mc = Minecraft.getInstance();
            de.xletxzx.visuals.V.setScreen(mc, new KeyBindsScreen(this, mc.options));
        } catch (Throwable t) {
            showNote("Could not open the keybind screen.");
        }
    }

    private void openModList() {
        try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            Object s = c.getConstructor(Screen.class).newInstance(this);
            if (s instanceof Screen scr) {
                de.xletxzx.visuals.V.setScreen(Minecraft.getInstance(), scr);
                return;
            }
        } catch (Throwable ignored) {
        }
        showNote("Could not open Mod Menu.");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setLastEnum(OptionInstance opt) {
        try {
            Object cur = opt.get();
            if (cur instanceof Enum<?> e) {
                Object[] all = e.getDeclaringClass().getEnumConstants();
                opt.set(all[all.length - 1]);
            }
        } catch (Throwable ignored) {
        }
    }

    private void applyFpsPreset() {
        try {
            Options o = Minecraft.getInstance().options;
            o.renderDistance().set(8);
            o.simulationDistance().set(6);
            setLastEnum(o.particles());
            o.entityDistanceScaling().set(0.5);
            o.framerateLimit().set(de.xletxzx.visuals.XLetxzXVisuals.fpsLimit());
            o.enableVsync().set(false);
            o.biomeBlendRadius().set(1);
            o.save();
            showNote("FPS boost applied (render distance 8, minimal particles, VSync off).");
        } catch (Throwable t) {
            showNote("Could not apply FPS boost.");
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setEnumIndex(OptionInstance opt, int index) {
        try {
            Object cur = opt.get();
            if (cur instanceof Enum<?> e) {
                Object[] all = e.getDeclaringClass().getEnumConstants();
                int i = index < 0 ? all.length + index : Math.min(index, all.length - 1);
                opt.set(all[Math.max(0, i)]);
            }
        } catch (Throwable ignored) {
        }
    }

    /** level 0 = balanced, 1 = maximum, -1 = restore defaults. */
    private void applyFps(int level) {
        try {
            Options o = Minecraft.getInstance().options;
            if (level < 0) {
                o.renderDistance().set(12);
                o.simulationDistance().set(12);
                setEnumIndex(o.particles(), 0);
                o.entityDistanceScaling().set(1.0);
                o.enableVsync().set(true);
                o.biomeBlendRadius().set(2);
                o.entityShadows().set(true);
                setEnumIndex(o.cloudStatus(), -1);
                o.save();
                Core.call("clearPerfLevel");
                showNote("Video settings restored.");
                return;
            }
            boolean max = level == 1;
            o.renderDistance().set(max ? 6 : 8);
            o.simulationDistance().set(max ? 5 : 6);
            setEnumIndex(o.particles(), -1);
            o.entityDistanceScaling().set(max ? 0.5 : 0.75);
            o.framerateLimit().set(de.xletxzx.visuals.XLetxzXVisuals.fpsLimit());
            o.enableVsync().set(false);
            o.biomeBlendRadius().set(max ? 0 : 1);
            o.entityShadows().set(false);
            setEnumIndex(o.cloudStatus(), 0);
            o.save();
            showNote(max ? "FPS boost: maximum applied." : "FPS boost: balanced applied.");
        } catch (Throwable t) {
            showNote("Could not apply FPS boost.");
        }
    }

    private static final int LANG_Y = 76;   // Settings: first row of the languages (right side)
    private long resetAsk;                   // "Reset all" / "Reset back" was clicked once: until then the second click counts (0 = not asked)
    private boolean askBack;                 // which of the two was clicked

    /** The first click only asks, the second one on the same button (within 5 seconds) is a yes. */
    private boolean sure(boolean back, String about) {
        long now = System.currentTimeMillis();
        if (resetAsk == 0 || now > resetAsk || askBack != back) {
            resetAsk = now + 5000;
            askBack = back;
            showNote(about);
            rebuildWidgets();
            return false;
        }
        if (now < resetAsk - 4500) return false;   // a double click is no "yes"
        resetAsk = 0;
        return true;
    }

    /** Settings > "Reset all": the whole mod like on the first start. */
    private void resetAll() {
        if (!sure(false, "Resets everything: settings, HUD, keys, textures, waypoints and presets.")) return;
        if (Boolean.TRUE.equals(Core.call("resetAll", XLetxzXVisualsMenu.keysText()))) {
            for (net.minecraft.client.KeyMapping k : XLetxzXVisualsMenu.keys()) XLetxzXVisualsMenu.setKey(k, 0);
            Config.resetAll();
            showNote("Everything is reset. \"Reset back\" brings it back.");
        } else showNote("Could not reset, nothing was changed.");
        rebuildWidgets();
    }

    /** Settings > "Reset back": everything like it was before "Reset all". */
    private void resetBack() {
        if (!Core.bool("canResetBack")) { resetAsk = 0; showNote("Nothing to bring back - you did not reset yet."); rebuildWidgets(); return; }
        if (!sure(true, "Brings back everything you had before the reset.")) return;
        if (Core.call("resetBack", XLetxzXVisualsMenu.keysText()) instanceof String keys) {
            XLetxzXVisualsMenu.useKeys(keys);
            showNote("Everything is back like before.");
        } else showNote("Could not bring it back, please try again.");
        rebuildWidgets();
    }
    private Btn add(int kind, int x, int y, int w, int h, String label, boolean sel, Runnable r) {
        Btn b = new Btn();
        b.kind = kind; b.x = x; b.y = y; b.w = w; b.h = h; b.label = label; b.selected = sel;
        btns.add(b);
        // during the tour only the tour bubble can be clicked
        if (tourStep < 0 && !Core.bool("protectTip")) addRenderableWidget(Button.builder(Component.empty(), btn -> r.run()).bounds(x + OX, y + OY, w, h).build());
        return b;
    }

    private void applyTheme(int i) {
        Config c = Config.get();
        c.theme = i;
        c.background = THEME_VALS[i][2] * 10;
        c.bgIndex = THEME_VALS[i][1];
        Config.save();
        rebuildWidgets();
    }


    private void startTour() {
        page = HOME;
        tourStep = 0;
        tourOffered = true;
        rebuildWidgets();
    }

    /** Ends the tour (finished or skipped); it will not open by itself again. */
    private void endTour() {
        tourStep = -1;
        Config.get().tutoDone = true;
        Config.save();
        rebuildWidgets();
    }

    // ---------------------------------------------------------------- data protection

    /** Draws wrapped text, returns the y below it. */
    private int para(GuiGraphics ctx, String s, int x, int y, int w, int color) {
        for (net.minecraft.util.FormattedCharSequence l : font.split(lit(s), w)) {
            ctx.drawString(font, l, x, y, color, false);
            y += 10;
        }
        return y;
    }

    // ---------------------------------------------------------------- Keybinds: every key of the mod with an explanation
    private static final int KEY_Y = 72, KEY_H = 28;
    private long keyWait;   // right after a new key was pressed: it is still held down

    private void drawKeysPage(GuiGraphics ctx) {
        ctx.drawString(font, lit("Keybinds"), 90, 40, tc(0xFFFFFFFF), false);
        ctx.drawString(font, lit("Click a key, then press the new one."), 20, 58, tc(0xFF9EA0B8), false);
        List<net.minecraft.client.KeyMapping> ks = XLetxzXVisualsMenu.keys();
        int w = W - 40 - 60 - 4 - 110 - 10, y = KEY_Y;
        for (net.minecraft.client.KeyMapping k : ks) {
            ctx.drawString(font, Component.literal(fitText(Component.translatable(k.getName()).getString(), w)), 20, y, tc(0xFFFFFFFF), false);
            String used = XLetxzXVisualsMenu.usedBy(k);
            String s = used == null ? Core.tr(XLetxzXVisualsMenu.about(k)) : Core.tr("Same key as:") + " " + used;
            ctx.drawString(font, Component.literal(fitText(s, w)), 20, y + 10, used == null ? tc(0xFF9EA0B8) : 0xFFFFC857, false);
            y += KEY_H;
        }
        ctx.drawString(font, lit("Esc = keep the old key, Delete = no key"), 20, y + 2, tc(0xFF6F7290), false);
    }

    private static final String PRIV_COUNT = "Counts how many people play with the mod and for how long. Sends your Minecraft name and the mod version when Minecraft starts and then every 3 minutes while the game is open, and your emote when you play one near somebody with the mod. Nothing else - no IP addresses are stored, no chat, no worlds. Turning it off removes your name and your playtime; names not seen for 30 days are deleted. Only one number is kept: how many players there ever were.";
    private static final String PRIV_LIST = "Switching it on puts you in the Playtime list on Home: everyone with the mod can see your name and your playtime there. Players on the same server see the mod icon you picked next to your name, and your emotes. Who is online right now is only shown to the creator of the mod.";

    /** Protection page: the mod icon switch sits right below the texts of the online counter. */
    private int privIconsY() {
        int w = Math.min(420, W - 40);
        return 164 + (font.split(lit(PRIV_COUNT), w).size() + font.split(lit(PRIV_LIST), w).size()) * 10 + 8;
    }

    private void drawPrivacyPage(GuiGraphics ctx, int acc) {
        int w = Math.min(420, W - 40);
        ctx.drawString(font, lit("Protection"), 90, 40, tc(0xFFFFFFFF), false);
        para(ctx, "Shows your Discord friends that you play Minecraft with XLetxzX Visual´s (with a DOWNLOAD button to the XLetxzX Discord). Only works with the Discord app on this PC.", 20, 62, w, 0xFF9EA0B8);
        int y = para(ctx, PRIV_COUNT, 20, 164, w, 0xFF9EA0B8);
        para(ctx, PRIV_LIST, 20, y + 2, w, 0xFFC8CAD8);
        y = para(ctx, "Shows the XLetxzX Visual´s icon next to the names of players who use the mod (above their head, in the tab list and in the chat). To find them, the names in your tab list are sent to the counter - they are only compared, not saved.", 20, privIconsY() + 26, w, 0xFF9EA0B8);        // who you can see
        para(ctx, "Note: you only see the icon at players who also switched on the online counter. Players who switched it off use the mod too, but stay hidden.", 20, y + 6, w, 0xFFFFC857);
    }

    private boolean ownerListOpen, modListOpen;
    private int modScroll;

    // ---------------------------------------------------------------- name of the mod
    private static final String NAME = "XLetxzX Visual´s";
    /** Per letter: how far it is slid up by the mouse (0..1). */
    private final float[] nameLift = new float[NAME.length()];

    /**
     * The name in the pink -> purple colour (in every version of the mod). Move the mouse over it and the letters
     * slide up one after the other, like the big title on the title screen.
     */
    private void drawName(GuiGraphics ctx, int x, int y, float ts, int mx, int my) {
        int w = Math.round(font.width(NAME) * ts);
        boolean over = mx >= x - 4 && mx < x + w + 4 && my >= y - 5 && my < y + 10 * ts;
        float px = Math.max(1f, (float) minecraft.getWindow().getGuiScale() * de.xletxzx.visuals.V.menuZoom);
        int nx = 0;
        for (int i = 0; i < NAME.length(); i++) {
            String ch = String.valueOf(NAME.charAt(i));
            int cw = font.width(ch);
            float mid = x + (nx + cw / 2f) * ts;
            float want = over ? Math.max(0f, 1f - Math.abs(mx - mid) / (22f * ts)) : 0f;
            nameLift[i] += (want - nameLift[i]) * Math.min(1f, btnDt * 12f);
            ctx.pose().pushMatrix();
            ctx.pose().translate(x + nx * ts, y - Math.round(nameLift[i] * 4f * ts * px) / px);
            ctx.pose().scale(ts, ts);
            ctx.drawString(font, ch, 0, 0, lerpCol(Config.get().nameCol1 == 0 ? 0xFFFF7EC8 : Config.get().nameCol1, Config.get().nameCol2 == 0 ? 0xFFB47CFF : Config.get().nameCol2, i / (float) (NAME.length() - 1)), false);
            ctx.pose().popMatrix();
            nx += cw;
        }
    }

    // ---------------------------------------------------------------- "N modules"
    private List<String[]> modCache = new ArrayList<>();
    private long modCacheAt;

    /** Everything that is switched on: {name, page, HUD key}. Asked twice a second. */
    private List<String[]> modules() {
        long now = System.currentTimeMillis();
        if (now - modCacheAt > 500) {
            modCacheAt = now;
            List<String[]> l = new ArrayList<>();
            if (Core.call("modulesOn") instanceof String[] all) for (String s : all) l.add(s.split("\t", -1));
            modCache = l;
        }
        return modCache;
    }

    /** List of everything that is on (opened by "N modules" at the top left). A click on a row opens its page. */
    private void drawModList(GuiGraphics ctx, int mx, int my, boolean click, int acc) {
        List<String[]> l = modules();
        int rowH = 15, colW = 142, maxRows = Math.max(3, (H - 30 - 30 - 44) / rowH);
        int cols = Math.max(1, Math.min(Math.max(1, (W - 40) / colW), (l.size() + maxRows - 1) / maxRows));
        int allRows = Math.max(1, (l.size() + cols - 1) / cols), rows = Math.min(maxRows, allRows);
        modScroll = Math.max(0, Math.min(allRows - rows, modScroll));
        int bx = 10, by = 30, bw = Math.max(170, cols * colW + 16), bh = 38 + rows * rowH + 8;
        de.xletxzx.visuals.XTitleScreen.round(ctx, bx, by, bw, bh, 8, 0xF00B0D14, false);
        de.xletxzx.visuals.XTitleScreen.round(ctx, bx, by, bw, bh, 8, 0x40FFFFFF, true);
        ctx.drawString(font, Component.literal(l.size() + " " + Core.tr("modules on")), bx + 12, by + 10, tc(0xFFFFFFFF), false);
        ctx.drawString(font, Component.literal(fitText(l.isEmpty() ? "Nothing is switched on." : "Click one to open its page.", bw - 24)), bx + 12, by + 22, tc(0xFF8F91A8), false);
        for (int i = modScroll * cols; i < l.size() && i < (modScroll + rows) * cols; i++) {
            String[] m = l.get(i);
            int cw = (bw - 16) / cols, x = bx + 8 + (i % cols) * cw, y = by + 36 + (i / cols - modScroll) * rowH;
            boolean h = inRect(mx, my, x, y, cw - 2, rowH - 1);
            if (h) de.xletxzx.visuals.XTitleScreen.round(ctx, x, y, cw - 2, rowH - 1, 4, 0x2AFFFFFF, false);
            de.xletxzx.visuals.XTitleScreen.round(ctx, x + 6, y + 5, 4, 4, 2, 0xFF3DDC84, false);
            ctx.drawString(font, Component.literal(fitText(m[0], cw - 24)), x + 16, y + 3, tc(h ? 0xFFFFFFFF : 0xFFD6D8E4), false);
            if (h && click && m.length > 2) {
                modListOpen = false;
                page = EXTRAS;
                try { Core.call("openExtras", Integer.parseInt(m[1]), m[2]); } catch (NumberFormatException ignored) {}
                rebuildWidgets();
                return;
            }
        }
        if (allRows > rows) {
            int px = vbar(ctx, "mods", bx + bw - 6, by + 36, rows * rowH, modScroll * rowH, (allRows - rows) * rowH, mx, my, click, acc);
            if (barId.equals("mods")) modScroll = Math.round(px / (float) rowH);
        }
        if (click && !inRect(mx, my, bx, by, bw, bh)) modListOpen = false;
    }
    private int logScroll, logMax;   // Changelog page
    private String barId = "";       // the scroll bar that is being pulled right now
    private int barGrab;

    /** Scroll bar of the menu's own pages: can be pulled with the mouse. x = left edge (2 wide). Returns the new scroll. */
    private int vbar(GuiGraphics ctx, String id, int x, int top, int h, int s, int max, int mx, int my, boolean click, int col) {
        if (max <= 0 || h <= 4) return 0;
        s = Math.max(0, Math.min(max, s));
        int bh = Math.min(h - 2, Math.max(18, h * h / (h + max)));
        int by = top + Math.round((h - bh) * (s / (float) max));
        boolean hov = inRect(mx, my, x - 3, top, 8, h);
        if (!designDown) barId = "";
        if (hov && click) { barId = id; barGrab = my >= by && my < by + bh ? my - by : bh / 2; }
        boolean drag = barId.equals(id);
        if (drag) {
            s = Math.max(0, Math.min(max, Math.round((my - barGrab - top) / (float) (h - bh) * max)));
            by = top + Math.round((h - bh) * (s / (float) max));
        }
        int wide = hov || drag ? 1 : 0;   // a little thicker under the mouse
        ctx.fill(x, top, x + 2, top + h, 0x22FFFFFF);
        de.xletxzx.visuals.XTitleScreen.round(ctx, x - wide, by, 2 + 2 * wide, bh, 1 + wide, col, false);
        return s;
    }

    /** Owner only: who plays with the mod right now (opened by clicking "N online" at the top). */
    private void drawOwnerList(GuiGraphics ctx, int mx, int my, boolean click, int acc) {
        Object n = Core.call("onlineNames");
        String all = n == null ? "" : n.toString();
        List<String> names = new ArrayList<>();
        for (String s : all.split(",\\s*")) if (!s.isBlank()) names.add(s.trim());
        int total = Core.num("onlineTotal");
        int allTime = Core.num("onlineAllTime");
        // 2026-12-23 (user, second time): clean - calm dark card, one count, colour only in the small letter tiles
        int rowH = 21, n0 = names.size(), maxRows = Math.max(3, Math.min(12, (H - 30 - 30 - 60) / rowH));
        int colW = 150, cols = Math.max(1, Math.min(Math.max(1, (W - 60) / colW), (n0 + maxRows - 1) / maxRows));
        int rows = Math.max(1, Math.min(maxRows, (n0 + cols - 1) / cols));
        int shownNames = Math.min(n0, rows * cols), hidden = n0 - shownNames;
        // no title and no count here (user 2026-12-23): the "N active" button above already says it
        String foot = allTime > 0 ? allTime + " players all time" : total >= 0 ? total + " players in the last 30 days" : "";
        int bw = Math.max(Math.max(200, 14 + tw(foot) + 14), cols * colW + 16);
        int headH = foot.isEmpty() ? 0 : 29, bh = headH + 7 + rows * rowH + (hidden > 0 ? 14 : 0) + 6;
        int bx = 28, by = 30;
        // 2026-12-23 (user, third time): a nicer background - violet at the top, night blue at the bottom, with a soft glow around it
        de.xletxzx.visuals.XTitleScreen.round(ctx, bx - 3, by - 3, bw + 6, bh + 6, 13, 0x1CB07CFF, false);
        de.xletxzx.visuals.XTitleScreen.round(ctx, bx - 1, by - 1, bw + 2, bh + 2, 11, 0x30B07CFF, false);
        de.xletxzx.visuals.XTitleScreen.roundGrad(ctx, bx, by, bw, bh, 10, 0xFF46267A, 0xFF152450);
        de.xletxzx.visuals.XTitleScreen.round(ctx, bx, by, bw, bh, 10, 0x70C9A4FF, true);
        if (!foot.isEmpty()) ctx.drawString(font, lit(foot), bx + 14, by + 12, tc(0xFFC6B4EA), false);
        if (headH > 0) ctx.fill(bx + 14, by + headH, bx + bw - 14, by + headH + 1, 0x38D9C2FF);
        int y0 = by + headH + 7, cw = (bw - 16) / cols;
        if (names.isEmpty()) ctx.drawString(font, lit("Nobody is online right now."), bx + 14, y0 + 5, tc(0xFFC8CAD8), false);
        int[] colors = {0xFFFF8FCB, 0xFF74BFFF, 0xFF66DDAA, 0xFFF5C76E, 0xFFBD93FF, 0xFFFF9E80, 0xFF6ADBDB, 0xFFFF8595};
        String me = Minecraft.getInstance().getUser().getName();
        for (int i = 0; i < shownNames; i++) {
            int cx = bx + 8 + (i % cols) * cw, cy = y0 + (i / cols) * rowH, rw = cw - (cols > 1 ? 4 : 0);
            String nm = names.get(i), first = "?";
            int c = colors[Math.floorMod(nm.toLowerCase(java.util.Locale.ROOT).hashCode(), colors.length)];   // everybody keeps the own colour
            boolean self = nm.equalsIgnoreCase(me);
            // every player on a soft light plate, your own one is pink
            boolean over = inRect(mx, my, cx, cy, rw, rowH - 2);
            de.xletxzx.visuals.XTitleScreen.round(ctx, cx, cy, rw, rowH - 2, 6, self ? (over ? 0x50FF8FCB : 0x34FF8FCB) : over ? 0x2CFFFFFF : 0x12FFFFFF, false);
            de.xletxzx.visuals.XTitleScreen.round(ctx, cx + 6, cy + 3, 14, 14, 4, 0x90000000 | c & 0xFFFFFF, false);
            for (int k = 0; k < nm.length(); k++) if (Character.isLetterOrDigit(nm.charAt(k))) { first = nm.substring(k, k + 1).toUpperCase(java.util.Locale.ROOT); break; }
            ctx.drawString(font, first, cx + 13 - font.width(first) / 2, cy + 6, 0xFFFFFFFF, false);
            int room = rw - 32 - (self ? tw("You") + 8 : 0);
            while (nm.length() > 2 && font.width(nm) > room) nm = nm.substring(0, nm.length() - 1);
            ctx.drawString(font, Component.literal(nm), cx + 27, cy + 6, tc(0xFFFFFFFF), false);
            if (self) ctx.drawString(font, lit("You"), cx + rw - 6 - tw("You"), cy + 6, tc(0xFFFFB8DE), false);
        }
        if (hidden > 0) ctx.drawString(font, lit("+ " + hidden + " more"), bx + 14, y0 + rows * rowH + 3, tc(0xFFC6B4EA), false);
        // a click outside the list closes it
        if (click && !inRect(mx, my, bx, by, bw, bh)) ownerListOpen = false;
    }

    /** Tab width: smaller in a narrow window, so the tabs never run into the icons at the top right. */
    private int tabW() { return Math.max(40, Math.min(60, (W - 152 - 118 - (TABS.length - 1) * 4) / TABS.length)); }

    private int tabX0() {
        int all = TABS.length * tabW() + (TABS.length - 1) * 4;
        return Math.max(118, Math.min((W - all) / 2, W - 152 - all));
    }

    /** True while the start page is open (the HUD of the game is hidden then, so the page is calm). */
    public static boolean homeOpen() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && de.xletxzx.visuals.V.screen(mc) instanceof MenuScreen m && m.page == HOME;
    }

    /** Middle of the start page: {centre x, button width, top, -, title y, "active" y (owner only), first button y}. */
    private int[] homeL() {
        int l = 20 + (W - 176) / 3 + 10, r = W - 186, cx = W / 2, bw = 200;
        if (cx - bw / 2 < l || cx + bw / 2 > r) { cx = (l + r) / 2; bw = Math.max(90, Math.min(200, r - l)); }
        int chip = Core.bool("isOwner") ? 24 : 0;   // only the owner has the "N active" chip
        int y = 28 + Math.max(5, (H - 52 - (12 + chip + 20 + 3 * 22 + 2 * 6)) / 2);
        return new int[]{cx, bw, y, 0, y, y + 22, y + 12 + chip + 20};
    }

    /** List on the right of the start page: {x, first y, width, row height, gap}. */
    private int[] homeT() {
        int g = 4, h = Math.max(18, Math.min(28, (H - 72) / 6 - g));   // the search is above it
        return new int[]{W - 172, Math.max(43, 28 + (H - 52 - 6 * h - 5 * g) / 2), 160, h, g};
    }

    // ---------------------------------------------------------------- search for everything
    /** The search field, right under the icons at the top right. */
    private int[] searchRect() { return new int[]{W - 148, 24, 140, 13}; }

    /** New text in the search: the results use the whole page, an empty field brings the old page back. */
    private void searchAll(String t) {
        if (t.equals(allQ)) return;
        allQ = t;
        if (!t.isBlank()) de.xletxzx.visuals.NewMarks.see("search1");
        if (!t.isBlank() && page != SEARCH) { beforeSearch = page; page = SEARCH; modListOpen = false; ownerListOpen = false; }
        else if (t.isEmpty() && page == SEARCH) page = beforeSearch;
        else return;
        rebuildWidgets();
        if (allSearch != null) setFocused(allSearch);
    }

    private void drawSearch(GuiGraphics ctx, int mx, int my, int acc) {
        if (allSearch == null) return;
        int[] r = searchRect();
        boolean hov = inRect(mx, my, r[0], r[1], r[2], r[3]), on = allSearch.isFocused(), x = !allQ.isEmpty();
        glass(ctx, r[0], r[1], r[2], r[3], 6, gFill(hov || on), glassLine(hov || on, acc));
        de.xletxzx.visuals.Icons.draw(ctx, "search", r[0] + 6, r[1] + 3, tc(hov || on ? 0xFFFFFFFF : 0xFFB8BACB));
        if (!x && de.xletxzx.visuals.NewMarks.isNew("search1")) de.xletxzx.visuals.NewMarks.draw(ctx, r[0] + r[2] - 10, r[1] + 3);
        boolean hx = x && inRect(mx, my, r[0] + r[2] - 15, r[1], 15, r[3]);
        if (x) de.xletxzx.visuals.Icons.draw(ctx, "cross", r[0] + r[2] - 12, r[1] + 3, hx ? 0xFFFF5C5C : 0xFF9A9CB8);
        if (hx && designClick) { designClick = false; allSearch.setValue(""); }
        else if (hov && designClick && !on) setFocused(allSearch);
    }

    /** Opens what was clicked in the results: a page number (texture packs: "4|name") or one of the words below. */
    private void openResult(String r) {
        String[] p = r.split("\\|", 2);
        switch (p[0]) {
            case "keys": page = KEYS; break;
            case "tour": startTour(); return;
            case "look": setLook = true; page = SETTINGS; break;
            case "perf": setLook = false; page = SETTINGS; break;
            default: page = Integer.parseInt(p[0]);
        }
        if (page == PACKS) packQuery = "";
        if (page == EXTRAS && p.length == 1) Core.call("extrasHome");
        if (page == IMPORT) texQuery = p.length > 1 ? p[1] : "";
        rebuildWidgets();
    }
    /** See-through box with a thin line. */
    private void glass(GuiGraphics ctx, int x, int y, int w, int h, int r, int fill, int line) {
        de.xletxzx.visuals.XTitleScreen.round(ctx, x, y, w, h, crn(r), ao(fill), false);
        de.xletxzx.visuals.XTitleScreen.round(ctx, x, y, w, h, crn(r), line, true);
    }
    /** Fill of the see-through boxes: your panel colour, as solid as chosen. */
    private static int gFill(boolean hov) {
        int own = Config.get().panelCol, a = 255 * Math.max(0, Math.min(100, Config.get().glass)) / 100;
        int c = own != 0 ? (hov ? mixCol(own, 0xFFFFFFFF, 0.12f) : own) : hov ? 0x161A26 : 0x0A0C12;
        return (Math.min(255, hov ? a + 58 : a) << 24) | (c & 0xFFFFFF);
    }
    private static int gLine() {
        int l = Config.get().lineCol;
        return (255 * Math.max(0, Math.min(100, Config.get().lineAlpha)) / 100 << 24) | (l == 0 ? 0xFFFFFF : l & 0xFFFFFF);
    }
    /** Corner size r, as round as chosen (6 = normal). */
    private static int crn(int r) { return Math.round(r * Config.get().corner / 6f); }
    private static int slideMax() { return Math.max(0, Math.min(10, Config.get().slide)); }
    private static int glassLine(boolean on, int acc) { return on ? (acc & 0x00FFFFFF) | 0xCC000000 : gLine(); }

    // hover value (0..1) of every button: everything slides a little under the mouse
    private final java.util.Map<String, Float> btnHov = new java.util.HashMap<>();
    private long btnLast;
    private float btnDt;

    private float slide(Btn b, boolean hov) {
        String k = page + "|" + b.x + "|" + b.y + "|" + b.kind;
        float v = btnHov.getOrDefault(k, 0f);
        v += ((hov ? 1f : 0f) - v) * Math.min(1f, btnDt * 12f);
        if (v < 0.004f && !hov) v = 0f;
        btnHov.put(k, v);
        return v;
    }

    /** True when no picture / animated background is chosen: you see the game behind the menu. */
    public static boolean clearBackground() { return !hasBgImage() && isClear(bgMode()); }
    public static void useClearBackground() { setBg(NO_BG); }

    /** See-through background: blur, your colours over the game (as strong as chosen) and a calm effect. */
    private void clearBg(GuiGraphics ctx, int mx, int my, long t) {
        Config c = Config.get();
        int w = this.width, h = this.height;
        boolean world = minecraft.level != null;
        if (!world) de.xletxzx.visuals.XTitleScreen.background(ctx, w, h, mx, my, t);   // opened from the title screen
        else if (c.bgBlur > 0 && Core.num("perfLevel") != 1) de.xletxzx.visuals.V.blur(ctx);   // Low: no blur (costs FPS on weak PCs)
        if (world || c.bgCol1 != 0 || c.bgCol2 != 0) {
            int a = (255 * Math.max(0, Math.min(100, c.bgDark)) / 100) << 24;
            int c1 = c.bgCol1 & 0xFFFFFF, c2 = c.bgCol2 == 0 ? c1 : c.bgCol2 & 0xFFFFFF;
            ctx.fillGradient(0, 0, w, h, a | c1, a | c2);
        }
        if (c.bgFx <= 0) return;
        int n = Math.max(4, c.bgFxAmount * 120 / 100);
        double s = t / 1000.0;
        if (c.bgFx == 3) {   // now and then a shooting star
            long no = (long) (s / 6.5);
            double q = (s - no * 6.5) / 0.9;   // 0 - 1 while it flies
            if (q < 1) {
                int seed = (int) (no % 9973) * 5;
                double hx = (0.1 + 0.6 * hash(seed + 1)) * w + q * w * 0.28, hy = (0.05 + 0.35 * hash(seed + 2)) * h + q * w * 0.12;
                double vis = Math.sin(Math.PI * q);
                for (int k = 0; k < 40; k++) {
                    int al = (int) (190 * vis * (1 - k / 40.0));
                    if (al < 4) continue;
                    ctx.pose().pushMatrix();
                    ctx.pose().translate((float) (hx - k * 1.1), (float) (hy - k * 0.47));
                    ctx.fill(0, 0, 1, 1, (al << 24) | 0xFFFFFF);
                    ctx.pose().popMatrix();
                }
            }
        }
        for (int i = 0; i < n; i++) {
            float r1 = hash(i * 3 + 1), r2 = hash(i * 3 + 2), r3 = hash(i * 3 + 3);
            double x = r1 * w, y;
            int fw = 1, fh = 1, al;
            if (c.bgFx == 1) {          // squares float up
                fw = fh = 1 + (int) (r3 * 3);
                y = h + 6 - (s * (5 + r3 * 12) + r2 * (h + 12)) % (h + 12);
                x += Math.sin(s / 2.6 + i) * 6;
                al = 20 + (int) (r2 * 55);
            } else if (c.bgFx == 2) {   // snow
                fw = fh = 1 + (int) (r3 * 2);
                y = (s * (14 + r3 * 22) + r2 * (h + 12)) % (h + 12) - 6;
                x += Math.sin(s / 1.4 + i) * 8;
                al = 70 + (int) (r2 * 110);
            } else if (c.bgFx == 3) {   // stars
                y = r2 * h;
                al = 40 + (int) (150 * (0.5 + 0.5 * Math.sin(s * (0.8 + r3 * 1.6) + i * 2.1)));
            } else {                    // rain
                fh = 6 + (int) (r3 * 8);
                y = (s * (190 + r3 * 130) + r2 * (h + 20)) % (h + 20) - 14;
                al = 30 + (int) (r2 * 50);
            }
            ctx.pose().pushMatrix();
            ctx.pose().translate((float) x, (float) y);
            ctx.fill(0, 0, fw, fh, (al << 24) | 0xFFFFFF);
            ctx.pose().popMatrix();
        }
    }

    /** Buttons of the start page, Close and Discord. */
    private void drawGlass(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        int text = 0xFFFFFFFF;
        if (b.kind == 1) {   // the main button: filled with your colour, the text is dark on light colours
            int c = hov ? mixCol(acc, 0xFFFFFFFF, 0.25f) : acc;
            int lum = (((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255)) / 10;
            if (lum > 150) text = 0xFF10141C;
            glass(ctx, b.x, b.y, b.w, b.h, 6, (c & 0x00FFFFFF) | 0xE6000000, 0);
        } else if (b.kind == 4) {
            glass(ctx, b.x, b.y, b.w, b.h, 5, hov ? 0xFF5865F2 : 0x735865F2, hov ? 0xFF8A93FF : 0x668A93FF);
        } else glass(ctx, b.x, b.y, b.w, b.h, b.h > 18 ? 6 : 5, hov ? gFill(true) : gFill(false), glassLine(hov, acc));
        String[] il = b.kind == 4 ? new String[]{null, b.label} : de.xletxzx.visuals.Icons.forLabel(b.label);
        String lab = il[0] == null ? b.label : il[1];
        int iw = b.kind == 4 ? DC_IW : il[0] != null ? 11 : 0;
        float v = slide(b, hov);
        int fw = Math.round(v * b.w);   // a light fill slides in from the left, the text moves with it
        if (fw > 2) de.xletxzx.visuals.XTitleScreen.round(ctx, b.x, b.y, fw, b.h, crn(b.h > 18 ? 6 : 5), b.kind == 1 ? 0x40FFFFFF : 0x1CFFFFFF, false);
        int tx = b.x + (b.w - iw - tw(lab)) / 2 + Math.round(v * Math.max(0, Math.min(slideMax(), (b.w - iw - tw(lab)) / 2 - 2)));
        if (b.kind == 4) drawDiscordIcon(ctx, tx, b.y + (b.h - DC_H) / 2);
        else if (il[0] != null) de.xletxzx.visuals.Icons.draw(ctx, il[0], tx, b.y + (b.h - 7) / 2, text);
        ctx.drawString(font, lit(lab), tx + iw, b.y + (b.h - 8) / 2, tc(text), false);
    }

    private Btn iconTip;   // icon under the mouse: its name is drawn at the very end, over everything

    /** One of the icons at the top right. */
    private void topIcon(GuiGraphics ctx, Btn b, boolean hov, int acc, String symbol) {
        iconBg(ctx, b, hov, acc);
        de.xletxzx.visuals.Emoji.draw(ctx, symbol, b.x + b.w / 2f - 7, b.y + b.h / 2f - 7, 14, hov || b.selected ? 0xFFFFFFFF : 0xFFE2E5F0);
        if (isNewLabel(b.label)) de.xletxzx.visuals.NewMarks.draw(ctx, b.x + b.w - 5, b.y);
        if (hov) iconTip = b;
    }

    private void drawIconTip(GuiGraphics ctx) {
        Btn b = iconTip;
        iconTip = null;
        if (b == null) return;
        String about = switch (b.label) {
            case "Updates" -> "Get the newest version of the mod.";
            case "Presets" -> "Save all your settings and load them again.";
            case "Changelog" -> "See what is new.";
            case "Look & backgrounds" -> "Change the look of this menu.";
            case "Texture packs" -> "See and add your resource packs.";
            case "Settings" -> "Keys, language and protection.";
            default -> "";
        };
        int tw = Math.max(tw(b.label), about.isEmpty() ? 0 : tw(about)), th = about.isEmpty() ? 15 : 26;
        int x = Math.min(b.x + b.w / 2 - tw / 2 - 6, W - 8 - tw - 12), y = 41;   // below the search
        de.xletxzx.visuals.XTitleScreen.round(ctx, x, y, tw + 12, th, 5, 0xF00B0D14, false);
        de.xletxzx.visuals.XTitleScreen.round(ctx, x, y, tw + 12, th, 5, 0x30FFFFFF, true);
        ctx.drawString(font, lit(b.label), x + 6, y + 4, tc(0xFFFFFFFF), false);
        if (!about.isEmpty()) ctx.drawString(font, lit(about), x + 6, y + 15, tc(0xFFA9ABC0), false);
    }
    /** Background of the small icons at the top right: nothing, until the mouse is on it or its page is open. */
    private void iconBg(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        if (hov || b.selected) glass(ctx, b.x, b.y, b.w, b.h, 5, hov ? 0x40FFFFFF : 0x24FFFFFF, b.selected ? glassLine(true, acc) : gLine());
    }

    private static String activeText(int n) { return n < 0 ? "... active" : n + " active"; }

    /** The "N active" chip on the start page: {x, y, w, h}. */
    private int[] activeRect(String s) {
        int[] L = homeL();
        int w = 8 + 5 + 5 + tw(s) + 8;
        return new int[]{L[0] - w / 2, L[5], w, 14};
    }

    // ---------------------------------------------------------------- "Playtime": who plays the most with the mod
    private static final int PLAY_ROW = 12;

    /** The list below "N modules" (only while the online counter is on), null = not shown. */
    private String[] playBoard() { return !Config.get().oldGui && Core.call("playtime") instanceof String[] a ? a : null; }

    /** {x, y, width, height, rows, footer height}. As many rows as fit above your player. */
    private int[] playL(String[] b) {
        int own = playOwn(b), room = H - 28 - 44 - (int) ((H - 90) * 0.62f) - 22 - 5;
        // your own line stays below the list when you are not among the first rows
        boolean foot = !Core.bool("playtimeListed") || own < 0 || own >= Math.max(3, Math.min(10, room / PLAY_ROW));
        int f = foot ? 16 : 0;
        int rows = Math.min(b.length, Math.max(3, Math.min(10, (room - f) / PLAY_ROW)));
        return new int[]{10, 28, Math.min(180, (W - 176) / 3 + 10), 22 + Math.max(1, rows) * PLAY_ROW + f + 5, rows, f};
    }

    // closed: only the word "Playtime". The mouse on it opens the list and every time counts up from 0.
    private static float playOpen;
    private static boolean playHover;
    private int playScroll;   // first row that is shown: everybody is in the list, the mouse wheel moves it
    private static long playAt, playSince;
    private int[] playNow(int[] F, int mx, int my) {
        long now = System.currentTimeMillis();
        int[] r = playSize(F);
        boolean on = inRect(mx, my, r[0], r[1], r[2], r[3]) || designDown && barId.equals("play");
        if (!on && playOpen <= 0) playScroll = 0;
        if (on && !playHover && playOpen < 0.3f) playSince = now;
        playHover = on;
        float step = Math.min(100, now - playAt) / 170f; playAt = now;
        playOpen = Math.max(0, Math.min(1, playOpen + (on ? step : -step)));
        return playSize(F);
    }
    private int[] playSize(int[] F) {
        float e = playOpen * playOpen * (3 - 2 * playOpen); int cw = font.width(lit("Playtime")) + 20;
        return new int[]{F[0], F[1], Math.round(cw + (F[2] - cw) * e), Math.round(18 + (F[3] - 18) * e), F[4], F[5]};
    }
    /** How far the times have counted up, 0..1 (fast at first, then slower). */
    private static float playCount() { float q = Math.max(0, Math.min(1, (System.currentTimeMillis() - playSince - 100) / 1300f)); return 1 - (1 - q) * (1 - q) * (1 - q); }

    /** Your place in the list, -1 = not in it. */
    private int playOwn(String[] b) {
        String me = Minecraft.getInstance().getUser().getName();
        for (int i = 0; i < b.length; i++) if (b[i].startsWith(me + "\t")) return i;
        return -1;
    }

    private static String playTime(long min) { return min < 60 ? min + "m" : min < 6000 ? min / 60 + "h " + min % 60 + "m" : min / 60 + "h"; }

    private void drawPlaytime(GuiGraphics ctx, String[] b, int[] P, int mx, int my, boolean click, int acc) {
        int x = P[0], y = P[1], w = P[2], own = playOwn(b);
        glass(ctx, x, y, w, P[3], 8, gFill(false), gLine());
        ctx.drawString(font, lit("Playtime"), x + 10, y + 5 + Math.round(2 * playOpen), tc(0xFFFFFFFF), false);
        if (playOpen <= 0) return;
        float count = playCount();
        int ry = y + 21, max = Math.max(0, b.length - P[4]);
        playScroll = Math.max(0, Math.min(max, playScroll));
        if (max > 0 && playOpen >= 1) {
            String all = b.length + (b.length == 1 ? " player" : " players");
            ctx.drawString(font, all, x + w - 10 - font.width(all), y + 7, tc(0xFF8F91A8), false);
            int s = vbar(ctx, "play", x + w - 5, y + 20, P[4] * PLAY_ROW - 2, playScroll * PLAY_ROW, max * PLAY_ROW, mx, my, click, acc);
            if (barId.equals("play")) playScroll = Math.round(s / (float) PLAY_ROW);
        }
        int rankW = font.width((playScroll + P[4]) + ": ");
        if (P[4] == 0 && playOpen >= 1) ctx.drawString(font, Component.literal(fitText("Nobody is in here yet.", w - 20)), x + 10, ry, tc(0xFF8F91A8), false);
        int[] medal = {0xFFFFD27A, 0xFFD5DAE6, 0xFFE0A477};
        for (int i = playScroll; i < playScroll + P[4]; i++, ry += PLAY_ROW) {
            if (ry + 9 > y + P[3] - 3) return;   // still opening
            String[] r = b[i].split("\t");
            String rank = (i + 1) + ":", nm = r[0], time = playTime((long) (Long.parseLong(r[1]) * (double) count) / 60000);
            if (i == own) de.xletxzx.visuals.XTitleScreen.round(ctx, x + 5, ry - 2, w - 10, PLAY_ROW, 4, 0x24FFFFFF, false);
            int nx = x + 10 + rankW, tx = x + w - 10 - font.width(time);
            while (nm.length() > 2 && nx + font.width(nm) > tx - 6) nm = nm.substring(0, nm.length() - 1);
            ctx.drawString(font, rank, x + 10, ry, tc(i < 3 ? medal[i] : 0xFF8F91A8), false);
            ctx.drawString(font, nm, nx, ry, tc(i == own ? 0xFFFFFFFF : 0xFFDDDFE9), false);
            ctx.drawString(font, time, tx, ry, tc(0xFF9EA0B8), false);
        }
        if (P[5] == 0 || playOpen < 1) return;
        int fy = y + P[3] - 16;
        if (Core.bool("playtimeListed")) {   // not among the first rows: your own place and time below the list
            String time = playTime((long) (Core.num("playtimeOwn") * (double) count)), place = own < 0 ? "" : (own + 1) + ": ";
            ctx.drawString(font, place, x + 10, fy + 1, tc(0xFF8F91A8), false);
            ctx.drawString(font, lit("You"), x + 10 + font.width(place), fy + 1, tc(0xFFFFFFFF), false);
            ctx.drawString(font, time, x + w - 10 - font.width(time), fy + 1, tc(0xFF9EA0B8), false);
        } else {   // the counter was switched on before this list existed: nobody is shown without knowing it
            boolean h = inRect(mx, my, x + 5, fy - 3, w - 10, 14);
            de.xletxzx.visuals.XTitleScreen.round(ctx, x + 5, fy - 3, w - 10, 14, 4, h ? 0x3CFFFFFF : 0x1CFFFFFF, false);
            drawCentered(ctx, fitText("Show me in this list", w - 20), x + w / 2, fy, h ? 0xFFFFFFFF : 0xFFD6D8E4);
            if (h && click) Core.call("joinPlaytime");
        }
    }

    /** Middle of the start page: the head and the name in one line, for the owner also how many play right now. */
    private void drawHomeHead(GuiGraphics ctx, boolean owner, int onl, boolean hovA, int acc, long t, int mx, int my) {
        int[] L = homeL();
        int cx = L[0];

        // name: about 1.5 times the normal size, in whole screen pixels so the letters stay sharp
        String nm = NAME;
        float px = Math.max(1f, (float) minecraft.getWindow().getGuiScale() * de.xletxzx.visuals.V.menuZoom);
        float ts = Math.max(1, Math.round(px * 1.5f)) / px;
        // the head left of the name, as high as the letters (8 x 8 points like a letter, so its pixels stay sharp)
        int all = Math.round((8 + 5 + font.width(nm)) * ts), x0 = cx - all / 2;
        ctx.pose().pushMatrix();
        ctx.pose().translate((float) x0, (float) L[4]);
        ctx.pose().scale(ts, ts);
        ctx.blit(RenderPipelines.GUI_TEXTURED, de.xletxzx.visuals.ModLogo.icon(), 0, 0, 0f, 0f, 8, 8, 256, 256, 256, 256);
        ctx.pose().popMatrix();
        drawName(ctx, x0 + Math.round(13 * ts), L[4], ts, mx, my);

        // only the owner: how many play with the mod right now (click = who)
        if (owner) {
            String s = activeText(onl);
            int[] A = activeRect(s);
            glass(ctx, A[0], A[1], A[2], A[3], 7, hovA || ownerListOpen ? gFill(true) : gFill(false), glassLine(hovA || ownerListOpen, acc));
            int glow = 150 + (int) (105 * (0.5 + 0.5 * Math.sin(t / 500.0)));
            de.xletxzx.visuals.XTitleScreen.round(ctx, A[0] + 8, A[1] + 5, 5, 4, 2, (glow << 24) | 0x3DDC84, false);
            ctx.drawString(font, lit(s), A[0] + 18, A[1] + 3, tc(0xFFE6E8F0), false);
        }
        // (the version is on the Settings page now)
    }

    /** Area of the start page the current tour step points at (window coordinates). */
    private int[] tourRect() {
        int t = TOUR_TARGET[Math.max(0, Math.min(TOUR_TARGET.length - 1, tourStep))];
        int tx0 = tabX0(), ts = tabW() + 4;
        switch (t) {
            case 1: return new int[]{tx0 - 2, 3, TABS.length * ts, 22};
            case 2: return new int[]{tx0 + ts - 2, 3, ts, 22};
            case 3: return new int[]{tx0 + 2 * ts - 2, 3, ts, 22};
            case 4: return new int[]{W - 78, 3, 24, 22};
            case 5: return new int[]{W - 30, 3, 24, 22};
            case 6: return new int[]{tx0 - 2, 3, ts, 22};
            case 7: { int[] T = homeT(); return new int[]{T[0] - 4, T[1] - 4, T[2] + 8, 6 * T[3] + 5 * T[4] + 8}; }
            case 8: return new int[]{W - 126, 3, 24, 22};
            case 9: return new int[]{W - 102, 3, 24, 22};
            case 10: return new int[]{W - 54, 3, 24, 22};
            case 11: return new int[]{0, H - 24, W, 24};
            default: {
                int[] L = homeL();
                return new int[]{L[0] - L[1] / 2 - 8, L[2] - 8, L[1] + 16, L[6] + 78 + 8 - (L[2] - 8)};
            }
        }
    }

    private boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Tour overlay: dims everything except the highlighted area and shows a text bubble. */
    private void drawTour(GuiGraphics ctx, int mx, int my, boolean click, int acc) {
        int[] r = tourRect();
        int dim = 0xB0000000;
        ctx.fill(0, 0, W, r[1], dim);
        ctx.fill(0, r[1] + r[3], W, H, dim);
        ctx.fill(0, r[1], r[0], r[1] + r[3], dim);
        ctx.fill(r[0] + r[2], r[1], W, r[1] + r[3], dim);
        frame(ctx, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, acc);
        frame(ctx, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, (acc & 0x00FFFFFF) | 0x66000000);

        String[] step = TOUR[tourStep];
        boolean toggle = step.length > 2 && "online".equals(step[2]);
        int bw = Math.min(240, W - 40);
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(lit(step[1]), bw - 20);
        int bh = 52 + lines.size() * 10 + 22 + (toggle ? 24 : 0);
        int bx, by;
        if (r[0] + r[2] + 14 + bw <= W - 8) {          // right of the highlight
            bx = r[0] + r[2] + 14;
            by = Math.max(36, Math.min(H - 30 - bh, r[1] + Math.min(r[3], 40) / 2 - 20));
        } else if (r[0] - 14 - bw >= 8 && r[3] > 30) {  // left of a big highlight (tiles)
            bx = r[0] - 14 - bw;
            by = Math.max(36, Math.min(H - 30 - bh, r[1]));
        } else if (r[1] > H / 2) {                       // above the bottom bar
            bx = (W - bw) / 2;
            by = r[1] - 14 - bh;
        } else if (r[3] <= 30) {                          // below a small highlight at the top
            bx = Math.max(8, Math.min(W - bw - 8, r[0] + r[2] / 2 - bw / 2));
            by = r[1] + r[3] + 12;
        } else {                                          // centred on the window
            bx = (W - bw) / 2;
            by = Math.max(36, (H - bh) / 2);
        }
        ctx.fill(bx + 2, by + 3, bx + bw + 2, by + bh + 3, 0x66000000);
        box(ctx, bx, by, bw, bh, acc, 0xF2141722, true);
        ctx.fill(bx + 1, by + 1, bx + bw - 1, by + 3, acc);
        ctx.drawString(font, lit("Tuto  ·  " + (tourStep + 1) + " / " + TOUR.length), bx + 10, by + 9, acc, false);
        // progress bar
        int pbw = bw - 20 - tw("Tuto  ·  00 / 00") - 10;
        if (pbw > 20) {
            int pbx = bx + bw - 10 - pbw;
            ctx.fill(pbx, by + 12, pbx + pbw, by + 14, 0xFF2A2E42);
            ctx.fill(pbx, by + 12, pbx + pbw * (tourStep + 1) / TOUR.length, by + 14, acc);
        }
        ctx.drawString(font, lit(step[0]), bx + 10, by + 22, tc(0xFFFFFFFF), true);
        int ty = by + 36;
        for (net.minecraft.util.FormattedCharSequence l : lines) { ctx.drawString(font, l, bx + 10, ty, tc(0xFFC8CAD8), false); ty += 10; }

        // online counter switch (in the tutorial instead of a pop-up at start)
        boolean ht = false;
        if (toggle) {
            boolean on = Core.bool("onlineCounter");
            String tl = "Online counter: " + (on ? "ON" : "OFF");
            int tW = tw(tl) + 20, tY = ty + 4;
            ht = inRect(mx, my, bx + 10, tY, tW, 16);
            box(ctx, bx + 10, tY, tW, 16, on ? acc : cBorder(), on ? (ht ? (acc | 0xFF303030) : acc) : (ht ? cBtnHov() : cBtn()), true);
            ctx.drawString(font, lit(tl), bx + 20, tY + 4, tc(0xFFFFFFFF), false);
        }

        // buttons
        boolean last = tourStep == TOUR.length - 1;
        String next = last ? "Done" : "Next";
        int nw = Math.max(44, tw(next) + 16), by2 = by + bh - 24;
        int nx = bx + 10;
        boolean hn = inRect(mx, my, nx, by2, nw, 16);
        box(ctx, nx, by2, nw, 16, acc, hn ? (acc | 0xFF303030) : acc, true);
        ctx.drawString(font, lit(next), nx + (nw - tw(next)) / 2, by2 + 4, tc(0xFFFFFFFF), true);
        int px = nx + nw + 6, pw2 = Math.max(40, tw("Back") + 14);
        boolean hb = tourStep > 0 && inRect(mx, my, px, by2, pw2, 16);
        if (tourStep > 0) {
            box(ctx, px, by2, pw2, 16, hb ? acc : cBorder(), hb ? cBtnHov() : cBtn(), true);
            ctx.drawString(font, lit("Back"), px + (pw2 - tw("Back")) / 2, by2 + 4, tc(0xFFDDDDEE), false);
        }
        String skip = "Skip";
        int sx = bx + bw - tw(skip) - 10;
        boolean hs = inRect(mx, my, sx - 3, by2, tw(skip) + 6, 16);
        ctx.drawString(font, lit(skip), sx, by2 + 4, hs ? 0xFFFFFFFF : tc(0xFF8F91A8), false);

        if (click) {
            if (ht) Core.call("setOnlineCounter", !Core.bool("onlineCounter"));
            else if (hn) { if (last) endTour(); else tourStep++; }
            else if (hb) tourStep--;
            else if (hs) endTour();
        }
    }

    /** First start / after the update: "these 3 things are on, you find them in Settings > Protection" - only Confirm. */
    private void drawProtectTip(GuiGraphics ctx, int mx, int my, boolean click, int acc) {
        boolean de = false;
        try { String lc = minecraft.options.languageCode; de = lc != null && lc.startsWith("de"); } catch (Throwable ignored) {}
        String title = "Tip";
        String intro = de ? "Diese 3 Sachen sind jetzt an:" : "These 3 things are now on:";
        String[][] items = de ? new String[][]{
            {"Discord-Status", "Deine Discord-Freunde sehen, dass du mit XLetxzX Visual´s spielst."},
            {"Online-Zähler", "Dein Minecraft-Name und die Mod-Version werden beim Start von Minecraft und dann alle 3 Minuten gesendet, solange das Spiel offen ist. Spielst du ein Emote, sehen es Spieler mit der Mod in deiner Nähe. Dein Name und deine Spielzeit stehen in der Playtime-Liste auf Home, die alle mit der Mod sehen."},
            {"Mod-Icons", "Du siehst das XLetxzX-Icon neben Spielern, die die Mod auch haben - und sie deins."}}
            : new String[][]{
            {"Discord status", "Your Discord friends see that you play with XLetxzX Visual´s."},
            {"Online counter", "Your Minecraft name, the mod version and the mod icon you picked are sent when Minecraft starts and then every 3 minutes while the game is open. When you play an emote, players with the mod near you see it. Your name and playtime are in the Playtime list on Home, which everyone with the mod can see."},
            {"Mod icons", "You see the XLetxzX icon next to players who also use the mod - and they see yours."}};
        String where = de ? "Du findest sie in Settings > Protection." : "You find them in Settings > Protection.";
        String ok = "Confirm";

        int bw = Math.min(280, W - 40), tw2 = bw - 24;
        List<List<net.minecraft.util.FormattedCharSequence>> texts = new ArrayList<>();
        int bh = 30 + 14;
        for (String[] it : items) { List<net.minecraft.util.FormattedCharSequence> l = font.split(lit(it[1]), tw2 - 10); texts.add(l); bh += 12 + l.size() * 10 + 6; }
        bh += 16 + 28;
        int bx = (W - bw) / 2, by = Math.max(10, (H - bh) / 2);

        ctx.fill(-3, -3, W + 3, H + 3, 0x99000000);
        ctx.fill(bx + 2, by + 3, bx + bw + 2, by + bh + 3, 0x66000000);
        box(ctx, bx, by, bw, bh, acc, 0xF2141722, true);
        ctx.fill(bx + 1, by + 1, bx + bw - 1, by + 3, acc);
        ctx.drawString(font, lit(title), bx + 12, by + 10, acc, true);
        int y = by + 26;
        ctx.drawString(font, lit(intro), bx + 12, y, tc(0xFFFFFFFF), false);
        y += 16;
        for (int i = 0; i < items.length; i++) {
            ctx.fill(bx + 12, y + 2, bx + 16, y + 6, 0xFF3DDC84);
            ctx.drawString(font, lit(items[i][0] + "  ·  " + (de ? "AN" : "ON")), bx + 22, y, tc(0xFFFFFFFF), false);
            y += 12;
            for (net.minecraft.util.FormattedCharSequence l : texts.get(i)) { ctx.drawString(font, l, bx + 22, y, tc(0xFFB7B9CC), false); y += 10; }
            y += 6;
        }
        ctx.drawString(font, lit(where), bx + 12, y + 2, tc(0xFFFFC857), false);
        int nw = Math.max(70, tw(ok) + 24), nx = bx + (bw - nw) / 2, ny = by + bh - 24;
        boolean hn = inRect(mx, my, nx, ny, nw, 16);
        box(ctx, nx, ny, nw, 16, acc, hn ? (acc | 0xFF303030) : acc, true);
        ctx.drawString(font, lit(ok), nx + (nw - tw(ok)) / 2, ny + 4, tc(0xFFFFFFFF), true);
        if (click && hn) {
            Core.call("confirmProtect");
            rebuildWidgets();
        }
    }

    /**
     * After the update, only for players who had the counter on before the Playtime list existed: they were told that only
     * the creator sees their name, so they are asked once before everybody can see it.
     */
    private void drawListTip(GuiGraphics ctx, int mx, int my, boolean click, int acc) {
        boolean de = false;
        try { String lc = minecraft.options.languageCode; de = lc != null && lc.startsWith("de"); } catch (Throwable ignored) {}
        String text = de ? "Auf Home gibt es jetzt die Playtime-Liste mit allen Spielern. Mit Confirm stehen dein Minecraft-Name und deine Spielzeit darin, und alle mit der Mod sehen sie. Du kannst es jederzeit in Settings > Protection beim Online-Zähler ausschalten."
            : "Home now has the Playtime list with all players. With Confirm your Minecraft name and your playtime are in it, and everyone with the mod can see them. You can switch it off at any time in Settings > Protection at the online counter.";
        String no = de ? "Ohne mich" : "Not me", ok = "Confirm";
        int bw = Math.min(260, W - 40);
        List<net.minecraft.util.FormattedCharSequence> l = font.split(lit(text), bw - 24);
        int bh = 28 + l.size() * 10 + 34, bx = (W - bw) / 2, by = Math.max(10, (H - bh) / 2);
        ctx.fill(-3, -3, W + 3, H + 3, 0x99000000);
        ctx.fill(bx + 2, by + 3, bx + bw + 2, by + bh + 3, 0x66000000);
        box(ctx, bx, by, bw, bh, acc, 0xF2141722, true);
        ctx.fill(bx + 1, by + 1, bx + bw - 1, by + 3, acc);
        ctx.drawString(font, lit("Playtime"), bx + 12, by + 10, acc, true);
        int y = by + 27;
        for (net.minecraft.util.FormattedCharSequence s : l) { ctx.drawString(font, s, bx + 12, y, tc(0xFFB7B9CC), false); y += 10; }
        int w1 = Math.max(70, tw(ok) + 24), w2 = Math.max(60, tw(no) + 20), x1 = bx + (bw - w1 - w2 - 8) / 2, x2 = x1 + w1 + 8, ny = by + bh - 24;
        boolean h1 = inRect(mx, my, x1, ny, w1, 16), h2 = inRect(mx, my, x2, ny, w2, 16);
        box(ctx, x1, ny, w1, 16, acc, h1 ? (acc | 0xFF303030) : acc, true);
        ctx.drawString(font, lit(ok), x1 + (w1 - tw(ok)) / 2, ny + 4, tc(0xFFFFFFFF), true);
        box(ctx, x2, ny, w2, 16, h2 ? acc : cBorder(), h2 ? cBtnHov() : cBtn(), true);
        ctx.drawString(font, lit(no), x2 + (w2 - tw(no)) / 2, ny + 4, tc(0xFFDDDDEE), false);
        if (click && (h1 || h2)) {
            Core.call("answerListTip", h1);
            rebuildWidgets();
        }
    }

    private void openModsFolder() {
        try {
            Files.createDirectories(modsDir());
            de.xletxzx.visuals.V.openPath(modsDir());
        } catch (Throwable t) {
            showNote("Could not open the folder: " + t.getMessage());
        }
    }

    /**
     * Auto size: looks at the player's real screen (pixels) and picks the GUI scale that makes the menu clean -
     * big enough to read, but never squeezed together (a high GUI scale like "Auto" or 4 on a small screen
     * leaves only ~480x270 points, then everything sits on top of each other). Only while this menu is open;
     * the game's own GUI scale is put back when the menu closes.
     */
    static int bestScale(int fw, int fh) {
        int best = 1;
        for (int s = 1; s <= 8; s++) if (fw / s >= 640 && fh / s >= 360) best = s;
        return best;
    }

    private void autoScale() {
        if (minecraft == null || !Config.get().autoScale) return;
        try {
            com.mojang.blaze3d.platform.Window win = minecraft.getWindow();
            int best = bestScale(win.getWidth(), win.getHeight());
            // full screen: the size can be made smaller with the bar in the settings
            float eff = Config.get().fullScreen ? fullSize(best, Config.get().fsScale) : best;
            int gui = (int) Math.ceil(eff);
            float z = eff / gui;                       // 1 = whole GUI scale, pixel-sharp
            if (win.getGuiScale() != gui) win.setGuiScale(gui);
            de.xletxzx.visuals.V.menuZoom = z;
            this.width = (int) Math.ceil(win.getGuiScaledWidth() / z);
            this.height = (int) Math.ceil(win.getGuiScaledHeight() / z);
        } catch (Throwable ignored) {}
    }

    /**
     * Screen pixels per menu point in full screen. pct 0 = by itself: the same size as in the window, it only uses
     * the whole screen. The bar in the settings makes it smaller.
     */
    static float fullSize(int best, int pct) {
        float eff = pct <= 0 ? best : Math.round(best * Math.min(100, pct) / 25f) / 4f;
        return Math.max(1f, Math.min(best, eff));
    }

    /** Puts the game's own GUI scale back (menu closed or another screen opened from it). */
    static void restoreScale(Minecraft mc) {
        de.xletxzx.visuals.V.menuZoom = 1f;
        try {
            com.mojang.blaze3d.platform.Window win = mc.getWindow();
            int own = win.calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
            if (win.getGuiScale() != own) win.setGuiScale(own);
        } catch (Throwable ignored) {}
    }

    @Override
    public void removed() {
        super.removed();
        if (minecraft != null) restoreScale(minecraft);
    }

    private void computeWindow() {
        autoScale();
        int sw = this.width, sh = this.height;
        W = Math.min(sw - 8, Math.max(480, Math.min(900, sw * 84 / 100)));
        W = Math.max(Math.min(400, sw - 8), Math.min(sw - 8, W * Math.max(60, Math.min(130, Config.get().winScale)) / 100));
        H = Math.min(sh - 8, Math.max(300, Math.min(460, sh * 80 / 100)));
        if (Config.get().fullScreen) { W = sw; H = sh; }   // Settings > Full screen: the menu takes the whole screen
        OX = (sw - W) / 2;
        OY = (sh - H) / 2;
    }


    private Path modsDir() {
        return FabricLoader.getInstance().getGameDir().resolve("mods");
    }

    private static boolean isFabricMod(Path p) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(p.toFile())) {
            return z.getEntry("fabric.mod.json") != null;
        } catch (Exception e) {
            return false;
        }
    }

    private List<String> listMods() {
        try (java.util.stream.Stream<Path> st = Files.list(modsDir())) {
            List<String> out = new ArrayList<>();
            st.forEach(p -> {
                String n = p.getFileName().toString();
                if (n.toLowerCase().endsWith(".jar")) out.add(n);
            });
            java.util.Collections.sort(out);
            return out;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** Drag & drop of .jar files onto the window copies them into the mods folder. */
    @Override
    public void onFilesDrop(List<Path> paths) {
        int ok = 0;
        String last = "";
        // pictures dropped onto the window become your menu background
        List<Path> pics = new ArrayList<>();
        for (Path p : paths) if (BgImages.isImage(p.getFileName().toString())) pics.add(p);
        if (!pics.isEmpty()) {
            importBgImages(pics);
            page = DESIGN;
            rebuildWidgets();
            paths = new ArrayList<>(paths);
            paths.removeAll(pics);
        }
        for (Path p : paths) {
            String n = p.getFileName().toString();
            if (n.toLowerCase().endsWith(".zip")) {
                try {
                    Path rp = FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
                    Files.createDirectories(rp);
                    Files.copy(p, rp.resolve(n), StandardCopyOption.REPLACE_EXISTING);
                    showNote("Added texture pack " + n);
                    Core.call("rescanPacks");
                    page = IMPORT;
                    rebuildWidgets();
                } catch (Exception e) {
                    showNote("Import failed: " + e.getMessage());
                }
                continue;
            }
            if (!n.toLowerCase().endsWith(".jar")) { showNote("Drop a texture pack (.zip) or a mod (.jar)."); continue; }
            if (!isFabricMod(p)) { showNote(n + " is not a Fabric mod."); continue; }
            try {
                Files.createDirectories(modsDir());
                Files.copy(p, modsDir().resolve(n), StandardCopyOption.REPLACE_EXISTING);
                ok++;
                last = n;
            } catch (Exception e) {
                showNote("Import failed: " + e.getMessage());
            }
        }
        if (ok > 0) {
            showNote(ok == 1 ? "Imported " + last + " - restart the game to load it."
                    : "Imported " + ok + " mods - restart the game to load them.");
            page = IMPORT;
            rebuildWidgets();
        }
    }

    /** Downloads a mod from a direct https link into the mods folder (only Fabric mods). */
    private void downloadMod(String raw) {
        final String link = raw == null ? "" : raw.trim();
        if (link.isEmpty()) { showNote("Paste a direct download link first."); return; }
        showNote("Downloading...");
        Thread th = new Thread(() -> {
            String msg;
            try {
                URI u = URI.create(link);
                if (!"https".equalsIgnoreCase(u.getScheme())) throw new IllegalStateException("the link must start with https://");
                HttpClient hc = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
                HttpRequest req = HttpRequest.newBuilder(u).header("User-Agent", "XLetxzX-Visuals").build();
                HttpResponse<InputStream> resp = hc.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (resp.statusCode() != 200) throw new IllegalStateException("server answered " + resp.statusCode());
                String path = resp.uri().getPath();
                String fn = path.substring(path.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._+-]", "_");
                if (!fn.toLowerCase().endsWith(".jar")) throw new IllegalStateException("the link must point to a .jar file");
                Path dir = FabricLoader.getInstance().getGameDir().resolve("mods");
                Files.createDirectories(dir);
                Path tmp = dir.resolve(fn + ".part");
                long max = 100L * 1024 * 1024;
                try (InputStream in = resp.body(); OutputStream out = Files.newOutputStream(tmp)) {
                    byte[] buf = new byte[8192];
                    long total = 0;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        total += n;
                        if (total > max) throw new IllegalStateException("file is too big");
                        out.write(buf, 0, n);
                    }
                }
                if (!isFabricMod(tmp)) {
                    Files.deleteIfExists(tmp);
                    throw new IllegalStateException("that file is not a Fabric mod");
                }
                Files.move(tmp, dir.resolve(fn), StandardCopyOption.REPLACE_EXISTING);
                msg = "Imported " + fn + " - restart the game to load it.";
            } catch (Exception e) {
                msg = "Download failed: " + e.getMessage();
            }
            final String m = msg;
            Minecraft.getInstance().execute(() -> {
                showNote(m);
                if (page == IMPORT) rebuildWidgets();
            });
        }, "XLetxzX-Import");
        th.setDaemon(true);
        th.start();
    }

    private int contentHeight(int cols, String q) {
        int h = 0;
        for (int c = 0; c < CATS.length; c++) {
            int n = 0;
            for (String[] m : CATS[c]) if (m[0].toLowerCase().contains(q)) n++;
            if (n == 0) continue;
            h += 20 + ((n + cols - 1) / cols) * 30 + 6;
        }
        return h;
    }

    // the menu can be drawn smaller than the GUI scale (full screen): the mouse is turned into menu points
    private static double mm(double v) { return v / de.xletxzx.visuals.V.menuZoom; }

    //#if MC >= 1.21.9
    private static net.minecraft.client.input.MouseButtonEvent mm(net.minecraft.client.input.MouseButtonEvent e) {
        return new net.minecraft.client.input.MouseButtonEvent(mm(e.x()), mm(e.y()), e.buttonInfo());
    }
    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean twice) { return modListOpen || ownerListOpen || super.mouseClicked(mm(e), twice); }   // an open list takes every click
    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e) { return super.mouseReleased(mm(e)); }
    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e, double dx, double dy) { return super.mouseDragged(mm(e), mm(dx), mm(dy)); }
    //#else
    //$$ @Override
    //$$ public boolean mouseClicked(double x, double y, int b) { return modListOpen || ownerListOpen || super.mouseClicked(mm(x), mm(y), b); }
    //$$ @Override
    //$$ public boolean mouseReleased(double x, double y, int b) { return super.mouseReleased(mm(x), mm(y), b); }
    //$$ @Override
    //$$ public boolean mouseDragged(double x, double y, int b, double dx, double dy) { return super.mouseDragged(mm(x), mm(y), b, mm(dx), mm(dy)); }
    //#endif

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        mouseX = mm(mouseX);
        mouseY = mm(mouseY);
        if (modListOpen) { modScroll -= (int) Math.signum(verticalAmount); return true; }
        if (page == HOME && playHover && playOpen > 0) { playScroll = Math.max(0, playScroll - 2 * (int) Math.signum(verticalAmount)); return true; }
        if (page == MODLIST) {
            de.xletxzx.visuals.SmoothScroll.page("modlist", verticalAmount * 28, v -> { scroll = Math.max(0, scroll - v); rebuildWidgets(); });
            return true;
        }
        if (page == SETTINGS && setLook) { Core.call("scrollLook", verticalAmount); return true; }
        if (page == SEARCH) { Core.call("scrollSearch", verticalAmount); return true; }
        if (page == DESIGN) {
            de.xletxzx.visuals.SmoothScroll.page("design", verticalAmount * 28, v -> dScroll = Math.max(0, Math.min(dMax, dScroll - v)));
            return true;
        }
        if (page == CHANGELOG) {
            de.xletxzx.visuals.SmoothScroll.page("log", verticalAmount * 28, v -> logScroll = Math.max(0, Math.min(logMax, logScroll - v)));
            return true;
        }
        if (page == EXTRAS || page == PACKS || page == SETTINGS || page == IMPORT || page == PRESETS) {
            Core.call("scroll", page == EXTRAS ? 1 : page == PACKS ? 2 : page == SETTINGS ? 3 : page == PRESETS ? 5 : 4, mouseX, mouseY, verticalAmount);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    protected void init() {
        Core.clearTr();
        if (page != KEYS) listenIdx = -1;
        computeWindow();
        btns.clear();
        headers.clear();
        searchField = null;
        linkField = null;
        packSearch = null;
        extrasCtx = null;
        allSearch = null;
        if (page != SEARCH) allQ = "";
        if (page == CHANGELOG) de.xletxzx.visuals.NewMarks.seeLog();
        ctxLastId = "";
        Config c = Config.get();
        int areaW = W - 40;

        Core.call("updAutoCheck");   // once per game start, only when "check when the menu opens" is on
        // the tutorial starts by itself the first time, until it was finished or skipped (Settings > Tuto)
        if (page == HOME && tourStep < 0 && !tourOffered && c.tourAuto && !c.tutoDone && !Core.bool("protectTip")) {
            tourOffered = true;
            tourStep = 0;
        }

        // tabs
        int tabW = tabW();
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            int tx0 = tabX0();
            add(5, tx0 + i * (tabW + 4), 5, tabW, 18, TABS[i], page == TAB_PAGES[i], () -> { page = TAB_PAGES[idx]; scroll = 0; if (page == EXTRAS) Core.call("extrasHome"); rebuildWidgets(); });
        }
        // icons (top right)
        add(16, W - 148, 5, 20, 18, "Updates", page == UPDATES, () -> { page = UPDATES; rebuildWidgets(); });
        add(15, W - 124, 5, 20, 18, "Presets", page == PRESETS, () -> { page = PRESETS; rebuildWidgets(); });
        add(13, W - 100, 5, 20, 18, "Changelog", page == CHANGELOG, () -> { page = CHANGELOG; rebuildWidgets(); });
        add(14, W - 76, 5, 20, 18, "Look & backgrounds", page == DESIGN, () -> { page = DESIGN; rebuildWidgets(); });
        add(6, W - 52, 5, 20, 18, "Texture packs", page == IMPORT, () -> { page = IMPORT; rebuildWidgets(); });
        add(8, W - 28, 5, 20, 18, "Settings", page == SETTINGS && !setLook, () -> { page = SETTINGS; setLook = false; rebuildWidgets(); });

        if (page == HOME && Config.get().oldGui) {
            // the old start page (before 12.12.): three buttons in the middle, 2 x 3 item tiles on the right
            int img = (W - 176) / 3;
            int regionStart = 20 + img + 20;
            int regionEnd = W - 176 - 10;
            int bx = (regionStart + regionEnd) / 2 - 95;
            int gy = H < 300 ? 25 : 28;
            int bh = H < 300 ? 20 : 22;
            int by = Math.max(80, H / 2 - 10 - (H < 300 ? 28 : 0));
            add(1, bx, by, 190, bh, "Continue", false, this::onClose);
            add(0, bx, by + gy, 190, bh, "TXT", false, () -> { page = PACKS; rebuildWidgets(); });
            add(0, bx, by + gy * 2, 190, bh, "Extras", false, () -> { page = EXTRAS; scroll = 0; Core.call("extrasHome"); rebuildWidgets(); });
            int tx = W - 168, ty = 44, tw = 78, th = 40, tg = 4;
            String[] names = {"Extras|" + Core.num("hudOn") + " HUD on", "TXT|" + Core.num("mixChanged") + " changed", "Settings|Keys & language", "Look|Themes", "Changelog|What's new", "Tuto|How it works"};
            net.minecraft.world.item.Item[] items = {net.minecraft.world.item.Items.NETHER_STAR, net.minecraft.world.item.Items.END_CRYSTAL, net.minecraft.world.item.Items.COMPARATOR,
                    net.minecraft.world.item.Items.PAINTING, net.minecraft.world.item.Items.WRITABLE_BOOK, net.minecraft.world.item.Items.COMPASS};
            int[] pages = {EXTRAS, PACKS, SETTINGS, DESIGN, CHANGELOG, -1};
            for (int i = 0; i < names.length; i++) {
                final int pg = pages[i];
                add(10, tx + (i % 2) * (tw + tg), ty + (i / 2) * (th + tg), tw, th, names[i], false, () -> {
                    if (pg < 0) startTour(); else { page = pg; if (pg == SETTINGS) setLook = false; if (pg == EXTRAS) Core.call("extrasHome"); rebuildWidgets(); }
                }).icon = de.xletxzx.visuals.V.stack(items[i]);
            }
        } else if (page == HOME) {
            int[] L = homeL();
            int bx = L[0] - L[1] / 2, by = L[6];
            add(1, bx, by, L[1], 22, "Continue", false, this::onClose).glass = true;
            add(0, bx, by + 28, L[1], 22, "TXT", false, () -> { page = PACKS; rebuildWidgets(); }).glass = true;
            add(0, bx, by + 56, L[1], 22, "Extras", false, () -> { page = EXTRAS; scroll = 0; Core.call("extrasHome"); rebuildWidgets(); }).glass = true;
            // one tidy list on the right: icon, name, short info
            int[] T = homeT();
            String[] names = {"Extras|" + Core.num("hudOn") + " HUD on", "TXT|" + Core.num("mixChanged") + " changed", "Settings|Keys & language", "Look|Themes", "Changelog|What's new", "Tuto|How it works"};
            String[] icons = {"star", "brush", "gear", "image", "scroll", "cap"};
            int[] pages = {EXTRAS, PACKS, SETTINGS, DESIGN, CHANGELOG, -1};
            for (int i = 0; i < names.length; i++) {
                final int pg = pages[i];
                add(10, T[0], T[1] + i * (T[3] + T[4]), T[2], T[3], names[i], false, () -> {
                    if (pg < 0) startTour(); else { page = pg; if (pg == SETTINGS) setLook = false; if (pg == EXTRAS) Core.call("extrasHome"); rebuildWidgets(); }
                }).emoji = icons[i];
            }
        } else if (page == DESIGN) {
            add(0, 20, 36, 60, 16, "< Back", false, () -> { page = HOME; rebuildWidgets(); });
        } else if (page == SETTINGS && setLook) {
            // "Customize this menu" (gold button on the start page): only the colours + background, nothing of the Settings
            add(0, 20, 36, 60, 16, "< Back", false, () -> { page = HOME; setLook = false; rebuildWidgets(); });
        } else if (page == SETTINGS) {
            int bw = 170;
            // (performance is an own big card of the Extras since 2026-12-24)
            // menu width (60 - 130 %), right next to the title
            // menu width (60 - 130 %): drag bar right next to the title, drawn in render (winBar)
            int hb = (bw - 4) / 2;
            add(0, 20, 75, hb, 14, "Keybinds", false, () -> { page = KEYS; rebuildWidgets(); });
            add(0, 20 + hb + 4, 75, bw - hb - 4, 14, "Credits", false, () -> { page = CREDITS; rebuildWidgets(); });
            add(2, 20, 92, hb, 14, "Tuto: " + (c.tourAuto ? "ON" : "OFF"), c.tourAuto, () -> {
                c.tourAuto = !c.tourAuto;
                if (c.tourAuto) c.tutoDone = false;   // switched on: shown the next time the menu opens
                Config.save(); rebuildWidgets();
            });
            add(2, 20 + hb + 4, 92, bw - hb - 4, 14, "3D: " + (c.mode3d ? "ON" : "OFF"), c.mode3d, () -> {
                c.mode3d = !c.mode3d;
                Config.save(); rebuildWidgets();
            });
            // (Full screen, Title screen and Old GUI are in "Customize this menu" now)
            add(0, 20, 109, bw, 14, "Protection  >", false, () -> { page = PRIVACY; rebuildWidgets(); });
            add(0, 20, 126, bw, 14, "Restore video settings", false, () -> applyFps(-1));
            add(2, 20, 143, bw, 14, listenKey ? "Press a key..." : "Menu key: " + XLetxzXVisualsMenu.keyName(), listenKey, () -> { listenKey = !listenKey; rebuildWidgets(); });
            boolean askA = resetAsk > 0 && !askBack, askB = resetAsk > 0 && askBack;
            add(0, 20, 160, bw, 14, askA ? "Sure? Click again" : "Reset all", false, this::resetAll).color = askA ? UPD_RED : 0;
            add(0, 20, 177, bw, 14, askB ? "Sure? Click again" : "Reset back", false, this::resetBack).color = askB ? UPD_RED : 0;
            Object cur = Core.call("language");
            for (int i = 0; i < LANG_CODES.length; i++) {
                final String code = LANG_CODES[i];
                add(2, SET_X + (i % 3) * 57, LANG_Y + (i / 3) * 22, 56, 20, "    " + LANG_NAMES[i], code.equals(cur), () -> {
                    Core.call("setLanguage", code); rebuildWidgets();
                });
            }
        } else if (page == KEYS) {
            add(0, 20, 36, 60, 16, "< Back", false, () -> { page = SETTINGS; setLook = false; rebuildWidgets(); });
            List<net.minecraft.client.KeyMapping> ks = XLetxzXVisualsMenu.keys();
            for (int i = 0; i < ks.size(); i++) {
                final int idx = i;
                final net.minecraft.client.KeyMapping k = ks.get(i);
                int y = KEY_Y + i * KEY_H;
                add(2, W - 20 - 60 - 4 - 110, y, 110, 18, listenIdx == i ? "Press a key..." : k.getTranslatedKeyMessage().getString(), listenIdx == i,
                    () -> { listenIdx = listenIdx == idx ? -1 : idx; rebuildWidgets(); });
                add(0, W - 20 - 60, y, 60, 18, "Reset", false, () -> { listenIdx = -1; XLetxzXVisualsMenu.setKey(k, 0); rebuildWidgets(); });
            }
            add(0, 20, KEY_Y + ks.size() * KEY_H + 16, 170, 18, "All Minecraft keys", false, this::openKeybinds);
        } else if (page == PRIVACY) {
            add(0, 20, 36, 60, 16, "< Back", false, () -> { page = SETTINGS; rebuildWidgets(); });
            boolean dcOn = Core.bool("discord"), onOn = Core.bool("onlineCounter");
            int bw = Math.min(260, W - 40);
            add(2, 20, 84, bw, 20, "Discord status: " + (dcOn ? "ON" : "OFF"), dcOn, () -> {
                Core.call("setDiscord", !dcOn); rebuildWidgets();
            });
            add(2, 20, 140, bw, 20, "Online counter: " + (onOn ? "ON" : "OFF"), onOn, () -> {
                Core.call("setOnlineCounter", !onOn); rebuildWidgets();
            });
            boolean icOn = Core.bool("modIcons");
            add(2, 20, privIconsY(), bw, 20, "Mod icons next to names: " + (icOn ? "ON" : "OFF"), icOn, () -> {
                Core.call("setModIcons", !icOn); rebuildWidgets();
            });
        } else if (page == PRESETS) {
            add(0, 20, 36, 60, 16, "< Back", false, () -> { page = HOME; rebuildWidgets(); });
            ctxLastId = "";
            extrasCtx = new EditBox(font, OX + 24, OY + 90, 200, 16, lit("Input"));
            extrasCtx.setMaxLength(60000);   // preset / page codes are long
            extrasCtx.setVisible(false);
            extrasCtx.setResponder(t -> Core.call("setExtrasCtxText", t));
            addRenderableWidget(extrasCtx);
        } else if (page == CREDITS) {
            add(0, 20, H - 50, 120, 18, "Back", false, () -> { page = HOME; rebuildWidgets(); });
        } else if (page == EXTRAS) {
            extrasCtx = new EditBox(font, OX + 24, OY + 90, 100, 16, lit("Input"));
            extrasCtx.setMaxLength(256);   // chat hotkeys can be long commands
            extrasCtx.setVisible(false);
            extrasCtx.setResponder(t -> Core.call("setExtrasCtxText", t));
            addRenderableWidget(extrasCtx);
        } else if (page == IMPORT) {
            int[] r = (int[]) Core.call("packSearchRect", OX + 12, OY + 36, W - 24);
            if (r != null) {
                packSearch = new EditBox(font, r[0], r[1], r[2], r[3], lit("Search"));
                packSearch.setMaxLength(40);
                packSearch.setHint(lit("Search packs..."));
                packSearch.setValue(texQuery);
                packSearch.setResponder(t -> texQuery = t);
                addRenderableWidget(packSearch);
            }
        } else if (page == MODLIST) {
            // MODS: all mods in one list
            int top = 64;
            int bottom = H - 30;
            listTop = top;
            listBottom = bottom;
            searchField = new EditBox(font, 20 + OX, 38 + OY, 150, 18, lit("Search"));
            searchField.setMaxLength(40);
            searchField.setHint(lit("Search mods..."));
            searchField.setValue(search);
            searchField.setResponder(t -> {
                if (!t.equals(search)) {
                    search = t;
                    scroll = 0;
                    rebuildWidgets();
                }
            });
            addRenderableWidget(searchField);
            if (!search.isEmpty()) setInitialFocus(searchField);
            add(1, 176, 38, 70, 18, "FPS boost", false, () -> applyFps(0));
            add(0, 252, 38, 70, 18, "Mod Menu", false, this::openModList);
            add(0, 328, 38, 70, 18, "Import", false, () -> { page = IMPORT; rebuildWidgets(); });

            int cols = Math.max(2, Math.min(4, areaW / 150));
            int gap = 6;
            int cw = (areaW - gap * (cols - 1)) / cols;
            int ch = 24;
            String q = search.toLowerCase().trim();
            maxScroll = Math.max(0, contentHeight(cols, q) - (bottom - top));
            scroll = Math.min(scroll, maxScroll);
            int y = top - scroll;
            for (int cat = 0; cat < CATS.length; cat++) {
                List<String[]> vis = new ArrayList<>();
                for (String[] m : CATS[cat]) if (m[0].toLowerCase().contains(q)) vis.add(m);
                if (vis.isEmpty()) continue;
                if (y >= top - 2 && y + 14 <= bottom) headers.add(new int[]{y, cat});
                y += 20;
                for (int i = 0; i < vis.size(); i++) {
                    final String name = vis.get(i)[0];
                    final String id = vis.get(i)[1];
                    int x = 20 + (i % cols) * (cw + gap);
                    int yy = y + (i / cols) * (ch + gap);
                    if (yy >= top && yy + ch <= bottom) {
                        boolean inst = FabricLoader.getInstance().isModLoaded(id);
                        Btn b = add(7, x, yy, cw, ch, name, inst, inst ? () -> openConfig(name, id)
                                : () -> de.xletxzx.visuals.V.confirmLink(this, "https://modrinth.com/mods?q=" + name.replace(" ", "+")));
                        b.look = cat;
                    }
                }
                y += ((vis.size() + cols - 1) / cols) * (ch + gap) + 6;
            }
        } else if (page == PACKS) {
            int[] r = (int[]) Core.call("packSearchRect", OX + 12, OY + 36, W - 24);
            if (r != null) {
                packSearch = new EditBox(font, r[0], r[1], r[2], r[3], lit("Search"));
                packSearch.setMaxLength(40);
                packSearch.setHint(lit("Search packs..."));
                packSearch.setValue(packQuery);
                packSearch.setResponder(t -> packQuery = t);
                addRenderableWidget(packSearch);
            }
        } else if (page == CHANGELOG) {
            add(0, 20, 36, 60, 16, "< Back", false, () -> { page = HOME; rebuildWidgets(); });
        } else if (page == UPDATES) {
            add(0, 20, 36, 60, 16, "< Back", false, () -> { page = HOME; rebuildWidgets(); });
            int us = Core.num("updState");
            updShown = us;
            int[] L = updLayout();
            int lx = L[0], lw = L[1], bw = (lw - 6) / 2;
            boolean wide = bw >= 112;
            boolean busy = us == 1 || us == 4;
            add(busy || us == 5 ? 2 : 1, lx, 124, bw, 20, us == 1 ? "Checking..." : wide ? "Check for updates" : "Check", false, () -> {
                int s = Core.num("updState");
                if (s != 1 && s != 4 && s != 5) Core.call("updCheck");
            }).color = UPD_BLUE;
            if (us == 5) {
                add(1, lx + bw + 6, 124, bw, 20, wide ? "Close Minecraft" : "Close", false, () -> Core.call("updQuit")).color = UPD_ORANGE;
            } else {
                String dl = us == 4 ? "Downloading..." : "Download";
                add(us == 3 ? 1 : 2, lx + bw + 6, 124, bw, 20, dl, false, () -> {
                    if (Core.num("updState") == 3) Core.call("updDownload");
                }).color = UPD_GREEN;
            }
            add(0, lx, 148, bw, 20, wide ? "Release page" : "Releases", false,
                () -> de.xletxzx.visuals.V.confirmLink(this, de.xletxzx.visuals.Updater.page())).color = UPD_PURPLE;
            add(0, lx + bw + 6, 148, bw, 20, wide ? "Open mods folder" : "Mods folder", false, () -> Core.call("updOpenMods")).color = UPD_YELLOW;
        }

        // search under the icons (not during the tutorial)
        if (tourStep < 0) {
            int[] sr = searchRect();
            allSearch = new EditBox(font, OX + sr[0] + 17, OY + sr[1] + 3, sr[2] - 17 - 16, 8, lit("Search"));
            allSearch.setBordered(false);
            allSearch.setMaxLength(40);
            allSearch.setHint(lit("Search everything..."));
            allSearch.setValue(allQ);
            allSearch.setResponder(this::searchAll);
            addRenderableWidget(allSearch);
        }

        // TXT: "Apply" next to Close, only while a picked texture is not used yet
        applyShown = page == PACKS && Core.num("mixPending") > 0;
        if (applyShown) {
            int aw = Math.max(76, tw("Apply") + 11 + 26);
            add(1, W - 66 - 6 - aw, H - 20, aw, 16, "Apply", false, () -> Core.call("applyPending")).glass = true;
        }
        // help on Discord: bottom left
        String dcLabel = "Join Discord for help";
        int dcW = tw(dcLabel) + DC_IW + 14;
        dcRight = 6 + dcW;
        add(4, 6, H - 20, dcW, 16, dcLabel, false, () -> de.xletxzx.visuals.V.confirmLink(this, DISCORD_URL)).glass = true;
        add(0, W - 66, H - 20, 60, 16, "Close", false, this::onClose).glass = true;
        // start page: long gold "Customize this menu" right next to the Discord button -> colours + background
        if (page == HOME) {
            String cl = "Customize this menu";
            int cw = Math.max(goldTextW(Core.tr(cl)) + 16 + 40, 190);
            add(0, dcRight + 6, H - 20, cw, 16, cl, false, () -> { page = SETTINGS; setLook = true; rebuildWidgets(); }).gold = true;
        }
    }

    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        // custom background is drawn in render()
    }

    private void drawCentered(GuiGraphics ctx, String s, int cx, int y, int color) {
        ctx.drawString(font, lit(s), cx - tw(s) / 2, y, tc(color), true);
    }

    private static int[] palette(int look, boolean hov) {
        return switch (look) {
            case 1 -> new int[]{hov ? 0xFF7A7A8A : 0xFF6B6B6B, 0xFF000000, 0xFFFFFFFF};
            case 2 -> new int[]{hov ? 0xFFE0E0E0 : 0xFFC8C8C8, 0xFF333333, 0xFF202020};
            case 3 -> new int[]{hov ? 0x88FFFFFF : 0x55FFFFFF, 0x99FFFFFF, 0xFFFFFFFF};
            case 4 -> new int[]{hov ? 0xFF2C2C38 : 0xFF1E1E26, 0xFF1E1E26, 0xFFFFFFFF};
            default -> new int[]{hov ? tint(0xFF2E2E3C, 0f) : tint(0xFF23232E, 0f), ownLine(0xFF3A3A4C), 0xFFFFFFFF};
        };
    }

    /** Outline only, nothing inside. */
    private void frame(GuiGraphics ctx, int x, int y, int w, int h, int col) {
        ctx.fill(x, y, x + w, y + 1, col);
        ctx.fill(x, y + h - 1, x + w, y + h, col);
        ctx.fill(x, y, x + 1, y + h, col);
        ctx.fill(x + w - 1, y, x + w, y + h, col);
    }

    private float opNow = 1f;
    private float bgA = 1f;

    private int ba(int c) {
        if (bgA >= 0.999f) return c;
        return (Math.max(0, (int) (((c >>> 24) & 255) * bgA)) << 24) | (c & 0xFFFFFF);
    }

    private void fa(GuiGraphics ctx, int x1, int y1, int x2, int y2, int c) { ctx.fill(x1, y1, x2, y2, ba(c)); }

    private void fg(GuiGraphics ctx, int x1, int y1, int x2, int y2, int c1, int c2) { ctx.fillGradient(x1, y1, x2, y2, ba(c1), ba(c2)); }

    private int ao(int c) {
        if (opNow >= 0.97f) return c;
        return (Math.max(0, (int) (((c >>> 24) & 255) * (0.25f + 0.75f * opNow))) << 24) | (c & 0xFFFFFF);
    }

    private void box(GuiGraphics ctx, int x, int y, int w, int h, int border, int bg, boolean round) {
        border = ao(border);
        bg = ao(bg);
        if (round && w > 6 && h > 6) {
            // smooth round corners, as round as chosen in the settings
            de.xletxzx.visuals.XTitleScreen.round(ctx, x, y, w, h, crn(4), bg, false);
            de.xletxzx.visuals.XTitleScreen.round(ctx, x, y, w, h, crn(4), border, true);
        } else if (round) {
            ctx.fill(x + 1, y, x + w - 1, y + h, border);
            ctx.fill(x, y + 1, x + w, y + h - 1, border);
            ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        } else {
            ctx.fill(x, y, x + w, y + h, border);
            ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        }
        // gentle light from the top: a thin highlight and a soft fade (looks less flat)
        if (w > 10 && h > 10 && (bg >>> 24) > 0x40) {
            ctx.fill(x + 3, y + 1, x + w - 3, y + 2, ao(0x16FFFFFF));
            ctx.fillGradient(x + 1, y + 2, x + w - 1, y + Math.max(3, h / 2), ao(0x0BFFFFFF), 0x00FFFFFF);
        }
    }

    private void drawBtn(GuiGraphics ctx, Btn b, int mx, int my) {
        boolean icon = b.kind == 6 || b.kind == 8 || b.kind >= 13 && b.kind <= 16;
        if (!icon) { drawBtn0(ctx, b, mx, my); return; }
        boolean hov = inRect(mx, my, b.x, b.y, b.w, b.h);
        int y = b.y;
        float v = slide(b, hov);
        b.y = y - Math.round(v * 2);
        drawBtn0(ctx, b, hov ? b.x + 1 : -9999, hov ? b.y + 1 : -9999);
        b.y = y;
    }

    private void drawBtn0(GuiGraphics ctx, Btn b, int mx, int my) {
        boolean hov = mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
        int acc = accent();
        int look = look();
        if (b.kind == 9) {
            if (hov) ctx.fill(b.x, b.y, b.x + b.w, b.y + b.h, 0x22FFFFFF);
            return;
        }
        if (b.gold) { drawGoldBtn(ctx, b, hov); return; }
        if (b.kind == 10 && b.icon != null) { drawOldTile(ctx, b, hov, acc); return; }
        if (b.glass) { drawGlass(ctx, b, hov, acc); return; }
        if (b.kind == 10) { drawTile(ctx, b, hov, acc); return; }
        if (b.kind == 12) { drawToggleRow(ctx, b, hov, acc); return; }
        if (b.kind == 15) { drawPresetIcon(ctx, b, hov, acc); return; }
        if (b.kind == 13) { drawPenIcon(ctx, b, hov, acc); return; }
        if (b.kind == 3) {
            drawCard(ctx, b, hov, acc);
            return;
        }
        if (b.kind == 6) {
            drawImportIcon(ctx, b, hov, acc);
            return;
        }
        if (b.kind == 7) {
            drawModCard(ctx, b, hov, acc);
            return;
        }
        if (b.kind == 14) {
            drawLookIcon(ctx, b, hov, acc);
            return;
        }
        if (b.kind == 8) {
            drawGearIcon(ctx, b, hov, acc);
            return;
        }
        if (b.kind == 16) {
            drawUpdateIcon(ctx, b, hov, acc);
            return;
        }
        boolean d3 = Config.get().mode3d && (b.kind == 0 || b.kind == 1 || b.kind == 2 || b.kind == 4);
        int origY = b.y;
        if (d3 && hov) b.y -= 2;
        int bg, border, text;
        boolean round = look != 1 && look != 2;
        if (b.kind == 4) {
            bg = hov ? 0xFF6D79F5 : 0xFF5865F2; border = bg; text = 0xFFFFFFFF;
        } else if (b.kind == 1) {
            bg = hov ? (acc | 0xFF303030) : acc; border = acc; text = 0xFFFFFFFF;
        } else if (b.kind == 2) {
            bg = hov ? cBtnHov() : cBtn(); border = (b.selected || hov) ? acc : cBorder(); text = 0xFFDDDDEE;
        } else if (b.kind == 5) {
            bg = hov ? cBtnHov() : 0x00000000; border = 0x00000000; text = b.selected ? 0xFFFFFFFF : 0xFFAAAACC;
        } else {
            int[] p = palette(look, hov);
            bg = p[0]; border = p[1]; text = p[2];
        }
        if (b.color != 0 && b.kind != 4 && b.kind != 5) {
            if (b.kind == 2) {   // not usable right now: dim version of its colour
                bg = cBtn(); border = (b.color & 0x00FFFFFF) | 0x77000000; text = blend(b.color, 0xFF8F91A8, 0.55f);
            } else {
                bg = blend(b.color, 0xFF141724, hov ? 0.48f : 0.30f); border = b.color; text = 0xFFFFFFFF;
            }
        }
        if (b.kind == 5) {
            if (hov && !b.selected) de.xletxzx.visuals.XTitleScreen.round(ctx, b.x, b.y, b.w, b.h, 5, 0x24FFFFFF, false);
            if (b.selected) ctx.fill(b.x + b.w / 4, b.y + b.h - 1, b.x + b.w - b.w / 4, b.y + b.h, acc);
        } else {
            if (d3) ctx.fill(b.x, b.y + 3, b.x + b.w, b.y + b.h + 3, 0xFF05050A);
            if (b.kind == 0 && b.selected) border = acc;
            if (b.kind == 0 && !hov && !b.selected && look == 0 && b.color == 0) border = cCalm();   // calm outline
            box(ctx, b.x, b.y, b.w, b.h, border, bg, round);
            if (look == 1 && b.kind == 0) ctx.fill(b.x + 1, b.y + 1, b.x + b.w - 1, b.y + 2, 0x55FFFFFF);
        }
        String[] il = b.kind == 4 ? new String[]{null, b.label} : de.xletxzx.visuals.Icons.forLabel(b.label);
        String lab = il[0] == null ? b.label : il[1];
        int tw = lab.isEmpty() ? 0 : tw(lab);
        b.y = origY;
        int sl = Math.round(slide(b, hov) * Math.max(0, Math.min(slideMax(), (b.w - tw) / 2 - 10)));   // the text slides a little
        if (d3 && hov) b.y -= 2;
        int tx = b.x + (b.w - tw) / 2 + sl;
        if (b.kind == 4) {
            int ix = b.x + (b.w - (DC_IW + tw)) / 2 + sl;
            drawDiscordIcon(ctx, ix, b.y + (b.h - DC_H) / 2);
            tx = ix + DC_IW;
        } else if (il[0] != null && b.h >= 9) {   // pixel symbol (arrow, check, cross ...) in front of the text
            int gap = lab.isEmpty() ? 0 : 4;
            int ix = b.x + (b.w - (7 + gap + tw)) / 2 + sl;
            de.xletxzx.visuals.Icons.draw(ctx, il[0], ix, b.y + (b.h - 7) / 2, text);
            tx = ix + 7 + gap;
        }
        if (!lab.isEmpty()) ctx.drawString(font, lit(lab), tx, b.y + (b.h - 8) / 2, tc(text), false);
        if (b.kind == 5 && isNewLabel(b.label)) de.xletxzx.visuals.NewMarks.draw(ctx, tx + tw + 1, b.y + (b.h - 8) / 2f);
        b.y = origY;
    }

    /** Tabs, icons and tiles of the menu that get the yellow "!". */
    private static boolean isNewLabel(String label) {
        switch (label) {
            case "EXTRAS": case "Extras": return de.xletxzx.visuals.NewMarks.extras();
            case "Changelog": return de.xletxzx.visuals.NewMarks.newLog();
            default: return false;
        }
    }

    /** Mixes colour a into colour b (t = share of a), result fully opaque. */
    private static int blend(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * t + ((b >> 16) & 255) * (1 - t));
        int g = (int) (((a >> 8) & 255) * t + ((b >> 8) & 255) * (1 - t));
        int bl = (int) ((a & 255) * t + (b & 255) * (1 - t));
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Cuts a text to a width and adds ".." when it is too long. */
    private String fitText(String s, int maxW) {
        String t = Core.tr(s);
        if (font.width(t) <= maxW) return t;
        while (t.length() > 1 && font.width(t + "..") > maxW) t = t.substring(0, t.length() - 1);
        return t + "..";
    }

    /** Gold button: the gold flows all the time (dark - light - dark) with a soft shine running over it, text in the middle. */
    private void drawGoldBtn(GuiGraphics ctx, Btn b, boolean hov) {
        long now = System.currentTimeMillis();
        int r = 3;   // round corners
        for (int i = 0; i < b.w; i++) {
            double ph = (i / (double) b.w) * Math.PI * 2 - now / 700.0;
            float f = (float) (0.5 + 0.5 * Math.sin(ph));
            if (hov) f = 0.35f + f * 0.65f;   // a bit lighter under the mouse
            int c = lerpCol(0xFFB8860B, 0xFFFFE27A, f);
            int e = Math.min(i, b.w - 1 - i), cut = e >= r ? 0 : r - (int) Math.round(Math.sqrt(r * r - (r - e - 0.5) * (r - e - 0.5)));
            ctx.fill(b.x + i, b.y + cut, b.x + i + 1, b.y + b.h - cut, c);
        }
        float sp = ((now % 2600L) / 2600f) * (b.w + 40) - 20;
        for (int i = 0; i < b.w; i++) {
            float d = Math.abs(i - sp);
            if (d >= 8) continue;
            int a = (int) (80 * (1 - d / 8f));
            int e = Math.min(i, b.w - 1 - i), cut = e >= r ? 0 : r - (int) Math.round(Math.sqrt(r * r - (r - e - 0.5) * (r - e - 0.5)));
            ctx.fill(b.x + i, b.y + cut, b.x + i + 1, b.y + b.h - cut, (a << 24) | 0xFFFFFF);
        }
        ctx.fill(b.x + r, b.y, b.x + b.w - r, b.y + 1, 0x66FFFFFF);
        ctx.fill(b.x + r, b.y + b.h - 1, b.x + b.w - r, b.y + b.h, 0x55000000);
        // sparkles emoji in front, gold that pulses (deep gold <-> warm amber) and twinkles a little, then the wide text
        String s = Core.tr(b.label);
        int sw = goldTextW(s), es = 11, gap = 5;
        int x0 = b.x + (b.w - (es + gap + sw)) / 2;
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / 420.0));
        float es2 = es + pulse * 1.4f;
        de.xletxzx.visuals.Emoji.draw(ctx, "i_sparkles", x0 + (es - es2) / 2f, b.y + (b.h - es2) / 2f, es2, lerpCol(0xFF6A4000, 0xFFB86E00, pulse));
        int tx = x0 + es + gap, ty = b.y + (b.h - 8) / 2;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            ctx.drawString(font, Component.literal(ch), tx, ty, 0xFF3A2600, false);
            tx += font.width(ch) + GOLD_SPACING;
        }
    }

    private static final int GOLD_SPACING = 2;   // extra space between the letters: the gold text is drawn wide

    private int goldTextW(String s) { return font.width(s) + Math.max(0, s.length() - 1) * GOLD_SPACING; }

    /** Old GUI start page tile: item icon top right, title and a short line below, accent strip on hover. */
    private void drawOldTile(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        box(ctx, b.x, b.y, b.w, b.h, hov ? (acc & 0x00FFFFFF) | 0xCC000000 : 0xFF262A3B, hov ? 0xF01C2030 : 0xE6141722, true);
        if (hov) ctx.fill(b.x + 1, b.y + 4, b.x + 3, b.y + b.h - 4, acc);
        boolean icon = !b.icon.isEmpty();
        if (icon) ctx.renderItem(b.icon, b.x + b.w - 20, b.y + 5);
        String[] parts = b.label.split("\\|", 2);
        int textW = b.w - 14 - (icon ? 20 : 0);
        boolean two = parts.length > 1;
        int ty = two ? b.y + (b.h - 20) / 2 : b.y + (b.h - 8) / 2;
        ctx.drawString(font, Component.literal(fitText(parts[0], textW)), b.x + 8, ty, 0xFFFFFFFF, false);
        if (two) ctx.drawString(font, Component.literal(fitText(parts[1], b.w - 14)), b.x + 8, ty + 12, hov ? 0xFFB8BACB : 0xFF8487A3, false);
    }

    /** Row of the list on the start page: icon, name, short info on the right. */
    private void drawTile(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        glass(ctx, b.x, b.y, b.w, b.h, 6, hov ? gFill(true) : gFill(false), glassLine(hov, acc));
        float v = slide(b, hov);
        int sl = Math.round(v * slideMax()), fw = Math.round(v * b.w);
        if (fw > 2) de.xletxzx.visuals.XTitleScreen.round(ctx, b.x, b.y, fw, b.h, crn(6), 0x18FFFFFF, false);
        int tx = b.x + 10 + sl, ty = b.y + (b.h - 8) / 2;
        if (b.emoji != null) { de.xletxzx.visuals.Emoji.draw(ctx, b.emoji, b.x + 5 + sl, b.y + (b.h - 20) / 2f, 20); tx = b.x + 29 + sl; }
        String[] parts = b.label.split("\\|", 2);
        String name = fitText(parts[0], b.x + b.w - 8 - tx);
        ctx.drawString(font, Component.literal(name), tx, ty, tc(0xFFFFFFFF), false);
        if (isNewLabel(parts[0])) de.xletxzx.visuals.NewMarks.draw(ctx, tx + font.width(name) + 1, ty);
        if (parts.length < 2) return;
        int left = b.x + b.w - 8 - tx - font.width(name) - 6;
        if (left < 24) return;
        String info = fitText(parts[1], left);
        ctx.drawString(font, Component.literal(info), b.x + b.w - 8 - font.width(info), ty, tc(hov ? 0xFFD6D8E4 : 0xFFA2A5B8), false);
    }

    private void drawToggleRow(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        box(ctx, b.x, b.y, b.w, b.h, hov ? acc : cFrame(), cCard(hov), true);
        ctx.drawString(font, lit(b.label), b.x + 10, b.y + (b.h - 8) / 2, tc(0xFFE6E6F2), false);
        int sw = 26, sh = 12;
        int sx = b.x + b.w - sw - 10, sy = b.y + (b.h - sh) / 2;
        ctx.fill(sx, sy, sx + sw, sy + sh, b.selected ? acc : cBorder());
        int kx = b.selected ? sx + sw - 10 : sx + 2;
        ctx.fill(kx, sy + 2, kx + 8, sy + sh - 2, 0xFFFFFFFF);
        if (b.selected) de.xletxzx.visuals.Icons.tick(ctx, kx + 2, sy + 4, acc);   // check = on
    }

    private void drawPenIcon(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        topIcon(ctx, b, hov, acc, "i_pen");
    }

    /** Small pixel-art Discord face. */
    private static final Identifier DISCORD = Identifier.fromNamespaceAndPath("xletxzx", "discord.png");

    private static final int DC_H = 11, DC_IW = 15;   // small Discord emoji; DC_IW = emoji + gap before the text

    /** The own Discord emoji (blue rounded square with the white face, see tools/EmojiSheet). */
    private void drawDiscordIcon(GuiGraphics ctx, int x, int y) {
        de.xletxzx.visuals.Emoji.draw(ctx, "discord", x, y, DC_H);
    }

    private void drawImportIcon(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        topIcon(ctx, b, hov, acc, "i_import");
    }

    /** Small painting icon for looks & backgrounds. */
    private void drawLookIcon(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        topIcon(ctx, b, hov, acc, "i_image");
    }

    private void drawPresetIcon(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        topIcon(ctx, b, hov, acc, "i_presets");
    }

    /** Updates page columns: {left x, left width, right x, right width}. */
    private int[] updLayout() {
        int lw = (W - 40 - 12) / 2;
        return new int[]{20, lw, 20 + lw + 12, W - 40 - 12 - lw};
    }

    private static final int UPD_GREEN = 0xFF3DDC84, UPD_ORANGE = 0xFFFFA23D, UPD_BLUE = 0xFF5AA8FF,
            UPD_RED = 0xFFFF6B6B, UPD_YELLOW = 0xFFFFD27A, UPD_GREY = 0xFF8F91A8, UPD_PURPLE = 0xFFB07CFF;

    /** Card with an optional coloured strip on the left. */
    private void updCard(GuiGraphics ctx, int x, int y, int w, int h, int strip) {
        box(ctx, x, y, w, h, cFrame(), tint(0xE00D0F18, 0f), true);
        if (strip != 0) ctx.fill(x + 1, y + 3, x + 3, y + h - 3, strip);
    }

    /** Heading in the accent colour with a thin line after it. */
    private void updHead(GuiGraphics ctx, String s, int x, int y, int w, int col) {
        ctx.drawString(font, lit(s), x, y, col, false);
        int e = x + tw(s) + 6;
        if (e < x + w) ctx.fill(e, y + 4, x + w, y + 5, (col & 0x00FFFFFF) | 0x33000000);
    }

    /** Wrapped text, stops at maxY. Returns the next y. */
    private int updText(GuiGraphics ctx, String s, int x, int y, int w, int col, int maxY) {
        for (net.minecraft.util.FormattedCharSequence line : font.split(lit(s), w)) {
            if (y + 9 > maxY) return y;
            ctx.drawString(font, line, x, y, col, false);
            y += 11;
        }
        return y;
    }

    private int updLines(String s, int w) { return Math.max(1, font.split(lit(s), w).size()); }

    /** Small coloured label like NEW / FIX. Returns its width. */
    private int updChip(GuiGraphics ctx, String s, int x, int y, int col, boolean draw) {
        String t = Core.tr(s);
        int w = font.width(t) + 8;
        if (draw) {
            ctx.fill(x + 1, y - 2, x + w - 1, y + 9, (col & 0x00FFFFFF) | 0x40000000);
            ctx.fill(x, y - 1, x + w, y + 8, (col & 0x00FFFFFF) | 0x40000000);
            ctx.drawString(font, Component.literal(t), x + 4, y, col, false);
        }
        return w;
    }

    /** Label (grey) and value (coloured) in one row. */
    private void updRow(GuiGraphics ctx, String label, String value, int x, int vx, int y, int w, int col) {
        ctx.drawString(font, lit(label), x, y, UPD_GREY, false);
        ctx.drawString(font, Component.literal(fitText(value, w - (vx - x))), vx, y, col, false);
    }

    private void updatesPage(GuiGraphics ctx, int acc) {
        ctx.drawString(font, lit("Updates"), 90, 40, tc(0xFFFFFFFF), false);
        int[] L = updLayout();
        int lx = L[0], lw = L[1], rx = L[2], rw = L[3];
        int us = Core.num("updState");
        String local = String.valueOf(Core.call("updLocal")), remote = String.valueOf(Core.call("updRemote"));
        String checked = String.valueOf(Core.call("updChecked")), size = String.valueOf(Core.call("updSize"));
        String pub = String.valueOf(Core.call("updPublished"));
        boolean owner = Core.bool("updOwner");
        int[] scol = {UPD_GREY, UPD_YELLOW, UPD_GREEN, UPD_ORANGE, UPD_BLUE, UPD_GREEN, UPD_RED};
        int si = Math.max(0, Math.min(6, us));
        int sc = scol[si];

        // ---- status card: strip in the colour of the state
        updCard(ctx, lx, 58, lw, 62, sc);
        ctx.drawString(font, lit("XLetxzX Visual´s"), lx + 10, 64, acc, true);
        String[] badges = {"NOT CHECKED", "CHECKING...", "UP TO DATE", "UPDATE AVAILABLE", "DOWNLOADING", "RESTART NEEDED", "ERROR"};
        String badge = Core.tr(badges[si]);
        int bwd = font.width(badge) + 10, bx = lx + lw - 8 - bwd;
        ctx.fill(bx + 1, 62, bx + bwd - 1, 75, sc);
        ctx.fill(bx, 63, bx + bwd, 74, sc);
        ctx.fill(bx + 1, 63, bx + bwd - 1, 74, 0xFF0B0D16);
        ctx.fill(bx + 1, 63, bx + bwd - 1, 74, (sc & 0x00FFFFFF) | 0x26000000);
        ctx.drawString(font, Component.literal(badge), bx + 5, 65, sc, false);
        int vx = lx + 10 + Math.max(tw("Installed"), Math.max(tw("Game"), tw("Newest"))) + 10;
        updRow(ctx, "Installed", VERSION + "  ·  build " + local, lx + 10, vx, 80, lw - 18, 0xFFFFFFFF);
        updRow(ctx, "Game", "Minecraft " + Core.call("updMc") + "  ·  Fabric  ·  " + (owner ? "Owner" : "Normal"),
            lx + 10, vx, 92, lw - 18, 0xFFCCCCDD);
        if (checked.isEmpty()) {
            updRow(ctx, "Newest", "not checked yet", lx + 10, vx, 104, lw - 18, UPD_GREY);
        } else {
            String ck = Core.tr("checked") + " " + checked;
            int ckw = font.width(ck);
            updRow(ctx, "Newest", "build " + remote, lx + 10, vx, 104, lw - 18 - ckw - 8, us == 3 || us == 4 || us == 5 ? UPD_ORANGE : UPD_GREEN);
            ctx.drawString(font, Component.literal(ck), lx + lw - 8 - ckw, 104, UPD_GREY, false);
        }

        // ---- message / progress card: tinted in the colour of the state
        String msg, icon;
        switch (us) {
            case 1: msg = "Looking on GitHub for a new version..."; icon = "•"; break;
            case 2: msg = "Everything is up to date - you have the newest version."; icon = "✔"; break;
            case 3: msg = "Build " + remote + " is ready" + (size.isEmpty() ? "" : " (" + size + ")") + " - press Download."; icon = "↓"; break;
            case 4: msg = "Downloading " + Core.call("updDone") + (size.isEmpty() ? "" : " / " + size) + "  (" + Core.num("updProgress") + "%)"; icon = "↓"; break;
            case 5: msg = "Downloaded and checked. Press Close Minecraft - the new version goes into your mods folder. Then start Minecraft again."; icon = "✔"; break;
            case 6: msg = "Could not update: " + Core.call("updError") + ". Check your internet and try again."; icon = "✖"; break;
            default: msg = "Press Check for updates to look for a new version."; icon = "•"; break;
        }
        int bottom = H - 28;
        int my = 174, tx0 = lx + 22, tw0 = lw - 30;
        int mh = us == 4 ? 30 : 12 + updLines(msg, tw0) * 11;
        updCard(ctx, lx, my, lw, mh, sc);
        ctx.fill(lx + 3, my + 1, lx + lw - 1, my + mh - 1, (sc & 0x00FFFFFF) | 0x14000000);
        ctx.drawString(font, Component.literal(icon), lx + 10, my + 7, sc, false);
        if (us == 4) {
            ctx.drawString(font, Component.literal(fitText(msg, tw0)), tx0, my + 6, sc, false);
            int p = Math.max(0, Math.min(100, Core.num("updProgress")));
            ctx.fill(tx0, my + 19, tx0 + tw0, my + 24, 0x33FFFFFF);
            ctx.fill(tx0, my + 19, tx0 + tw0 * p / 100, my + 24, sc);
        } else {
            updText(ctx, msg, tx0, my + 7, tw0, sc, my + mh);
        }

        // ---- how it works: numbered steps, step name white, explanation grey
        String[][] steps = {
            {"Check", "asks GitHub if there is a newer build."},
            {"Download", "the file is downloaded and its checksum is checked."},
            {"Close Minecraft", "the old version is removed, the new one goes into mods."},
            {"Start again", "done. Your settings stay the same."}
        };
        int sx = lx + 26, sw = lw - 34;
        int hy = my + mh + 6, hh = 24;
        for (String[] s : steps) hh += updLines(s[0] + " - " + s[1], sw) * 11 + 3;
        int leftBottom = my + mh;
        if (hy + hh <= bottom) {
            updCard(ctx, lx, hy, lw, hh, acc);
            updHead(ctx, "HOW IT WORKS", lx + 10, hy + 7, lw - 18, acc);
            int y = hy + 22;
            for (int i = 0; i < steps.length; i++) {
                // number in a small accent box
                ctx.fill(lx + 10, y - 2, lx + 21, y + 9, (acc & 0x00FFFFFF) | 0x55000000);
                ctx.drawString(font, Component.literal(String.valueOf(i + 1)), lx + 13, y, tc(0xFFFFFFFF), false);
                String name = Core.tr(steps[i][0]);
                ctx.drawString(font, Component.literal(name), sx, y, tc(0xFFFFFFFF), false);
                int nx = sx + font.width(name + " ");
                String rest = "- " + Core.tr(steps[i][1]);
                if (nx + font.width(rest) <= sx + sw) {
                    ctx.drawString(font, Component.literal(rest), nx, y, tc(0xFFAAAACC), false);
                    y += 14;
                } else {
                    y = updText(ctx, rest, sx, y + 11, sw, 0xFFAAAACC, hy + hh) + 3;
                }
            }
            leftBottom = hy + hh;
        }

        // ---- right column: measure first, then one card exactly as high as needed (at least as the left side)
        int rh = updRight(ctx, false, rx, rw, us, remote, checked, owner, acc, 0) - 58 + 4;
        int cardBottom = Math.min(bottom, Math.max(leftBottom, 58 + rh));
        updCard(ctx, rx, 58, rw, cardBottom - 58, us == 3 ? UPD_ORANGE : acc);
        updRight(ctx, true, rx, rw, us, remote, checked, owner, acc, cardBottom - 4);
    }

    /** Right column of the Updates page. Only measures when draw is false. Returns the y after the last line. */
    private int updRight(GuiGraphics ctx, boolean draw, int rx, int rw, int us, String remote, String checked, boolean owner, int acc, int maxY) {
        int y = 65, tx = rx + 10, w = rw - 18;
        if (!draw) maxY = Integer.MAX_VALUE;
        Object notes = Core.call("updNotes");
        boolean have = notes instanceof String n0 && !n0.isBlank() && !checked.isEmpty();
        String head = !have ? "WHAT'S NEW" : us == 2 ? "IN YOUR VERSION" : "WHAT'S NEW IN BUILD " + remote;
        if (draw) updHead(ctx, head, tx, y, w, us == 3 ? UPD_ORANGE : acc);
        y += 16;
        if (have) {
            for (String part : ((String) notes).replace("\r", "").split("\n")) {
                String s = part.trim();
                if (s.isEmpty()) continue;
                if (s.startsWith("- ") || s.startsWith("* ")) s = s.substring(2).trim();
                // coloured label from the start of the line: "New:" / "Fix:" / anything else = change
                String chip = "CHANGE"; int cc = UPD_BLUE;
                String low = s.toLowerCase(java.util.Locale.ROOT);
                if (low.startsWith("new:")) { chip = "NEW"; cc = UPD_GREEN; s = s.substring(4).trim(); }
                else if (low.startsWith("fix:")) { chip = "FIX"; cc = UPD_ORANGE; s = s.substring(4).trim(); }
                if (draw && y + 9 > maxY) break;
                int cw = updChip(ctx, chip, tx, y, cc, draw);
                int ex = tx + cw + 6, ew = w - cw - 6;
                y = (draw ? updText(ctx, s, ex, y, ew, 0xFFE6E6F2, maxY) : y + updLines(s, ew) * 11) + 5;
            }
        } else {
            y = (draw ? updText(ctx, "Press Check for updates to see what's new in the newest version.", tx, y, w, 0xFFCCCCDD, maxY)
                      : y + updLines("Press Check for updates to see what's new in the newest version.", w) * 11) + 4;
        }
        y += 6;
        String[] info = {
            "Your settings, presets and texture choices stay when you update.",
            "Updates only come from the official XLetxzX Visual´s GitHub page.",
            "The new version is put into your mods folder when you close Minecraft, the old one is removed.",
            owner ? "Owner version: it stays an owner version after updating." : "Nothing is downloaded without your click.",
            "At every start the mod asks GitHub once for an update. Nothing about you is sent."
        };
        if (draw && y + 9 <= maxY) updHead(ctx, "GOOD TO KNOW", tx, y, w, acc);
        y += 16;
        for (String s : info) {
            if (draw && y + 9 > maxY) break;
            if (draw) ctx.drawString(font, Component.literal("✔"), tx, y, UPD_GREEN, false);
            y = (draw ? updText(ctx, s, tx + 12, y, w - 12, 0xFFB8BACB, maxY) : y + updLines(s, w - 12) * 11) + 3;
        }
        return y;
    }

    /** Round "refresh" arrow for updates; a green dot when a new version was found. */
    private void drawUpdateIcon(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        topIcon(ctx, b, hov, acc, "i_update");
        if (Core.num("updState") == 3) de.xletxzx.visuals.XTitleScreen.round(ctx, b.x + b.w - 6, b.y + 1, 5, 5, 2, 0xFF3DDC84, false);   // green dot: there is an update
    }

    private void drawGearIcon(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        topIcon(ctx, b, hov, acc, "i_gear");
    }

    private void drawModCard(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        int cat = CAT_COLORS[Math.floorMod(b.look, CAT_COLORS.length)];
        if (Config.get().mode3d) ctx.fill(b.x, b.y + 3, b.x + b.w, b.y + b.h + 3, 0xFF05050A);
        box(ctx, b.x, b.y, b.w, b.h, hov ? acc : cFrame(), cCard(hov), true);
        ctx.fill(b.x + 1, b.y + 3, b.x + 3, b.y + b.h - 3, cat);
        String label = b.label;
        int maxW = b.w - 44;
        while (label.length() > 3 && tw(label) > maxW) label = label.substring(0, label.length() - 2);
        if (!label.equals(b.label)) label = label + "..";
        boolean inst = b.selected;
        ctx.fill(b.x + 9, b.y + (b.h - 4) / 2, b.x + 13, b.y + (b.h + 4) / 2, inst ? 0xFF3DDC84 : 0xFF555566);
        ctx.drawString(font, lit(label), b.x + 17, b.y + (b.h - 8) / 2, inst ? 0xFFE6E6F2 : 0xFF777788, false);
        if (inst) {
            ctx.drawString(font, lit("\u203A"), b.x + b.w - 12, b.y + (b.h - 8) / 2, hov ? acc : 0xFF666680, false);
        } else {
            ctx.drawString(font, lit("Get"), b.x + b.w - 24, b.y + (b.h - 8) / 2, hov ? acc : tc(0xFF8888AA), false);
        }
    }

    private void drawCard(GuiGraphics ctx, Btn b, boolean hov, int acc) {
        int l = b.look;
        int[] panel = {0xFF1A1A22, 0xFF3A3A3A, 0xFFC8C8C8, 0xFF262640, 0xFF16161C};
        boolean dark = l != 2;
        int border = b.selected ? 0xFFFFFFFF : (hov ? acc : 0xFF2A2A36);
        box(ctx, b.x, b.y, b.w, b.h, border, panel[l], true);
        int lineCol = dark ? 0xFFDDDDEE : 0xFF555555;
        ctx.fill(b.x + 8, b.y + 8, b.x + 8 + b.w / 3, b.y + 10, lineCol);
        ctx.fill(b.x + 8, b.y + 13, b.x + 8 + b.w / 2, b.y + 14, dark ? 0xFF888899 : 0xFF888888);
        int[] p = palette(l, false);
        int bx = b.x + b.w / 5, bw = b.w * 3 / 5, by = b.y + b.h / 2 - 4, bh = Math.max(8, b.h / 5);
        if (l == 0) {
            ctx.fill(bx, by, bx + bw, by + bh, 0xFF8A6CFF);
        } else if (l == 4) {
            ctx.fill(bx, by, bx + bw, by + bh, 0xFF5C8DEB);
        } else if (l == 3) {
            ctx.fill(bx, by, bx + bw, by + bh, 0xFFC8C8D8);
        } else {
            box(ctx, bx, by, bw, bh, p[1], p[0], false);
        }
        ctx.drawString(font, lit(b.label), b.x + (b.w - tw(b.label)) / 2,
                b.y + b.h - 12, dark ? 0xFFFFFFFF : 0xFF202020, false);
    }

    private static final String[] LANG_CODES = {"de_de", "en_us", "es_es", "pl_pl", "fr_fr", "it_it", "ru_ru"};
    private static final String[] LANG_NAMES = {"Deutsch", "English", "Español", "Polski", "Français", "Italiano", "Русский"};

    /** Small flag (10x7) drawn from plain rectangles. */
    private void drawFlag(GuiGraphics ctx, int i, int x, int y) {
        int w = 10, h = 7;
        switch (i) {
            case 0 -> { // Germany
                ctx.fill(x, y, x + w, y + 2, 0xFF000000);
                ctx.fill(x, y + 2, x + w, y + 5, 0xFFDD0000);
                ctx.fill(x, y + 5, x + w, y + h, 0xFFFFCE00);
            }
            case 1 -> { // United Kingdom (simplified)
                ctx.fill(x, y, x + w, y + h, 0xFF012169);
                for (int k = 0; k < w; k++) {
                    int d = k * h / w;
                    ctx.fill(x + k, y + d, x + k + 1, y + d + 1, 0xFFFFFFFF);
                    ctx.fill(x + w - 1 - k, y + d, x + w - k, y + d + 1, 0xFFFFFFFF);
                }
                ctx.fill(x, y + 2, x + w, y + 5, 0xFFFFFFFF);
                ctx.fill(x + 4, y, x + 6, y + h, 0xFFFFFFFF);
                ctx.fill(x, y + 3, x + w, y + 4, 0xFFC8102E);
                ctx.fill(x + 4, y, x + 5, y + h, 0xFFC8102E);
                ctx.fill(x + 5, y, x + 6, y + h, 0xFFC8102E);
            }
            case 2 -> { // Spain
                ctx.fill(x, y, x + w, y + h, 0xFFAA151B);
                ctx.fill(x, y + 2, x + w, y + 5, 0xFFF1BF00);
            }
            case 3 -> { // Poland
                ctx.fill(x, y, x + w, y + 4, 0xFFFFFFFF);
                ctx.fill(x, y + 4, x + w, y + h, 0xFFDC143C);
            }
            case 4 -> { // France
                ctx.fill(x, y, x + 3, y + h, 0xFF0055A4);
                ctx.fill(x + 3, y, x + 7, y + h, 0xFFFFFFFF);
                ctx.fill(x + 7, y, x + w, y + h, 0xFFEF4135);
            }
            case 5 -> { // Italy
                ctx.fill(x, y, x + 3, y + h, 0xFF009246);
                ctx.fill(x + 3, y, x + 7, y + h, 0xFFFFFFFF);
                ctx.fill(x + 7, y, x + w, y + h, 0xFFCE2B37);
            }
            default -> { // Russia
                ctx.fill(x, y, x + w, y + 2, 0xFFFFFFFF);
                ctx.fill(x, y + 2, x + w, y + 5, 0xFF0039A6);
                ctx.fill(x, y + 5, x + w, y + h, 0xFFD52B1E);
            }
        }
    }

    private void drawSection(GuiGraphics ctx, String label, int y) { drawSection(ctx, label, y, W - 20); }

    private void drawSection(GuiGraphics ctx, String label, int y, int endX) {
        int x = 20 + sectionEmoji(ctx, label, y);
        ctx.drawString(font, lit(label), x, y, tc(0xFF8888AA), false);
        ctx.fill(x + tw(label) + 8, y + 4, endX, y + 5, 0x33FFFFFF);
    }

    /** Heading of one part of the Credits, returns the y of the text below it. */
    private int creditsHead(GuiGraphics ctx, String label, int x, int y, int w) {
        ctx.pose().pushMatrix();
        ctx.pose().translate((float) (x - 20), 0f);
        drawSection(ctx, label, y, 20 + w);
        ctx.pose().popMatrix();
        return y + 14;
    }

    private void drawTree(GuiGraphics ctx, int cx, int baseY, int h, int color) {
        fa(ctx, cx - Math.max(1, h / 14), baseY, cx + Math.max(1, h / 14) + 1, baseY + 8, 0xFF2A1A12);
        for (int row = 0; row < h; row++) {
            float f = row / (float) h;
            float local = (f * 3f) % 1f;
            int half = (int) ((0.25f + 0.75f * local) * (h * 0.12f + f * h * 0.22f));
            fa(ctx, cx - half, baseY - h + row, cx + half + 1, baseY - h + row + 1, color);
        }
    }

    private void drawWinter(GuiGraphics ctx, long t) {
        fg(ctx, 0, 0, W, H, 0xFF1B2250, 0xFF0A0E22);
        int mr = Math.max(18, H / 9);
        int mx = (int) (W * 0.38), my = (int) (H * 0.38);
        for (int dy = -mr; dy <= mr; dy++) {
            int dx = (int) Math.sqrt(mr * mr - dy * dy);
            fa(ctx, mx - dx, my + dy, mx + dx, my + dy + 1, 0x22FFFFFF);
        }
        for (int i = 0; i < 60; i++) {
            int x = (int) (((i * 7919) % 1000) / 1000f * W);
            int y = (int) (((i * 104729) % 1000) / 1000f * H * 0.7f);
            int a = 0x55 + (int) (0x44 * Math.sin(t / 700.0 + i));
            fa(ctx, x, y, x + 1, y + 1, (a << 24) | 0x00FFFFFF);
        }
        int n = 9, base = H - 24;
        for (int i = 0; i < n; i++) {
            int cx = (int) (W * (i + 1f) / n);
            int h = (int) (H * (0.2f + ((i * 53) % 25) / 100f) * 1.15f);
            drawTree(ctx, cx, base, h, 0xFF111A33);
        }
        for (int i = 0; i < n; i++) {
            int cx = (int) (W * (i + 0.5f) / n) + ((i * 37) % 20 - 10);
            int h = (int) (H * (0.18f + ((i * 53) % 25) / 100f));
            drawTree(ctx, cx, base, h, 0xFF0A0E1A);
            int top = base - h;
            fa(ctx, cx - 2, top, cx + 3, top + 1, 0xAAFFD27A);
            fa(ctx, cx, top - 2, cx + 1, top + 3, 0xAAFFD27A);
        }
    }

    private void panel(GuiGraphics ctx, int x, int y, int w, int h, int acc) {
        fa(ctx, x + 3, y + 3, x + w + 3, y + h + 3, 0x55000000);
        box(ctx, x, y, w, h, 0x55FFFFFF, cPanel(), true);
        fa(ctx, x + 2, y, x + w - 2, y + 2, acc);
    }

    // ------------------------------------------------------------------
    // Backgrounds
    // ------------------------------------------------------------------
    private static float hash(int n) {
        int x = n * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        x ^= (x >>> 16);
        return (x & 0xFFFF) / 65535f;
    }

    private static int hsv(double h, double s, double v, int a) {
        h = h - Math.floor(h);
        double c = v * s;
        double x = c * (1 - Math.abs((h * 6) % 2 - 1));
        double m = v - c;
        double r, g, b;
        switch ((int) (h * 6)) {
            case 0: r = c; g = x; b = 0; break;
            case 1: r = x; g = c; b = 0; break;
            case 2: r = 0; g = c; b = x; break;
            case 3: r = 0; g = x; b = c; break;
            case 4: r = x; g = 0; b = c; break;
            default: r = c; g = 0; b = x; break;
        }
        return ((a & 0xFF) << 24) | ((int) ((r + m) * 255) << 16) | ((int) ((g + m) * 255) << 8) | (int) ((b + m) * 255);
    }

    private void disc(GuiGraphics ctx, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(r * r - dy * dy);
            fa(ctx, cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    private boolean dHit(int x, int y, int w, int h, int mx, int my) {
        return mx >= x && mx < x + w && my >= y && my < y + h && my >= 56 && my < H - 6;
    }

    /** The emoji in front of a heading; returns how far the text moves to the right. */
    private int sectionEmoji(GuiGraphics ctx, String label, int y) {
        String e = de.xletxzx.visuals.Emoji.forSection(label);
        if (e == null) return 0;
        de.xletxzx.visuals.Emoji.draw(ctx, e, 20, y - 4, 16);
        return 20;
    }

    private int dSection(GuiGraphics ctx, String label, int y) {
        int x = 20 + sectionEmoji(ctx, label, y);
        ctx.drawString(font, lit(label), x, y, tc(0xFF8888AA), false);
        ctx.fill(x + tw(label) + 8, y + 4, W - 20, y + 5, 0x33FFFFFF);
        return y + 16;
    }

    private static final int[] TEXT_COLS = {0xFFFFFFFF, 0xFFEBDDFF, 0xFFFFDD88, 0xFFB6F5C6, 0xFFB8E1FF, 0xFFFFB8D8, 0xFFDDDDDD, 0xFF1A1A1A};

    private static final int SET_X = 210;
    private static boolean setLook;   // Settings page: the right side shows the colours instead of the performance settings

    /** Draws the whole Look page (scrolls) and reacts to clicks in the same pass. */
    private void designPage(GuiGraphics ctx, int mx, int my, boolean click, long t, int acc) {
        final int top = 58, bot = H - 6, x0 = 20, cw = W - 20 - x0, gap = 8;
        ctx.enableScissor(0, top, W, bot);
        int y = top + 2 - dScroll;

        // (the LOOK cards Modern / Minecraft / Classic / Glass / Flat were removed - a theme still sets its look)

        // THEMES
        y = dSection(ctx, "THEMES", y);
        int x = x0;
        for (int i = 0; i < THEME_NAMES.length; i++) {
            int w = tw(THEME_NAMES[i]) + 16;
            if (x + w > x0 + cw) { x = x0; y += 22; }
            boolean sel = Config.get().theme == i && look() == THEME_VALS[i][2] && bgMode() == THEME_VALS[i][1];
            boolean hov = dHit(x, y, w, 18, mx, my);
            box(ctx, x, y, w, 18, (sel || hov) ? acc : cBorder(), hov ? cBtnHov() : cBtn(), true);
            ctx.drawString(font, lit(THEME_NAMES[i]), x + 8, y + 5, tc(0xFFDDDDEE), false);
            if (click && hov) applyTheme(i);
            x += w + 6;
        }
        y += 30;

        // FONT
        y = dSection(ctx, "FONT", y);
        Object fno = Core.call("fontNames");
        String[] fonts = fno instanceof String[] fa ? fa : new String[0];
        int curFont = Core.num("fontIndex");
        int fcols = Math.max(2, Math.min(4, cw / 150));
        int fw = (cw - gap * (fcols - 1)) / fcols, fh = 36;
        for (int i = 0; i < fonts.length; i++) {
            int fx = x0 + (i % fcols) * (fw + gap), fy = y + (i / fcols) * (fh + 6);
            boolean sel = curFont == i, hov = dHit(fx, fy, fw, fh, mx, my);
            box(ctx, fx, fy, fw, fh, sel ? acc : hov ? 0xFF6A7090 : cBorder(), sel ? cSel() : cBtn(), true);
            Core.call("drawFontSample", ctx, i, "XLetxzX Visual´s 123", fx + 10, fy + 8, 0xFFFFFFFF);
            ctx.drawString(font, lit(fonts[i]), fx + 10, fy + 24, tc(0xFF8888AA), false);
            if (sel) ctx.fill(fx + fw - 12, fy + 6, fx + fw - 6, fy + 12, acc);
            if (click && hov) Core.call("setFont", i);
        }
        y += ((fonts.length + fcols - 1) / fcols) * (fh + 6) + 4;
        String[] flags = {"Bold", "Italic", "Underlined"};
        x = x0;
        for (int k = 0; k < 3; k++) {
            boolean on = Core.call("fontFlag", k) instanceof Boolean bo && bo;
            int w = tw(flags[k]) + 16;
            boolean hov = dHit(x, y, w, 18, mx, my);
            box(ctx, x, y, w, 18, (on || hov) ? acc : cBorder(), on ? cSel() : cBtn(), true);
            ctx.drawString(font, lit(flags[k]), x + 8, y + 5, tc(0xFFDDDDEE), false);
            if (click && hov) Core.call("setFontFlag", k, !on);
            x += w + 6;
        }
        y += 30;

        // TEXT COLOUR
        y = dSection(ctx, "TEXT COLOUR", y);
        int curCol = Core.num("textColor");
        boolean autoHov = dHit(x0, y, 40, 18, mx, my);
        box(ctx, x0, y, 40, 18, (curCol == 0xFFFFFFFF || autoHov) ? acc : cBorder(), cBtn(), true);
        ctx.drawString(font, lit("Auto"), x0 + 8, y + 5, tc(0xFFDDDDEE), false);
        if (click && autoHov) Core.call("setTextColor", 0xFFFFFFFF);
        for (int i = 0; i < TEXT_COLS.length; i++) {
            int cx = x0 + 60 + i * 26, cy = y + 9;
            boolean hov = dHit(cx - 10, cy - 10, 20, 20, mx, my);
            if (curCol == TEXT_COLS[i] && i > 0 || hov) disc(ctx, cx, cy, 10, 0xFFFFFFFF);
            disc(ctx, cx, cy, 8, 0xFF000000 | TEXT_COLS[i]);
            if (click && hov) Core.call("setTextColor", TEXT_COLS[i]);
        }
        y += 34;

        // BACKGROUND
        y = dSection(ctx, "BACKGROUND", y);
        // the menu takes the look of the background: buttons, borders and panels in its colour
        {
            Config mc = Config.get();
            String lbl = "Menu matches background";
            int w = tw(lbl) + 30;
            boolean hov = dHit(x0, y, w, 18, mx, my);
            box(ctx, x0, y, w, 18, (mc.matchBg || hov) ? acc : cBorder(), mc.matchBg ? cSel() : cBtn(), true);
            ctx.fill(x0 + 7, y + 6, x0 + 13, y + 12, mc.matchBg ? acc : 0xFF55586A);
            ctx.drawString(font, lit(lbl), x0 + 20, y + 5, tc(0xFFDDDDEE), false);
            if (click && hov) { mc.matchBg = !mc.matchBg; Config.save(); }
            y += 24;
            ctx.drawString(font, lit("Button colour"), x0, y + 5, tc(0xFFDDDDEE), false);
            int bx = x0 + tw("Button colour") + 10;
            boolean autoH = dHit(bx, y, 40, 18, mx, my);
            box(ctx, bx, y, 40, 18, (mc.btnColor == 0 || autoH) ? acc : cBorder(), cBtn(), true);
            ctx.drawString(font, lit("Auto"), bx + 8, y + 5, tc(0xFFDDDDEE), false);
            if (click && autoH) { mc.btnColor = 0; Config.save(); }
            for (int i = 0; i < BTN_COLS.length; i++) {
                int cx = bx + 60 + i * 26, cy = y + 9;
                boolean hv = dHit(cx - 10, cy - 10, 20, 20, mx, my);
                if (mc.btnColor == BTN_COLS[i] || hv) disc(ctx, cx, cy, 10, 0xFFFFFFFF);
                disc(ctx, cx, cy, 8, 0xFF000000 | BTN_COLS[i]);
                if (click && hv) { mc.btnColor = BTN_COLS[i]; Config.save(); }
            }
            y += 22;
            ctx.drawString(font, lit(mc.btnColor != 0 ? "Your button colour is used everywhere in the menu."
                : mc.matchBg ? "Buttons and panels take the colours of the background you choose."
                : "Buttons use the colour of your theme."), x0, y, 0xFF8F91A8, false);
            y += 16;
        }
        int bcols = Math.max(3, (cw + gap) / (126 + gap));
        int tW = (cw - gap * (bcols - 1)) / bcols, tH = tW * 56 / 100;
        for (int pos = 0; pos < BG_NAMES.length; pos++) {
            int i = bgOrder(pos);
            int tx = x0 + (pos % bcols) * (tW + gap), ty = y + (pos / bcols) * (tH + 18);
            boolean sel = !hasBgImage() && bgMode() == i, hov = dHit(tx, ty, tW, tH, mx, my);
            if (ty + tH >= top && ty <= bot) {
                int sw = W, sh = H;
                W = 300; H = 168;
                ctx.enableScissor(tx, Math.max(ty, top), tx + tW, Math.min(ty + tH, bot));
                ctx.pose().pushMatrix();
                ctx.pose().translate((float) tx, (float) ty);
                float sc = tW / 300f;
                ctx.pose().scale(sc, sc);
                drawBackgroundMode(ctx, t, acc, i);
                ctx.pose().popMatrix();
                ctx.disableScissor();
                W = sw; H = sh;
                frame(ctx, tx - 1, ty - 1, tW + 2, tH + 2, sel ? 0xFFFFFFFF : hov ? acc : cFrame());
                if (sel) frame(ctx, tx - 2, ty - 2, tW + 4, tH + 4, 0xFFFFFFFF);
                ctx.drawString(font, lit(BG_NAMES[i]), tx, ty + tH + 4, sel ? 0xFFFFFFFF : tc(0xFFAAAACC), false);
            }
            if (click && hov) setBg(i);
        }
        y += ((BG_NAMES.length + bcols - 1) / bcols) * (tH + 18) + 6;

        // MY IMAGES: own pictures from the folder "XLetxzX Backgrounds"
        y = dSection(ctx, "MY IMAGES", y);
        ctx.drawString(font, lit("Add your own pictures (PNG, JPG ...) - or drag them into this window."), x0, y, tc(0xFF8F91A8), false);
        y += 14;
        List<String> imgs = bgImages();
        int total = imgs.size() + 2;   // + "Add picture" and "Open folder"
        String delete = null;
        for (int i = 0; i < total; i++) {
            int tx = x0 + (i % bcols) * (tW + gap), ty = y + (i / bcols) * (tH + 18);
            boolean hov = dHit(tx, ty, tW, tH, mx, my);
            if (ty + tH < top || ty > bot) continue;
            if (i < imgs.size()) {
                String name = imgs.get(i);
                boolean sel = hasBgImage() && name.equals(Config.get().bgImage);
                ctx.enableScissor(tx, Math.max(ty, top), tx + tW, Math.min(ty + tH, bot));
                if (!BgImages.draw(ctx, name, tx, ty, tW, tH)) fa(ctx, tx, ty, tW, tH, cBtn());
                ctx.disableScissor();
                frame(ctx, tx - 1, ty - 1, tW + 2, tH + 2, sel ? 0xFFFFFFFF : hov ? acc : cFrame());
                if (sel) frame(ctx, tx - 2, ty - 2, tW + 4, tH + 4, 0xFFFFFFFF);
                // (no file name under your own pictures)
                // small X to remove the picture
                boolean hx = dHit(tx + tW - 14, ty + 2, 12, 12, mx, my);
                if (hov) {
                    box(ctx, tx + tW - 14, ty + 2, 12, 12, hx ? 0xFFFF5C5C : cBorder(), 0xE0101018, true);
                    ctx.drawString(font, lit("x"), tx + tW - 11, ty + 3, tc(0xFFFFFFFF), false);
                }
                if (click && hx) delete = name;
                else if (click && hov) { Config.get().bgImage = name; Config.save(); }
            } else {
                boolean add = i == imgs.size();
                box(ctx, tx, ty, tW, tH, hov ? acc : cBorder(), hov ? cBtnHov() : cBtn(), true);
                String big = add ? "+" : "▤", sub = add ? "Add picture" : "Open folder";
                ctx.pose().pushMatrix();
                ctx.pose().translate((float) (tx + tW / 2), (float) (ty + tH / 2 - 10));
                ctx.pose().scale(2f, 2f);
                ctx.drawString(font, lit(big), -tw(big) / 2, -4, tc(0xFFFFFFFF), false);
                ctx.pose().popMatrix();
                ctx.drawString(font, lit(sub), tx + (tW - tw(sub)) / 2, ty + tH / 2 + 6, tc(0xFFDDDDEE), false);
                if (click && hov) {
                    if (add) BgImages.pick(this::importBgImages);
                    else {
                        try { Files.createDirectories(BgImages.dir()); de.xletxzx.visuals.V.openPath(BgImages.dir()); } catch (Throwable ignored) {}
                        bgListAt = 0;
                    }
                }
            }
        }
        if (delete != null) {
            if (delete.equals(Config.get().bgImage)) { Config.get().bgImage = ""; Config.save(); }
            BgImages.delete(delete);
            bgListAt = 0;
            showNote("Picture removed.");
        }
        y += ((total + bcols - 1) / bcols) * (tH + 18) + 6;

        // WINDOW
        y = dSection(ctx, "WINDOW", y);
        {   // Auto size: the menu adapts to every screen and GUI scale
            boolean on = Config.get().autoScale;
            int bw = cw, bh = 18;
            boolean hov = dHit(x0, y, bw, bh, mx, my);
            box(ctx, x0, y, bw, bh, hov ? acc : cFrame(), on ? 0xFF2A1F4A : cBtn(), true);
            String txt = "Auto size (fits every screen + GUI scale): " + (on ? "ON" : "OFF");
            if (tw(txt) > bw - 8) txt = "Auto size: " + (on ? "ON" : "OFF");
            ctx.drawString(font, lit(txt), x0 + (bw - tw(txt)) / 2, y + 5, on ? 0xFF3DDC84 : tc(0xFFAAAACC), false);
            if (click && hov) {
                Config.get().autoScale = !on;
                Config.save();
                if (on && minecraft != null) {   // switched off: back to the game's own GUI scale
                    restoreScale(minecraft);
                    this.width = minecraft.getWindow().getGuiScaledWidth();
                    this.height = minecraft.getWindow().getGuiScaledHeight();
                }
                rebuildWidgets();
            }
            y += bh + 8;
        }
        if (Config.get().fullScreen) y = dSlider(ctx, "size", "Full screen size", fsPercent(), 50, 100, y, mx, my, click, acc);
        else y = dSlider(ctx, "size", "Window size", Config.get().winScale, 60, 130, y, mx, my, click, acc);
        y = dSlider(ctx, "alpha", "Window opacity", Core.num("menuAlpha") * 100 / 255, 20, 100, y, mx, my, click, acc);
        y += 8;

        int content = y + dScroll - top;
        dMax = Math.max(0, content - (bot - top));
        dScroll = Math.max(0, Math.min(dMax, dScroll));
        ctx.disableScissor();
        dScroll = vbar(ctx, "design", W - 8, top, bot - top, dScroll, dMax, mx, my, click, acc);
    }

    /** Full screen size in percent (by itself = the size that is really used). */
    private int fsPercent() {
        int p = Config.get().fsScale;
        if (p > 0 || minecraft == null) return p > 0 ? p : 75;
        int best = bestScale(minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight());
        return Math.round(fullSize(best, 0) * 100f / best);
    }

    /** Settings page: menu width, pull the bar left / right (double click = 100 %). */
    private long winBarClick;
    private void winBar(GuiGraphics ctx, int mx, int my, int acc) {
        Config c = Config.get();
        boolean fs = c.fullScreen;   // full screen: the bar sets how big everything is instead of the width
        int x0 = 86, y0 = 36, w0 = 116, h0 = 16, min = fs ? 50 : 60, max = fs ? 100 : 130;
        int val = Math.max(min, Math.min(max, fs ? fsPercent() : c.winScale));
        boolean hov = mx >= x0 && mx < x0 + w0 && my >= y0 && my < y0 + h0;
        if (designClick && hov) {
            long now = System.currentTimeMillis();
            if (now - winBarClick < 350) { if (fs) c.fsScale = 0; else c.winScale = 100; dragId = ""; Config.save(); winBarClick = 0; rebuildWidgets(); return; }
            winBarClick = now;
            dragId = "wbar";
        }
        if (dragId.equals("wbar")) {
            if (!designDown) { dragId = ""; Config.save(); rebuildWidgets(); return; }
            int v = min + Math.round((mx - x0) / (float) w0 * (max - min));
            val = Math.max(min, Math.min(max, v));
            if (!fs) c.winScale = val; else if (val != fsPercent()) c.fsScale = val;
        }
        box(ctx, x0, y0, w0, h0, hov || dragId.equals("wbar") ? acc : cFrame(), cBtn(), true);
        int fillW = (int) ((w0 - 2) * (val - min) / (float) (max - min));
        ctx.fill(x0 + 1, y0 + 1, x0 + 1 + fillW, y0 + h0 - 1, 0xFF6B3FD0);
        String txt = (fs ? "Size " : "Width ") + val + "%";
        ctx.drawString(font, lit(txt), x0 + (w0 - tw(txt)) / 2, y0 + 4, tc(0xFFFFFFFF), false);
    }

    /** One slider row: pull it left / right with the mouse. Returns the next y. */
    private int dSlider(GuiGraphics ctx, String id, String label, int val, int min, int max, int y, int mx, int my, boolean click, int acc) {
        int x0 = 20, tw0 = W - 20 - x0, h = 18;
        boolean overBar = dHit(x0, y, tw0, h, mx, my);
        if (click && overBar) dragId = id;
        if (!designDown) {
            if (dragId.equals(id)) {
                dragId = "";
                if (id.equals("size")) rebuildWidgets();
            }
        }
        if (dragId.equals(id)) {
            int v = min + Math.round((mx - x0) / (float) tw0 * (max - min));
            v = Math.max(min, Math.min(max, v));
            if (v != val) { val = v; setWin(id, v); }
        }
        box(ctx, x0, y, tw0, h, overBar || dragId.equals(id) ? acc : cFrame(), cBtn(), true);
        int fillW = (int) ((tw0 - 2) * (val - min) / (float) (max - min));
        ctx.fill(x0 + 1, y + 1, x0 + 1 + fillW, y + h - 1, 0xFF6B3FD0);
        String txt = label + ": " + val + "%";
        ctx.drawString(font, lit(txt), x0 + (tw0 - tw(txt)) / 2, y + 5, tc(0xFFFFFFFF), false);
        return y + h + 8;
    }

    private void setWin(String id, int v) {
        if (id.equals("size")) { if (Config.get().fullScreen) Config.get().fsScale = v; else Config.get().winScale = v; Config.save(); }
        else Core.call("setMenuAlpha", Math.max(40, v * 255 / 100));
    }

    private void drawBackground(GuiGraphics ctx, long t, int acc) {
        if (hasBgImage()) {   // own picture (see-through like every background)
            fa(ctx, 0, 0, W, H, 0xFF000000);
            if (BgImages.draw(ctx, Config.get().bgImage, 0, 0, W, H, (int) (255 * bgA))) return;
        }
        drawBackgroundMode(ctx, t, acc, bgMode());
    }

    /** See-through backgrounds: a soft tint over the game, the world stays visible behind the menu. */
    private void drawClear(GuiGraphics ctx, double sec, int acc, int bg) {
        int k = Math.max(0, Math.min(CLEAR_COLS.length - 1, bg - CLEAR_BG));
        if (W == 300 && H == 168) {   // preview tile: a check pattern shows that it is see-through
            ctx.fill(0, 0, W, H, 0xFF3A3F4A);
            for (int yy = 0; yy < H; yy += 12) for (int xx = (yy / 12) % 2 * 12; xx < W; xx += 24) ctx.fill(xx, yy, xx + 12, yy + 12, 0xFF5A6070);
        }
        int col = CLEAR_COLS[k][0], a = CLEAR_COLS[k][1];
        switch (k) {
            case 6 -> fg(ctx, 0, 0, W, H, 0x00000000, 0xAA000000);                       // fade: clear top, dark bottom
            case 7 -> {                                                                     // vignette: dark edges only
                fg(ctx, 0, 0, W, H / 3, 0x99000000, 0x00000000);
                fg(ctx, 0, H - H / 3, W, H, 0x00000000, 0x99000000);
                for (int i = 0; i < 24; i++) {
                    int w = (24 - i) * W / 160, al = (int) (6 + i * 0.2);
                    fa(ctx, i * W / 160, 0, i * W / 160 + 1 + w / 24, H, al << 24);
                    fa(ctx, W - i * W / 160 - 1 - w / 24, 0, W - i * W / 160, H, al << 24);
                }
            }
            case 8 -> {                                                                     // glow: soft accent light that breathes
                fa(ctx, 0, 0, W, H, a << 24);
                int glow = (int) (40 + 25 * Math.sin(sec * 1.2));
                fg(ctx, 0, 0, W, H / 2, ((glow & 255) << 24) | (acc & 0xFFFFFF), 0x00000000);
                fg(ctx, 0, H / 2, W, H, 0x00000000, ((glow & 255) << 24) | (acc & 0xFFFFFF));
            }
            case 9 -> {                                                                     // smoke: slowly moving soft bands
                fa(ctx, 0, 0, W, H, (a << 24) | col);
                for (int i = 0; i < 5; i++) {
                    int y = (int) (H * (0.15 + 0.18 * i) + Math.sin(sec * 0.4 + i * 1.7) * H * 0.06);
                    fg(ctx, 0, y - 20, W, y, 0x00000000, 0x22FFFFFF);
                    fg(ctx, 0, y, W, y + 20, 0x22FFFFFF, 0x00000000);
                }
            }
            default -> {                                                                    // plain tint, a bit darker at the bottom
                fg(ctx, 0, 0, W, H, (Math.max(0, a - 30) << 24) | col, (Math.min(255, a + 30) << 24) | col);
            }
        }
    }

    /**
     * Clean Grey White: soft folds of white and light grey silk that move slowly. The writing of the menu is white,
     * so a dark glass lies between the background and the page (lighter on the start page); the tile has none.
     */
    private void drawSilver(GuiGraphics ctx, double sec) {
        waves(ctx, sec * 0.5, 0xFFF8F9FC, 0xFFB9C0CC, new int[]{0xDDE1E9, 0xCBD1DC, 0xF1F3F7});
        if (W == 300 && H == 168) return;
        int glass = (page == HOME ? 0x78 : 0xC8) << 24 | 0x171A21;
        de.xletxzx.visuals.XTitleScreen.round(ctx, 8, 30, W - 16, H - 56, 8, ba(glass), false);
    }

    private void drawBackgroundMode(GuiGraphics ctx, long t, int acc, int bg) {
        double sec = t / 1000.0;
        if (bg == NO_BG) {   // no background: only a faint pattern in the small preview tile, nothing in the menu
            if (W == 300 && H == 168) {
                for (int yy = 0; yy < H; yy += 12) for (int xx = (yy / 12) % 2 * 12; xx < W; xx += 24) fa(ctx, xx, yy, xx + 12, yy + 12, 0x22FFFFFF);
            }
            return;
        }
        if (bg == 30) {
            drawXmasNight(ctx, sec);
            return;
        }
        if (bg == STARS) { de.xletxzx.visuals.XTitleScreen.menuSky(ctx, W, H, bgA, W == 300 && H == 168); return; }
        if (bg == SILVER) { drawSilver(ctx, sec); return; }
        if (bg == FROST) { FrostNight.draw(W, H, sec, (x1, y1, x2, y2, a, b) -> { if (a == b) fa(ctx, x1, y1, x2, y2, a); else fg(ctx, x1, y1, x2, y2, a, b); }); return; }
        if (bg >= CLEAR_BG) { drawClear(ctx, sec, acc, bg); return; }
        if (bg > NO_BG) { drawThemed(ctx, sec, bg); return; }
        if (bg > 30) { drawMore(ctx, sec, acc, bg); return; }
        if (bg >= 20) {
            int[] pair = STATIC_BG[Math.min(bg - 20, STATIC_BG.length - 1)];
            fg(ctx, 0, 0, W, H, pair[0], pair[1]);
            return;
        }
        switch (bg) {
            case 0 -> drawWinter(ctx, t);
            case 1 -> fg(ctx, 0, 0, W, H, (acc & 0x00FFFFFF) | 0xFF000000, 0xFF06060A);
            case 2 -> fa(ctx, 0, 0, W, H, 0xFF101018);
            case 3 -> {
                fa(ctx, 0, 0, W, H, 0xFF000000);
                int sz = Math.min(W, H);
                ctx.blit(RenderPipelines.GUI_TEXTURED, de.xletxzx.visuals.ModLogo.icon(), (W - sz) / 2, (H - sz) / 2,
                        0f, 0f, sz, sz, 256, 256, 256, 256, ((int) (255 * bgA) << 24) | 0xFFFFFF);
                fa(ctx, 0, 0, W, H, 0xC0000000);
            }
            case 4 -> drawAurora(ctx, sec);
            case 5 -> drawStarfield(ctx, sec);
            case 6 -> drawMatrix(ctx, sec);
            case 7 -> drawEmbers(ctx, sec);
            case 8 -> drawOcean(ctx, sec);
            case 9 -> drawGrid(ctx, sec, acc);
            case 10 -> drawBubbles(ctx, sec);
            case 11 -> drawFireflies(ctx, sec);
            case 12 -> drawRain(ctx, sec);
            case 13 -> drawPlasma(ctx, sec);
            case 14 -> drawWarp(ctx, sec);
            case 15 -> drawSnowfall(ctx, sec);
            case 16 -> drawDisco(ctx, sec);
            case 17 -> drawRings(ctx, sec, acc);
            case 18 -> drawMeteors(ctx, sec);
            case 19 -> drawSunset(ctx, sec);
            default -> fa(ctx, 0, 0, W, H, 0xFF101018);
        }
    }

    private static final int[] BULBS = {0xFFFF5A5A, 0xFFFFD25A, 0xFF5AB4FF, 0xFF6BE08A};

    private void lightString(GuiGraphics ctx, double sec, int y0, int amp, int step, int seed) {
        int prevX = 0, prevY = y0;
        for (int x = 0; x <= W; x += step) {
            int yy = y0 + (int) (Math.sin(x * Math.PI / (W / 4.0)) * amp);
            fa(ctx, Math.min(prevX, x), Math.min(prevY, yy), Math.max(prevX, x) + 1, Math.max(prevY, yy) + 1, 0xFF1C2A1C);
            prevX = x; prevY = yy;
        }
        int n = 0;
        for (int x = step / 2; x < W; x += step, n++) {
            int yy = y0 + (int) (Math.sin(x * Math.PI / (W / 4.0)) * amp);
            boolean on = Math.sin(sec * 2.2 + n * 1.7 + seed) > -0.4;
            int c = BULBS[n % 4];
            if (on) {
                fa(ctx, x - 2, yy, x + 3, yy + 6, (c & 0x00FFFFFF) | 0xFF000000);
                fa(ctx, x - 4, yy - 2, x + 5, yy + 8, (c & 0x00FFFFFF) | 0x33000000);
            } else {
                fa(ctx, x - 2, yy, x + 3, yy + 6, 0xFF2A2A2A);
            }
        }
    }

    private void litTree(GuiGraphics ctx, double sec, int cx, int base, int h, int color, int seed) {
        drawTree(ctx, cx, base, h, color);
        for (int k = 0; k < 7; k++) {
            float f = (k + 1) / 8f;
            int ty = base - (int) (h * (1 - f)) + (int) (hash(seed + k) * 4);
            int half = (int) (h * 0.12f * (1 - f) + 3);
            int lx = cx + (int) ((hash(seed + k * 3) - 0.5f) * 2f * half);
            boolean on = Math.sin(sec * 2 + k + seed) > -0.3;
            int c = BULBS[(k + seed) % 4];
            fa(ctx, lx, ty, lx + 2, ty + 2, on ? ((c & 0x00FFFFFF) | 0xFF000000) : 0xFF222222);
        }
        fa(ctx, cx - 1, base - h - 2, cx + 2, base - h + 1, 0xFFFFD27A);
    }

    private void snowFall(GuiGraphics ctx, double sec, int count, int color) {
        for (int i = 0; i < count; i++) {
            float spd = 8 + hash(i + 9) * 14;
            int x = (int) (hash(i) * W + Math.sin(sec * 0.8 + i) * 4);
            int y = (int) ((hash(i + 50) * H + sec * spd) % H);
            int sz = hash(i + 3) > 0.8f ? 2 : 1;
            fa(ctx, x, y, x + sz, y + sz, color);
        }
    }

    // ------------------------------------------------------------------ themed backgrounds (69 - 86)
    private void drawThemed(GuiGraphics ctx, double sec, int bg) {
        if (bg >= 93) { drawClean(ctx, sec, bg - 93); return; }
        if (bg >= 87) {   // 87 - 92: rows of Christmas lights and falling snowflakes on a colour
            int[] p = LIGHTS_BG[Math.min(bg - 87, LIGHTS_BG.length - 1)];
            fg(ctx, 0, 0, W, H, p[0], p[1]);
            stars(ctx, sec, 30, 1f);
            festive(ctx, sec, bg);
            return;
        }
        drawThemedBase(ctx, sec, bg);
    }

    /** 87 - 92: background colours {top, bottom} under the Christmas lights. */
    private static final int[][] LIGHTS_BG = {
        {0xFF0B1230, 0xFF04060F}, {0xFF6E0F16, 0xFF22040A}, {0xFF0E4A26, 0xFF03160B},
        {0xFF123A7A, 0xFF050F2A}, {0xFF3A1470, 0xFF100422}, {0xFF6A4A0E, 0xFF1E1404}
    };

    /** Rows of blinking Christmas lights across the background and snowflakes falling down. */
    private void festive(GuiGraphics ctx, double sec, int seed) {
        int rows = 4, amp = Math.max(3, H / 40), step = Math.max(14, W / 18);
        for (int r = 0; r < rows; r++) lightString(ctx, sec, (int) (H * (0.08f + r * 0.25f)), amp, step, seed + r * 5);
        snowFall(ctx, sec, 80, 0xDDFFFFFF);
    }

    private void drawThemedBase(GuiGraphics ctx, double sec, int bg) {
        if (bg >= 79) {   // strong colours, a soft light from the top
            int[] p = COLOR_BG[Math.min(bg - 79, COLOR_BG.length - 1)];
            fg(ctx, 0, 0, W, H, p[0], p[1]);
            fg(ctx, 0, 0, W, H / 3, 0x22FFFFFF, 0x00FFFFFF);
            vignette(ctx);
            return;
        }
        int bs = Math.max(4, W / 60);   // size of one texture pixel
        switch (bg) {
            case 69 -> {   // Stone: grey stone texture
                noise(ctx, bs, 0xFF6F7075, 0xFF55565B, 0xFF8A8B90, 69);
                vignette(ctx);
            }
            case 70 -> {   // Neon: dark city night, glowing cyan and pink tubes
                fg(ctx, 0, 0, W, H, 0xFF0B0522, 0xFF05020F);
                for (int x = 0; x < W; x += bs * 6) fa(ctx, x, 0, x + 1, H, 0x14FF4FD8);
                for (int y = 0; y < H; y += bs * 6) fa(ctx, 0, y, W, y + 1, 0x1400E5FF);
                float a = 0.75f + 0.25f * (float) Math.sin(sec * 3);
                neonBar(ctx, H / 3, 0xFF00E5FF, a);
                neonBar(ctx, H * 2 / 3, 0xFFFF2FD0, 1.75f - a);
                vignette(ctx);
            }
            case 71 -> {   // Oak Wood: planks
                // always exactly 7 planks that end at the bottom edge of the menu (like the preview),
                // so the last plank is never cut off and nothing seems to go on further down
                final int rows = 7;
                for (int r = 0; r < rows; r++) {
                    int y = H * r / rows, ph = H * (r + 1) / rows - y;
                    fa(ctx, 0, y, W, y + ph, r % 2 == 0 ? 0xFF9C6B36 : 0xFF8E6131);
                    for (int g = 0; g < W / (bs * 3); g++) {   // grain
                        float h = hash(r * 97 + g * 13 + 5);
                        if (h < 0.45f) continue;
                        int gx = (int) (hash(r * 31 + g * 7) * W), gy = y + bs + (int) (hash(r * 11 + g * 3) * Math.max(0, ph - bs * 2));
                        fa(ctx, gx, gy, gx + bs * (2 + (int) (h * 5)), gy + Math.max(1, bs / 3), 0x55432A12);
                    }
                    int off = (int) (hash(r + 300) * W / 2);
                    for (int sx = off % (W / 2); sx < W; sx += W / 2) fa(ctx, sx, y, sx + Math.max(1, bs / 2), y + ph, 0x88432A12);
                    fa(ctx, 0, y + ph - Math.max(1, bs / 2), W, y + ph, 0xAA3A2410);   // gap between planks
                }
                vignette(ctx);
            }
            case 72 -> {   // Ocean: deep water, light rays, rising bubbles
                fg(ctx, 0, 0, W, H, 0xFF1A7FC8, 0xFF031A3A);
                for (int i = 0; i < 6; i++) {
                    int rx = (int) (W * (i + 0.5f) / 6 + Math.sin(sec * 0.6 + i) * W * 0.04);
                    fg(ctx, rx - W / 30, 0, rx + W / 30, H * 3 / 4, 0x22FFFFFF, 0x00FFFFFF);
                }
                for (int i = 0; i < 40; i++) {
                    float spd = 10 + hash(i + 5) * 20;
                    int x = (int) (hash(i) * W + Math.sin(sec + i) * 3);
                    int y = H - (int) ((hash(i + 60) * H + sec * spd) % H);
                    int s = hash(i + 7) > 0.7f ? 3 : 2;
                    fa(ctx, x, y, x + s, y + s, 0x88CFEFFF);
                }
                vignette(ctx);
            }
            case 73 -> {   // Nether: netherrack, lava glow, embers
                noise(ctx, bs, 0xFF6E1B1B, 0xFF4A0D10, 0xFF8C2C25, 73);
                fg(ctx, 0, H / 2, W, H, 0x00FF5A00, 0x99FF5A00);
                for (int i = 0; i < 45; i++) {
                    float spd = 12 + hash(i + 3) * 25;
                    int x = (int) (hash(i + 20) * W + Math.sin(sec * 1.3 + i) * 5);
                    int y = H - (int) ((hash(i + 40) * H + sec * spd) % H);
                    fa(ctx, x, y, x + 2, y + 2, hash(i) > 0.5f ? 0xFFFFB13B : 0xFFFF6A1A);
                }
                vignette(ctx);
            }
            case 74 -> {   // Ender: dark purple void with ender particles
                fg(ctx, 0, 0, W, H, 0xFF1C0B33, 0xFF07020F);
                for (int i = 0; i < 70; i++) {
                    double ph = sec * (0.3 + hash(i + 2) * 0.5) + hash(i) * 6.28;
                    int x = (int) (hash(i + 10) * W + Math.sin(ph) * W * 0.03);
                    int y = (int) ((hash(i + 30) * H - sec * (6 + hash(i + 4) * 10)) % H + H) % H;
                    int c = hash(i + 50) > 0.5f ? 0xFFCC5CFF : 0xFF8A3DFF;
                    fa(ctx, x, y, x + 2, y + 2, ca((int) (140 + 110 * Math.sin(ph * 2)), c));
                }
                vignette(ctx);
            }
            case 75 -> {   // Emerald: green gem with twinkling sparkles
                fg(ctx, 0, 0, W, H, 0xFF19B85C, 0xFF04381B);
                for (int i = 0; i < 8; i++) {   // big facets
                    int fx = (int) (hash(i + 90) * W), fw = W / 5;
                    fg(ctx, fx, 0, fx + fw, H, 0x18FFFFFF, 0x00FFFFFF);
                }
                sparkles(ctx, sec, 26, 0xFFD8FFE6);
                vignette(ctx);
            }
            case 76 -> {   // Gold: gold block with a moving shine
                noise(ctx, bs, 0xFFE9B52E, 0xFFC08A1C, 0xFFFFE27A, 76);
                int sx = (int) ((sec * W * 0.35) % (W * 2)) - W / 2;
                for (int k = 0; k < H; k += bs) fa(ctx, sx + k / 2, k, sx + k / 2 + W / 10, k + bs, 0x30FFFFFF);
                sparkles(ctx, sec, 14, 0xFFFFFFFF);
                vignette(ctx);
            }
            case 77 -> {   // Christmas: deep red, a string of lights, snow
                fg(ctx, 0, 0, W, H, 0xFFA3141E, 0xFF35060A);
                lightString(ctx, sec, Math.max(6, H / 14), Math.max(3, H / 40), Math.max(14, W / 18), 3);
                snowFall(ctx, sec, 70, 0xDDFFFFFF);
                vignette(ctx);
            }
            case 78 -> {   // Winter: icy blue, icicles, snow
                fg(ctx, 0, 0, W, H, 0xFF5E9BD6, 0xFF143A66);
                stars(ctx, sec, 30, 0.5f);
                int iw = Math.max(4, W / 50);
                fa(ctx, 0, 0, W, Math.max(3, H / 40), 0xFFEAF6FF);
                for (int x = 0; x < W; x += iw) {
                    int len = (int) (H * (0.04f + hash(x / iw + 600) * 0.12f));
                    for (int k = 0; k < len; k++) {
                        int half = Math.max(0, (int) (iw / 2f * (1 - k / (float) len)));
                        fa(ctx, x + iw / 2 - half, Math.max(3, H / 40) + k, x + iw / 2 + half + 1, Math.max(3, H / 40) + k + 1, k < len / 3 ? 0xFFEAF6FF : 0xCCBFE3FF);
                    }
                }
                snowHills(ctx, H - 16);
                snowFall(ctx, sec, 90, 0xEEFFFFFF);
            }
            default -> fa(ctx, 0, 0, W, H, 0xFF101018);
        }
    }

    // ------------------------------------------------------------------ clean animated backgrounds (93 - 118)
    private void drawClean(GuiGraphics ctx, double sec, int n) {
        int big = Math.max(W, H);
        switch (n) {
            case 0 -> orbs(ctx, sec, 0xFF070A1E, 0xFF02030A, new int[]{0x3D5CFF, 0x8A3DFF, 0x00B8D4});           // Midnight Glow
            case 1 -> orbs(ctx, sec, 0xFF140A1E, 0xFF07040C, new int[]{0xFF4FA3, 0xFF9A3D, 0x8A5CFF, 0x3DC8FF}); // Mesh Gradient
            case 2 -> orbs(ctx, sec, 0xFF03161E, 0xFF01070C, new int[]{0x00C8B4, 0x0090FF, 0x3DFFD5});           // Ocean Glow
            case 3 -> orbs(ctx, sec, 0xFF1E0A0E, 0xFF0A0306, new int[]{0xFF7A2E, 0xFF3D7A, 0xFFC83D});           // Sunrise Glow
            case 4 -> orbs(ctx, sec, 0xFF06160F, 0xFF020806, new int[]{0x3DE09A, 0x00C8A0, 0xA0FF6A});           // Mint Breeze
            case 5 -> waves(ctx, sec, 0xFF120E26, 0xFF06040F, new int[]{0x5A3DB4, 0x7A5CE0, 0xB08CFF});          // Silk Waves
            case 6 -> waves(ctx, sec, 0xFF041428, 0xFF01060F, new int[]{0x0B3D7A, 0x1A6BC8, 0x3DA5FF});          // Deep Sea Waves
            case 7 -> waves(ctx, sec, 0xFF200A16, 0xFF0A0308, new int[]{0x7A1E4A, 0xC83D7A, 0xFF7AA8});          // Rose Waves
            case 8 -> {   // Floating Dust
                fg(ctx, 0, 0, W, H, 0xFF14161E, 0xFF07080C);
                for (int i = 0; i < 70; i++) {
                    float spd = 3 + hash(i + 11) * 9;
                    int x = (int) ((hash(i) * W + sec * spd) % W);
                    int y = (int) (hash(i + 99) * H + Math.sin(sec * 0.4 + i) * H * 0.04);
                    int s = hash(i + 5) > 0.85f ? 3 : hash(i + 5) > 0.5f ? 2 : 1;
                    fa(ctx, x, y, x + s, y + s, ca((int) (70 + 90 * (0.5 + 0.5 * Math.sin(sec * 0.9 + i * 1.3))), 0xFFF2E6D0));
                }
                vignette(ctx);
            }
            case 9 -> {   // Constellation
                fg(ctx, 0, 0, W, H, 0xFF050818, 0xFF0C1230);
                for (int i = 0; i < 110; i++) {
                    int x = (int) ((hash(i + 700) * W + sec * 2) % W), y = (int) (hash(i + 800) * H);
                    fa(ctx, x, y, x + 1, y + 1, ca(0x50 + (int) (0x60 * Math.sin(sec * 1.3 + i)), 0xFFFFFF));
                }
                sparkles(ctx, sec, 14, 0xFFCFE0FF);
                vignette(ctx);
            }
            case 10 -> {   // Northern Lights
                fg(ctx, 0, 0, W, H, 0xFF020812, 0xFF061A24);
                stars(ctx, sec, 60, 0.6f);
                curtain(ctx, sec, 0x3DFFA0, 0.0, 150);
                curtain(ctx, sec, 0x6A5CFF, 2.0, 90);
                fg(ctx, 0, H * 4 / 5, W, H, 0x00000000, 0xAA000000);
            }
            case 11 -> {   // Nebula
                orbs(ctx, sec, 0xFF0A0518, 0xFF03020A, new int[]{0xB43DFF, 0xFF3DA0, 0x3D5CFF});
                stars(ctx, sec, 80, 1f);
            }
            case 12 -> {   // Light Beams
                fg(ctx, 0, 0, W, H, 0xFF101420, 0xFF06070C);
                int bw = Math.max(10, W / 14);
                for (int i = 0; i < 6; i++) {
                    double bx = ((hash(i + 3) * W * 1.5 + sec * (8 + i * 3)) % (W * 1.5)) - W * 0.5;
                    int a = 14 + (int) (10 * Math.sin(sec * 0.7 + i));
                    for (int y = 0; y < H; y += 4) {
                        int x = (int) (bx + y * 0.45);
                        fa(ctx, x, y, x + bw, y + 4, ca(a, 0xFFF6E6));
                    }
                }
                vignette(ctx);
            }
            case 13 -> {   // Glass Grid
                fg(ctx, 0, 0, W, H, 0xFF0E1420, 0xFF060910);
                int sx = (int) (W * (0.5 + 0.35 * Math.sin(sec * 0.25))), sy = (int) (H * (0.5 + 0.3 * Math.cos(sec * 0.2)));
                softDisc(ctx, sx, sy, big / 3, 0x5CB8FF, 90);
                int gs = Math.max(16, W / 22);
                for (int x = 0; x < W; x += gs) fa(ctx, x, 0, x + 1, H, 0x14FFFFFF);
                for (int y = 0; y < H; y += gs) fa(ctx, 0, y, W, y + 1, 0x14FFFFFF);
                vignette(ctx);
            }
            case 14 -> {   // Dot Pulse
                fa(ctx, 0, 0, W, H, 0xFF080A12);
                int gs = Math.max(10, W / 34), cx = W / 2, cy = H / 2;
                for (int y = gs / 2; y < H; y += gs) for (int x = gs / 2; x < W; x += gs) {
                    double d = Math.hypot(x - cx, y - cy);
                    double v = 0.5 + 0.5 * Math.sin(d * 0.045 - sec * 2.4);
                    fa(ctx, x, y, x + 2, y + 2, ca(25 + (int) (v * 150), 0x5CC8FF));
                }
                vignette(ctx);
            }
            case 15 -> {   // Ripple
                fg(ctx, 0, 0, W, H, 0xFF06101E, 0xFF02050C);
                double maxR = Math.hypot(W, H) / 2;
                for (int i = 0; i < 6; i++) {
                    double r = (sec * 28 + i * maxR / 6) % maxR;
                    ring(ctx, W / 2, H / 2, (int) r, ca((int) (150 * (1 - r / maxR)), 0x5CB8FF));
                }
                softDisc(ctx, W / 2, H / 2, big / 8, 0x5CB8FF, 70);
            }
            case 16 -> bokeh(ctx, sec, 0xFF1A0F08, 0xFF080403, new int[]{0xFFB45C, 0xFF7A3D, 0xFFE0A0});      // Bokeh Warm
            case 17 -> bokeh(ctx, sec, 0xFF060E1E, 0xFF02040A, new int[]{0x5C9BFF, 0x3DD5FF, 0x9F8CFF});      // Bokeh Blue
            case 18 -> {   // Quiet Snow
                fg(ctx, 0, 0, W, H, 0xFF0A1430, 0xFF1C2C52);
                softDisc(ctx, (int) (W * 0.8), (int) (H * 0.2), big / 6, 0xFFF6DC, 80);
                disc(ctx, (int) (W * 0.8), (int) (H * 0.2), Math.max(6, H / 14), 0xFFF4F1E0);
                for (int layer = 0; layer < 3; layer++) {
                    int s = layer + 1;
                    for (int i = 0; i < 35; i++) {
                        float spd = 6 + layer * 9 + hash(i + layer * 50) * 6;
                        int x = (int) (hash(i + layer * 70 + 3) * W + Math.sin(sec * 0.6 + i) * (3 + layer * 3));
                        int y = (int) ((hash(i + layer * 90 + 7) * H + sec * spd) % H);
                        fa(ctx, x, y, x + s, y + s, ca(90 + layer * 60, 0xFFFFFF));
                    }
                }
            }
            case 19 -> {   // Lava Glow
                orbs(ctx, sec, 0xFF1A0503, 0xFF060101, new int[]{0xFF3D00, 0xFF8A00, 0xC80020});
                for (int i = 0; i < 45; i++) {
                    float spd = 10 + hash(i + 3) * 22;
                    int x = (int) (hash(i + 20) * W + Math.sin(sec * 1.2 + i) * 5);
                    int y = H - (int) ((hash(i + 40) * H + sec * spd) % H);
                    fa(ctx, x, y, x + 2, y + 2, ca(200, hash(i) > 0.5f ? 0xFFB13B : 0xFF6A1A));
                }
            }
            case 20 -> {   // Vapor Sun
                fg(ctx, 0, 0, W, H * 2 / 3, 0xFF1A0838, 0xFFB83D8A);
                fg(ctx, 0, H * 2 / 3, W, H, 0xFF14062A, 0xFF05020C);
                int r = Math.max(14, H / 4), cx = W / 2, cy = H * 2 / 3;
                for (int dy = -r; dy <= 0; dy++) {
                    double f = (dy + r) / (double) r;
                    if (dy > -r / 2 && ((int) (dy + sec * 6) % 7 + 7) % 7 < 2) continue;   // moving stripes
                    int dx = (int) Math.sqrt(r * r - dy * dy);
                    fa(ctx, cx - dx, cy + dy, cx + dx, cy + dy + 1, lerpCol(0xFFFFE066, 0xFFFF3D8A, f));
                }
                for (int k = 0; k < 10; k++) {   // floor lines moving towards you
                    double p = ((k + (sec * 0.6) % 1) / 10.0);
                    int y = cy + (int) ((H - cy) * p * p);
                    fa(ctx, 0, y, W, y + 1, ca((int) (60 + 150 * p), 0xFF4FD8));
                }
            }
            case 21 -> {   // Star Drift
                fg(ctx, 0, 0, W, H, 0xFF04060F, 0xFF0A0F24);
                for (int layer = 0; layer < 3; layer++) {
                    for (int i = 0; i < 45; i++) {
                        int x = (int) (W - (hash(i + layer * 100) * W + sec * (3 + layer * 7)) % W);
                        int y = (int) (hash(i + layer * 100 + 50) * H);
                        int s = layer == 2 ? 2 : 1;
                        fa(ctx, x, y, x + s, y + s, ca(70 + layer * 70, 0xDDE6FF));
                    }
                }
            }
            case 22 -> {   // Prism
                for (int y = 0; y < H; y += 3) {
                    float h = (float) ((y / (double) H * 0.35 + sec * 0.025) % 1.0);
                    fa(ctx, 0, y, W, y + 3, hsv(h, 0.55f, 0.32f));
                }
                fg(ctx, 0, 0, W, H, 0x22FFFFFF, 0x00000000);
                vignette(ctx);
            }
            case 23 -> orbs(ctx, sec, 0xFF121214, 0xFF060607, new int[]{0xFFFFFF, 0x9A9AA6, 0xD0D0D8});           // Monochrome
            case 24 -> {   // Royal Gold
                orbs(ctx, sec, 0xFF120D04, 0xFF050402, new int[]{0xFFC83D, 0xC8961E, 0xFFE6A0});
                sparkles(ctx, sec, 18, 0xFFFFE6A0);
            }
            default -> {   // Cyber Scan
                fg(ctx, 0, 0, W, H, 0xFF040A14, 0xFF02040A);
                int gs = Math.max(16, W / 24);
                for (int x = 0; x < W; x += gs) fa(ctx, x, 0, x + 1, H, 0x1200E5FF);
                for (int y = 0; y < H; y += gs) fa(ctx, 0, y, W, y + 1, 0x1200E5FF);
                int sy = (int) ((sec * H * 0.25) % (H + 40)) - 20;
                fg(ctx, 0, sy - 30, W, sy, 0x0000E5FF, 0x4400E5FF);
                fa(ctx, 0, sy, W, sy + 2, 0xCC00E5FF);
                vignette(ctx);
            }
        }
    }

    /** Big soft glowing lights that slowly float around on a dark gradient. */
    private void orbs(GuiGraphics ctx, double sec, int top, int bottom, int[] cols) {
        fg(ctx, 0, 0, W, H, top, bottom);
        int r = (int) (Math.max(W, H) * 0.42);
        for (int i = 0; i < cols.length; i++) {
            double sp = 0.11 + i * 0.035;
            int cx = (int) (W * (0.5 + 0.38 * Math.sin(sec * sp + i * 2.1)));
            int cy = (int) (H * (0.5 + 0.32 * Math.cos(sec * sp * 0.8 + i * 1.3)));
            softDisc(ctx, cx, cy, r, cols[i], 110);
        }
        vignette(ctx);
    }

    /** A soft round glow: several see-through discs, brightest in the middle. */
    private void softDisc(GuiGraphics ctx, int cx, int cy, int r, int rgb, int alpha) {
        int layers = 6;
        for (int k = 0; k < layers; k++) {
            int rr = (int) (r * (1 - k / (float) layers));
            if (rr < 2) break;
            int step = Math.max(1, rr / 18);
            int a = alpha / layers;
            for (int dy = -rr; dy <= rr; dy += step) {
                int dx = (int) Math.sqrt(Math.max(0, rr * rr - dy * dy));
                fa(ctx, cx - dx, cy + dy, cx + dx, cy + dy + step, ca(a, rgb));
            }
        }
    }

    /** Smooth layered waves that roll slowly. */
    private void waves(GuiGraphics ctx, double sec, int top, int bottom, int[] cols) {
        fg(ctx, 0, 0, W, H, top, bottom);
        for (int l = 0; l < cols.length; l++) {
            double base = H * (0.42 + l * 0.15), sp = 0.5 + l * 0.22;
            for (int x = 0; x < W; x += 3) {
                int y = (int) (base + Math.sin(x * 0.011 + sec * sp + l * 1.7) * H * 0.055 + Math.sin(x * 0.027 - sec * 0.35 + l) * H * 0.02);
                fg(ctx, x, y, x + 3, H, ca(150 + l * 30, cols[l]), ca(230, bottom));
            }
        }
        fg(ctx, 0, 0, W, H / 3, 0x18FFFFFF, 0x00FFFFFF);
    }

    /** Polar light curtain. */
    private void curtain(GuiGraphics ctx, double sec, int rgb, double phase, int alpha) {
        for (int x = 0; x < W; x += 3) {
            double h = H * (0.32 + 0.14 * Math.sin(x * 0.012 + sec * 0.45 + phase));
            int y0 = (int) (H * 0.12 + Math.sin(x * 0.006 + sec * 0.28 + phase) * H * 0.08);
            int a = (int) (alpha * (0.6 + 0.4 * Math.sin(x * 0.03 + sec * 0.9 + phase)));
            fg(ctx, x, y0, x + 3, y0 + (int) h, ca(a, rgb), ca(0, rgb));
        }
    }

    /** Big soft out-of-focus circles that rise slowly. */
    private void bokeh(GuiGraphics ctx, double sec, int top, int bottom, int[] cols) {
        fg(ctx, 0, 0, W, H, top, bottom);
        float u = Math.max(W, H) / 300f;
        for (int i = 0; i < 18; i++) {
            int r = (int) ((8 + hash(i + 4) * 26) * u);
            float spd = 4 + hash(i + 8) * 8;
            int x = (int) (hash(i) * W + Math.sin(sec * 0.3 + i) * 10 * u);
            int y = (int) (H + r - ((hash(i + 20) * (H + 2 * r) + sec * spd) % (H + 2 * r)));
            int a = 30 + (int) (25 * Math.sin(sec * 0.8 + i));
            int c = cols[i % cols.length];
            int step = Math.max(1, r / 20);
            for (int dy = -r; dy <= r; dy += step) {
                int dx = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
                fa(ctx, x - dx, y + dy, x + dx, y + dy + step, ca(a, c));
            }
            ring(ctx, x, y, r, ca(a + 30, c));
        }
        vignette(ctx);
    }

    /** Thin circle outline. */
    private void ring(GuiGraphics ctx, int cx, int cy, int r, int col) {
        if (r < 1) return;
        int pts = Math.max(24, Math.min(120, r));
        for (int i = 0; i < pts; i++) {
            double a = i * Math.PI * 2 / pts;
            int x = cx + (int) (Math.cos(a) * r), y = cy + (int) (Math.sin(a) * r);
            fa(ctx, x, y, x + 2, y + 1, col);
        }
    }

    private static int lerpCol(int a, int b, double f) {
        f = Math.max(0, Math.min(1, f));
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * f);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * f);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** A pixel texture: base colour with darker and lighter pixels (stone, netherrack, gold ...). */
    private void noise(GuiGraphics ctx, int bs, int base, int dark, int light, int seed) {
        fa(ctx, 0, 0, W, H, base);
        for (int cy = 0; cy * bs < H; cy++) {
            for (int cx = 0; cx * bs < W; cx++) {
                float v = hash(seed * 7919 + cx * 131 + cy * 977);
                if (v < 0.22f) fa(ctx, cx * bs, cy * bs, cx * bs + bs, cy * bs + bs, dark);
                else if (v > 0.84f) fa(ctx, cx * bs, cy * bs, cx * bs + bs, cy * bs + bs, light);
            }
        }
    }

    /** Darker edges, so the middle (where the menu is) stands out. */
    private void vignette(GuiGraphics ctx) {
        fg(ctx, 0, H * 2 / 3, W, H, 0x00000000, 0x55000000);
        fg(ctx, 0, 0, W, H / 5, 0x33000000, 0x00000000);
    }

    /** A glowing neon tube across the screen. */
    private void neonBar(GuiGraphics ctx, int y, int c, float a) {
        a = Math.max(0.3f, Math.min(1f, a));
        int g = Math.max(3, H / 40);
        fa(ctx, 0, y - g * 2, W, y + g * 2 + 2, ca((int) (30 * a), c));
        fa(ctx, 0, y - g, W, y + g + 2, ca((int) (70 * a), c));
        fa(ctx, 0, y, W, y + 2, ca((int) (255 * a), c));
    }

    /** Small twinkling crosses. */
    private void sparkles(GuiGraphics ctx, double sec, int n, int c) {
        for (int i = 0; i < n; i++) {
            double s = Math.sin(sec * (1.5 + hash(i + 7))+ hash(i) * 6.28);
            if (s < 0.2) continue;
            int x = (int) (hash(i + 400) * W), y = (int) (hash(i + 500) * H), r = s > 0.8 ? 3 : 2;
            int col = ca((int) (255 * s), c);
            fa(ctx, x - r, y, x + r + 1, y + 1, col);
            fa(ctx, x, y - r, x + 1, y + r + 1, col);
        }
    }

    // ------------------------------------------------------------------ more backgrounds (31 - 67)
    private static int ca(int a, int rgb) { return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }

    private static int hsv(float h, float s, float v) { return 0xFF000000 | (java.awt.Color.HSBtoRGB(h, s, v) & 0xFFFFFF); }

    private void drawMore(GuiGraphics ctx, double sec, int acc, int bg) {
        if (bg >= 61) {   // no animation
            int[] p = STATIC_BG2[Math.min(bg - 61, STATIC_BG2.length - 1)];
            fg(ctx, 0, 0, W, H, p[0], p[1]);
            if (bg == 61) festive(ctx, sec, 61);   // Ice: Christmas lights and falling snowflakes
            return;
        }
        switch (bg) {
            case 31 -> bgSleigh(ctx, sec);
            case 32 -> bgVillage(ctx, sec);
            case 33 -> bgLights(ctx, sec);
            case 34 -> bgCandy(ctx, sec);
            case 35 -> bgGifts(ctx, sec);
            case 36 -> { drawAurora(ctx, sec); for (int i = 0; i < 7; i++) drawTree(ctx, (int) (W * (i + 0.5f) / 7), H - 14, (int) (H * (0.22f + hash(i + 40) * 0.18f)), 0xFF07120E); snowHills(ctx, H - 16); snowFall(ctx, sec, 70, 0xCCFFFFFF); }
            case 37 -> bgGlobe(ctx, sec);
            case 38 -> bgFire(ctx, sec);
            case 39 -> bgGoldStars(ctx, sec);
            case 40 -> { fg(ctx, 0, 0, W, H, 0xFF0A1330, 0xFF1A2A52); stars(ctx, sec, 40, 0.6f); snowHills(ctx, H - 16); litTree(ctx, sec, W / 2, H - 14, (int) (H * 0.72f), 0xFF1E6B34, 7); snowFall(ctx, sec, 80, 0xDDFFFFFF); }
            case 41 -> bgLava(ctx, sec);
            case 42 -> bgGalaxy(ctx, sec);
            case 43 -> bgConfetti(ctx, sec);
            case 44 -> bgHearts(ctx, sec);
            case 45 -> bgStorm(ctx, sec);
            case 46 -> bgNeonWaves(ctx, sec);
            case 47 -> bgPulse(ctx, sec, acc);
            case 48 -> bgClouds(ctx, sec);
            case 49 -> bgFalling(ctx, sec, 0xFFFFD6E7, 0xFFE8A0C0, new int[]{0xFFFFB7D5, 0xFFFF8FBF, 0xFFFFFFFF});
            case 50 -> bgFalling(ctx, sec, 0xFFF0A050, 0xFF6A2A10, new int[]{0xFFD9480F, 0xFFF59F00, 0xFF8C2F0A, 0xFFE8590C});
            case 51 -> bgUnderwater(ctx, sec);
            case 52 -> bgSynthwave(ctx, sec);
            case 53 -> bgEnder(ctx, sec);
            case 54 -> bgPortal(ctx, sec);
            case 55 -> bgEndVoid(ctx, sec);
            case 56 -> bgRainbow(ctx, sec);
            case 57 -> bgEqualizer(ctx, sec, acc);
            case 58 -> bgDna(ctx, sec);
            case 59 -> bgFog(ctx, sec);
            case 60 -> bgFireworks(ctx, sec);
            default -> fa(ctx, 0, 0, W, H, 0xFF101018);
        }
    }

    private void stars(GuiGraphics ctx, double sec, int n, float hf) {
        for (int i = 0; i < n; i++) {
            int x = (int) (hash(i + 700) * W), y = (int) (hash(i + 800) * H * hf);
            fa(ctx, x, y, x + 1, y + 1, ca(0x60 + (int) (0x50 * Math.sin(sec * 1.7 + i)), 0xFFFFFF));
        }
    }

    private void snowHills(GuiGraphics ctx, int baseY) {
        for (int x = 0; x < W; x += 2) {
            int y = baseY + (int) (Math.sin(x * 0.02) * 5 + Math.sin(x * 0.007 + 1) * 8);
            fa(ctx, x, y, x + 2, H, 0xFFDCE6F4);
            fa(ctx, x, y, x + 2, y + 1, 0xFFFFFFFF);
        }
    }

    private void bgSleigh(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF070B24, 0xFF1B2450);
        stars(ctx, sec, 60, 0.7f);
        int mr = Math.max(8, H / 9);
        disc(ctx, (int) (W * 0.78), (int) (H * 0.22), mr + 3, 0x22FFF6C8);
        disc(ctx, (int) (W * 0.78), (int) (H * 0.22), mr, 0xFFF4F1D0);
        double p = (sec * 0.07) % 1.5 - 0.25;
        int sx = (int) (p * W), sy = (int) (H * 0.36 + Math.sin(sec * 1.6) * H * 0.04);
        int sil = 0xFF04060F;
        fa(ctx, sx - 22, sy, sx - 6, sy + 5, sil);               // sleigh
        fa(ctx, sx - 24, sy + 6, sx - 4, sy + 7, sil);           // runner
        fa(ctx, sx - 20, sy - 4, sx - 15, sy, sil);              // santa
        for (int k = 0; k < 4; k++) {                            // reindeer
            int rx = sx + 2 + k * 11, ry = sy - 2 + (int) (Math.sin(sec * 6 + k) * 1.5);
            fa(ctx, rx, ry, rx + 7, ry + 3, sil);
            fa(ctx, rx + 6, ry - 3, rx + 8, ry, sil);
            fa(ctx, rx + 1, ry + 3, rx + 2, ry + 6, sil);
            fa(ctx, rx + 5, ry + 3, rx + 6, ry + 6, sil);
        }
        fa(ctx, sx + 46, sy - 3, sx + 48, sy - 1, 0xFFFF3030);   // rudolph's nose
        for (int k = 0; k < 14; k++) {                           // sparkle trail
            int tx = sx - 26 - k * 6, ty = sy + 3 + (int) (Math.sin(sec * 3 + k) * 2);
            fa(ctx, tx, ty, tx + 1, ty + 1, ca(200 - k * 13, 0xFFE38A));
        }
        snowHills(ctx, H - 18);
        snowFall(ctx, sec, 70, 0xCCFFFFFF);
    }

    private void bgVillage(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF0C1433, 0xFF2A3A6A);
        stars(ctx, sec, 40, 0.5f);
        int base = H - 22, n = Math.max(4, W / 70);
        for (int k = 0; k < n; k++) {
            int hw = 26 + (int) (hash(k + 5) * 16), hh = 18 + (int) (hash(k + 9) * 12);
            int hx = (int) ((k + 0.5f) * W / n) - hw / 2;
            fa(ctx, hx, base - hh, hx + hw, base, 0xFF3A2418);
            for (int r = 0; r < hw / 2 + 3; r++) fa(ctx, hx - 3 + r, base - hh - r / 1 + 0, hx + hw + 3 - r, base - hh - r + 1, 0xFFE8EEF8);   // snowy roof
            boolean lit = Math.sin(sec * 0.5 + k * 2.1) > -0.6;
            fa(ctx, hx + 5, base - hh + 5, hx + 11, base - hh + 11, lit ? 0xFFFFD27A : 0xFF2A1A10);
            fa(ctx, hx + hw - 11, base - hh + 5, hx + hw - 5, base - hh + 11, 0xFFFFC85A);
            fa(ctx, hx + hw / 2 - 3, base - 10, hx + hw / 2 + 3, base, 0xFF1A0F08);
            for (int s = 0; s < 5; s++) {   // smoke
                double ph = (sec * 0.35 + s * 0.2 + k * 0.13) % 1.0;
                int cx = hx + hw - 6 + (int) (Math.sin(ph * 6 + k) * 4), cy = base - hh - (hw / 2) - (int) (ph * 40);
                disc(ctx, cx, cy, 2 + (int) (ph * 4), ca((int) (90 * (1 - ph)), 0xCCCCDD));
            }
        }
        fa(ctx, 0, base, W, H, 0xFFE8EEF8);
        snowFall(ctx, sec, 90, 0xDDFFFFFF);
    }

    private void bgLights(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF3A0A10, 0xFF0C0204);
        for (int r = 0; r < 4; r++) lightString(ctx, sec, (int) (H * (0.12f + r * 0.22f)), Math.max(4, H / 24), Math.max(14, W / 22), r * 5);
        snowFall(ctx, sec, 40, 0x88FFFFFF);
    }

    private void bgCandy(GuiGraphics ctx, double sec) {
        int band = Math.max(10, W / 24), off = (int) (sec * 18) % (band * 2);
        for (int y = 0; y < H; y += 6) {
            for (int x = -band * 2 - y; x < W; x += band * 2) {
                int x1 = x + off + y, x2 = x1 + band;
                fa(ctx, Math.max(0, x1), y, Math.min(W, x2), y + 6, 0xFFD7263D);
                fa(ctx, Math.max(0, x2), y, Math.min(W, x2 + band), y + 6, 0xFFF8F4F0);
            }
        }
        fg(ctx, 0, 0, W, H, 0x33000000, 0x88000000);
        snowFall(ctx, sec, 50, 0xCCFFFFFF);
    }

    private void bgGifts(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF111A3C, 0xFF241238);
        stars(ctx, sec, 30, 1f);
        int[] cols = {0xFFE03131, 0xFF2F9E44, 0xFF1C7ED6, 0xFFF59F00, 0xFFAE3EC9};
        for (int i = 0; i < 26; i++) {
            int s = 6 + (int) (hash(i + 3) * 8);
            int x = (int) (hash(i) * (W - s)) + (int) (Math.sin(sec + i) * 4);
            int y = (int) ((hash(i + 50) * (H + 40) + sec * (14 + hash(i + 7) * 16)) % (H + 40)) - 20;
            fa(ctx, x, y, x + s, y + s, cols[i % cols.length]);
            fa(ctx, x + s / 2 - 1, y, x + s / 2 + 1, y + s, 0xFFFFE066);
            fa(ctx, x, y + s / 2 - 1, x + s, y + s / 2 + 1, 0xFFFFE066);
            fa(ctx, x + s / 2 - 2, y - 2, x + s / 2 + 2, y, 0xFFFFE066);
        }
    }

    private void bgGlobe(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF141024, 0xFF2A1E40);
        int r = (int) (Math.min(W, H) * 0.38), cx = W / 2, cy = H / 2 - r / 8;
        disc(ctx, cx, cy, r, 0x33A8D8FF);
        disc(ctx, cx, cy, r - 2, 0x2283B5E8);
        fa(ctx, cx - r / 2, cy + r - 4, cx + r / 2, cy + r + 12, 0xFF5A3A22);
        fa(ctx, cx - r / 2 - 6, cy + r + 8, cx + r / 2 + 6, cy + r + 16, 0xFF3A2414);
        drawTree(ctx, cx, cy + r - 8, r, 0xFF1E6B34);
        for (int i = 0; i < 80; i++) {
            double a = hash(i) * Math.PI * 2 + sec * (0.3 + hash(i + 9) * 0.6);
            double rr = Math.sqrt(hash(i + 20)) * (r - 6);
            int x = cx + (int) (Math.cos(a) * rr), y = cy + (int) (Math.sin(a) * rr * 0.9 + Math.sin(sec + i) * 3);
            fa(ctx, x, y, x + 2, y + 2, 0xDDFFFFFF);
        }
        fa(ctx, cx - r / 2, cy - r + r / 5, cx - r / 2 + 3, cy - r / 3, 0x33FFFFFF);
    }

    private void bgFire(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF2A1208, 0xFF0C0503);
        for (int y = 0; y < H; y += 10)   // bricks
            for (int x = (y / 10) % 2 * 12; x < W; x += 24) fa(ctx, x, y, x + 22, y + 9, 0xFF3A1A0E);
        int fw = Math.max(80, W / 3), fx = (W - fw) / 2, base = H - 18;
        fa(ctx, fx - 14, base - (int) (H * 0.45f), fx + fw + 14, H, 0xFF120806);
        fg(ctx, 0, base - (int) (H * 0.6f), W, H, 0x00FF7A1A, 0x55FF7A1A);
        for (int x = 0; x < fw; x += 3) {
            double n = Math.sin(x * 0.15 + sec * 7) * 0.5 + Math.sin(x * 0.07 - sec * 5) * 0.5;
            int fh = (int) ((H * 0.28f) * (0.55 + 0.45 * n) * (1 - Math.abs(x - fw / 2.0) / (fw / 1.6)));
            if (fh <= 0) continue;
            fg(ctx, fx + x, base - fh, fx + x + 3, base, 0x00FFE066, 0xFFFF6A00);
            fg(ctx, fx + x, base - fh / 2, fx + x + 3, base, 0x00FFF3BF, 0xAAFFD43B);
        }
        fa(ctx, fx, base, fx + fw, base + 6, 0xFF4A2A14);
    }

    private void bgGoldStars(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF0D3B22, 0xFF041A0E);
        for (int i = 0; i < 45; i++) {
            int x = (int) (hash(i + 400) * W) + (int) (Math.sin(sec * 0.7 + i) * 6);
            int y = (int) ((hash(i + 500) * H + sec * (6 + hash(i) * 10)) % H);
            int s = 1 + (int) (hash(i + 600) * 3);
            int a = 150 + (int) (100 * Math.sin(sec * 3 + i));
            fa(ctx, x - s, y, x + s + 1, y + 1, ca(a, 0xFFD43B));
            fa(ctx, x, y - s, x + 1, y + s + 1, ca(a, 0xFFD43B));
        }
    }

    private void bgLava(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF3B0A45, 0xFFB3261E);
        for (int i = 0; i < 8; i++) {
            int r = (int) (Math.min(W, H) * (0.06 + hash(i) * 0.08));
            int x = (int) (W * (0.1 + hash(i + 3) * 0.8) + Math.sin(sec * 0.4 + i) * 20);
            int y = (int) (H * 0.5 + Math.sin(sec * (0.25 + hash(i + 7) * 0.3) + i * 2) * H * 0.4);
            disc(ctx, x, y, r, 0xCCFF8A3D);
            disc(ctx, x, y, Math.max(1, r - 3), 0xFFFFB347);
        }
    }

    private void bgGalaxy(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF05030F, 0xFF120828);
        stars(ctx, sec, 50, 1f);
        int cx = W / 2, cy = H / 2;
        double R = Math.min(W, H) * 0.48;
        for (int i = 0; i < 360; i++) {
            double rr = hash(i) * R;
            double a = rr * 0.045 + sec * 0.25 + (i % 3) * Math.PI * 2 / 3 + (hash(i + 9) - 0.5) * 0.6;
            int x = cx + (int) (Math.cos(a) * rr), y = cy + (int) (Math.sin(a) * rr * 0.55);
            int c = hsv(0.62f + (float) (rr / R) * 0.25f, 0.6f, 1f);
            fa(ctx, x, y, x + 1, y + 1, ca(255 - (int) (rr / R * 160), c));
        }
        disc(ctx, cx, cy, 5, 0xCCFFF3D6);
    }

    private void bgConfetti(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF17122E, 0xFF0B0A18);
        for (int i = 0; i < 90; i++) {
            int x = (int) (hash(i) * W + Math.sin(sec * 1.3 + i) * 8);
            int y = (int) ((hash(i + 30) * H + sec * (25 + hash(i + 2) * 30)) % H);
            boolean flip = Math.sin(sec * 5 + i) > 0;
            fa(ctx, x, y, x + (flip ? 4 : 2), y + (flip ? 2 : 4), hsv(hash(i + 60), 0.75f, 1f));
        }
    }

    private void heart(GuiGraphics ctx, int x, int y, int s, int c) {
        disc(ctx, x - s / 2, y, s / 2 + 1, c);
        disc(ctx, x + s / 2, y, s / 2 + 1, c);
        for (int r = 0; r <= s; r++) fa(ctx, x - s + r, y + r, x + s - r + 1, y + r + 1, c);
    }

    private void bgHearts(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF3A0A2A, 0xFF120412);
        for (int i = 0; i < 24; i++) {
            int s = 3 + (int) (hash(i) * 5);
            int x = (int) (hash(i + 10) * W + Math.sin(sec + i) * 10);
            int y = H - (int) ((hash(i + 20) * (H + 30) + sec * (12 + hash(i + 5) * 14)) % (H + 30)) + 10;
            heart(ctx, x, y, s, ca(140 + (int) (hash(i + 3) * 115), i % 3 == 0 ? 0xFFFFFF : 0xFF5C8A));
        }
    }

    private void bgStorm(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF1A1E26, 0xFF07090D);
        for (int i = 0; i < 120; i++) {
            int x = (int) ((hash(i) * W + sec * 60) % W), y = (int) ((hash(i + 40) * H + sec * 260) % H);
            fa(ctx, x, y, x + 1, y + 6, 0x557A8AA0);
        }
        double cyc = sec % 6.0;
        if (cyc < 0.35) {
            int a = (int) (110 * (1 - cyc / 0.35));
            fa(ctx, 0, 0, W, H, ca(a, 0xDDE6FF));
            int x = (int) (hash((int) (sec / 6)) * W), y = 0;
            while (y < H * 0.75) {
                int nx = x + (int) ((hash(y + (int) sec) - 0.5) * 24), ny = y + 10;
                fa(ctx, Math.min(x, nx), y, Math.max(x, nx) + 2, ny, 0xFFF1F5FF);
                x = nx; y = ny;
            }
        }
    }

    private void bgNeonWaves(GuiGraphics ctx, double sec) {
        fa(ctx, 0, 0, W, H, 0xFF07060F);
        for (int l = 0; l < 6; l++) {
            int c = hsv((float) ((l * 0.13 + sec * 0.05) % 1.0), 0.8f, 1f);
            for (int x = 0; x < W; x += 2) {
                int y = (int) (H / 2 + Math.sin(x * 0.02 + sec * (1 + l * 0.3) + l) * H * (0.12 + l * 0.04));
                fa(ctx, x, y, x + 2, y + 2, c);
            }
        }
    }

    private void bgPulse(GuiGraphics ctx, double sec, int acc) {
        fa(ctx, 0, 0, W, H, 0xFF08080E);
        int cs = Math.max(10, W / 40);
        double cx = W / 2.0, cy = H / 2.0;
        for (int y = 0; y < H; y += cs) for (int x = 0; x < W; x += cs) {
            double d = Math.hypot(x - cx, y - cy) / cs;
            int a = (int) (60 + 60 * Math.sin(d * 0.6 - sec * 3));
            fa(ctx, x + 1, y + 1, x + cs - 1, y + cs - 1, ca(a, acc));
        }
    }

    private void cloud(GuiGraphics ctx, int x, int y, int s, int c) {
        disc(ctx, x, y, s, c); disc(ctx, x + s, y - s / 2, s, c); disc(ctx, x + 2 * s, y, s, c); fa(ctx, x, y, x + 2 * s, y + s, c);
    }

    private void bgClouds(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF4FA3E8, 0xFFBFE3FF);
        disc(ctx, (int) (W * 0.85), (int) (H * 0.18), Math.max(8, H / 10), 0xFFFFF3B0);
        for (int i = 0; i < 9; i++) {
            int s = 8 + (int) (hash(i) * 14);
            int x = (int) ((hash(i + 5) * (W + 120) + sec * (6 + hash(i + 8) * 10)) % (W + 120)) - 60;
            int y = (int) (H * (0.15 + hash(i + 12) * 0.6));
            cloud(ctx, x, y, s, 0xEEFFFFFF);
        }
    }

    private void bgFalling(GuiGraphics ctx, double sec, int top, int bottom, int[] cols) {
        fg(ctx, 0, 0, W, H, top, bottom);
        for (int i = 0; i < 55; i++) {
            int x = (int) (hash(i) * W + Math.sin(sec * 1.1 + i) * 16);
            int y = (int) ((hash(i + 30) * H + sec * (12 + hash(i + 2) * 16)) % H);
            boolean f = Math.sin(sec * 3 + i) > 0;
            int c = cols[i % cols.length];
            fa(ctx, x, y, x + (f ? 4 : 3), y + (f ? 3 : 4), c);
            fa(ctx, x + 1, y + 1, x + 2, y + 2, ca(120, 0xFFFFFF));
        }
    }

    private void bgUnderwater(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF1C7ED6, 0xFF061A3A);
        for (int i = 0; i < 6; i++) {
            int x = (int) (W * (i + 0.5) / 6 + Math.sin(sec * 0.5 + i) * 20);
            fg(ctx, x - 8, 0, x + 8, H, 0x30FFFFFF, 0x00FFFFFF);
        }
        for (int i = 0; i < 40; i++) {
            int x = (int) (hash(i) * W + Math.sin(sec * 2 + i) * 4);
            int y = H - (int) ((hash(i + 9) * H + sec * (18 + hash(i + 4) * 20)) % H);
            int r = 1 + (int) (hash(i + 3) * 3);
            disc(ctx, x, y, r, 0x88DFF6FF);
        }
        fa(ctx, 0, H - 10, W, H, 0xFFC2A25E);
    }

    private void bgSynthwave(GuiGraphics ctx, double sec) {
        int hz = (int) (H * 0.55);
        fg(ctx, 0, 0, W, hz, 0xFF1A0533, 0xFFB0245E);
        int sr = Math.max(12, H / 5), scx = W / 2, scy = hz - sr / 3;
        disc(ctx, scx, scy, sr, 0xFFFFB347);
        for (int k = 0; k < 5; k++) fa(ctx, scx - sr, scy + k * sr / 5, scx + sr + 1, scy + k * sr / 5 + Math.max(1, k), 0xFF8A1A52);
        fa(ctx, 0, hz, W, H, 0xFF12031F);
        double off = (sec * 0.6) % 1.0;
        for (int k = 0; k < 12; k++) {
            double z = (k + off) / 12.0;
            int y = hz + (int) ((H - hz) * z * z);
            fa(ctx, 0, y, W, y + 1, 0xFFFF2FB9);
        }
        for (int k = -12; k <= 12; k++) {
            int xb = W / 2 + k * W / 10;
            for (int y = hz; y < H; y += 2) {
                double f = (y - hz) / (double) (H - hz);
                int x = (int) (W / 2 + (xb - W / 2) * f);
                fa(ctx, x, y, x + 1, y + 2, 0xFFFF2FB9);
            }
        }
    }

    private void bgEnder(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF12051E, 0xFF050208);
        for (int i = 0; i < 110; i++) {
            int x = (int) (hash(i) * W + Math.sin(sec * 1.5 + i) * 6);
            int y = H - (int) ((hash(i + 9) * H + sec * (10 + hash(i + 4) * 18)) % H);
            int c = i % 3 == 0 ? 0xFFE15BFF : i % 3 == 1 ? 0xFF9B3DFF : 0xFF5A1FA8;
            fa(ctx, x, y, x + 2, y + 2, ca(120 + (int) (100 * Math.sin(sec * 4 + i)), c));
        }
    }

    private void bgPortal(GuiGraphics ctx, double sec) {
        int cs = Math.max(8, W / 50);
        for (int y = 0; y < H; y += cs) for (int x = 0; x < W; x += cs) {
            double v = Math.sin(x * 0.03 + sec * 1.3) + Math.sin(y * 0.04 - sec * 1.1) + Math.sin((x + y) * 0.02 + sec);
            float b = (float) (0.35 + 0.2 * v / 3);
            fa(ctx, x, y, x + cs, y + cs, hsv(0.78f + (float) v * 0.02f, 0.85f, Math.max(0.1f, Math.min(1f, b + 0.3f))));
        }
        fa(ctx, 0, 0, W, H, 0x33000000);
    }

    private void bgEndVoid(GuiGraphics ctx, double sec) {
        fa(ctx, 0, 0, W, H, 0xFF030308);
        stars(ctx, sec, 90, 1f);
        int cx = W / 2, cy = (int) (H * 0.45);
        for (int b = 0; b < 8; b++) {
            double a = b * Math.PI / 4 + sec * 0.15;
            for (int k = 0; k < 60; k++) {
                int x = cx + (int) (Math.cos(a) * k * 4), y = cy + (int) (Math.sin(a) * k * 4);
                fa(ctx, x, y, x + 2, y + 2, ca(80 - k, 0xC77DFF));
            }
        }
        fa(ctx, cx - W / 5, H - 18, cx + W / 5, H, 0xFFDAD69C);
        fa(ctx, cx - W / 7, H - 24, cx + W / 7, H - 18, 0xFFCFCB8E);
    }

    private void bgRainbow(GuiGraphics ctx, double sec) {
        int bh = Math.max(4, H / 40);
        for (int y = 0; y < H; y += bh) fa(ctx, 0, y, W, y + bh, hsv((float) ((y / (double) H + sec * 0.08) % 1.0), 0.55f, 0.9f));
        fa(ctx, 0, 0, W, H, 0x44000000);
    }

    private void bgEqualizer(GuiGraphics ctx, double sec, int acc) {
        fg(ctx, 0, 0, W, H, 0xFF0E0A1C, 0xFF05040A);
        int bw = Math.max(6, W / 48);
        for (int x = 0, k = 0; x < W; x += bw, k++) {
            double v = Math.abs(Math.sin(sec * 3.1 + k * 0.5) * 0.6 + Math.sin(sec * 1.7 + k * 0.23) * 0.4);
            int h = (int) (H * 0.7 * v) + 4;
            fg(ctx, x + 1, H - h, x + bw - 1, H, (acc & 0xFFFFFF) | 0xFF000000, 0xFF2A1A55);
        }
    }

    private void bgDna(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF061826, 0xFF020810);
        int amp = H / 4;
        for (int x = 0; x < W; x += 3) {
            double a = x * 0.04 + sec * 1.5;
            int y1 = H / 2 + (int) (Math.sin(a) * amp), y2 = H / 2 - (int) (Math.sin(a) * amp);
            boolean front = Math.cos(a) > 0;
            fa(ctx, x, y1, x + 3, y1 + 3, front ? 0xFF3DD5FF : 0x883DD5FF);
            fa(ctx, x, y2, x + 3, y2 + 3, front ? 0x88FF5C8A : 0xFFFF5C8A);
            if (x % 15 == 0) fa(ctx, x + 1, Math.min(y1, y2), x + 2, Math.max(y1, y2), 0x55FFFFFF);
        }
    }

    private void bgFog(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF5A6270, 0xFF1E232B);
        for (int l = 0; l < 7; l++) {
            int y = (int) (H * (0.15 + l * 0.12)), h = Math.max(12, H / 8);
            int x = (int) ((sec * (8 + l * 3) + l * 97) % (W * 2)) - W;
            fg(ctx, x, y, x + W * 2, y + h, 0x00FFFFFF, 0x28FFFFFF);
            fg(ctx, x, y + h, x + W * 2, y + h * 2, 0x28FFFFFF, 0x00FFFFFF);
        }
    }

    private void bgFireworks(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF050718, 0xFF141A3A);
        stars(ctx, sec, 40, 0.8f);
        for (int f = 0; f < 5; f++) {
            double cyc = 2.6, t = (sec + f * 0.53) % cyc;
            int seed = (int) ((sec + f * 0.53) / cyc) * 7 + f;
            int cx = (int) (W * (0.15 + hash(seed) * 0.7)), cy = (int) (H * (0.2 + hash(seed + 1) * 0.35));
            int c = hsv(hash(seed + 2), 0.7f, 1f);
            if (t < 0.6) {   // rocket going up
                int y = H - (int) ((H - cy) * (t / 0.6));
                fa(ctx, cx, y, cx + 1, y + 4, 0xFFFFE6A8);
            } else {
                double p = (t - 0.6) / (cyc - 0.6);
                int a = (int) (255 * (1 - p));
                for (int k = 0; k < 24; k++) {
                    double ang = k * Math.PI * 2 / 24;
                    double r = p * Math.min(W, H) * 0.22;
                    int x = cx + (int) (Math.cos(ang) * r), y = cy + (int) (Math.sin(ang) * r + p * p * 20);
                    fa(ctx, x, y, x + 2, y + 2, ca(a, c));
                }
            }
        }
    }

    private void drawXmasNight(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF0B1238, 0xFF1D2C5E);
        for (int i = 0; i < 36; i++) {
            int x = (int) (hash(i + 200) * W), y = (int) (hash(i + 300) * H * 0.7f);
            int a = 0x55 + (int) (0x44 * Math.sin(sec * 1.4 + i));
            fa(ctx, x, y, x + 1, y + 1, (a << 24) | 0xFFFFFF);
        }
        snowFall(ctx, sec, 70, 0xCCFFFFFF);
        int base = H - 6;
        fa(ctx, 0, base - 2, W, H, 0xFF18254E);
        litTree(ctx, sec, (int) (W * 0.2f), base, (int) (H * 0.34f), 0xFF0F3A2A, 11);
        litTree(ctx, sec, (int) (W * 0.62f), base, (int) (H * 0.3f), 0xFF0F3A2A, 23);
        for (int i = 0; i < 4; i++) {
            int x = (int) (W * (0.05f + hash(i + 60) * 0.12f)), y = base - 4 - (int) (hash(i + 70) * 14);
            fa(ctx, x, y, x + 2, y + 2, 0xFFFFC857);
        }
        int gs = Math.max(8, H / 10);
        fa(ctx, W - gs - 8, base - gs, W - 8, base, 0xFF2EBE55);
        fa(ctx, W - gs / 2 - 8 - 1, base - gs, W - gs / 2 - 8 + 1, base, 0xFFFFE08A);
    }




    private void drawAurora(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF040816, 0xFF0A1C2E);
        for (int i = 0; i < 40; i++) {
            int x = (int) (hash(i) * W), y = (int) (hash(i + 77) * H * 0.6f);
            fa(ctx, x, y, x + 1, y + 1, 0x88FFFFFF);
        }
        for (int i = 0; i < 3; i++) {
            for (int x = 0; x < W; x += 4) {
                double wave = Math.sin(x / 60.0 + sec * 0.7 + i * 2.0) * 22 + Math.sin(x / 23.0 - sec * 1.3 + i) * 8;
                int y = (int) (H * (0.18 + 0.13 * i) + wave);
                int len = (int) (H * 0.30 + 16 * Math.sin(x / 40.0 + sec + i));
                double hue = 0.36 + 0.14 * i + 0.05 * Math.sin(sec * 0.5 + x / 200.0);
                fg(ctx, x, y, x + 4, y + len, hsv(hue, 0.75, 1.0, 0x55), hsv(hue, 0.75, 1.0, 0x00));
            }
        }
    }

    private void drawStarfield(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF02030A, 0xFF0A1030);
        for (int i = 0; i < 130; i++) {
            double speed = 4 + hash(i * 3 + 2) * 16;
            int x = (int) (((hash(i * 3) * W - sec * speed) % W + W) % W);
            int y = (int) (hash(i * 3 + 1) * H);
            int sz = hash(i * 5 + 7) > 0.85f ? 2 : 1;
            int a = (int) (120 + 135 * (0.5 + 0.5 * Math.sin(sec * 2 + i)));
            fa(ctx, x, y, x + sz, y + sz, (a << 24) | 0xFFFFFF);
        }
    }

    private void drawMatrix(GuiGraphics ctx, double sec) {
        fa(ctx, 0, 0, W, H, 0xFF020A04);
        int cols = W / 8;
        for (int c = 0; c < cols; c++) {
            double speed = 40 + hash(c) * 70;
            double head = (sec * speed + hash(c + 991) * (H + 160)) % (H + 160) - 40;
            for (int k = 0; k < 12; k++) {
                int y = (int) (head - k * 8);
                if (y < -8 || y > H) continue;
                int a = (int) (230 * (1 - k / 12.0));
                int col = k == 0 ? 0xCCFFCC : 0x2BFF5A;
                fa(ctx, c * 8, y, c * 8 + 5, y + 6, (a << 24) | col);
            }
        }
    }

    private void drawEmbers(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF1A0505, 0xFF541408);
        for (int i = 0; i < 90; i++) {
            double speed = 12 + hash(i * 3) * 34;
            double p = (sec * speed + hash(i * 3 + 1) * H) % H;
            int y = (int) (H - p);
            int x = (int) (hash(i * 3 + 2) * W + Math.sin(sec * 1.2 + i) * 10);
            int sz = 1 + (int) (hash(i + 500) * 3);
            int a = (int) (220 * (1 - p / H));
            int col = hash(i + 900) > 0.5f ? 0xFF8A1E : 0xFFC84A;
            fa(ctx, x, y, x + sz, y + sz, (a << 24) | col);
        }
    }

    private void drawOcean(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF03203A, 0xFF0A5C8A);
        int[] cols = {0x4430A0D8, 0x5520709E, 0x66103C66};
        for (int l = 0; l < 3; l++) {
            for (int x = 0; x < W; x += 3) {
                int y = (int) (H * (0.55 + 0.12 * l) + Math.sin(x / 38.0 + sec * (0.8 + 0.3 * l) + l * 1.7) * 7
                        + Math.sin(x / 17.0 - sec * 1.1) * 3);
                fa(ctx, x, y, x + 3, H, cols[l]);
            }
        }
    }

    private void drawGrid(GuiGraphics ctx, double sec, int acc) {
        fg(ctx, 0, 0, W, H, 0xFF0A0420, 0xFF2A0A4A);
        int hz = (int) (H * 0.55);
        int rad = (int) (H * 0.16);
        for (int dy = 0; dy < rad; dy++) {
            int dx = (int) Math.sqrt(rad * rad - dy * dy);
            fa(ctx, W / 2 - dx, hz - dy - 1, W / 2 + dx, hz - dy, hsv(0.95 - 0.12 * dy / (double) rad, 0.8, 1.0, 0xFF));
        }
        fa(ctx, 0, hz, W, H, 0xFF0A0418);
        int gc = (acc & 0xFFFFFF) | 0xAA000000;
        double phase = (sec * 0.35) % 1.0;
        for (int r2 = 0; r2 < 12; r2++) {
            double f = (r2 + phase) / 12.0;
            int y = (int) (hz + (H - hz) * f * f);
            fa(ctx, 0, y, W, y + 1, gc);
        }
        for (int k = -8; k <= 8; k++) {
            for (int y = hz; y < H; y += 6) {
                int x = (int) (W / 2.0 + k * (y - hz) * W / (double) (H - hz) / 9.0);
                fa(ctx, x, y, x + 1, y + 6, gc);
            }
        }
    }

    private void drawBubbles(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF04263B, 0xFF0C6B8F);
        for (int i = 0; i < 40; i++) {
            int rad = 2 + (int) (hash(i) * 6);
            double speed = 14 + hash(i + 50) * 30;
            double p = (sec * speed + hash(i + 100) * H) % (H + 20);
            int y = (int) (H + 10 - p);
            int x = (int) (hash(i + 200) * W + Math.sin(sec + i) * 8);
            disc(ctx, x, y, rad, 0x33FFFFFF);
            fa(ctx, x - rad / 2, y - rad / 2, x - rad / 2 + 1, y - rad / 2 + 1, 0x99FFFFFF);
        }
    }

    private void drawFireflies(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF04100A, 0xFF0C2A18);
        for (int i = 0; i < 45; i++) {
            int x = (int) (hash(i) * W + Math.sin(sec * 0.6 + i) * 20);
            int y = (int) (hash(i + 90) * H + Math.cos(sec * 0.5 + i * 1.7) * 15);
            double pulse = 0.5 + 0.5 * Math.sin(sec * 1.5 + i * 1.9);
            int a = (int) (255 * pulse);
            fa(ctx, x - 2, y - 2, x + 3, y + 3, ((a / 6) << 24) | 0xFFF59E);
            fa(ctx, x - 1, y - 1, x + 2, y + 2, ((a / 3) << 24) | 0xFFF59E);
            fa(ctx, x, y, x + 1, y + 1, (a << 24) | 0xFFFFD0);
        }
    }

    private void drawRain(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF0B0F1A, 0xFF1A2434);
        for (int i = 0; i < 140; i++) {
            double speed = 260 + hash(i) * 220;
            int y = (int) ((sec * speed + hash(i + 300) * H) % (H + 24)) - 12;
            int x = (int) (hash(i + 700) * W);
            fa(ctx, x, y, x + 1, y + 9, 0x66AFC8E8);
        }
        double fl = Math.sin(sec * 1.3) * Math.sin(sec * 7.1) - 0.85;
        if (fl > 0) fa(ctx, 0, 0, W, H, (((int) Math.min(0x50, fl * 600)) << 24) | 0xFFFFFF);
    }

    private void drawPlasma(GuiGraphics ctx, double sec) {
        for (int x = 0; x < W; x += 16) {
            for (int y = 0; y < H; y += 16) {
                double v = Math.sin(x / 50.0 + sec) + Math.sin(y / 40.0 - sec * 0.8) + Math.sin((x + y) / 70.0 + sec * 0.5);
                fa(ctx, x, y, x + 16, y + 16, hsv(0.72 + v * 0.07, 0.8, 0.28 + 0.1 * (v + 3) / 6.0, 0xFF));
            }
        }
    }

    private void drawWarp(GuiGraphics ctx, double sec) {
        fa(ctx, 0, 0, W, H, 0xFF02030A);
        double cx = W / 2.0, cy = H / 2.0, maxR = Math.hypot(cx, cy);
        for (int i = 0; i < 160; i++) {
            double ang = hash(i) * Math.PI * 2;
            double p = (sec * 0.45 + hash(i + 400)) % 1.0;
            double rad = p * p * maxR;
            int x = (int) (cx + Math.cos(ang) * rad);
            int y = (int) (cy + Math.sin(ang) * rad);
            int sz = p > 0.7 ? 2 : 1;
            int a = (int) (60 + 195 * p);
            fa(ctx, x, y, x + sz, y + sz, (a << 24) | 0xCFE0FF);
            double rad2 = Math.max(0, p - 0.04);
            rad2 = rad2 * rad2 * maxR;
            int xm = (int) (cx + Math.cos(ang) * (rad + rad2) / 2);
            int ym = (int) (cy + Math.sin(ang) * (rad + rad2) / 2);
            fa(ctx, xm, ym, xm + 1, ym + 1, ((a / 2) << 24) | 0xCFE0FF);
        }
    }

    private void drawSnowfall(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF1B2A44, 0xFF8FA6C8);
        for (int i = 0; i < 150; i++) {
            int sz = 1 + (int) (hash(i) * 3);
            double speed = 15 + sz * 14;
            int y = (int) ((sec * speed + hash(i + 60) * H) % H);
            int x = (int) (hash(i + 120) * W + Math.sin(sec * 0.8 + i) * 10);
            fa(ctx, x, y, x + sz, y + sz, 0xCCFFFFFF);
        }
    }

    private void drawDisco(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, hsv(sec * 0.05, 0.7, 0.30, 0xFF), hsv(sec * 0.05 + 0.35, 0.7, 0.18, 0xFF));
        for (int i = 0; i < 5; i++) {
            int x = (int) (W / 2.0 + Math.sin(sec * 0.8 + i * 1.3) * W * 0.4);
            double hue = sec * 0.1 + i * 0.2;
            fg(ctx, x - 10, 0, x + 10, H, hsv(hue, 0.6, 1.0, 0x55), hsv(hue, 0.6, 1.0, 0x00));
        }
    }

    private void drawRings(GuiGraphics ctx, double sec, int acc) {
        fg(ctx, 0, 0, W, H, 0xFF08060F, 0xFF120A24);
        double cx = W / 2.0, cy = H / 2.0, maxR = Math.max(W, H) * 0.65;
        for (int i = 0; i < 5; i++) {
            double p = (sec * 0.25 + i / 5.0) % 1.0;
            double rad = p * maxR;
            int a = (int) (180 * (1 - p));
            for (int k = 0; k < 140; k++) {
                double ang = k * Math.PI * 2 / 140;
                int x = (int) (cx + Math.cos(ang) * rad);
                int y = (int) (cy + Math.sin(ang) * rad);
                fa(ctx, x, y, x + 2, y + 2, (a << 24) | (acc & 0xFFFFFF));
            }
        }
    }

    private void drawMeteors(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF03050E, 0xFF0B1230);
        for (int i = 0; i < 70; i++) {
            int x = (int) (hash(i) * W), y = (int) (hash(i + 140) * H);
            int a = (int) (60 + 120 * (0.5 + 0.5 * Math.sin(sec * 1.7 + i)));
            fa(ctx, x, y, x + 1, y + 1, (a << 24) | 0xFFFFFF);
        }
        for (int i = 0; i < 6; i++) {
            double period = 3.0 + hash(i) * 2.5;
            double p = ((sec + hash(i + 20) * period) % period) / period;
            if (p > 0.5) continue;
            double q = p / 0.5;
            double hx = hash(i + 30) * W * 0.9 + q * W * 0.35;
            double hy = hash(i + 40) * H * 0.4 + q * H * 0.45;
            for (int k = 0; k < 16; k++) {
                int x = (int) (hx - k * 3);
                int y = (int) (hy - k * 2.2);
                int a = (int) (230 * (1 - k / 16.0) * (1 - q * 0.5));
                fa(ctx, x, y, x + 2, y + 2, (a << 24) | 0xD8E8FF);
            }
        }
    }

    private void drawSunset(GuiGraphics ctx, double sec) {
        fg(ctx, 0, 0, W, H, 0xFF241044, 0xFFFF8A4D);
        int hz = (int) (H * 0.68);
        int rad = Math.max(16, (int) (H * 0.13));
        int sy = hz - (int) (Math.sin(sec * 0.25) * 6) - rad / 3;
        disc(ctx, W / 2, sy, rad, 0xFFFFD27A);
        for (int i = 0; i < 6; i++) {
            double speed = 4 + hash(i) * 8;
            int cx = (int) (((hash(i + 10) * W + sec * speed) % (W + 120)) - 60);
            int cy = (int) (H * (0.12 + 0.4 * hash(i + 20)));
            fa(ctx, cx, cy, cx + 60, cy + 6, 0x55FFC9A0);
            fa(ctx, cx + 10, cy - 5, cx + 44, cy, 0x55FFC9A0);
            fa(ctx, cx + 20, cy + 6, cx + 54, cy + 10, 0x33FFC9A0);
        }
        fa(ctx, 0, hz, W, H, 0xFF1A0A2A);
        for (int k = 0; k < 6; k++) {
            fa(ctx, W / 2 - rad + k * 4, hz + 4 + k * 6, W / 2 + rad - k * 4, hz + 6 + k * 6, 0x66FFB46A);
        }
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        float z = de.xletxzx.visuals.V.menuZoom;
        if (z == 1f) { renderMenu(ctx, mouseX, mouseY, delta); return; }
        ctx.pose().pushMatrix();
        ctx.pose().scale(z, z);
        renderMenu(ctx, (int) (mouseX / z), (int) (mouseY / z), delta);
        ctx.pose().popMatrix();
    }

    private void renderMenu(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        int acc = accent();
        long t = System.currentTimeMillis();
        if (page == UPDATES) {
            int us = Core.num("updState");
            if (us != updShown) rebuildWidgets();
        }
        if (page == PACKS && applyShown != Core.num("mixPending") > 0) {
            boolean typing = packSearch != null && packSearch.isFocused();
            rebuildWidgets();
            if (typing && packSearch != null) setFocused(packSearch);
        }

        rawMx = mouseX;
        rawMy = mouseY;
        boolean mdown = false;
        try { mdown = mouse.down(); } catch (Throwable ignored) {}
        if (listenKey) {
            try {
                long wh = de.xletxzx.visuals.V.window(Minecraft.getInstance());
                for (int k = 32; k <= 348; k++) {
                    if (org.lwjgl.glfw.GLFW.glfwGetKey(wh, k) == 1) {
                        listenKey = false;
                        if (k != 256) XLetxzXVisualsMenu.rebind(k);
                        rebuildWidgets();
                        break;
                    }
                }
            } catch (Throwable ignored) { listenKey = false; }
        }
        if (listenIdx >= 0 && page == KEYS) {
            try {
                long wh = de.xletxzx.visuals.V.window(Minecraft.getInstance());
                for (int k = 32; k <= 348; k++) {
                    if (org.lwjgl.glfw.GLFW.glfwGetKey(wh, k) != 1) continue;
                    // Esc = keep the old key, Backspace / Delete = no key
                    if (k != 256) XLetxzXVisualsMenu.setKey(XLetxzXVisualsMenu.keys().get(listenIdx), k == 259 || k == 261 ? -1 : k);
                    listenIdx = -1;
                    keyWait = System.currentTimeMillis() + 400;
                    rebuildWidgets();
                    break;
                }
            } catch (Throwable ignored) { listenIdx = -1; }
        }
        designClick = mdown && !mPrev;
        designDown = mdown;
        mPrev = mdown;
        final float op = Core.num("menuAlpha") / 255f;
        opNow = op;
        final boolean airy = op < 0.97f;
        // "No background": nothing behind the menu, you see the game
        final boolean noBg = !hasBgImage() && isClear(bgMode());
        if (!noBg) ctx.fill(0, 0, this.width, this.height, airy ? ((int) (0x99 * op) << 24) : 0x99000000);
        else clearBg(ctx, mouseX, mouseY, t);
        btnDt = Math.min(0.1f, (t - btnLast) / 1000f);
        btnLast = t;
        final int shade = (255 * Math.max(0, Math.min(100, Config.get().bgShade)) / 100) << 24;   // soft shade at the top and bottom edge
        ctx.pose().pushMatrix();
        ctx.pose().translate((float) OX, (float) OY);
        mouseX -= OX;
        mouseY -= OY;
        if (!noBg) ctx.fill(-3, -3, W + 3, H + 3, airy ? 0x22000000 : 0x55000000);
        // the chosen background (also on the Extras page); the opacity slider makes EVERY background and picture
        // more see-through
        bgA = op < 0.97f ? Math.max(0.08f, op) : 1f;
        drawBackground(ctx, t, acc);
        // (no own shade at the edges: with a picture or an animated background it looks the same as without one)

        // snow (classic backgrounds only)
        if (!hasBgImage() && bgMode() <= 3) {
            for (int i = 0; i < 70; i++) {
                int x = (int) ((((i * 61) % 100) / 100f) * W + Math.sin(t / 900.0 + i) * 6);
                int y = (int) (((t / (20 + (i % 5) * 8)) + i * 53L) % Math.max(1, H));
                fa(ctx, x, y, x + 2, y + 2, 0xAAFFFFFF);
            }
        }
        bgA = 1f;

        // header: no bar, no line, no name - only a soft shade behind the tabs
        final boolean oldGui = Config.get().oldGui;
        if (oldGui) {
            // old GUI: calm solid bar with a thin accent line
            ctx.fill(0, 0, W, 28, ao(0xE60B0B14));
            ctx.fill(0, 28, W, 29, (acc & 0x00FFFFFF) | 0xAA000000);
        } else ctx.fillGradient(0, 0, W, 34, shade, 0x00000000);
        boolean owner = Core.bool("isOwner");
        int onl = owner ? Core.num("onlineCount") : -1;
        // top left on every page: only "N modules" (click = everything that is on)
        String ms = modules().size() + " " + Core.tr("modules");
        int[] mr = {10, 6, 8 + 5 + 5 + font.width(ms) + 8, 16};
        int[] or = owner && page == HOME && !oldGui ? activeRect(activeText(onl)) : null;   // "N active" on the start page (owner only)
        boolean hovM = tourStep < 0 && inRect(mouseX, mouseY, mr[0], mr[1], mr[2], mr[3]);
        boolean hovO = or != null && tourStep < 0 && inRect(mouseX, mouseY, or[0], or[1], or[2], or[3]);
        boolean hovA = hovO;
        glass(ctx, mr[0], mr[1], mr[2], mr[3], 8, hovM || modListOpen ? gFill(true) : gFill(false), glassLine(hovM || modListOpen, acc));
        de.xletxzx.visuals.XTitleScreen.round(ctx, mr[0] + 8, mr[1] + 6, 5, 4, 2, modules().isEmpty() ? 0xFF6B6E80 : 0xFF3DDC84, false);
        ctx.drawString(font, Component.literal(ms), mr[0] + 18, mr[1] + 4, tc(0xFFE6E8F0), false);
        boolean used = false;
        if (hovM && designClick) { modListOpen = !modListOpen; ownerListOpen = false; modScroll = 0; used = true; }
        if (hovO && designClick) { ownerListOpen = !ownerListOpen; modListOpen = false; used = true; }
        if (or == null) ownerListOpen = false;
        // a list is open: only the list reacts to the mouse, nothing behind it
        final int lmx = mouseX, lmy = mouseY;
        final float rmx = rawMx, rmy = rawMy;
        final boolean lclick = designClick && !used;
        if (used) designClick = false;
        if (modListOpen || ownerListOpen) { designClick = false; rawMx = rawMy = mouseX = mouseY = -9999; }
        // the Protection tip is open: only its Confirm button reacts
        final boolean tipOpen = Core.bool("protectTip");
        final int tipMx = mouseX, tipMy = mouseY;
        final boolean tipClick = designClick;
        if (tipOpen) { designClick = false; rawMx = rawMy = mouseX = mouseY = -9999; }

        // bottom: the same soft shade
        if (oldGui) {
            ctx.fill(0, H - 24, W, H, ao(0xE60B0B14));
            ctx.fill(0, H - 24, W, H - 23, 0x1FFFFFFF);
        } else ctx.fillGradient(0, H - 34, W, H, 0x00000000, shade);
        if (page == HOME) {
            int img = (W - 176) / 3;
            int boxH = (int) ((H - 90) * 0.8f), top = 28 + (H - 52 - boxH - 16) / 2;   // your player: a bit smaller, in the middle of the height
            if (oldGui) { boxH = H - 90; top = 40; }
            String[] pb = playBoard();
            if (pb != null) {   // the Playtime list is above your player: it moves down and never lies under the list
                int[] P = playNow(playL(pb), mouseX, mouseY);
                drawPlaytime(ctx, pb, P, mouseX, mouseY, designClick && tourStep < 0, acc);
                int from = P[1] + P[3] + 8, room = H - 42 - from;
                boxH = Math.max(40, Math.min(boxH, room));
                top = from + Math.max(0, (room - boxH) / 2);
            }
            Minecraft mc = Minecraft.getInstance();
            String who = "XLetxzX";
            if (mc.player != null) {
                ctx.pose().popMatrix();
                float emx = rmx, emy = rmy;
                int sc = (int) Math.min(boxH * 0.47f, img * 0.9f);
                // show the skin with empty hands: swap the hand slots only for this draw (no equip sound)
                net.minecraft.world.entity.player.Inventory inv = mc.player.getInventory();
                int sel = de.xletxzx.visuals.V.selectedSlot(inv);
                net.minecraft.world.item.ItemStack mainHand = inv.getItem(sel), offHand = inv.getItem(40);
                int arrows = 0, stingers = 0;
                try {
                    inv.setItem(sel, net.minecraft.world.item.ItemStack.EMPTY);
                    inv.setItem(40, net.minecraft.world.item.ItemStack.EMPTY);
                    Core.call("setMenuPreview", true);   // plain skin: no fire, name tag, arrows ...
                    arrows = mc.player.getArrowCount();
                    stingers = mc.player.getStingerCount();
                    if (arrows != 0) mc.player.setArrowCount(0);
                    if (stingers != 0) mc.player.setStingerCount(0);
                    de.xletxzx.visuals.V.menuPlayer(ctx, OX + 20, OY + top, OX + 20 + img, OY + top + boxH,
                            sc, 0.0625f, emx, emy, mc.player);
                } finally {
                    Core.call("setMenuPreview", false);
                    if (arrows != 0) mc.player.setArrowCount(arrows);
                    if (stingers != 0) mc.player.setStingerCount(stingers);
                    inv.setItem(sel, mainHand);
                    inv.setItem(40, offHand);
                }
                ctx.pose().pushMatrix();
                ctx.pose().translate((float) OX, (float) OY);
                who = mc.getUser().getName();
            } else {
                // no world yet (title screen): your real Minecraft skin, drawn straight from your skin picture
                Object info = Core.call("skinInfo");
                boolean ok = false;
                if (info instanceof String si && si.contains("|")) {
                    try {
                        Identifier tex = Identifier.parse(si.substring(0, si.lastIndexOf('|')));
                        boolean slim = si.endsWith("|slim");
                        float k = Math.min(img / 16f, boxH / 32f) * 0.86f;
                        float bob = (float) Math.sin(System.currentTimeMillis() / 900.0) * 1.2f;
                        float px = 20 + img / 2f - 8 * k, py = top + (boxH - 32 * k) / 2f + bob;
                        // soft shadow under the feet
                        for (int i = 0; i < 5; i++) {
                            int ew = (int) (10 * k) - i * 6;
                            if (ew > 0) ctx.fill((int) (20 + img / 2f - ew / 2f), (int) (py + 32 * k + 2 + i), (int) (20 + img / 2f + ew / 2f), (int) (py + 32 * k + 3 + i), 0x16000000);
                        }
                        ctx.pose().pushMatrix();
                        ctx.pose().translate(px, py);
                        ctx.pose().scale(k, k);
                        int aw = slim ? 3 : 4;
                        // {u, v, w, h, x, y}: inner layer, then the outer layer (hat, jacket, sleeves, pants)
                        int[][] parts = {
                            {8, 8, 8, 8, 4, 0}, {20, 20, 8, 12, 4, 8}, {44, 20, aw, 12, 4 - aw, 8}, {36, 52, aw, 12, 12, 8}, {4, 20, 4, 12, 4, 20}, {20, 52, 4, 12, 8, 20},
                            {40, 8, 8, 8, 4, 0}, {20, 36, 8, 12, 4, 8}, {44, 36, aw, 12, 4 - aw, 8}, {52, 52, aw, 12, 12, 8}, {4, 36, 4, 12, 4, 20}, {4, 52, 4, 12, 8, 20}};
                        for (int[] p : parts)
                            ctx.blit(RenderPipelines.GUI_TEXTURED, tex, p[4], p[5], (float) p[0], (float) p[1], p[2], p[3], p[2], p[3], 64, 64);
                        ctx.pose().popMatrix();
                        ok = true;
                    } catch (Throwable ignored) {}
                }
                if (!ok) {
                    int ls = Math.min(img, boxH);
                    ctx.blit(RenderPipelines.GUI_TEXTURED, de.xletxzx.visuals.ModLogo.icon(), 20 + (img - ls) / 2, top, 0f, 0f, ls, ls, 256, 256, 256, 256);
                }
                try { who = mc.getUser().getName(); } catch (Throwable ignored) {}
            }
            if (oldGui) {
                ctx.fill(20, top + boxH + 6, 20 + img, top + boxH + 8, acc);
                drawCentered(ctx, who, 20 + img / 2, top + boxH + 14, 0xFFFFFFFF);
                int regionStart = 20 + img + 20, regionEnd = W - 176 - 10;
                int cx = (regionStart + regionEnd) / 2;
                int gy = H < 300 ? 25 : 28;
                int by = Math.max(80, H / 2 - 10 - (H < 300 ? 28 : 0));
                panel(ctx, cx - 115, by - 54, 230, gy * 2 + 22 + 54 + 32, acc);
                drawCentered(ctx, "XLetxzX Visual´s", cx, by - 42, acc);
                drawCentered(ctx, "v" + VERSION, cx, by - 28, 0xFF8888AA);
            } else {
                drawCentered(ctx, who, 20 + img / 2, top + boxH + 8, 0xFFFFFFFF);
                drawHomeHead(ctx, owner, onl, hovA, acc, t, lmx, lmy);
            }
        } else if (page == DESIGN) {
            ctx.drawString(font, lit("Look"), 90, 40, tc(0xFFFFFFFF), false);
            designPage(ctx, mouseX, mouseY, designClick, t, acc);
        } else if (page == SETTINGS && setLook) {
            ctx.drawString(font, lit("Customize this menu"), 90, 40, tc(0xFFFFFFFF), false);
        } else if (page == SETTINGS) {
            ctx.drawString(font, lit("Settings"), 20, 40, tc(0xFFFFFFFF), false);
            winBar(ctx, mouseX, mouseY, acc);
            if (resetAsk > 0 && System.currentTimeMillis() > resetAsk) { resetAsk = 0; rebuildWidgets(); }   // not confirmed: normal button again
            drawSection(ctx, "GENERAL", 62, 190);
            ctx.pose().pushMatrix();
            ctx.pose().translate((float) (SET_X - 20), 0f);
            drawSection(ctx, "LANGUAGES", LANG_Y - 14, 190);
            ctx.pose().popMatrix();
            // how long Premium still runs (only for players who have it)
            int py = LANG_Y + (LANG_CODES.length + 2) / 3 * 22 + 8;
            if (py + 84 < H - 8) de.xletxzx.visuals.PremiumTimer.draw(ctx, font, SET_X, py, 170);
            // version
            int iy = 201;
            if (iy + 10 < H - 26) ctx.drawString(font, lit("v" + VERSION), 20, iy, tc(0xB0FFFFFF), false);
        } else if (page == PRESETS) {
            ctx.drawString(font, lit("Presets"), 90, 40, tc(0xFFFFFFFF), false);
        } else if (page == CREDITS) {
            ctx.drawString(font, lit("Credits"), 20, 44, acc, true);
            int cw = (W - 56) / 2, c2 = 36 + cw, txt = tc(0xFFCCCCCC);
            int y = creditsHead(ctx, "MADE BY", 20, 64, cw);
            y = para(ctx, "XLetxzX Visual´s - made by XLetxzX", 20, y, cw, txt);
            y = para(ctx, "Idea and design: XLetxzX", 20, y, cw, txt) + 8;
            y = creditsHead(ctx, "THANKS TO", 20, y, cw);
            y = para(ctx, "Everybody who plays with the mod, reports bugs and sends ideas", 20, y, cw, txt);
            y = para(ctx, "Creator codes: Kai and DX", 20, y, cw, txt) + 8;
            y = creditsHead(ctx, "JOIN US", 20, y, cw);
            y = para(ctx, "discord.gg/XLetxzX", 20, y, cw, acc) + 8;
            para(ctx, "Thanks for playing!", 20, y, cw, tc(0xFFFFFFFF));
            y = creditsHead(ctx, "BUILT WITH", c2, 64, cw);
            y = para(ctx, "Fabric Loader and Fabric API", c2, y, cw, txt);
            y = para(ctx, "Lyrics: LRCLIB (lrclib.net)", c2, y, cw, txt);
            y = para(ctx, "Fonts: Poppins, Inter Tight, JetBrains Mono, Fira and more (SIL Open Font License), Roboto and Droid by Google (Apache 2.0)", c2, y, cw, txt);
            y = para(ctx, "Two wing pictures: twiswist and Ivan Voirol (OpenGameArt, CC0)", c2, y, cw, txt) + 8;
            y = creditsHead(ctx, "GOOD TO KNOW", c2, y, cw);
            para(ctx, "Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.", c2, y, cw, tc(0xFF9A9AB4));
        } else if (page == MODLIST) {
            // MODS
            for (int[] h : headers) {
                String label = CAT_NAMES[h[1]];
                ctx.fill(20, h[0] + 3, 24, h[0] + 11, CAT_COLORS[h[1]]);
                ctx.drawString(font, lit(label), 30, h[0] + 3, 0xFF9999BB, false);
                ctx.fill(30 + tw(label) + 8, h[0] + 7, W - 20, h[0] + 8, 0x22FFFFFF);
            }
            boolean anyCard = false;
            for (Btn bb : btns) if (bb.kind == 7) { anyCard = true; break; }
            if (!anyCard) {
                drawCentered(ctx, "No mods found", W / 2, H / 2, 0xFF888899);
            }
            if (maxScroll > 0) {
                int ns = vbar(ctx, "modlist", W - 10, listTop, listBottom - listTop, scroll, maxScroll, mouseX, mouseY, designClick, acc);
                if (ns != scroll) { scroll = ns; rebuildWidgets(); }
            }
        } else if (page == UPDATES) {
            updatesPage(ctx, acc);
        } else if (page == CHANGELOG) {
            ctx.drawString(font, lit("Changelog"), 90, 40, tc(0xFFFFFFFF), false);
            String[] log = {
                "v" + VERSION + " - XLetxzX Visual´s",
                "* Version 2.0",
                "+ Knives (Extras > Cosmetics > Weapons) move like in a shooter now: every kind is taken out in its own way, slashes from both sides, a stab for a critical hit, a small trick after a fight - and with H you look at your knife (the key can be changed)",
                "+ Extras > Cosmetics > Weapons: 13 new knives with painted blades - Karambit, Butterfly (it really flips open), Bayonet, Combat, Flip, Gut, Hunting, Bowie and Skeleton Knife",
                "+ Extras > Custom Sky: Purple Planet - the ringed planet in front of a purple sky",
                "+ Look > Backgrounds: Start screen - the sky with stars of the start screen, now also behind the menu",
                "! All skies are in Extras > Custom Sky now, no longer in Cosmetics",
                "! New look: all emojis of the mod are white on black now",
                "+ Settings: a timer shows how long your Premium still runs (days, hours, minutes and seconds)",
                "! Premium is for 3 months now, after that it ends by itself",
                "* Credits: more text - who made it, what it is built with, fonts and pictures",
                "! Motion Blur is in Extras > Light and colours now",
                "+ Smooth Scroll (Extras > Motion): everything glides when you scroll - our menu, lists, creative inventory, trades, stonecutter, loom, chat, advancements and the hotbar",
                "! Start page: the big buttons are TXT and Extras now (Credits is still in the Settings)",
                "* Cosmetics: the kinds (Capes, Wings, Hats ...) are one see-through list on the left now, the coloured cards are next to it and your figure stays on the right while you scroll",
                "* Cosmetics: all kinds (Capes, Wings, Hats ...) are on the left next to your figure, each one has its own colour, and the background is calm and clean now",
                "* Emotes: you can click the places of the small wheel now - your skin plays that emote, a free place lets you pick one",
                "- The Christmas countdown is gone everywhere",
                "+ Extras > Custom Sky: four real 3D skies that move - Whale Ocean (whales, manta rays and fish under water), Sky Islands with waterfalls, Balloon Sunset and Ringed Planet with flying rocks",
                "* Title screen: only your own skin is shown now, without cape, shoulder buddies and other cosmetics",
                "+ Title screen: your whole figure is there - with your cape, shoulder buddies, body effects and everything else from Cosmetics",
                "* Title screen: your name is below your skin in Minecraft's own white letters, without the thin line",
                "+ Joining a server, loading a world and the short messages have the background of the title screen too",
                "+ Your own background picture is already there on the loading screen when Minecraft starts",
                "+ Options, Mods and the other menus outside of a world have the same background as the title screen",
                "- Title screen: the Minecraft Realms button is gone",
                "* Title screen: your name is much further below your skin now",
                "+ Title screen: new sky with more in it - fine clouds of colour, many stars, two constellations (one is an X), shooting stars and golden dust that rises",
                "+ The loading screen of Minecraft has the same moving sky, it goes over into the title screen without a jump",
                "! Title screen: the night sky is much cleaner - one smooth dark colour, few small stars, almost none behind the title and the buttons",
                "! Clean start: the loading screen is dark instead of red and goes over into the title screen faster, stars and your skin are there at once",
                "! Title screen: your skin stands a bit higher, your name and the thin line are below it now",
                "- Title screen: the small line with the version is gone",
                "+ Title screen: a dark night sky with twinkling stars and shooting stars (button bottom left: Stars, Dark, Head or your own picture)",
                "+ Title screen: the title moves in gold and white, your skin stands on the left with your name and a thin line above it",
                "+ Mouse Trail (Extras > View): a glowing line with small stars follows your mouse in the menus - every colour, two colours or rainbow, length, thickness and where it is shown",
                "* Title screen: new buttons (dark glass with a thin line), Minecraft Realms is there too, Options and Quit Game are next to each other",
                "* Languages: the names of the whole mod are now translated into German, Spanish, Polish, French, Italian and Russian, items use Minecraft's own names",
                "* Version 1.5",
                "! Chat command: /xv opens the menu now (before: /XLetxzXVisuals)",
                "! Simply No Shading: works again when the pack of the mod was missing in the pack list, right pack number for 26.4, clouds in 1.21.4",
                "! After an update the textures are not loaded a second time any more when nothing in them changed",
                "! Glow Hands: needs less power, the line is only drawn around the items and not over the whole screen any more",
                "! Glow Hands: no coloured noise in the middle of the screen any more after changing the window size or loading packs",
                "! TXT: the PREINSTALLED, LINKED and PREMIUM badges fit their text now, nothing sticks out any more",
                "* Shield Status: strong colours over the whole shield (also with a banner on it), only on your own shield, now also in 1.21.4 and 1.21.8",
                "+ Premium: the menu shows now how you get it - just open a General Support ticket on our Discord",
                "+ Title screen: when your launcher or another mod has its own start screen, ours goes off by itself (you can switch that)",
                "* Fonts: Galactic and Illager are gone, nobody could read them",
                "+ The mod now also runs on Minecraft 26.4",
        "+ Premium: the big moving skies, costumes, looks for the sword, four special wings and everything under Extras > Cosmetics > World are for the role Premium - everybody can see them in the menu",
        "+ Extras > Cosmetics > Weapons: all knives, blades and the scythe are new - smooth and really bent, the claw knives have a ring and spin around your finger when you take them; right in both hands, with every size and view",
        "+ TXT: Trident, pickaxes, shovels, hoes, buckets, snowball, egg, chorus fruit, horse armour, ingots and more - with 30 colours for trident, arrows, potions, fishing rod, flint and steel, golden carrot, chorus fruit, ender chest and crying obsidian",
        "+ Extras > Cosmetics > Costumes: be a robot, a frog or a penguin",
        "+ Extras > Cosmetics > World: real rain, a blizzard, Cyberspace, mobs out of glass or as skeletons, and a dragon you ride - really flying only in singleplayer",
        "+ Extras > Custom Sky: three skies that move - Living Aurora, Spiral Galaxy and Cyberspace",
        "+ Extras > Cosmetics: nine big skies (silk, planets, jellyfish, fire bird, storm, eclipse, black hole), four new wings and six looks for your sword",
        "+ Extras > Cosmetics > World: Mirror Water shows your Custom Sky in lakes, Chains wrap whoever you hit - they really hold mobs only in singleplayer",
        "+ Extras > Shulker Box Tooltip: look into a shulker box in your inventory - Shift shows what is inside, Alt + Shift every slot, Ctrl holds the window; change the keys in Options > Controls > Key Binds",
        "+ Extras > Wavy Capes: the preview shows the real cloth from the side and from behind, and the page tells you when you wear no cape",
        "+ Look > Backgrounds: Frost Night - a dark winter night with icicles, a cold light, twinkling stars and fine snow",
        "! Wavy Capes work in every version now (before only 1.21.11), move the same with few and many FPS, and the inventory no longer shakes your cape",
        "+ Works with every launcher: when a mod or the launcher opens its own menu with Right Shift (OneClient, NoRisk, Feather, Lunar ...), our menu key becomes O by itself and the chat tells you",
        "! TXT: in the crystal preview everything moves in a circle, the three crystals on obsidian turn together",
        "+ Extras > Invsee Counter: the numbers stand right on top of the invsee window now, exactly as wide as it, like \"Crystal: 12x\" - and the page shows a real invsee inventory",
        "! Extras > Games: auction and giveaway are clean again - right on the page, with a small card on the screen and an own design for each",
                "! TXT: the preinstalled crystals and many other preinstalled textures (swords, totems, anchors ...) showed wrong pictures - all of them are right again",
                "+ 1.8 hit: right click blocks with the sword like before 1.9 and you see your hits while you block, eat or draw a bow (only the look)",
                "+ Extras > Cleaner Hit > 1.8 hit: every item hits like in Minecraft 1.8, it does not sink after a hit and is up at once when you change it",
                "! 1.21.4 and 1.21.8: Motion Blur and Saturation work, Minecraft could not load them there and could even switch off your texture packs",
                "! TXT works in every version: 1.21.4 and 1.21.8 did not load the chosen textures at all, in 26.2 and 26.3 shields stayed normal",
                "! TXT: when you change the Minecraft version or update the mod, your textures are made again for that version by themselves",
                "! 26.2 and 26.3: Freelook works, and Simply No Shading works for blocks too",
                "! 1.21.4 and 1.21.8: No block break particles also hides the particles while you mine, and Shield Fixes works there now",
                "+ TXT: the crystal preview always shows three crystals on obsidian side by side",
                "+ Premium: with the role Premium on our Discord (and a linked account) you can make every animated name, wear all overlays and use 30 extra colours for crystals, totems, swords, armor and more in TXT - others with the mod see your name and your overlay",
                "! TXT: the textures with the badge LINKED or PREMIUM are mixed in between all others now, always in the same order",
                "! Extras > Games is like before again: auction, giveaway (a word in the chat) and the chat minigames in their own window",
                "+ Emotes: you see the emotes of everybody with the mod near you, with the emoji above the head - and they see yours (for that the online counter must be on, Settings > Protection)",
                "! Mod icons: players whose version does not send an icon have the normal star without the hat now",
                "+ Extras > Creator Code: type in the code of a creator and get their icon (Kai, DX) - change it again under Extras > Icon",
                "+ Your own creator code: linked players can apply, the button opens the ticket channel on our Discord (Creator Application)",
            "+ Creator Code XLetxzX: the pink flower, this code stays for ever",
            "+ Creator codes work for two weeks, then the icon goes away - the page shows how many days are left",
            "+ Mod icons: everybody with the mod sees the icon each player picked - next to the name, in the tab list and in the chat",
                "+ Role \"Linked\": your crystal, anchor, glowstone, obsidian, totem, pearl, gapple, XP bottle and netherite sword in 5 extra colours (TXT, badge LINKED) - everybody sees them, linked players can use them",
                "! Member name: the grey and black gradient moves slowly now, without a wave - everybody sees the page, linked players can use it",
                "! 26.2 and 26.3: TXT and some Extras pages stayed empty on the title screen",
                "! TXT: after an update the textures of the mod were sometimes missing until the next start",
                "! Extras > Link: new look - your head, Discord, three clear steps and a Copy button",
                "! Extras > Games: auction and giveaway are right on the page now, no extra window - each with its own design (colour, see-through, corners, size)",
                "! Giveaway: whoever pays you 1 dollar with /pay is in, no word in the chat any more",
                "+ Auction and giveaway: a small card on the screen, move and resize it with the chat open",
                "- Removed the chat minigames",
                "+ Extras > Names > Animated Names: everybody with the role \"Linked\" gets the Member gradient, a clean name from grey to black - others with the mod see it too",
                "+ Extras > Link: link your Minecraft account with our Discord - write !link there, the bot sends you a code, put it in and you get the role \"Linked\"",
                "! Extras > Performance: everything for more FPS is an own big card of the Extras now, not in the Settings any more",
                "+ Extras > Items > Item Scale: every item bigger or smaller - on the ground, in the hotbar and in the inventory, each item on its own",
                "- Search: a found option of the Extras opens its page again, not the cards",
                "+ Look > Backgrounds: Clean Grey White - bright, calm silk in grey and white",
                "+ Smooth Lighting is always on with this mod - if it is off, the mod switches it on by itself",
            "+ Playtime: everybody is in the list now, not only the first 10 - scroll with the mouse wheel, your own place is always shown; whoever had the online counter on before is asked once",
            "! Home: only the word \"Playtime\" is shown now - move the mouse on it and the list opens, the times count up from 0; it works right after the start of Minecraft, also before the server has answered",
                "+ Extras > Cosmetics > Capes: 8 new painted capes that move (Snowstorm, Obsidian, Beach, Cherry Blossom Bird, Aether, End and Nether Cloak, Heavenly)",
                "+ Extras > Cosmetics > Hats: 12 new hats (Neon Horns, Silly Wire Bird, Sun Ring, Lotus and Sunflower Wreath, six knitted beanies)",
                "+ Extras > Cosmetics > Aura: Petal Swirl - two ribbons of petals wind around you, a ring of petals turns at your head",
                "+ Extras > Cosmetics > Back: Bamboo Staff",
                "+ Extras > Cleaner Hit > Bedrock hit: one switch and every item swings like in Minecraft Bedrock Edition",
                "+ Home: Playtime list below \"modules\" - who plays the most with the mod (only while the online counter is on, counts from this update on)",
                "! Protection: the texts say that your name and playtime are in the Playtime list; whoever had the counter on before is only shown after a click on \"Show me in this list\"",
                "+ Settings > Reset back: brings back everything you had before \"Reset all\", exactly like it was",
                "+ Settings > Reset all: puts the whole mod back to the start (settings, HUD, keys, textures, waypoints, presets) - asks first and keeps a backup",
                "* Emotes: the page has a clean see-through background now - you see your game softly blurred behind it",
                "! Emotes: cards at the edge of the list show your skin too, and no text lies over another one in a small window",
                "- Owner: the title \"Playing right now\" above the list is gone",
                "+ Extras > Cosmetics: 29 new shoulder buddies (Mini Me with your own skin, wyverns, Capybara, Black Hole, Snow Owl, Little Death ...), all of them move",
                "+ Extras > Cosmetics > Shoulders: a soft clean glow around every buddy (switch: Glow)",
                "+ Extras > Skys: \"Current sky\" always says which sky is really there - Custom Sky, your pack, the pack of the server, the End or the normal one",
                "! Extras > Skys: after an error the sky comes back by itself, sky packs of another format are named",
                "+ Extras > Cosmetics: wings are really alive - every kind has its own beat that runs to the tips, faster in the air, folded when you sneak",
                "+ Extras > Cosmetics: shine on blades, shields, crystals and crowns, pulsing neon and fire, swords swing a little on your back",
                "! Extras > Cosmetics: drawing them takes much less work now (more FPS)",
                "+ Extras > Cosmetics: 72 new wings (dragons, angels, birds, butterflies, fairies, crystals, neon, fire, steampunk ...)",
                "+ Extras > Cosmetics: new shields, swords, a hammer, hats, crystal crowns, glasses, bandanas and 23 shoulder buddies (Mini UFO, Easter Egg, Kitten, Puppy, Duck, Little Fox, Baby Elephant ...)",
                "! Extras > Cosmetics: new look - big cards with your own figure wearing it, search, New, Favourites (star) and small sliders on the chosen card for size, height and look",
                "+ Emotes: 12 new dances (Party queen, Rock star, Side slide, Arm pump, Banana dance ...)",
                "- Extras > Simply No Shading: \"No corner shadows\" is gone - the mod never changes Smooth Lighting now (is it off? Turn it on in Minecraft's video settings)",
                "- Settings > Performance: Smooth Lighting is never switched off any more - the switch is gone and Low leaves it alone, too",
                "- Owner: the green number in the list \"Playing right now\" is gone",
                "* Owner: the list \"Playing right now\" has a nicer background - violet to night blue with a soft glow",
                "* Owner: the list \"Playing right now\" is calm and clean now",
                "+ Open the chat: every module on your screen can be made bigger and smaller - mouse wheel over it or pull its corner",
                "+ Open the chat: the scoreboard and the totems above the hotbar can be moved there, too",
                "* The mod is only half as big: a custom sky is loaded from the internet when you choose it the first time",
                "+ Extras > Tweaks > Invisibility: you see yourself invisible, like with the effect - all others see you as always",
                "* Extras > Glow outline: the line is shown again, also together with Polydium",
                "+ Extras > Armor HUD > Only this warning: no ugly breaking sounds of other armor mods any more, only our warning",
                "* The star with the Christmas hat is the mod icon for everybody now - Extras > Icon changes it back",
                "* Owner: the list \"Playing right now\" is bigger, cleaner and has more colour",
                "+ Extras > Custom Sky: 5 new skies - Vaporwave, Blue Hour, Heaven, Sakura Galaxy and Aurora Ocean",
                "! Extras > Custom Sky: all skies are painted new and much sharper - the clouds have clear edges, nothing is blurry any more",
                "+ Extras > Skys: sky packs work by themselves now, this mod draws them - you need no Skyboxify any more (all Minecraft versions)",
                "+ Extras > Custom Sky is there for everybody now: 20 skies for day and night, in every Minecraft version - no pack needed",
                "! Spotify HUD: the cover sits exactly on the screen pixels and is sharper, most of all when the HUD is big",
                "+ Spotify HUD: shows the real cover of the song you are listening to",
                "+ Extras > Hand > Custom Swingspeed: your hand swings slower or faster (0.10 - 3.00), and your own FOV up to 160 - only the look, your hits stay the same",
                "+ Spotify HUD: cover and progress bar on / off, background opacity, size and position right on the page",
                "* Custom Sky: 20 new, cleaner skies with real clouds - they are there at once, nothing has to load",
                "* Custom Sky: the page is only the switch and the skies, no settings any more; no moon by day; it always goes before sky packs",
                "+ Skyboxify is built into the Owner version (Minecraft 1.21.11): sky packs work without installing it",
                "* Discord status: next to \"Minecraft\" there is always the version you are really playing",
                "+ Extras > Custom Sky (Owner version, Minecraft 1.21.11): 10 clean skies for day and night with own clouds, stars, a round sun and moon - no pack needed",
                "! \"Customize this menu\" on the start page: Extras cards (left / right or up / down), Title screen, Full screen and Old GUI are all there now, at the top - no longer in the Settings and not on the cards",
                "+ Extras: the cards can also run from top to bottom - button \"Left / right\" at the top right of the cards; the arrow keys up and down work too",
                "+ Emotes for everybody: K opens the emote wheel (Extras > Emotes = all emotes) - change the key in Minecraft under Controls > Key Binds or in Settings > Keybinds",
                "! Animated name of the mod owner: everybody with the mod sees it in the chat now too",
                "! More FPS: the FPS limit is unlimited for everybody at every start now, also without a level (Low / Middle / Hard) - Settings > Performance \"Unlimited FPS\" switches it off",
                "! Animated Names: \"Wave\" is one soft, clean wave now - it runs over the name from one side, then comes back from the other side; the letters glide in quarter pixels instead of jumping",
                "! Owner version: the FPS limit always stays at 120 - the FPS levels and \"Unlimited FPS\" do not change it there",
                "! More FPS: \"Unlimited FPS\" (Settings > Performance) also works when the launcher sets the limit back to 120 at every start",
                "! More FPS while the Extras are open: the resource packs are not asked in every frame any more",
                "! Extras: the cards are in one row in the middle again - go left and right with the mouse wheel, the arrows, the arrow keys or by pulling",
                "! Extras: 12 cards on the start page, in each one are the 4 or 5 extras that belong together",
                "! Extras: cleaner start page - only big names without boxes, and the extras below each name really belong together",
                "! Online counter: if there is no internet for a moment at the start, the first report is sent again after 15 seconds",
                "! Extras: only the big titles at first - click a title and its extras open below it, click it again to close it",
                "+ Extras: big titles with 4 cards each, the best ones for the start at the top - scroll down for more",
                "+ HUD Modules: every module is a card with a live preview; click it for a big preview, an explanation, all settings and a small screen to pull it to its place",
                "+ Extras: every page explains in simple words what it does (below the cards and at the top of the page)",
                "+ Settings > Keybinds: all keys of the mod on one page with an explanation - click a key and press the new one (menu, emotes, zoom, freelook, pop counter); shows when a key is used twice",
                "! OneClient: the menu opens for everybody now - OneConfig uses Right Shift too and removed our key, so the menu key is O there (you can change it in Settings > Keybinds)",
                "! Anubis Client and Meteor: their menus use Right Shift too, so our menu key is O there as well",
                "! Very short clicks (touchpad, low FPS) are never missed in the menu any more",
                "! Emotes: walking or jumping for half a second stops the emote",
                "! Tutorial: 8 short steps instead of 15, in simpler words",
                "+ The icons at the top right say what they are for when the mouse is on them",
                "! Protection: the text about the online counter is right again (it reports every 3 minutes)",
                "! Animated Names: \"Rainbow\" runs slowly and calmly now (colours about 2.5 x slower, letters go up and down half as fast)",
                "! Animated Names: \"Rainbow\" is a clean rainbow now (clear colours, the whole rainbow over the name, runs smoothly); colour sets blend evenly without bands",
                "! Animated Names: \"Wave\" runs from both ends of the name into the middle, all the time - colours and letters - and is drawn 40 times a second for a smoother look",
                "! Tutorial: the step \"Your mod icon\" is gone (the tip already explains it)",
                "! Fix: your skin in the previews of all Extras pages really shows no armour now, whatever you wear (only the TXT glint preview keeps it)",
                "! Online counter: joining or leaving a world and closing the game send nothing extra any more - you show up as online / offline with the next 3-minute report",
                "+ Title screen: new background button bottom left (next to the colour button) - Dark, your head with floating squares, or one of your own pictures (+ Add, Open folder); pictures are darkened so the buttons stay easy to read",
                "! \"Test in world\" is only on pages with an effect now and plays it: Armor warning, Pop Chams (ghost, in F5), Pop Counter (-1 above your head, in F5), Hit Color (you flash in your hit colour, in F5), Cleaner Hit (your item swings)",
                "+ Extras: every page has a \"Test in world\" button - the menu closes for 4 seconds, you see the effect in the world, then the same page opens again",
                "! Animated Names: the letters of the style \"Wave\" go up and down half as fast",
                "! Needs Fabric Loader 0.20.1 or newer now (it brings MixinExtras itself, so the mod has no copy of it and scanners show no \"obfuscated\" hint)",
                "+ Animated Names: new colour set \"Rainbow\"; the style \"Rainbow\" runs like the Lyrics \"Rainbow Wave\" and its letters go up and down like \"Wave\"",
                "+ Emotes: K opens an emote WHEEL (9 places, see-through, a + in the middle opens all emotes; click = play, empty place = choose one, right click = empty it) - no emojis in the emote menus any more",
                "+ Emotes: the wardrobe is wider and cleaner - bigger cards with your skin, search in the top bar, \"Put on the wheel\" with a small wheel to pick the place",
                "! Emotes last longer and look calmer (1.5 x, at least 2.6 s)",
                "+ Wavy Capes: now real cloth physics like the Modrinth mod \"Wavey Capes\" (own code) - the cape stays behind when you walk, jump, fall or turn and swings after you; sliders: cloth movement, breeze",
                "+ Emotes: new look like a wardrobe - every card shows YOUR skin doing the emote, your skin plays the chosen one big on the right (Play, Favourite, Change), double click plays it; the editor shows your skin live",
                "+ Extras: new page \"Emotes\" (Owner) opens the emote menu; 6 more emotes (Sad, Shocked, Dab, Point and laugh, Cheer, Kneel)",
                "+ Freelook: change the key right on the Freelook page",
                "+ TXT: new block \"Ancient Debris\" in the Blocks group",
                "+ Emotes: the + in the middle of the wheel shows all 9 places - click a place, then the emote for it",
                "+ Emotes: the wheel is a ring of 9 segments - your skin does the emote inside each one, the names stand outside, + in the middle",
                "+ Emotes: everyone with the mod near you (48 blocks) sees your emote (the owner's emotes)",
                "! Emotes last much longer (3 x): every emote plays at least 5 s (also your own ones), moving only stops it after that",
                "! Online counter: the mod talks to the server only every 3 minutes now (report, owner list, mod icons) - you stay \"online\" for 10 minutes after the last report",
                "! Online counter: the mod reports every 30 s instead of every 5 s and checks for mod users every 30 s (stays inside Cloudflare's free 100,000 requests a day)",
                "! Menu: your skin in every preview is shown without armour (only the TXT glint preview keeps it)",
                "+ Extras: 15 more pages show your skin in the preview (with the item of the page in your hand) and a small card of the effect - Scoreboard, Names, Glow Items, Effects, Fancy Loot, Drop Tweaks, Glow outline, Invsee, Icon, Games, Chat Heads, Cleaner Hit, Freelook, Wavy Capes, Animated Names",
                "+ New Extra \"Wavy Capes\": capes wave like cloth (16 strips, own code) - stronger while you move, the bottom curls back when you run; strength, speed, also other players",
                "+ New Extra \"Freelook\": hold Left Alt (change it in Key Binds) and look around while your player keeps looking ahead - camera behind you, press-or-hold, invert, mouse speed",
                "+ Emotes (Owner): K opens the emote menu (changeable in Key Binds) - 51 own emotes (gestures, emoji faces, dances, funny ones), favourites, search, an emoji above your head, and your own emotes frame by frame",
                "+ Emojis: 9 new faces (laugh, cry, angry, love, thumbs up / down, wow, sleep, think)",
                "+ Performance: when your level switches VSync off, it stays off at every game start (VSync holds the FPS at 60)",
                "+ Fix: items in the hotbar and inventory no longer show the picture of a random other item",
                "+ Fix: the item search of Glow outline (\"Glowing in the world\") and Cleaner Hit works again",
                "! Works with older Fabric Loaders again (0.15.0 or newer) - still no MixinExtras copy inside, so scanners still show no \"obfuscated\" hint",
                "+ Animated Names: only the owner can make one - everyone with the mod sees the owner's animated name (above the head and in the tab list)",
                "+ Names: \"No box behind your name\" works on 26.2 and 26.3 too",
                "+ Animated Names: with the style \"Wave\" the letters go up and down exactly like the Lyrics \"Wave\" effect",
                "+ Online counter: the server reads far less data (stays inside the free limit)",
                "+ Glow outline: placed respawn anchors, end crystals and every block you pick glow softly in the world (size, strength, pulse; never through walls)",
                "+ Settings: \"Old GUI\" switches the start page back to the old look (the new look stays the default)",
                "! TXT: preinstalled textures are sorted A - Z between your own packs, with a new animated gold PREINSTALLED badge",
                "! TXT: your packs and the preinstalled textures are now mixed up instead of A - Z",
                "+ Start page: gold \"Customize this menu\" button in the middle of the bottom (opens Colours & background)",
                "! Version and the Christmas countdown are on the Settings page now",
                "! Settings: the \"Colours & background\" tab is gone, it opens with \"Customize this menu\" on the start page",
                "! TXT: the mixed list keeps the same order, nothing moves any more",
                "! \"Customize this menu\" is longer and sits right next to the Discord button; it shows only the colours + background",
                "! Discord button: smaller icon, dark blue",
                "! Discord button: own Discord emoji as icon, colour like before",
                "+ \"Customize this menu\": wide text and a gold sparkles emoji that pulses",
                "+ Extras > Names: Animated name - your name in moving colours above your head (F5) and in the tab list (5 styles, colour sets, own colours, speed, bold)",
                "+ New Extra \"Animated Names\": wave through up to 6 own colours, 12 colour sets, 6 styles, direction, speed, wave length, bold, italic",
                "! Animated Names use almost no FPS (made only 25 times a second, the same text is reused in between)",
                "+ Animated Names: the letters go up and down in a wave (0 - 4 pixels)",
                "! Animated Names work on every version of the mod (1.21.4, 1.21.8, 1.21.11, 26.2, 26.3)",
                "+ Animated Names: \"Colour style\" and \"Letters up and down\" can each be switched on and off",
                "+ TXT Preinstalled: 7 new totems, named after their eye colour",
                "! New players start with the standard settings again (everything off except the basics)",
                "! Preinstalled textures are now normal PNG files in the mod, so mod scanners can look inside",
                "! Cleaner Hit: new swing (flat side to you, tip up to the middle), item list with search, Select All, Select None and Show Selected",
                "+ Cleaner Hit: all items or only the items you pick (hotbar, picked list and search like Drop Tweaks)",
                "! Fix: crash \"Can't render an outline for this rendertype\" when a glowing player held a see-through item or shield",
                "+ New Extra: Cleaner Hit - the hit swing of Bedrock Edition in first person, with a strength slider",
                "! Drop Tweaks: the red lock is smaller now",
                "! Less work in the background: the mod icons of other players are checked every 15 s instead of every 5 s",
                "+ Drop Tweaks: a small red lock on items that cannot be dropped, in the inventory and / or the hotbar (both can be switched on and off)",
                "! New start settings for everyone: all settings are set once like the mod owner's (Protection, language, menu key, own packs and pictures stay yours)",
                "! TXT Preinstalled: the old sets are gone, now 1950 new sets (also crystal, obsidian, anchor, glowstone, diamond + netherite armour, horse and nautilus armour)",
                "! TXT: preinstalled textures are in the same list as all others, with a small yellow PREINSTALLED badge, names in English when the language is English",
                "+ TXT > Armor: change every diamond and netherite piece on its own (helmet, chestplate, leggings, boots)",
                "! The mod file is much smaller (preinstalled textures packed without losing any pixel)",
                "+ TXT: 572 preinstalled textures (totem, pearl, swords, axes, spears, mace, bow, crossbow, armour, elytra, shield, gapple, TNT, cobweb and more) in many colours, also animated - pick a style, they are under \"Preinstalled\"",
                "+ Extras > Chat Heads: switch the mod icon in the chat off, and show your own Minecraft head in front of your chat lines",
                "+ Extras > Games > Auction: auction the item in your hand on any server - players pay you with /pay, the mod reads the chat (any colours and letters), shows earnings, timer, highest bid, all payments, Anti-Snipe and Stacking, with TPA and Copy for the leader",
                "! Icon next to names is 8.5 x 8.5 (both stars)",
                "! Icon next to names uses the same sharp picture as the menu icon (8 x 8)",
                "! Owner: the player count shows everyone who ever played with the mod (all time) instead of the last 30 days",
                "! Icon next to names: back to the smooth star pictures, now bigger (8 x 8) and sharp",
                "! Icon next to names: both stars are real 8 x 8 pixel pictures now, like the old head",
                "! Icon next to names is exactly 8 x 8 now (for everyone with the mod)",
                "! Star next to names (name tag, tab list, chat) is a bit smaller and sits exactly on the letters",
                "! Sword stays in its normal place in first person while right click is held (no more old block pose)",
                "! New star icon everywhere: mod icon, menu, title screen, window, chat and tab list (also the Owner icon)",
                "! Title screen: Singleplayer and Multiplayer are right there under each other now, without the Play button",
                "+ Extras > Zoom: own page - zoom amount, time and movement for in and out, mouse wheel, slower mouse, less bobbing, cinematic camera, spyglass picture and sound, second zoom with its own key",
                "+ Extras > Features > Zoom: \"Zoom duration\" - choose how slowly it zooms in and out (at once up to 3 seconds), smooth in every frame",
                "! The old name of the mod is gone everywhere now, also inside: only XLetxzX Visual´s - all your settings are kept",
                "! Updates: after an update only the new XLetxzX-Visuals file is left in your mods folder - old files of the mod are deleted by themselves, and the newest one is always loaded",
                "! Opacity Editor: you always see players and their armour behind a see-through shield or item - before, a part of the body was missing there",
                "+ Extras > Invsee Counter: pick any items - after /invsee it is written big on the left of the window how many of them the player has (also in shulker boxes), with size, place, colours, names and pictures",
                "! Glow Hands: the item search works",
                "! Much more FPS with the HUD on: modules, scoreboard and second chat are worked out 20 times a second (at once when you press a key) instead of in every frame, the shine of enchanted items in the hotbar too - Settings > Performance > \"HUD updates\"",
                "+ Extras > Glow Hands: pick items - only the picked ones glow or every item, and each picked item can have its own colour, rainbow, line width and glow",
                "! Drop Tweaks: in an open inventory you can drop everything now, also out of the hotbar - only the drop key while playing is locked (\"Also in an open inventory\" locks that too)",
                "+ Extras > Effects: own sounds for Mace and Totem Pop (over 100 sounds, volume, pitch, play button), lowest fall height, only players, distance - Kill, Mace and Totem Pop have everything on one page now",
                "+ Extras > Pop Counter: own colours and from how many pops they start, 4 ways to write the number, height, the totem above the hotbar can be moved and sized",
                "+ Extras > Crosshair: other colour when you aim at someone, outline colour, dot size, rainbow speed, also in F5",
                "+ Extras > Item Highlighter: box or frame, frame width and colour, rainbow, pulse",
                "+ Extras: new options for Item Physics (size, direction, blocks), Motion Blur and Saturation (when), Hit Color (rainbow), Pop Chams, Aura, Durability Guard, Disconnect Cooldown, Shield Fixes, Glow Hands (the shield too) and Drop Tweaks (hotbar or whole inventory)",
                "! Extras: cleaner pages - the same head, groups and closed colour rows everywhere",
                "! Updates: like before again - Download, then Close Minecraft, and the new version is put into your mods folder by itself",
                "+ The mod now also runs on Minecraft 26.3",
                "! Minecraft 26.2: small handheld items, the particle limit and the shield colours work there now, too",
                "! TXT: animated textures you picked move again (in your hand, inventory, blocks ...), also with the performance level Low or \"Freeze animated textures\" - only the other textures stand still",
                "! Glow Hands: the shield has no glowing line any more",
                "! Drop Tweaks: picked items are locked only in your hotbar now - from the rest of the inventory and by clicking outside of it you can drop them",
                "! Item Physics: dropped items now really lie flat on the ground (no more tilted or floating items), blocks stand on their bottom - also for Fancy Loot \"Lying flat\" and \"Flat tiles\"",
                "! Glow Hands takes much less FPS: the line is only worked out in small boxes around your items, not over the whole screen any more",
                "! More FPS on servers with own name tags (like CentralPvP): the mod icon and the pop counter look for the name only once per tick",
                "! Updates: the mod does not put anything into your mods folder by itself any more - Download saves the new version in the folder \"XLetxzX Downloads\", you put it into the mods folder yourself (also for mods loaded from a link)",
                "! More FPS: the items of the Inventory, Armor and counter HUD are not worked out again in every frame",
                "! Glow Hands: fixed - the whole item was one colour instead of only the edge",
                "! Glow Hands: thicker line with a brighter glow, only at the edge - the item itself is never coloured",
                "+ Extras > Glow Hands: a glowing line around the items and blocks in your hands in first person - line width, glow, colour on the item, rainbow, own colour for the other hand",
                "+ Title screen: your own skin beside the buttons - it waves, walks, cheers and looks at the mouse (click it and it waves); left, right or off with the small button at the bottom left",
                "- Drop Tweaks: no message any more when an item cannot be dropped",
                "+ Extras > Drop Tweaks: pick any item of the game (your hotbar, or search all of them) and it cannot be dropped any more - not with the drop key, not in an inventory, not by clicking outside of it",
                "+ Settings > Performance: Low, Middle and Hard with one click - Low is for weak PCs (most FPS, no clutter), Middle looks good and is fast, Hard is the best look for strong PCs; a higher level brings everything back",
                "+ Extras: Saturation, Brightness and Opacity on every page that draws colours (HUD, Armor HUD, Waypoints, Spotify + Lyrics, Scoreboard, Pop Counter, Pop Chams, Shield Status, Hit Color, Crosshair, Item Highlighter, Block Highlight, Cosmetics, Aura, Item drops, Second Chat, Clean F3)",
                "! The mod takes less FPS: round boxes, HUD, scoreboard and saving in the background do much less work; all corners in the menu are smooth now",
                "- Extras: the Performance page is gone there - it is the same one as in Settings > Performance",
                "- Extras: the row with the groups above the cards is gone",
                "+ New look for the first start: the game softly blurred behind dark blue glass with twinkling stars and a shooting star now and then, in full screen; everyone else: Settings > Colours & background > \"Use the start background\"",
                "! Extras: the list on the left is gone - all extras are cards in the middle now: go left and right with the arrows, the mouse wheel, the arrow keys or by pulling, click one to open it; the groups above jump there; an open page uses the whole width, with the way back and to the next one at the top; the search at the top right finds every option",
                "! Extras list: much cleaner - all names in one size, a small dot (bright = on) instead of on / off, calm numbers, the search field fits the rest of the menu",
                "+ Chat: the mod icon is in front of every message of a player who uses the mod (also in Second Chat windows); same switch as the icons next to names",
                "! Tab list: the mod icon is a little further left",
                "! Empty hands: a hand with nothing in it looks like normal Minecraft now, for you and all other players - View Model and Still hands only change hands that hold an item",
                "! HUD: \"FPS:\" is in front of the number again; the text colour (and rainbow) is only for the word now - FPS, CPS, TPS, Ping ... - the numbers stay white",
                "! Yellow !: only at things that are really new, not at ones that were there before; a loaded preset does not bring old marks back, new players start without marks",
                "! TXT: the vanilla potion has its liquid again",
                "+ Yellow ! at everything that is new: at the tab, at the page in the Extras list and right at the new option on the page - it goes away once you opened it or had the mouse on it",
                "+ Extras: \"Hide in first person\" at the top of the pages - nothing of that extra is seen while you look through your own eyes, in F5 it is there (Aura, HUD modules, Armor HUD, Waypoints, Spotify + Lyrics, Scoreboard, Pop Counter, Pop Chams, Hit Color, Block Highlight, Item drops, Item Physics, Motion Blur, Saturation, Cosmetics, Effects, Kill Animation, Second Chat)",
                "! Mod icon: on servers with their own name tags it is right next to the name now - before it was too big and far above it while sprinting, with speed or zoom; the pop counter stays on the name too",
                "! Extras: \"... modules on\" is gone, the search and the list moved up",
                "! Title screen: the title is much shorter now, the letters are closer together",
                "+ Title screen: XLetxzX and Visual´s have their own colour - small button at the bottom left, pick the word (or both), then a colour, any colour on the bar, or rainbow",
                "! Emojis and symbols in much better quality: made for exactly the size of your screen, sharp and smooth, a little bigger; the icons at the top right, arrows, checks and crosses are not pixelated any more",
                "! The small pixel shield in front of Shield Fixes is gone",
                "! No file paths any more (ext:C:/Users/...): TXT, texture packs, skys, search and messages only show the name of the pack; shared preset codes do not contain them either",
                "! Title screen cleaner: the \"XLetxzX Menu\" button is gone, your head is left of Play again and opens the menu; Play has one even colour while Singleplayer / Multiplayer are open",
                "+ Own emojis in the whole mod instead of only Minecraft items: more than 100 new ones (flame, crown, skull, ghost, rocket, palette, creeper ...) - in Extras, HUD modules, settings, cosmetics, auras, the search and on the start page",
                "! TXT: \"Vanilla\" shows the real Minecraft textures now, not the ones of your active packs - for every item, block and screen texture",
                "! Title screen: the XLetxzX title screen is on for everyone now, also when another mod or an old setting showed the normal Minecraft one (Settings > Title screen switches it)",
                "! Coming from an old build without ever changing the background: you get the see-through background and the light blue buttons now too (Look > Backgrounds brings the old one back)",
                "! Start page: the head is small now, left of the name and as high as the letters - the big box with the head is gone",
                "! The new clean menu is the same for everyone now, on all 4 Minecraft versions: full screen, no lines around it, no counter in the middle - your own background, colours and settings stay",
                "+ Search right under the icons at the top right: finds everything - every Extras page and option, textures, texture packs and settings; the results use the whole page",
                "+ Search: a click opens the right page, scrolls to the option and lights it up; Enter opens the best result, Esc goes back",
                "+ Every scroll bar in the mod can be pulled up and down with the mouse now; lists that had none have one too",
                "+ Effects: saturation, brightness, opacity, glow, thickness, height and rings can be changed - for Kill, Mace and Totem Pop, each on its own",
                "+ Effects: every effect can use your colours or rainbow now, also Totem, Flames, Hearts ... - Mace and Totem Pop have a second colour too",
                "! Effects: Shockwave is now thin glowing rings inside each other; all effects are drawn with smooth lines and soft light",
                "! Effects: page much cleaner - preview right at the top, the effects in one list that opens, only the settings the effect really uses",
                "! Title screen: the version is right above Play now, the number of active players is gone there",
                "! The Discord button is at the bottom left now",
                "! TXT: pick a texture and \"Apply\" comes at the bottom right, next to Close",
                "! TXT: the number of packs and \"Reset all\" are at the top now, next to All / Yours - the list on the left has more room",
                "! Title screen: the title is much wider, bigger and further up; the background is plain black without the white light",
                "! Title screen: plain black and white background - white at the top, smoothly into black, no head in it any more",
                "! Title screen much cleaner: the head above the title is gone, calm black background without squares, buttons without lines (the line comes under the mouse)",
                "+ Settings > Colours & background: your own colour for buttons, panels, lines, text, the name and the background (top and bottom) - used in the whole menu, also in EXTRAS and TXT",
                "+ Settings > Colours & background: see-through, blur behind the menu, shade, effects (squares, snow, stars, rain), how solid panels and buttons are, outlines, round corners and slide distance",
                "- Settings: the themes are out there again (they are still on the Look page)",
                "! The text colour works again in the whole menu",
                "! The tutorial starts by itself again the first time you open the menu (Settings > Tuto switches it off)",
                "! Settings: \"Data protection\" is now called \"Protection\"",
                "+ Everything slides a little under the mouse: buttons, icons, lists and switches in the whole menu",
                "! New players: no module is switched on at the first start, 3D mode is on and the menu is see-through (your own settings are not changed)",
                "- The head, name and online count at the top left are gone on every page - only \"N modules\" is there",
                "+ Top left: \"N modules\" - click it to see everything that is switched on; a click on a row opens its page",
                "+ Settings: \"Themes & background\" next to Performance - themes, font, colours, backgrounds, own pictures and window right there",
                "+ The name on the start page: the pink/purple colour is now in every version, and the letters slide up under the mouse",
                "! Full screen: normal size again, it just uses the whole screen (the bar in Settings can still make it smaller)",
                "+ Big update message: when a new version is out, it is shown on the title screen right after the start - with what is new, Download & install and Later",
                "! Title screen in clean black and white: big head, XLetxzX Menu button, background made from the head of the mod",
                "+ Settings: \"Title screen\" - XLetxzX (default) or the normal one from Minecraft",
                "- First start: no icon / data protection question and no tutorial by itself any more; the online counter stays off until you switch it on (Settings > Data protection)",
                "! Home page new and much cleaner: your big head in the middle with how many are active (owner), see-through bars and buttons, one tidy list on the right, no outline; the game HUD is hidden while the page is open",
                "! Title screen cleaner: soft blurred background, sharp title and text, even spacing, smooth round buttons, Discord and colour button in the same look",
                "+ Full screen: everything in the menu is smaller and fits better - the size can be set in Settings (bar next to the title, double click = best size by itself); also when the game is in full screen (F11)",
                "! More FPS: lyrics and the Potion Effects HUD cost less (same look)",
                "! Fullbright > Bright menus works again (it was switched off by an error when the game started)",
                "+ Lyrics: the \"No lyrics found\" message can be turned off (Extras > Spotify HUD + Lyrics)",
                "! Lyrics: a line no longer follows you when you look away - it stays at its place like before, only the next line gets a new place",
                "! The mod has a new name: XLetxzX Visual´s - menu, title screen, key binds, Discord, resource pack and file name; all your settings are kept",
                "! Chat command: /XLetxzXVisuals opens the menu now",
                "! Lyrics: can be seen through walls again, they always stay at their place (no longer move in front of blocks)",
                "+ Not Enough Animations: Still hands while walking - your arms no longer swing when you walk (can be turned off)",
                "! Not Enough Animations: pose Normal no longer changes how a loaded crossbow is held",
                "! Lyrics: no longer disappear near the ground, in rooms or behind blocks (the line moves in front of the block) or when you turn around",
                "! Lyrics: many more songs are found (remasters, features, several artists, YouTube titles, songs without exact times); Spotify goes before other players",
                "+ Custom crosshair: every pixel can have its own color - pick a color, paint, pick the next one; eraser and paint everything",
                "! Icon next to the name is a bit bigger: 8.5x8.5 instead of 8x8 (name tag and tab list)",
                "! Lyrics: Spotify reader can no longer get stuck, restarts itself and closes with Minecraft; failed downloads retry; status line in the Lyrics tab",
                "! TxT Glass preview: every side of the cube shows the glass (not the pane edge)",
                "+ TxT Blocks: Half Snow (snow layers, own texture), Snow and Glass",
                "+ TxT Totems & Items: Enchanted Gapple can now get its own texture",
                "! Not Enough Animations: pose Normal now holds the item up in front at shoulder height",
                "! New owner icon next to XLetxzX's name (purple head)",
                "! TXT: picked textures are used when you leave the menu too - no need to click Apply; the button is now just \"Apply\"",
                "+ Settings: \"Full screen\" - the menu fills the whole screen (off = window in the middle as before)",
                "+ Extras > Clean F3: the debug screen tidy in groups - cards / lines / no background, your colours for names, values, text and background, rainbow, colour bar, size, compact, only left side, live preview",
                "! Not Enough Animations: item search works again (typing did nothing before)",
                "+ Not Enough Animations: \"All items\" - one pose for every item at once (items set to Normal stay normal)",
                "! Not Enough Animations: held items follow where the player looks (up / down and left / right), keep the sneak bend and move a little while walking",
                "+ Extras list: new pages are marked with a red NEW - it goes away once you open the page",
                "+ Live previews for CPvP, Sounds, Skys, Durability Guard, Particles, Simply No Shading, Fullbright, Shield Fixes, Aura and Title Screen",
                "! Lyrics: own colours work again - the colour fields are always shown, picking a colour turns Rainbow / Rainbow wave off (the wave keeps moving)",
                "+ Not Enough Animations: live status in the tab (working / error), errors are written to the log instead of being hidden; new Falling animation (arms up)",
                "! Cleaner pages: more space above every group, previews in a clean frame with a live PREVIEW chip",
                "+ New previews: Not Enough Animations (your skin with the chosen item and pose), Item drops, Disconnect Cooldown, Second Chat, Waypoints, Armor HUD, Chat Hotkeys; Spotify preview uses your lyrics effect",
                "! Extras list sorted into groups: HUD & Info, PvP, Look & World, Player & Style, Chat & Server, Game",
                "! Top left: the pink/purple name with | v1.5 is only in the Owner version; the normal version shows the plain name",
                "+ Lyrics: everything in Effects & Animation can be changed - effect, speed, strength, gradient and glow colours, how a new line comes in (7 ways) and how the old one goes away (6 ways) with their times",
                "+ Lyrics styles: 12 one-click styles shown in their own look (Clean, Neon, Rainbow Wave, Karaoke, Sunset, Retro, Elegant, Ocean, Fire, Glitch, Bubble, Typewriter) + live preview",
                "+ Lyrics text effects: Wave, Rainbow wave, Neon glow, Gradient, Shake, Bounce, Pulse, Typewriter, Glitch, Float",
                "! Not Enough Animations: poses stay while you hit - the hit swing is added on top instead of the pose switching off",
                "! Top left: version now next to the name (XLetxzX Visual´s | v1.5), online counter alone below it without dots",
                "+ Symbols everywhere: arrows, check, cross, plus, trash and more on buttons; a check on switches that are on; messages show a check (worked), cross (did not) or ! (careful)",
                "+ Not Enough Animations: item grid at the top - pick any item or the one in your hand and choose how players hold it (Forward, Both hands, Raised up, At the chest)",
                "! Not Enough Animations: tab renamed, poses now blend in and out smoothly, follow the head, better eating, ladder and rowing poses",
                "+ Fancy Loot (new Extra): 6 styles for dropped items - Normal, 2D (turns to you), 2D spinning, Lying flat, Standing still, Flat tiles - with size and speed",
                "+ Nothing through walls (Features, on): names, pop counter, kill effects, glow items, waypoints and mod icons are hidden behind blocks",
                "! Block Highlight on players: only on the player you can really hit (normal reach), one clean line exactly on the hitbox; fill / extra layers optional",
                "! Nothing through walls: now for everything (also lyrics), only waypoints stay visible through walls",
                "! Nothing through walls is now always on (no switch, seeing through walls would be a cheat); the Glow Items option \"outline through walls\" is gone. Only waypoints can be seen through walls",
                "+ Waypoints: type coordinates (X Y Z or only X Z, ~ = where you stand) and add a waypoint there; in the editor you can also type new coordinates",
                "+ Disconnect Cooldown (new Extra): Disconnect / Save and Quit needs a second click, or waits with a countdown (1 - 10 seconds)",
                "+ Second Chat (new Extra): extra chat windows; rules (contains, starts with, from player, regex, per server) put messages there; move them with the mouse while the chat is open",
                "+ Animations (new Extra, like Not Enough Animations): eating / drinking at the mouth, climbing ladders, rowing boats, reins on horses, map in both hands, lantern / torch held forward",
                "! Glow Items and Fancy Loot are now together in one Extra: Item drops",
                "! Armor HUD warning: only shows for a short time (set how long, 0 = the whole time) and slides out",
                "! Whole menu looks cleaner: smooth switches, sliders and buttons, soft light on boxes, nicer sidebar and section titles; click a whole row to switch it",
                "! Online counter: name and counter in pink / purple",
                "+ Block Highlight on players: the same outline and fill around the player you look at, like a hitbox (also mobs, with range)",
                "! Sliders: pull them cleanly left / right, the knob glides and follows the mouse",
                "! No more + / - and < > buttons: choices (shape, mode, effect ...) and menu width / opacity are pulled with the mouse",
                "+ Pop Counter and Scoreboard colours: pick any colour you want (colour picker)",
                "! Owner golden head: clean sharp colour blocks like the normal head (not blurry / pixelated)",
                "! Owner golden head: now the real picture, exactly as big as the normal head",
                "+ Block Highlight > Misc > Animation: the outline glides smoothly to the next block, grows in and fades in (like Custom Block Highlight), with speed",
                "! FPS: HUD draws much less every frame (inventory HUD skips empty slots, armor HUD no copies per frame, lyrics outline, rounded keys, effects) - fewer stutters",
                "+ The owner (XLetxzX) has a golden head in front of the name - in name tags, tab list and server name tags; everyone else keeps the normal head",
                "! Effects: ALL effects (Spiral, Galaxy, Halo, Pillar, bursts, Lightning, Sonic Boom ...) are built in 3D now - they stay exactly at the spot and do not follow your view",
                "! Effects: Shockwave is a clean flat ring on the ground now - stays exactly where the player died, does not go up or follow where you look",
                "! Title screen: your head is left of Play now (like everywhere else)",
                "! Minecraft starts again together with Not Enough Animations (newer MixinExtras built into the mod)",
                "! Slide buttons off = no sliding anywhere (also the head icon); the start screen always stays exactly as it is",
                "+ Extras > Features > Menus: \"Slide buttons everywhere\" - every Minecraft button slides on hover (on/off)",
                "! Your head icon is on the LEFT now everywhere (inventory, creative, pause menu) - no longer on top of renamed server buttons",
                "! Creative inventory: the head icon no longer sits on the tabs, and it moves left of an open recipe book",
                "+ The mod now also runs on Minecraft 1.21.4, 1.21.8 and 26.2 (one code for all versions, updater picks the right jar)",
                "+ Waypoints: pick any colour you like (colour picker, hex, quick colours) and type a name; Move here button",
                "! Waypoints: the main switch could be off by accident - now on again, death waypoints work",
                "+ Online counter also sends the Minecraft version, so every version is counted",
                "+ 12 see-through backgrounds (Clear Dark, Light, Blue, Purple, Fade, Vignette, Glow, Smoke ...): you see the game behind the menu",
                "+ Auto size: the menu finds the best size for every screen and GUI scale by itself, nothing squeezed together (Look > Window)",
                "+ Waypoints (Extras): death waypoint when you die, add your own, rename, colour, hide, delete (per world + dimension)",
                "! No more \"Invalid path\" errors in the log at start (font licence files moved to /licenses)",
                "! Sounds: the Spear hit sound works now (spears make their own hit sounds) - all 109 sounds checked against Minecraft",
                "! Sounds: with your own totem pop sound only yours plays - not the normal one and not the Kill page pop sound too",
                "+ Extras: new Sounds page - over 100 built-in sounds to pick from",
                "+ Sounds: your own hit sound for every kind of item (sword, axe, mace, spear, trident, tools, fist ...)",
                "+ Sounds: your own sound for menu click, eating, drinking, spear lunge, bow, pearl, level up, totem and many more",
                "+ Extras: new Effects page - Kill, Mace and Totem Pop effects with effect picker, size, density, colour, speed and preview",
                "+ Effects > Mace: an effect when you smash with a mace (hit while falling)",
                "+ Effects > Totem Pop: an effect at every player who pops a totem",
                "! Kill Animation now lives in Effects > Kill (\"Sounds and more\" opens the old page)",
                "! The XLetxzX Visual´s resource pack description says \"by XLetxzX Visual´s\" now",
                "! Title screen: the title is written in capitals now - XLETXZX VISUAL´S",
                "! The mod icon in the inventory, creative inventory and pause menu is just the head now - no box, no border",
                "! Title screen: the XLetxzX Visual´s title is bold now (Roboto Bold)",
                "- Extras: the Title Screen page is gone",
                "- Look page: the Modern / Minecraft / Classic / Glass / Flat cards are gone",
                "! Preset codes are much shorter (XS2: only what you changed, packed tighter) - old codes still work",
                "! Title screen: the letters slide up under the mouse again - and this stays now",
                "! Title screen: the mod icon next to Play is just the head now - no box, no border lines",
                "! Title screen: the title letters no longer move under the mouse - the title stays still and clean",
                "! Title screen: the title is much wider (wide letter spacing) and a bit bigger",
                "! Title screen: the letters slide up again when you move the mouse over the title",
                "! Title screen: stray \"nd\" letters next to the title fixed (title font letters were too big for the font page)",
                "! Title screen: clean black / white background with a little of the Minecraft world behind it",
                "! Title screen: the title is much cleaner - crisp font, one colour, no shadow or effects",
                "- Title screen: the name can no longer be changed (always XLetxzX Visual´s), only its colour",
                "! Title screen looks clean: soft blurred background instead of black, bigger title, calmer buttons",
                "+ Title screen: small colour button bottom left - change the title text and colour the whole title",
                "- Extras > Title Screen: the colour, text and animation settings are gone (now on the title screen)",
                "! Extras was empty (the new Title Screen page made it crash) - fixed",
                "! Menu home on the title screen: your skin is shown again (drawn straight from your skin)",
                "! Title screen: black with only a faint Minecraft world behind it, no white glow; title letters slide up again under the mouse; buttons a bit bigger",
                "+ Title screen: \"Colours\" button bottom left - change the title colours right there",
                "! Title screen: clean black background with a soft white glow (Minecraft world still selectable), no animation by default",
                "! Title screen: smaller buttons, smaller title and icon; line under the title, side bars and the odd sign next to Play removed",
                "! Inventory / pause menu: smaller XLetxzX Visual´s icon",
                "+ Extras > Title Screen: quick colour buttons for the title and a background choice",
                "! Title screen: Play now opens Singleplayer / Multiplayer right below it (no extra page)",
                "! Title screen, inventory: the real XLetxzX Visual´s icon instead of the black figure",
                "+ Pause menu: XLetxzX Visual´s icon right of \"Back to Game\"",
                "+ Extras > Title Screen: own title text, 7 animations (Wave, Rainbow, Glow pulse, Typewriter, Bounce in, Shine), speed, all colours",
                "+ Menu home on the title screen: your real Minecraft skin in 3D (turns to the mouse) instead of the big face",
                "+ New clean title screen: big \"XLetxzX Visual´s\" instead of the Minecraft logo, letters slide up when the mouse goes over them",
                "+ Title screen: one \"Play\" button (opens Singleplayer / Multiplayer), then Options and Quit Game - every button slides smoothly on hover",
                "- Title screen: Realms, copyright, version text, language and accessibility buttons removed",
                "+ Title screen: Discord button bottom right and the XLetxzX Visual´s icon next to the buttons (opens the mod)",
                "+ XLetxzX Visual´s icon on the right of the inventory and the creative inventory - one click opens the mod",
                "! Aura (trail): now also shows when Minecraft's Particles option is on Minimal (before you saw nothing)",
                "+ Cosmetics > Auras: 20 new auras (Soul Fire, Embers, Cherry Petals, Atom, DNA Helix, Lightning Storm, Energy Shield, Matrix, Rainbow Halo, Ender Swirl, Planets ...)",
                "+ Cosmetics > Auras: auras ON your body - Creeper Lightning, Lightning + Glow, Glow Outline, Pulse, Wither Storm, Wind, Enchanted - in any colour you want",
                "+ Cosmetics > Auras: give the aura around you any colour you want (or rainbow)",
                "+ Cosmetics: new section Bandanas - 18 bandanas (Inferno, Red / Blue Lightning, Lucky Red, New Year, Galaxy, Frost, Rainbow, Camo ...), worn together with a hat",
                "! Cosmetics > Shoulders: new own buddies instead of Minecraft mobs (Baby Dragon, Panda, Red Panda, Corgi, Unicorn, Kitsune, Ghosty, Robo Drone ...)",
                "+ Cosmetics > Shoulders: buddies are alive - they breathe, look around, blink, wag, flap and hop when you walk; they sit further out, not inside your head",
                "+ Cosmetics: big extra pack - 22 hats (jester, samurai, astronaut, knight, UFO, burger, snowman, pumpkin, unicorn, antlers, dino hood ...), 8 face items, 7 above-head items, 6 back items, 4 neck items and 6 more shoulder animals",
                "+ Cosmetics: sections - Capes, Wings, Hats, Face, Above Head, Back, Neck, Shoulders, Auras, Effects, Pets, My Files",
                "+ Cosmetics: own place for Wings with 12 new wings (phoenix, ice, rainbow, golden, raven, crystal, cupid, galaxy, bat, mech, fairy, bee)",
                "+ Extras > Aura: a trail behind you while you walk - 24 looks (colour dust, sparkles, rainbow ring, flames, hearts, notes, snow ...), colours, amount, size, shape",
                "+ Cosmetics: body effects over your skin - Creeper Charge, Wither Shield, Wind, Enchanted Shine (colour, strength, speed)",
                "+ Cosmetics: 20 new hats (sombrero, gift box, cake, chimney, pyramids, wolf head, pirate hat, mushroom ...), a beard and 13 auras around you (rings, orbs, fire, hearts, snow, vortex, rune circle ...)",
                "! Cosmetics: every choice is now a picture tile with a 3D picture of the cosmetic (it turns when you point at it) - names only as a small tooltip",
                "! Cosmetics: shoulder animals now sit on the left / right shoulder and halo, star, cloud ... float above the head (both were stuck in the middle)",
                "+ Armor HUD: warning at the top right when a piece is almost broken (which piece + durability left) with a quiet warning sound",
                "! Pets: animals that walk stay on the ground when you fly up (only flying pets follow you into the air)",
                "+ Glow Items: choose what glows (every item, your list or groups: valuable, PvP, enchanted, rare, ores, food, XP orbs) and how (haze, sparkles, turning ring, light beam, outline)",
                "+ Glow Items: colour per item name (rarity) or per group, pulse speed, size, range and outline through walls",
                "! Chat Hotkeys: while choosing a key, the key is taken for the hotkey (no more typing into the search, Esc only cancels)",
                "+ Cosmetics: 3D hats, glasses, halos, wings, backpacks, scarves and animals on your shoulders - plus a live preview of your player that you can turn",
                "+ Cosmetics: your own pictures for every cosmetic and 3D models from the internet (Blockbench .bbmodel / .json) in the folder \"XLetxzX Cosmetics\"",
                "! Cosmetics: own pictures are shown sharp in the menu and as capes (no more blocky preview)",
                "+ Extras > Cosmetics: 34 capes, your own pictures as capes (folder \"XLetxzX Capes\") and up to 3 pets that follow you - only you can see them",
                "+ Extras > Chat Hotkeys: up to 10 keys that send a message or command (e.g. Z = /rtp) - Mode Send (at once) or Type (chat opens with the text)",
                "! Mod icon: head is 8x8 now (was 9x9) - in name tags, the tab list and server name tags",
                "+ Lyrics: Words per second - Auto (fits the song) or a fixed 1 to 10 words per second",
                "+ Presets: All Presets button - copies your whole setup of the mod (everything except the TXT textures) as one code",
                "! Kill Animation + kill sound only when somebody really dies: no more for normal chat messages with \"by\" / \"von\" / \"gewonnen\", ender pearls, players who just walk away or vanish with hearts left, or when the player is still standing there alive",
                "+ TXT: Fire is now also in Crystal PvP and in the Crystal (Vanilla) kit",
                "! Kill Animation: a totem pop never plays the kill animation any more (also after pop messages in the chat or a pop a bit away from the spot) - the totem pop sound stays",
                "! Durability Guard: choosing items works again; search shows every item",
                "+ Durability Guard: Item in hand - also custom server items (kept with their name); durability of server items is also read from \"Durability: x / y\" in their text",
                "+ Extras > Armor HUD: own page - glint on/off, armor trims on/off, side by side, durability as number / percent / bar / nothing, each piece shown or hidden with its own colour",
                "+ Extras > Glow Items: own page (Armor HUD and Glow Items are no longer in the HUD Modules list)",
                "+ Tweaks: No fire in Ego - no fire on your screen in first person (you still burn)",
                "+ CPvP: new Fire section - No fire, Low fire (with fire drop) and No fire on my body",
                "! New Discord link: discord.gg/kwnCPZ4YKe (menu button, Discord status button and mod info)",
                "+ Extras > Durability Guard: choose items and a lowest durability in % - below it they cannot mine, hit or be used (warning above the hotbar)",
                "+ Extras > Particles: hide particles by group (mace smash, crits, sweep, damage hearts, clouds, explosions, totem ...) or one by one - hidden ones are not made at all",
                "! Mod icon is no longer seen through walls",
                "! More FPS (measured): respawn anchor search only looks at chunk sections that can have one, scoreboard size is worked out once per tick, fewer text copies per tick",
                "! Oak Wood background: always 7 whole planks that fit the menu exactly (the last one is no longer cut off at the bottom)",
                "+ Scoreboard: add more lines - K/D, totem pops, ping, FPS, health, coordinates, players online, clock and the other lines of the server's scoreboard",
                "! FPS like before: \"Lower FPS in the background\" is off by default (it could slow the game while playing) and now asks the window directly; playtime is saved only once a minute",
                "! Scoreboard: Rank, Money, Kills, Deaths and Playtime are taken from each server's own scoreboard; Playtime is otherwise your time on that server (saved), not since the game started",
                "+ Extras > Names: no dark background behind your own name (on), optional for all names",
                "! Scoreboard: the title is now the Server Name and the bottom line the Server Address from your server list (nothing to type any more)",
                "+ Extras > Scoreboard: own scoreboard (your title, server IP, name + ping, rank, money, kills, deaths, playtime) that replaces the scoreboard of every server",
                "+ Extras > Names: see your own name above your head in F5 (Nick still works and is shown instead)",
                "+ Performance > Engine boost: lower FPS in the background, particle limit, no far particles, hide far chests / signs, simple far players, hide far dropped items",
                "! Updates page in colour: coloured buttons, headings, labels and list points",
                "+ Extras > Fullbright: Bright menus - the world behind inventory, chests and other menus is not darkened (darkness slider)",
                "! More FPS, fewer drops (measured): Session HUD and K/D built once per tick instead of twice per frame, faster settings look-ups in the HUD",
                "! Fix: game start crash with Modrinth / plain Fabric (MixinExtras 0.5.4) - Fullbright and hotbar opacity hook in a different way now",
                "- TXT: Fast start removed again - all packs simply stay in the resourcepacks folder",
                "+ TXT: Fast start (off by default) - unused resource packs wait in resourcepacks-parked while Minecraft starts and come back right after the title screen",
                "! Faster game start: the resource pack scan waits until the title screen is there and runs with low priority",
                "! More FPS: items are drawn without extra work when nothing is see-through, HUD texts are built once per tick, settings are saved in the background (no small stutter every 3 seconds)",
                "! Updates page with colours: status colour strips, NEW / FIX / CHANGE labels, numbered steps, green checks",
                "+ Updates: after the download a Close Minecraft button closes the game, so the new version is installed",
                "+ Updates: at every start the mod looks for a new update and shows a message (top right and in the chat) when there is one",
                "! Simply No Shading: no more Sodium warning about the XLetxzX Visual´s resource pack",
                "! Updates page cleaner: readable status badge, cards only as high as their text",
                "! Updates page redesigned: status card, download progress in MB, release page and mods folder buttons, what's new, how it works, check when the menu opens (off by default)",
                "+ Updates: new icon at the top right - check for a new version and download it with one click; it replaces the old mod when you close Minecraft",
                "! New players: nothing is switched on at the start (no HUD, block highlight, zoom, Discord, pop counter or English)",
                "+ Look: 18 new backgrounds - Stone, Neon, Oak Wood, Ocean, Nether, Ender, Emerald, Gold, Christmas, Winter and 8 strong colours",
                "+ Look: Ice and 6 new Lights backgrounds have rows of blinking Christmas lights and falling snowflakes",
                "! Mod icon: now part of the name tag itself - right in front of the name, same size and height as the letters (NoRisk icon before it)",
                "! Mod icon: new head picture, always exactly as high as the letters on every server, 2 pixels away from the name",
                "! Mod icon: new 6x6 head picture, sits on the line of the letters, 2 pixels away from the name",
                "! Mod icon: new clean 7x7 head, exactly as high as the letters, brighter, 2 pixels away from the name",
                "+ Look: almost all new backgrounds have blinking Christmas lights and falling snowflakes (then only Ice and the 6 Lights backgrounds)",
                "! Kill Animation: only when a player really dies - never for a totem pop (a pop and then a real death still plays)",
                "! Simply No Shading: now no shading anywhere - also players, mobs, items, chests and clouds; new option \"No corner shadows\" (removes the dark corners between blocks)",
                "! Mod icon: bigger head (9x9) - as high as the whole text line and centred on the name, on every server (normal name tags, server name tags, armor stands, tab list)",
                "! Nick: your nick also shows in the tab list, with the mod icon; your own icon is always in the tab list",
                "+ Extras: new page \"Simply No Shading\" - every side of a block is equally bright",
                "+ Extras: new page \"Fullbright\" - everything bright without the Night Vision effect, with a strength slider",
                "+ Look: 23 new fonts - Roboto (Light, Medium, Bold, Black, Condensed, Italic), Droid Sans / Serif (Bold, Italic), Fira Code (Bold), JetBrains Mono (ExtraBold, Light), Inter Tight Light and small versions (Poppins, Roboto, Roboto Bold, Fira Sans, JetBrains Mono)",
                "! Extras: long page names in the side list are written smaller so they fit",
                "! Chat command: only /XLetxzXVisuals (the small /xletxzxvisuals is gone)",
                "+ Look: 26 new clean animated backgrounds - Midnight Glow, Mesh Gradient, Ocean Glow, Sunrise Glow, Mint Breeze, Silk Waves, Deep Sea Waves, Rose Waves, Floating Dust, Constellation, Northern Lights, Nebula, Light Beams, Glass Grid, Dot Pulse, Ripple, Bokeh Warm, Bokeh Blue, Quiet Snow, Lava Glow, Vapor Sun, Star Drift, Prism, Monochrome, Royal Gold, Cyber Scan",
                "! Kill Animation: the effect (Shockwave ...) stays exactly on the spot where the player died - no more sliding up or to the side when you walk, sprint or get hit",
                "! Pop Counter: the counts only go back to 0 when you reset them (key or new button \"Reset pop counter now\") - not on death, leaving or a new world",
                "+ Kill Animation: Sound range - the kill sound only plays for deaths near you (default 16 blocks)",
                "! Shield Fixes: an opponent who hits and then blocks keeps his shield up (it was wrongly shown down); hits from behind no longer pull the shield down; missed blocks stay up longer, no flicker",
                "! Changelog: the whole list can be scrolled now - every entry since version 1.0 is there",
                "+ Mod icon: new question when the menu opens - \"Show your XLetxzX icon?\" (players who said no before are asked once more)",
                "+ Data protection: note that you only see the icon at players who switched on the online counter",
                "+ New Extras page \"Shield Fixes\": other players' shields are shown up only while they really block - stuck shields go down, missed blocks are shown",
                "! Online counter: reports every 20 seconds - players are shown as offline (no icon) 60 seconds after they stop playing, at once when they leave",
                "! Kill animation (Any death): plays at every death on every server - also when the loser is removed and you are teleported at once, also your own death, up to 64 blocks away",
                "! Settings: also saved when the game is ended hard, so item sizes stay after a restart",
                "! Mod icon: shows again (your own icon in F5 always; server team settings read like Minecraft does)",
                "! Mod icon: hidden while the player is sneaking",
                "! Mod icon: always in front of the whole name tag (before ranks like \"PLAYER\"), never inside the text; with NoRisk it sits where the NoRisk icon is",
                "! Settings always stay as you set them: saved automatically every few seconds and saved safely (a crash can no longer reset them)",
                "! Small handheld items work like before again; item sizes now grow / shrink around the middle of the item, so it does not move",
                "+ Extras > Skys: shows the sky you have on right now",
                "! Totems above the hotbar: also counts server totems (items that save you from death or look like a totem)",
                "! Item sizes: separate for In my hand (first person), Other players and Me in F5 - each only changes its own view",
                "+ Extras > Pop Chams: own page with your skin and the ghost it leaves (moved from CPvP); now exact on every server",
                "! Extras previews: your own skin holding the matching items on every page (View Model, CPvP, Shield, Opacity ...)",
                "+ Extras > Small Handheld Items: own page for small items, small shield, small totem, shield views and item sizes (moved from CPvP)",
                "+ Look: the menu matches your background - buttons, borders and panels take its colours (also own pictures)",
                "+ Look: choose your own button colour (Auto = from the background)",
                "! Extras previews: your own skin - Pop Counter, Nick, Hit Color (real hit colour), arms in View Model / Tweaks",
                "+ Extras > Skys: finds your own sky packs and switches them on (needs Skyboxify, linked on the page)",
                "+ Kill Animation: Totem Pop Sound - choose your own pop sound, the normal one is taken out",
                "! Mod icon + pop counter: also right next to names made of text displays (custom server name tags)",
                "! Mod icon: always right next to the shown name on every server (ranks, clan tags, score below name, server name tags)",
                "! Glow Items: the outline is no longer visible through walls",
                "! Pop counter: exact on every server (uses the server's totem signal, not the sound)",
                "! Pop counter: total totems at the bottom now also counts offhand and the item on your cursor",
                "+ Chat command /XLetxzXVisuals opens the XLetxzX Visual´s menu",
                "! Mod icon: now also shows on big servers (more than 100 players)",
                "! Mod icon and Pop Counter: exactly on the name line when a player sneaks (no longer too high)",
                "! Mod icon and Pop Counter: stay in the right place when a player sneaks",
                "! Mod icon: on the same line as the name, exactly over the NoRisk lightning",
                "! Mod icon: sits right next to the name and covers the NoRisk icon",
                "! Pop Counter: the number is centred directly above the head (no longer off to the right)",
                "! Mod icon: always on your own name (F5), also found on servers with a custom tab list",
                "! Lyrics: \"Lyrics size\" (25 - 500 %) is now right at the top of the lyrics settings",
                "! Pop Counter: the number sits right on the name tag (just behind the name) and has no background",
                "! Kill Animation: stays exactly where it happens (no Minecraft particles floating upwards any more)",
                "! Mod icon above the head: the mod draws it itself left of the name, so it shows with every client (also NoRisk)",
                "+ Look: new background \"No background\" - nothing behind the menu, you see the game",
                "+ Pop Counter: totem with your totem count in the middle above the hotbar (green, orange from 5, red from 2)",
                "+ Extras: the Pop Counter has its own page (under CPvP) with a live preview",
                "! Kill Animation: the mod now draws the effect itself at the spot in the world (exactly like the preview) - it shows no matter what your particle settings or other mods do",
                "- HUD Modules: Spotify HUD and Lyrics are no longer in this list (they have their own page)",
                "- Extras: \"HUD Editor\" and \"Reset HUD\" removed from the bottom of the side list (HUD Editor stays on the HUD Modules page)",
                "- Look: no file name under your own pictures",
                "! Mod icon: now part of the player's name itself, so it also shows with clients that draw their own name tags (NoRisk ...)",
                "+ Owner: click \"N online\" at the top to see who plays with the mod right now; mod icons and the count refresh every 20 seconds",
                "+ XLetxzX Visual´s icon next to the names of players who use the mod (above the head and in the tab list), on every server",
                "+ Discord status: DOWNLOAD button that leads to the XLetxzX Discord",
                "! Updates install without any window popping up",
                "+ Controls > Key Binds > XLetxzX Visual´s: new key \"Reset pop counter\" (not bound at first)",
                "! Everything inside the mod is now called XLetxzX Visual´s; your menu settings are kept",
                "! Nothing is reset at game start any more: the zoom key in Controls and your language stay as you set them; settings are saved again when the game closes",
                "! Kill Animation: now visible even with Particles set to Minimal; no false animation when you die or get teleported",
                "! Extras: all pages are in one list under Modules",
                "+ Kill Animation: \"Any death\" (on by default) - plays whenever someone near you dies, no matter who killed them",
                "! Kill Animation: kills with anything count - also without a chat message (a player near you dies or vanishes right after taking damage while you fight)",
                "+ CPvP: Pop Counter - \"-1\", \"-2\" ... above the head for every totem a player pops (orange from 5, red from 10), size and colour",
                "! Kill Animation: every death message \"... by <you>\" counts as your kill - crystal and anchor kills work now too",
                "! Kill Animation: kills with spear (charged), mace, bow ... count too - a chat message like \"You killed X\" with a player near you is enough",
                "! Kill Animation: now also works on duel / PvP servers (player taken away after the last hit, or a kill message in the chat)",
                "+ Kill Animation: bigger preview with your own skin",
                "+ Presets: new look (coloured cards, star = default, chips), \"Use a code\" field to type or paste codes",
                "+ Extras: \"Copy code\" on every page copies just that page's settings as a code (paste it on the Presets page)",
                "+ Extras: new page Kill Animation - 22 animations (Shockwave, Double Shockwave, Spiral, Galaxy, Halo, Pillar of Light, Sonic Boom ...), your own colours / rainbow, size, amount, 30 sounds with volume and pitch, live preview",
                "+ Extras: every page (except HUD Modules) now shows a live picture of how it looks",
                "! Lyrics: follow the real camera (smooth, no jumping, correct in F5); colours are at the top with one-click colour dots",
                "! Lyrics: now hang in the Minecraft world beside you (not in your face) and can be seen through walls; distance, side and height can be set",
                "! Lyrics: songs with Russian / other letters show up even with a font that has no such letters (Minecraft font is used then)",
                "+ Extras: new page \"Spotify HUD + Lyrics\" with all Spotify and lyrics settings (moved out of Features)",
                "+ Look: 37 new backgrounds - 10 Christmas ones (Santa's Sleigh, Snowy Village, Christmas Lights, Snow Globe, Fireplace, Christmas Tree ...), 20 more animated ones and 7 calm ones",
                "! Look: your background now also shows on the Extras page; Window opacity makes every background and every own picture see-through",
                "! Extras: the side list stopped after CPvP - fixed (View Model, Block Highlight and the rest are back)",
                "+ Lyrics: next to the crosshair (left and right in turn), right on time, word by word; font, size, bold / italic, ALL CAPS, outline, box, next line, animations, colours, timing",
                "+ Extras: new page View Model - move, turn and size each hand in first person",
                "+ Look: MY IMAGES - your own pictures as background (Add picture, drag into the window, Open folder)",
                "! Hide armor now also works in the skin preview of the menu",
                "+ TXT: new category Glints (Item, Armor and Entity glint); old glint file names are found too; skin preview with enchanted netherite armour",
                "! Armor HUD shows your armour without glint",
                "! CPS: every click is counted, also very fast clicking",
                "+ HUD Modules: CPU and GPU",
                "! Combo goes back to 0 after 3 seconds without a hit",
                "+ TXT: Kits (Crystal, Sword, Axe, UHC, Pot, NethOP, SMP, Diamond SMP, Mace, Spear, Cart); TxT is now called TXT",
                "+ CPvP: Shield look for your hand, other players and yourself in F5; quick item sizes for your hand",
                "! TXT: blocks show the texture of every pack again (they showed the vanilla item)",
                "! FPS boost and Max FPS no longer change your settings or your Extras by themselves",
                "+ Settings: menu width; Tutorial (Tuto) is longer and starts at the first open",
                "! Opacity Editor: item opacity in your hand reworked (marker carried in the item tint data); name shown as \"Opacity Editor\" everywhere",
                "! CPvP: Small shield now scales the shield model itself, so the shield in your hand gets smaller too",
                "! Opacity Editor: shield (special-model items) now supports opacity too",
                "+ License: the mod and its code may not be copied, sold or given away (All Rights Reserved)",
                "! Opacity Editor: held-item opacity reworked again - works through the item's own tint data, independent of Sodium",
                "- Pixel editor removed completely",
                "+ TXT > HUD & screen: new Buttons tile (menu button textures)",
                "! CPvP: Small shield now shrinks the shield in your hand directly (first and third person), no resource reload needed",
                "! Opacity Editor: item opacity hook now runs before Sodium's item renderer (third attempt)",
                "+ Opacity Editor: \"No fire on my body\" hides flames on your own player; TXT: new category Blocks (grass, bedrock, stone, blackstone, deepslate ...) and more HUD & screen buttons (air bubbles, jump bar, effects, boss bar, crafting, furnace, anvil, enchanting)",
                "! Opacity Editor: held-item opacity now draws the item itself with reduced alpha (second attempt)",
                "! Spotify HUD: removed the \"Spotify\" text at the bottom",
                "! Opacity Editor: tab renamed; item preview fades with the slider; duplicate options removed from Tweaks (Totem pop size lives in CPvP, pumpkin overlay = Opacity Editor at 0 %)",
                "+ CPvP & Opacity Editor: new clean layout with page header and a description under every option",
                "+ Opacity Editor (Extras): clean rows with item picture; add any item (totem, shield ...) and set its opacity in your hand (new, untested); slider labels no longer sit inside icons",
                "+ CPvP: Small totem (size of the totem in your hand, adjustable); Discord button icon redrawn sharper",
                "! TXT: HUD & screen tiles (hearts, hunger, hotbar, crosshair ...) now show their own pack texture",
                "+ Spotify HUD: new look with cover tile, progress knob, time left and an equalizer",
                "+ Extras > Opacity: sliders to make fire, underwater view, pumpkin overlay and the hotbar see-through",
                "+ Discord button: now with the real icon, centred and sharp",
                "+ Backgrounds keep working when the menu is see-through (they just fade with the opacity slider)",
                "+ Look: background previews fixed; lower Window opacity makes the whole menu (buttons, tiles, panels) see-through",
                "! Lyrics now float in the world around you (not fixed on the screen) and drift; old lyrics box removed",
                "+ Lyrics at crosshair: the current line shows right below where you look and changes with the song",
                "+ Lyrics window: lyrics float in their own window above all apps, drag it anywhere (Extras > Spotify)",
                "! Fixed crash when holding items (third person item size)",
                "+ CPvP: Item sizes - pick items and set the size of each one in your hand",
                "   (also in third person and on other players)",
                "+ Look page: font cards (13 fonts), text colour, backgrounds with",
                "   live previews, a Christmas Night backdrop, window size",
                "   and opacity; the window is wider",
                "+ Settings: Menu key button - press any key to change it",
                "+ Presets (top right): save your setup under a name with a",
                "   color, share codes, import, apply at game start",
                "+ Fix: every pack in the picker now shows its own texture",
                "+ Previews are sharp again (no blur)",
                "+ Crystal previews are drawn as a crystal, not as the raw skin",
                "+ Russian language",
                "+ Home: your skin fills the left side; Keybinds and",
                "   Customize the look buttons removed",
                "+ TXT: pick a pack and stay in the picker; your skin",
                "   holds the item; smooth previews; shield and elytra",
                "   shown as items; each tile shows the pack's texture",
                "+ CPvP: small shield, totem pop size, small hand items,",
                "   no explosions / crystal / totem / break effects",
                "+ Glow Items: soft glow + small cloud for dropped items",
                "+ Colour picker everywhere (square, hue bar, palette)",
                "+ Potion effects HUD is hidden when you have none",
                "+ One resource pack \"XLetxzX Visual´s\" with the mod icon",
                "+ HUD modules can be moved while chat is open",
                "+ Shield Status, Item Physics, Motion Blur, Saturation",
                "+ Spear PvP category, Keystrokes styles and extra keys",
                "+ Home with skin preview, looks, themes, 30 backgrounds",
                "+ TXT: pick the texture of every PvP item, pixel editor",
                "+ EXTRAS: HUD modules, Spotify HUD + lyrics, Zoom,",
                "   Kill animation, Tweaks, FPS boost, Discord status",
                "+ Import mods by drag and drop"
            };
            // every entry stays: the list scrolls (mouse wheel) and long lines wrap
            int top = 62, bottom = H - 26, wrapW = W - 50;
            int yy = top - logScroll;
            for (String entry : log) {
                boolean ver = entry.startsWith("v");
                for (net.minecraft.util.FormattedCharSequence line : font.split(lit(entry), wrapW)) {
                    if (yy >= top - 2 && yy + 9 <= bottom) ctx.drawString(font, line, 20, yy, ver ? acc : 0xFFCCCCCC, ver);
                    yy += 11;
                }
                yy += 1;
            }
            logMax = Math.max(0, yy + logScroll - bottom);
            logScroll = Math.max(0, Math.min(logMax, logScroll));
            logScroll = vbar(ctx, "log", W - 10, top, bottom - top, logScroll, logMax, mouseX, mouseY, designClick, acc);
        }

        for (Btn b : new ArrayList<>(btns)) drawBtn(ctx, b, mouseX, mouseY);
        drawSearch(ctx, mouseX, mouseY, acc);
        if (tourStep >= 0 && page == HOME && !tipOpen) drawTour(ctx, mouseX, mouseY, designClick, acc);
        if (page == PRIVACY) drawPrivacyPage(ctx, acc);
        if (page == KEYS) drawKeysPage(ctx);
        if (tipOpen && Core.bool("listTip")) drawListTip(ctx, tipMx, tipMy, tipClick, acc);
        else if (tipOpen) drawProtectTip(ctx, tipMx, tipMy, tipClick, acc);
        if (page == SETTINGS && !setLook) {
            for (int i = 0; i < LANG_CODES.length; i++) drawFlag(ctx, i, SET_X + 3 + (i % 3) * 57, LANG_Y + 7 + (i / 3) * 22);
        }
        ctx.pose().popMatrix();
        if (page == SETTINGS && setLook) {
            int lw = Math.min(W - 40, 460);
            boolean full = Config.get().fullScreen, old = Config.get().oldGui;
            Core.call("renderLook", ctx, OX + (W - lw) / 2, OY + 60, lw, H - 92, (int) rawMx, (int) rawMy, accent());
            if (full != Config.get().fullScreen || old != Config.get().oldGui) rebuildWidgets();   // new window size / look at once
        }
        if (page == PRESETS) {
            Core.call("renderPresets", ctx, OX + 12, OY + 60, W - 24, H - 88, (int) rawMx, (int) rawMy, acc);
        }
        if (page == EXTRAS) {
            Core.call("renderExtras", ctx, OX + 12, OY + 36, W - 24, H - 64, (int) rawMx, (int) rawMy, acc);
        } else if (page == IMPORT) {
            Core.call("renderTexturePacks", ctx, OX + 12, OY + 36, W - 24, H - 64, (int) rawMx, (int) rawMy, accent(), texQuery);
        } else if (page == PACKS) {
            Core.call("renderPacks", ctx, OX + 12, OY + 36, W - 24, H - 64, (int) rawMx, (int) rawMy, acc, packQuery);
            if (Core.bool("openLink")) { page = EXTRAS; rebuildWidgets(); }
        }
        if (page == SEARCH) {
            boolean enter = searchEnter;
            searchEnter = false;
            Object r = Core.call("renderSearch", ctx, OX + 12, OY + 42, W - 24, H - 70, (int) rawMx, (int) rawMy, acc, allQ, enter);
            if (r instanceof String rs) openResult(rs);
        }
        if (allSearch != null) allSearch.render(ctx, (int) rawMx, (int) rawMy, delta);
        if (extrasCtx != null) {
            int[] cr = (int[]) Core.call("extrasCtx");
            if (cr == null) {
                extrasCtx.setVisible(false);
                if (extrasCtx.isFocused()) extrasCtx.setFocused(false);
            } else {
                Object idO = Core.call("extrasCtxId"), txO = Core.call("extrasCtxText");
                String id = idO == null ? "" : idO.toString(), tx = txO == null ? "" : txO.toString();
                extrasCtx.setVisible(true);
                extrasCtx.setX(cr[0]);
                extrasCtx.setY(cr[1]);
                extrasCtx.setWidth(cr[2]);
                if (!id.equals(ctxLastId)) {
                    ctxLastId = id;
                    Object hO = Core.call("extrasCtxHint");
                    extrasCtx.setHint(lit(hO == null ? "" : hO.toString()));
                    extrasCtx.setValue(tx);
                    // the box was just clicked into place (e.g. waypoint name <-> coordinates): type right away
                    if (rawMx >= cr[0] && rawMx < cr[0] + cr[2] && rawMy >= cr[1] && rawMy < cr[1] + 16
                            && (designDown || de.xletxzx.visuals.Mouse.justClicked())) {
                        setFocused(extrasCtx); extrasCtx.setFocused(true);
                    }
                } else if (!extrasCtx.isFocused() && !tx.equals(extrasCtx.getValue())) {
                    extrasCtx.setValue(tx);
                }
                extrasCtx.render(ctx, (int) rawMx, (int) rawMy, delta);
            }
        }
        if (packSearch != null) packSearch.render(ctx, (int) rawMx, (int) rawMy, delta);
        if (searchField != null) searchField.render(ctx, (int) rawMx, (int) rawMy, delta);
        if (linkField != null) linkField.render(ctx, (int) rawMx, (int) rawMy, delta);
        ctx.pose().pushMatrix();
        ctx.pose().translate((float) OX, (float) OY);

        drawIconTip(ctx);
        if (ownerListOpen) drawOwnerList(ctx, lmx, lmy, lclick, acc);
        if (modListOpen) drawModList(ctx, lmx, lmy, lclick, acc);

        if (System.currentTimeMillis() < noteUntil) {
            int nw = tw(note) + 16;
            ctx.fill(W / 2 - nw / 2, H - 46, W / 2 + nw / 2, H - 30, 0xEE0B0B14);
            ctx.fill(W / 2 - nw / 2, H - 46, W / 2 - nw / 2 + 2, H - 30, acc);
            drawCentered(ctx, note, W / 2, H - 42, 0xFFFFD27A);
        }
        // (no window outline any more, with every background)
        ctx.pose().popMatrix();
    }

    /** Chat Hotkeys: while "Press a key..." waits, the key goes there - not into the search field, Esc only cancels. */
    private boolean capturingKey() {
        return page == EXTRAS && Boolean.TRUE.equals(Core.call("extrasKeyCapture"));
    }

    @Override
    //#if MC >= 1.21.9
    public boolean keyPressed(net.minecraft.client.input.KeyEvent input) {
        int keyCode = input.key();
    //#else
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    //#endif
        if (page == KEYS && (listenIdx >= 0 || System.currentTimeMillis() < keyWait)) return true;   // the new key does nothing else
        if (capturingKey()) {
            Core.call("extrasCaptureKey", keyCode);
            setFocused(null);
            return true;
        }
        if (page == EXTRAS && !modListOpen && !ownerListOpen && Boolean.TRUE.equals(Core.call("extrasKey", keyCode))) return true;   // cards: left, right, Enter
        if (page == SEARCH && (keyCode == 257 || keyCode == 335)) { searchEnter = true; return true; }   // Enter: open the best result
        if (page == SEARCH && keyCode == 256) { searchAll(""); return true; }                            // Esc: back to the page before
        //#if MC >= 1.21.9
        return super.keyPressed(input);
        //#else
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
        //#endif
    }

    @Override
    //#if MC >= 1.21.9
    public boolean charTyped(net.minecraft.client.input.CharacterEvent input) {
        if (capturingKey()) return true;
        return super.charTyped(input);
    }
    //#else
    //$$ public boolean charTyped(char chr, int modifiers) {
    //$$     if (capturingKey()) return true;
    //$$     return super.charTyped(chr, modifiers);
    //$$ }
    //#endif

    @Override
    public void onClose() {
        Core.call("menuClosed");
        if (minecraft != null) de.xletxzx.visuals.V.setScreen(minecraft, parent);
    }
}
