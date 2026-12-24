package de.xletxzx.visuals;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import java.util.ArrayList;
import java.util.List;

/**
 * Emotes (everybody since 2026-12-22, key K - changeable in Controls > Key Binds): your player plays a short animation - wave, clap, dances, emoji faces ... - and an
 * emoji floats above your head. Every animation here is drawn by hand for this mod (no files from other games or mods).
 * Own emotes: copy one in the emote menu and change it frame by frame (Config.EmoteCfg.custom).
 * Everybody with the mod near you sees it too, and you see theirs (since 2026-12-24, OnlineCounter.emoteTick).
 */
public final class Emotes {
    private Emotes() {}

    // ---------------------------------------------------------------- frame layout
    static final int HEAD = 0, BODY = 1, RA = 2, LA = 3, RL = 4, LL = 5, JUMP = 18, LEN = 19;
    static final float KEEP = 999f;   // "Minecraft's own pose" for this value
    static final String[] PARTS = {"Head", "Body", "Right arm", "Left arm", "Right leg", "Left leg", "Jump"};
    static final String[] CATS = {"All", "Favourites", "Gestures", "Emojis", "Dances", "Funny", "My emotes"};

    /** For everybody (user 2026-12-22), seen by everybody with the mod (user 2026-12-24). */
    public static boolean enabled() { return true; }

    /** every emote runs at least this long (user 2026-12-21); repeating ones run until you move */
    static final int MIN_MS = 5000;

    /** A built-in emote: the definition + its group. */
    static final class Built {
        final Config.EmoteDef d; final String cat;
        Built(Config.EmoteDef d, String cat) { this.d = d; this.cat = cat; }
    }

    /** A pose: all values "keep" until set. */
    static final class P {
        final float[] v = new float[LEN + 1];
        P() { java.util.Arrays.fill(v, KEEP); v[1 + JUMP] = 0f; }
        private P s(int part, float x, float y, float z) { v[1 + part * 3] = x; v[2 + part * 3] = y; v[3 + part * 3] = z; return this; }
        P h(float x, float y, float z) { return s(HEAD, x, y, z); }
        P b(float x, float y, float z) { return s(BODY, x, y, z); }
        P ra(float x, float y, float z) { return s(RA, x, y, z); }
        P la(float x, float y, float z) { return s(LA, x, y, z); }
        P rl(float x, float y, float z) { return s(RL, x, y, z); }
        P ll(float x, float y, float z) { return s(LL, x, y, z); }
        /** both arms mirrored (left gets -y and -z) */
        P arms(float x, float y, float z) { return ra(x, y, z).la(x, -y, -z); }
        /** both legs mirrored */
        P legs(float x, float y, float z) { return rl(x, y, z).ll(x, -y, -z); }
        P j(float px) { v[1 + JUMP] = px; return this; }
    }

    static P p() { return new P(); }

    private static final List<Built> BUILTIN = new ArrayList<>();

    private static Config.EmoteDef def(String id, String name, String emoji, String cat, int ms, boolean loop, Object... frames) {
        Config.EmoteDef d = new Config.EmoteDef();
        // 2026-12-20 (user): longer and calmer, like the clip he showed but a bit longer - 1.5 x, one-time emotes at least 2.6 s
        // 2026-12-21 (user again): even longer - 2 x the first length, one-time emotes at least 3.4 s, loops at least 1.2 s a round
        d.id = id; d.name = name; d.emoji = emoji; d.ms = Math.max(loop ? 1600 : 5000, Math.round(ms * 3.0f)); d.loop = loop;   // 2026-12-21 (user): much longer - 3 x, at least 5 s
        for (int i = 0; i < frames.length; i += 2) {
            float[] f = ((P) frames[i + 1]).v.clone();
            f[0] = ((Number) frames[i]).floatValue();
            d.frames.add(f);
        }
        BUILTIN.add(new Built(d, cat));
        return d;
    }

    /** A part that moves in some frames only goes back to 0 in the others (without this it would jump). */
    private static void smooth(Config.EmoteDef d) {
        for (int i = 1; i <= LEN; i++) {
            boolean used = false;
            for (float[] f : d.frames) used |= f[i] != KEEP;
            if (used) for (float[] f : d.frames) if (f[i] == KEEP) f[i] = 0;
        }
    }

    static {
        // ===================================================== gestures
        def("wave", "Wave", "hand", "Gestures", 1800, false,
            0, p().ra(-165, 0, 15), .2, p().ra(-165, 0, 45), .4, p().ra(-165, 0, 15), .6, p().ra(-165, 0, 45), .8, p().ra(-165, 0, 15), 1, p().ra(-165, 0, 30));
        def("bigwave", "Big wave", "hand", "Gestures", 2000, false,
            0, p().arms(-165, 0, 15), .25, p().arms(-165, 0, 50), .5, p().arms(-165, 0, 15), .75, p().arms(-165, 0, 50), 1, p().arms(-165, 0, 20));
        def("clap", "Clap", "sparkles", "Gestures", 1600, false,
            0, p().arms(-75, 20, 0), .15, p().arms(-75, -28, 0), .3, p().arms(-75, 20, 0), .45, p().arms(-75, -28, 0), .6, p().arms(-75, 20, 0), .75, p().arms(-75, -28, 0), 1, p().arms(-75, 10, 0));
        def("salute", "Salute", "shieldcheck", "Gestures", 1800, false,
            0, p().ra(-145, -35, 0).h(-5, 0, 0), 1, p().ra(-145, -35, 0).h(-5, 0, 0));
        def("point", "Point", "pin", "Gestures", 1600, false,
            0, p().ra(-90, 0, 0), .5, p().ra(-95, 5, 0).h(-5, 0, 0), 1, p().ra(-90, 0, 0));
        def("thumbsup", "Thumbs up", "thumbsup", "Gestures", 1600, false,
            0, p().ra(-70, -15, 0).h(5, 0, 8), 1, p().ra(-70, -15, 0).h(5, 0, 8));
        def("thumbsdown", "Thumbs down", "thumbsdown", "Gestures", 1600, false,
            0, p().ra(-35, -10, 0).h(10, 0, -8), 1, p().ra(-35, -10, 0).h(10, 0, -8));
        def("yes", "Yes", "i_check", "Gestures", 1400, false,
            0, p().h(0, 0, 0), .2, p().h(25, 0, 0), .4, p().h(-5, 0, 0), .6, p().h(25, 0, 0), .8, p().h(-5, 0, 0), 1, p().h(0, 0, 0));
        def("no", "No", "i_cross", "Gestures", 1400, false,
            0, p().h(0, 0, 0), .2, p().h(0, -35, 0), .4, p().h(0, 35, 0), .6, p().h(0, -35, 0), .8, p().h(0, 35, 0), 1, p().h(0, 0, 0));
        def("shrug", "Shrug", "question", "Gestures", 1600, false,
            0, p(), .3, p().arms(-25, 0, 40).h(0, 0, 12).j(-1), .7, p().arms(-25, 0, 40).h(0, 0, 12).j(-1), 1, p());
        def("bow", "Bow", "crown", "Gestures", 2000, false,
            0, p(), .35, p().h(45, 0, 0).arms(-15, 0, 5), .7, p().h(45, 0, 0).arms(-15, 0, 5), 1, p());
        def("facepalm", "Facepalm", "cry", "Gestures", 2000, false,
            0, p(), .25, p().ra(-130, -45, 0).h(20, 0, 0), .8, p().ra(-130, -45, 0).h(25, 10, 0), 1, p());
        def("think", "Think", "think", "Gestures", 2400, true,
            0, p().ra(-110, -40, 0).la(-40, 30, 0).h(10, 15, 5), .5, p().ra(-112, -42, 0).la(-40, 30, 0).h(12, 20, 8), 1, p().ra(-110, -40, 0).la(-40, 30, 0).h(10, 15, 5));
        def("hug", "Hug", "heart", "Gestures", 2000, false,
            0, p().arms(-80, 30, 0), .4, p().arms(-85, -25, 0), .8, p().arms(-85, -25, 0), 1, p().arms(-70, 10, 0));
        def("kiss", "Blow a kiss", "love", "Gestures", 1800, false,
            0, p(), .3, p().ra(-120, -40, 0).h(5, 0, 0), .6, p().ra(-110, 20, 30).h(-5, 0, 0), 1, p().ra(-60, 0, 20));
        def("crossed", "Arms crossed", "cool", "Gestures", 2400, true,
            0, p().arms(-65, -50, 0).h(-5, 0, 8), .5, p().arms(-65, -50, 0).h(-5, 0, 4), 1, p().arms(-65, -50, 0).h(-5, 0, 8));
        def("tpose", "T-Pose", "frame", "Funny", 2000, false,
            0, p().arms(0, 0, 90), 1, p().arms(0, 0, 90));

        // ===================================================== emoji faces (the face floats above your head)
        def("laugh", "Laugh", "laugh", "Emojis", 2200, false,
            0, p().arms(-30, -30, 0).h(-20, 0, 0), .15, p().arms(-35, -30, 0).h(-25, 0, 5).j(-1), .3, p().arms(-30, -30, 0).h(-20, 0, -5),
            .45, p().arms(-35, -30, 0).h(-25, 0, 5).j(-1), .6, p().arms(-30, -30, 0).h(-20, 0, -5), .8, p().arms(-35, -30, 0).h(-25, 0, 5), 1, p());
        def("cry", "Cry", "cry", "Emojis", 2400, false,
            0, p(), .2, p().ra(-130, -40, 0).la(-130, 40, 0).h(25, 0, 0), .4, p().ra(-128, -40, 0).la(-128, 40, 0).h(25, 0, 6),
            .6, p().ra(-130, -40, 0).la(-130, 40, 0).h(25, 0, -6), .85, p().ra(-128, -40, 0).la(-128, 40, 0).h(25, 0, 0), 1, p());
        def("angry", "Angry", "angry", "Emojis", 1800, false,
            0, p().arms(-10, 0, 15).h(10, 0, 0), .15, p().arms(-10, 0, 15).h(10, 0, 0).rl(-25, 0, 0).j(-1), .3, p().arms(-10, 0, 15).h(10, 0, 0).ll(-25, 0, 0),
            .45, p().arms(-10, 0, 15).h(10, 0, 0).rl(-25, 0, 0).j(-1), .6, p().arms(-10, 0, 15).h(10, 0, 0).ll(-25, 0, 0), .8, p().arms(-150, 0, 25).h(-15, 0, 0), 1, p());
        def("inlove", "In love", "love", "Emojis", 2400, false,
            0, p().arms(-60, -40, 0).h(-10, 0, 10), .25, p().arms(-60, -40, 0).h(-10, 0, -10).j(-1), .5, p().arms(-60, -40, 0).h(-10, 0, 10),
            .75, p().arms(-60, -40, 0).h(-10, 0, -10).j(-1), 1, p());
        def("wow", "Wow", "wow", "Emojis", 1600, false,
            0, p(), .2, p().ra(-120, -35, 10).la(-120, 35, -10).h(-20, 0, 0).j(-2), .8, p().ra(-120, -35, 10).la(-120, 35, -10).h(-20, 0, 0), 1, p());
        def("sleep", "Sleep", "sleep", "Emojis", 3000, true,
            0, p().h(30, 0, 8).arms(5, 0, 3), .5, p().h(35, 0, -8).arms(5, 0, 3), 1, p().h(30, 0, 8).arms(5, 0, 3));
        def("cool", "Cool", "cool", "Emojis", 2000, false,
            0, p(), .3, p().ra(-150, 0, -20).h(-10, 15, 0), .6, p().arms(-65, -50, 0).h(-8, 15, 6), 1, p().arms(-65, -50, 0).h(-8, 15, 6));
        def("smile", "Smile", "smile", "Emojis", 1600, false,
            0, p(), .3, p().arms(-15, 0, 15).h(-10, 0, 8), .7, p().arms(-15, 0, 15).h(-10, 0, -8), 1, p());
        def("thinking", "Hmm", "think", "Emojis", 2400, false,
            0, p(), .2, p().ra(-110, -40, 0).h(10, 20, 6), .8, p().ra(-110, -40, 0).h(15, -15, -6), 1, p());
        def("skull", "Dead", "skull", "Emojis", 2000, false,
            0, p(), .3, p().h(-30, 0, 15).arms(-170, 0, 20).j(-2), .6, p().h(-30, 0, 15).arms(-170, 0, 20), 1, p());
        def("fire", "On fire", "fire", "Emojis", 1600, false,
            0, p().arms(-100, 0, 0).j(0), .25, p().arms(-100, 0, 0).j(-3).rl(-30, 0, 0), .5, p().arms(-100, 0, 0).j(0), .75, p().arms(-100, 0, 0).j(-3).ll(-30, 0, 0), 1, p());
        def("heartface", "Heart", "heart", "Emojis", 1800, false,
            0, p(), .3, p().ra(-140, -30, 0).la(-140, 30, 0), .7, p().ra(-140, -30, 0).la(-140, 30, 0).h(-10, 0, 0), 1, p());

        // ===================================================== dances
        def("disco", "Disco", "dance", "Dances", 1600, true,
            0, p().ra(-160, 0, 25).la(10, 0, -10).h(-5, 10, 0), .25, p().ra(20, 0, 10).la(10, 0, -10).h(0, 0, 0).j(-1),
            .5, p().ra(-160, 0, 25).la(10, 0, -10).h(-5, 10, 0), .75, p().ra(20, 0, 10).la(10, 0, -10).h(0, 0, 0).j(-1), 1, p().ra(-160, 0, 25).la(10, 0, -10).h(-5, 10, 0));
        def("floss", "Floss", "note", "Dances", 1000, true,
            0, p().ra(20, 0, 30).la(-20, 0, 30).h(0, -10, 0), .25, p().ra(-20, 0, -15).la(20, 0, -15), .5, p().ra(20, 0, -30).la(-20, 0, -30).h(0, 10, 0),
            .75, p().ra(-20, 0, 15).la(20, 0, 15), 1, p().ra(20, 0, 30).la(-20, 0, 30).h(0, -10, 0));
        def("robot", "Robot", "chip", "Dances", 2000, true,
            0, p().ra(-90, 0, 0).la(0, 0, 0).h(0, -20, 0), .24, p().ra(-90, 0, 0).la(0, 0, 0).h(0, -20, 0), .25, p().ra(0, 0, 0).la(-90, 0, 0).h(0, 20, 0),
            .49, p().ra(0, 0, 0).la(-90, 0, 0).h(0, 20, 0), .5, p().ra(-90, 0, 90).la(-90, 0, -90).h(0, 0, 0), .74, p().ra(-90, 0, 90).la(-90, 0, -90),
            .75, p().arms(0, 0, 0).h(15, 0, 0), .99, p().arms(0, 0, 0).h(15, 0, 0), 1, p().ra(-90, 0, 0).la(0, 0, 0).h(0, -20, 0));
        def("headbang", "Headbang", "note", "Dances", 600, true,
            0, p().h(-20, 0, 0).arms(-20, 0, 10), .5, p().h(35, 0, 0).arms(-35, 0, 10).j(-1), 1, p().h(-20, 0, 0).arms(-20, 0, 10));
        def("guitar", "Air guitar", "note", "Dances", 700, true,
            0, p().la(-70, 40, 0).ra(-30, -20, 0).h(10, 15, 0), .5, p().la(-72, 40, 0).ra(-55, -20, 0).h(5, 15, 5).j(-1), 1, p().la(-70, 40, 0).ra(-30, -20, 0).h(10, 15, 0));
        def("jacks", "Jumping jacks", "bolt", "Dances", 900, true,
            0, p().arms(0, 0, 10).legs(0, 0, 0), .5, p().arms(0, 0, 165).legs(0, 0, 15).j(-4), 1, p().arms(0, 0, 10).legs(0, 0, 0));
        def("party", "Party", "gift", "Dances", 1200, true,
            0, p().arms(-165, 0, 10).h(-15, 0, 10), .25, p().arms(-165, 0, 35).h(-15, 0, -10).j(-2), .5, p().arms(-165, 0, 10).h(-15, 0, 10),
            .75, p().arms(-165, 0, 35).h(-15, 0, -10).j(-2), 1, p().arms(-165, 0, 10).h(-15, 0, 10));
        def("run", "Run in place", "wind", "Dances", 500, true,
            0, p().ra(-50, 0, 0).la(40, 0, 0).rl(40, 0, 0).ll(-40, 0, 0), .5, p().ra(40, 0, 0).la(-50, 0, 0).rl(-40, 0, 0).ll(40, 0, 0).j(-1),
            1, p().ra(-50, 0, 0).la(40, 0, 0).rl(40, 0, 0).ll(-40, 0, 0));
        def("shuffle", "Shuffle", "dance", "Dances", 800, true,
            0, p().rl(-35, 0, 10).arms(-30, 0, 15), .25, p().legs(0, 0, 0).arms(-40, 0, 20).j(-1), .5, p().ll(-35, 0, -10).arms(-30, 0, 15),
            .75, p().legs(0, 0, 0).arms(-40, 0, 20).j(-1), 1, p().rl(-35, 0, 10).arms(-30, 0, 15));
        def("chicken", "Chicken", "bird", "Funny", 700, true,
            0, p().arms(10, 0, 30).h(15, 0, 0), .5, p().arms(10, 0, 65).h(-10, 0, 0).j(-1), 1, p().arms(10, 0, 30).h(15, 0, 0));
        def("swim", "Swim", "water", "Dances", 1200, true,
            0, p().ra(-170, 0, 0).la(0, 0, 0), .25, p().ra(-90, 0, 20).la(-90, 0, -20), .5, p().ra(0, 0, 0).la(-170, 0, 0),
            .75, p().ra(-90, 0, 20).la(-90, 0, -20), 1, p().ra(-170, 0, 0).la(0, 0, 0));
        def("wiggle", "Wiggle", "dance", "Dances", 800, true,
            0, p().arms(-20, 0, 25).h(0, 0, 12).legs(0, 0, 6), .5, p().arms(-20, 0, 25).h(0, 0, -12).legs(0, 0, -6).j(-1), 1, p().arms(-20, 0, 25).h(0, 0, 12).legs(0, 0, 6));

        // 2026-12-23: more dances in the style of the pictures of the user (own animations, own names)
        smooth(def("partyqueen", "Party queen", "sparkles", "Dances", 1200, true,
            0, p().ra(-150, 0, 20).la(-40, 40, 0).h(-8, -15, 8).b(0, 10, 0), .25, p().ra(-165, 0, 5).la(-55, 45, 0).h(-8, 0, -4).j(-1), .5, p().ra(-40, -40, 0).la(-150, 0, -20).h(-8, 15, -8).b(0, -10, 0),
            .75, p().ra(-55, -45, 0).la(-165, 0, -5).h(-8, 0, 4).j(-1), 1, p().ra(-150, 0, 20).la(-40, 40, 0).h(-8, -15, 8).b(0, 10, 0)));
        smooth(def("rockstar", "Rock star", "star", "Dances", 900, true,
            0, p().la(-75, 35, 0).ra(-40, -25, 0).h(12, 10, 0).legs(0, 0, 10), .25, p().la(-75, 35, 0).ra(-62, -25, 0).h(-12, 10, 6).legs(0, 0, 10).j(-1), .5, p().la(-75, 35, 0).ra(-40, -25, 0).h(12, 10, 0).legs(0, 0, 10),
            .75, p().la(-80, 35, 0).ra(-170, 0, 20).h(-20, 0, 0).legs(0, 0, 14).j(-2), 1, p().la(-75, 35, 0).ra(-40, -25, 0).h(12, 10, 0).legs(0, 0, 10)));
        smooth(def("sideslide", "Side slide", "dance", "Dances", 1600, true,
            0, p().arms(-20, 0, 12).rl(0, 0, 22).ll(0, 0, 0).h(0, -15, 5), .2, p().arms(-60, 0, 12).legs(0, 0, 0).h(0, -5, 0).j(-1), .45, p().arms(-20, 0, 12).rl(0, 0, 0).ll(0, 0, -22).h(0, 15, -5),
            .65, p().arms(-60, 0, 12).legs(0, 0, 0).j(-1), .82, p().arms(-120, -30, 0).legs(0, 0, 4).h(-8, 0, 0), 1, p().arms(-20, 0, 12).rl(0, 0, 22).ll(0, 0, 0).h(0, -15, 5)));
        smooth(def("armpump", "Arm pump", "bolt", "Dances", 700, true,
            0, p().ra(-100, -20, 0).la(-40, 20, 0).h(8, -10, 0).rl(-12, 0, 0), .25, p().ra(-150, -10, 0).la(-20, 20, 0).h(-4, 0, 0).j(-1), .5, p().ra(-40, -20, 0).la(-100, 20, 0).h(8, 10, 0).ll(-12, 0, 0),
            .75, p().ra(-20, -20, 0).la(-150, 10, 0).h(-4, 0, 0).j(-1), 1, p().ra(-100, -20, 0).la(-40, 20, 0).h(8, -10, 0).rl(-12, 0, 0)));
        smooth(def("bananadance", "Banana dance", "dance", "Dances", 1000, true,
            0, p().arms(-10, 0, 40).h(0, 0, 14).b(0, 0, 8).legs(0, 0, 5), .25, p().arms(-10, 0, 25).h(0, 0, 0).j(1), .5, p().arms(-10, 0, 40).h(0, 0, -14).b(0, 0, -8).legs(0, 0, 5), .75, p().arms(-10, 0, 25).h(0, 0, 0).j(1),
            1, p().arms(-10, 0, 40).h(0, 0, 14).b(0, 0, 8).legs(0, 0, 5)));
        smooth(def("stayhome", "Couch shuffle", "dance", "Dances", 1400, true,
            0, p().arms(-70, -30, 0).h(5, -30, 0).b(0, -20, 0), .25, p().arms(-55, -30, 0).h(10, 0, 0).rl(-20, 0, 0).j(-1), .5, p().arms(-70, -30, 0).h(5, 30, 0).b(0, 20, 0), .75, p().arms(-55, -30, 0).h(10, 0, 0).ll(-20, 0, 0).j(-1),
            1, p().arms(-70, -30, 0).h(5, -30, 0).b(0, -20, 0)));
        smooth(def("monsterstomp", "Monster stomp", "skull", "Dances", 1200, true,
            0, p().arms(-130, 0, 35).rl(-45, 0, 8).h(-10, 0, 10), .2, p().arms(-100, 0, 25).legs(0, 0, 8).h(15, 0, 0), .5, p().arms(-130, 0, 35).ll(-45, 0, -8).h(-10, 0, -10), .7, p().arms(-100, 0, 25).legs(0, 0, 8).h(15, 0, 0),
            1, p().arms(-130, 0, 35).rl(-45, 0, 8).h(-10, 0, 10)));
        smooth(def("moneydance", "Money rain", "sparkles", "Dances", 900, true,
            0, p().ra(-80, -25, 0).la(-85, 30, 0).h(5, 12, 0), .25, p().ra(-80, 15, 0).la(-85, 30, 0).h(5, 6, 4).j(-1), .5, p().ra(-80, -25, 0).la(-85, 30, 0).h(5, 12, 0), .75, p().ra(-80, 15, 0).la(-85, 30, 0).h(5, 18, -4).j(-1),
            1, p().ra(-80, -25, 0).la(-85, 30, 0).h(5, 12, 0)));
        smooth(def("vibe", "Vibe", "note", "Dances", 1600, true,
            0, p().arms(-35, -20, 5).h(4, -12, 6).b(0, 6, 0), .25, p().arms(-55, -20, 5).h(12, 0, 0).j(1), .5, p().arms(-35, -20, 5).h(4, 12, -6).b(0, -6, 0), .75, p().arms(-55, -20, 5).h(12, 0, 0).j(1), 1, p().arms(-35, -20, 5).h(4, -12, 6).b(0, 6, 0)));
        smooth(def("holdon", "Wait a second", "clock", "Dances", 1800, true,
            0, p().ra(-90, 0, 0).la(0, 0, -12).h(0, -10, 0), .2, p().ra(-90, 25, 0).la(0, 0, -12).h(0, 15, 0), .4, p().ra(-90, -25, 0).la(0, 0, -12).h(0, -15, 0), .6, p().arms(-65, -50, 0).h(-5, 0, 8), .85, p().arms(-65, -50, 0).h(-5, 0, -8).j(-1),
            1, p().ra(-90, 0, 0).la(0, 0, -12).h(0, -10, 0)));
        smooth(def("spinstep", "Star steps", "comet", "Dances", 1200, true,
            0, p().arms(-90, 0, 80).rl(-30, 0, 12).h(0, -25, 0).b(0, -15, 0), .25, p().arms(-20, 0, 20).legs(0, 0, 0).j(-2), .5, p().arms(-90, 0, 80).ll(-30, 0, -12).h(0, 25, 0).b(0, 15, 0), .75, p().arms(-20, 0, 20).legs(0, 0, 0).j(-2),
            1, p().arms(-90, 0, 80).rl(-30, 0, 12).h(0, -25, 0).b(0, -15, 0)));
        smooth(def("penguin", "Penguin walk", "snow", "Funny", 900, true,
            0, p().arms(0, 0, 28).h(0, 0, 12).rl(-14, 0, 4).b(0, 0, 5), .5, p().arms(0, 0, 40).h(0, 0, -12).ll(-14, 0, -4).b(0, 0, -5), 1, p().arms(0, 0, 28).h(0, 0, 12).rl(-14, 0, 4).b(0, 0, 5)));

        // 2026-12-20: more in the style the user showed (own animations)
        def("sad", "Sad", "cry", "Emojis", 2600, false,
            0, p(), .25, p().h(35, 0, 0).arms(8, 0, 3).j(1), .8, p().h(38, 0, 5).arms(8, 0, 3).j(1), 1, p());
        def("shocked", "Shocked", "wow", "Emojis", 1600, false,
            0, p(), .12, p().arms(-140, 0, 45).h(-25, 0, 0).j(-3), .3, p().arms(-130, 0, 40).h(-20, 0, 0).rl(-15, 0, 0), .8, p().arms(-130, 0, 40).h(-20, 0, 0), 1, p());
        def("dab", "Dab", "cool", "Funny", 1500, false,
            0, p(), .25, p().la(-125, 0, -55).ra(-95, -65, 0).h(35, 40, 0), .75, p().la(-125, 0, -55).ra(-95, -65, 0).h(35, 40, 0), 1, p());
        def("pointlaugh", "Point and laugh", "laugh", "Funny", 2200, false,
            0, p().ra(-90, 0, 0), .15, p().ra(-90, 0, 0).la(-30, 30, 0).h(-20, 0, 6).j(-1), .3, p().ra(-90, 0, 0).la(-30, 30, 0).h(-25, 0, -6),
            .45, p().ra(-90, 0, 0).la(-30, 30, 0).h(-20, 0, 6).j(-1), .6, p().ra(-90, 0, 0).la(-30, 30, 0).h(-25, 0, -6), 1, p());
        def("cheer", "Cheer", "sparkles", "Gestures", 1800, false,
            0, p(), .2, p().arms(-170, 0, 25).j(-4), .4, p().arms(-150, 0, 10), .6, p().arms(-170, 0, 25).j(-4), .8, p().arms(-150, 0, 10), 1, p());
        def("kneel", "Kneel", "crown", "Gestures", 2600, false,
            0, p(), .3, p().rl(-90, 0, 0).ll(0, 0, 0).h(25, 0, 0).arms(-20, 0, 5).j(5), .8, p().rl(-90, 0, 0).ll(0, 0, 0).h(25, 0, 0).arms(-20, 0, 5).j(5), 1, p());

        // ===================================================== funny
        def("loser", "Loser L", "L", "Funny", 1400, true,
            0, p().ra(-150, -40, -10).h(-5, 0, 0).rl(-30, 0, 0), .25, p().ra(-150, -40, -10).h(-5, 0, 0).j(-2),
            .5, p().ra(-150, -40, -10).h(-5, 0, 0).ll(-30, 0, 0), .75, p().ra(-150, -40, -10).h(-5, 0, 0).j(-2), 1, p().ra(-150, -40, -10).h(-5, 0, 0).rl(-30, 0, 0));
        def("zombie", "Zombie", "skull", "Funny", 2400, true,
            0, p().arms(-90, 0, 0).h(10, 0, 10), .5, p().arms(-85, 0, 0).h(10, 0, -10), 1, p().arms(-90, 0, 0).h(10, 0, 10));
        def("hero", "Hero", "cape", "Funny", 2000, false,
            0, p(), .3, p().ra(-180, 0, 0).la(0, 0, -20).h(-15, 0, 0).j(-3), .8, p().ra(-180, 0, 0).la(0, 0, -20).h(-15, 0, 0).j(-3), 1, p());
        def("rage", "Rage", "fire", "Funny", 1200, false,
            0, p().arms(-160, 0, 20), .1, p().arms(-160, 0, 35).h(-20, 0, 0), .2, p().arms(-160, 0, 20), .3, p().arms(-160, 0, 35).h(-20, 0, 0).j(-2),
            .4, p().arms(-160, 0, 20), .5, p().arms(-160, 0, 35).h(-20, 0, 0), .6, p().arms(-160, 0, 20).j(-2), .8, p().arms(-160, 0, 35), 1, p());
        def("bored", "Bored", "clock", "Funny", 1600, true,
            0, p().arms(-65, -50, 0).h(10, 0, 10).rl(0, 0, 0), .5, p().arms(-65, -50, 0).h(10, 0, 10).rl(-15, 0, 0), 1, p().arms(-65, -50, 0).h(10, 0, 10).rl(0, 0, 0));
        def("meditate", "Meditate", "atom", "Funny", 4000, true,
            0, p().arms(-25, 0, 35).h(15, 0, 0), .5, p().arms(-25, 0, 38).h(15, 0, 0).j(-1), 1, p().arms(-25, 0, 35).h(15, 0, 0));
        def("helicopter", "Helicopter", "wind", "Funny", 600, true,
            0, p().ra(-40, 0, 90).la(40, 0, -90), .5, p().ra(40, 0, 90).la(-40, 0, -90).j(-1), 1, p().ra(-40, 0, 90).la(40, 0, -90));
        def("victory", "Victory", "star", "Funny", 1800, false,
            0, p(), .2, p().arms(-160, 0, 25).j(-4), .4, p().arms(-160, 0, 25), .6, p().arms(-160, 0, 25).j(-4), .8, p().arms(-160, 0, 25), 1, p());
        def("flex", "Flex", "bolt", "Funny", 1600, false,
            0, p(), .25, p().arms(-150, 0, 60).h(-10, 0, 0), .5, p().arms(-140, 0, 70).h(-10, 0, 0).j(-1), .75, p().arms(-150, 0, 60).h(-10, 0, 0), 1, p());
        def("ghost", "Boo", "ghost", "Funny", 1400, false,
            0, p(), .3, p().arms(-120, 0, 0).h(-10, 0, 0).j(-3), .7, p().arms(-120, 0, 0).h(-10, 0, 0).j(-3), 1, p());
    }

    // ---------------------------------------------------------------- lists for the menu
    static List<Built> builtins() { return BUILTIN; }

    static Config.EmoteCfg cfg() { return Config.get().emotes; }

    /** Every emote: built-in first, then your own. */
    static List<Config.EmoteDef> all() {
        List<Config.EmoteDef> l = new ArrayList<>();
        for (Built b : BUILTIN) l.add(b.d);
        l.addAll(cfg().custom);
        return l;
    }

    static String catOf(Config.EmoteDef d) {
        for (Built b : BUILTIN) if (b.d == d) return b.cat;
        return "My emotes";
    }

    static boolean isCustom(Config.EmoteDef d) { return cfg().custom.contains(d); }

    // ---------------------------------------------------------------- the wheel (8 places)
    static final int WHEEL = 9;   // user 2026-12-20: 9 places

    static List<String> wheel() {
        List<String> w = cfg().wheel;
        if (w == null) { cfg().wheel = w = new ArrayList<>(); }
        while (w.size() < WHEEL) w.add("");
        while (w.size() > WHEEL) w.remove(w.size() - 1);
        return w;
    }

    static Config.EmoteDef byId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (Config.EmoteDef d : all()) if (id.equals(d.id)) return d;
        return null;
    }

    /** Which wheel place has this emote (-1 = not on the wheel). */
    static int wheelSlot(Config.EmoteDef d) { return d == null ? -1 : wheel().indexOf(d.id); }

    static void putOnWheel(Config.EmoteDef d, int slot) {
        List<String> w = wheel();
        int old = w.indexOf(d.id);
        if (old >= 0) w.set(old, "");
        w.set(slot, d.id);
        Config.save();
    }

    static void takeOffWheel(Config.EmoteDef d) {
        List<String> w = wheel();
        int i = w.indexOf(d.id);
        if (i >= 0) { w.set(i, ""); Config.save(); }
    }

    /** A copy of an emote as your own one (to change it). */
    static Config.EmoteDef copy(Config.EmoteDef src) {
        Config.EmoteDef d = new Config.EmoteDef();
        d.id = "my" + System.currentTimeMillis();
        d.name = src == null ? "New emote" : src.name + " (mine)";
        d.emoji = src == null ? "smile" : src.emoji;
        d.ms = src == null ? 2000 : src.ms;
        d.loop = src != null && src.loop;
        if (src == null) { float[] a = p().v.clone(); a[0] = 0; float[] b = p().v.clone(); b[0] = 1; d.frames.add(a); d.frames.add(b); }
        else for (float[] f : src.frames) d.frames.add(f.clone());
        cfg().custom.add(d);
        Config.save();
        return d;
    }

    // ---------------------------------------------------------------- playing
    private static Config.EmoteDef playing;
    private static long start, stopAt, moveSince;
    /** Moving this long without a break stops the emote. */
    private static final long MOVE_STOP_MS = 500;
    /** The server knows about the emote that plays now. */
    private static boolean sent;
    /** Somebody with the mod is near you: your emote goes out once, also when he comes while it is already playing. */
    static void sendOnce() {
        if (playing == null || sent || stopAt != 0) return;
        sent = true;
        com.google.gson.JsonObject o = toServer(playing);
        o.addProperty("age", System.currentTimeMillis() - start);
        OnlineCounter.sendEmote(o);
    }
    private static CameraType prevCam;
    private static boolean camChanged;
    private static final long FADE = 160;

    public static boolean active() { return playing != null; }

    static Config.EmoteDef current() { return playing; }

    public static void play(Config.EmoteDef d) {
        if (!enabled() || d == null || d.frames.isEmpty()) return;
        if (!d.loop && d.ms < MIN_MS) { d.ms = MIN_MS; Config.save(); }   // user 2026-12-21: every emote at least 5 s
        Minecraft mc = Minecraft.getInstance();
        playing = d; start = System.currentTimeMillis(); stopAt = 0; moveSince = 0;
        sent = OnlineCounter.isOwner();
        if (sent) OnlineCounter.sendEmote(toServer(d));   // the others: OnlineCounter.emoteTick, as soon as somebody with the mod is near
        if (cfg().frontView && !camChanged) {
            prevCam = mc.options.getCameraType();
            if (prevCam != CameraType.THIRD_PERSON_FRONT) { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); camChanged = true; }
        }
    }

    public static void stop() {
        if (playing != null && stopAt == 0) stopAt = System.currentTimeMillis();
    }

    private static void finish() {
        // a one-time emote that ran to its end needs no message: the server knows how long it is
        if (playing != null && sent && (playing.loop || System.currentTimeMillis() - start < playing.ms || OnlineCounter.isOwner())) {
            com.google.gson.JsonObject off = new com.google.gson.JsonObject(); off.addProperty("on", false); OnlineCounter.sendEmote(off);
        }
        sent = false;
        playing = null; stopAt = 0;
        Minecraft mc = Minecraft.getInstance();
        if (camChanged && prevCam != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) mc.options.setCameraType(prevCam);
        camChanged = false; prevCam = null;
    }

    /** Every tick: moving, jumping or hitting ends the emote; a one-time emote ends by itself. */
    public static void tick(Minecraft mc) {
        if (playing == null) return;
        if (mc.player == null || mc.level == null) { finish(); return; }
        long now = System.currentTimeMillis();
        if (stopAt != 0) { if (now - stopAt > FADE) finish(); return; }
        var o = mc.options;
        // walking or jumping for half a second ends every emote (user 2026-12-22) - a short tap does not
        boolean free = V.screen(mc) == null;
        boolean moving = free && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown());
        if (!moving) moveSince = 0;
        else if (moveSince == 0) moveSince = now;
        else if (now - moveSince >= MOVE_STOP_MS) { stop(); return; }
        // hitting or using an item ends it after the first 5 seconds
        if (now - start >= MIN_MS && free && (o.keyAttack.isDown() || o.keyUse.isDown())) { stop(); return; }
        if (!playing.loop && now - start > Math.max(200, playing.ms)) stop();
    }

    // ---------------------------------------------------------------- previews in the menu (your skin plays an emote)
    /** Set right before a menu skin is drawn: that skin plays this emote (loops). */
    private static Config.EmoteDef pendingPreview;
    private static long pendingStart;
    /** render state of a menu skin -> {emote, start time} (the model is posed later in the frame) */
    private static final java.util.Map<Object, Object[]> PREVIEW = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    static void preview(Config.EmoteDef d, long start) { pendingPreview = d; pendingStart = start; }

    /** Called by SelfStateMixin while the menu skin's render state is made. */
    public static void tagPreview(Object state) {
        if (pendingPreview != null) PREVIEW.put(state, new Object[]{pendingPreview, pendingStart});
    }

    static boolean hasPreview(Object state) { return !PREVIEW.isEmpty() && PREVIEW.containsKey(state); }

    /** The emote page is open (for the blur behind it). */
    public static boolean menuOpen(Object screen) { return screen instanceof EmoteScreen; }

    public static boolean any() { return playing != null || !PREVIEW.isEmpty() || !REMOTES.isEmpty(); }
    /** Something to draw above a head. */
    static boolean showing() { return playing != null || !REMOTES.isEmpty(); }

    // ---------------------------------------------------------------- the emotes of the other players with the mod
    /** An emote another player plays (from the online server), with the local start time. end = when it was stopped, 0 = it still plays. */
    static final class Remote {
        final Config.EmoteDef d; final long start; volatile long end;
        Remote(Config.EmoteDef d, long start) { this.d = d; this.start = start; }
        /** 0 = nothing to see, 1 = the full pose: softly in and out. */
        float weight(long now) {
            float w = Math.min(1f, (now - start) / (float) FADE);
            if (!d.loop) w = Math.min(w, 1f - Math.max(0f, (now - start - Math.max(200, d.ms)) / (float) FADE));
            if (end != 0) w = Math.min(w, 1f - (now - end) / (float) FADE);
            return Math.max(0f, w);
        }
    }
    /** lower case name -> emote */
    private static final java.util.Map<String, Remote> REMOTES = new java.util.concurrent.ConcurrentHashMap<>();
    /** render state of another player -> his emote (the game uses the same state object for different players) */
    private static final java.util.Map<Object, Remote> REMOTE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** From OnlineCounter: everything the others play right now. Who is not in it any more stops softly. */
    static void setRemotes(java.util.Map<String, Remote> now) {
        if (now.isEmpty() && REMOTES.isEmpty()) return;
        long t = System.currentTimeMillis();
        for (java.util.Map.Entry<String, Remote> e : REMOTES.entrySet()) {
            if (now.containsKey(e.getKey())) continue;
            Remote r = e.getValue();
            if (r.end == 0) r.end = t;
            else if (t - r.end > 1000) REMOTES.remove(e.getKey(), r);
        }
        for (java.util.Map.Entry<String, Remote> e : now.entrySet()) {
            Remote old = REMOTES.get(e.getKey()), r = e.getValue();
            if (old != null && old.end == 0 && old.d.id.equals(r.d.id) && Math.abs(old.start - r.start) < 1500) continue;   // the same one: no jump
            REMOTES.put(e.getKey(), r);
        }
    }

    private static Remote remoteOf(String name) {
        if (name == null || REMOTES.isEmpty()) return null;
        Remote r = REMOTES.get(name.toLowerCase(java.util.Locale.ROOT));
        return r == null || System.currentTimeMillis() > r.start + 5 && r.weight(System.currentTimeMillis()) <= 0f ? null : r;
    }

    /** Called by SelfStateMixin for other players: the render state gets the emote of this player. */
    public static void tagRemote(Object state, String name) {
        Remote r = remoteOf(name);
        if (r != null) REMOTE.put(state, r);
        else if (!REMOTE.isEmpty()) REMOTE.remove(state);
    }
    /** The definition for an emote id, or the frames the player sent (own emotes). Null when something in it is wrong. */
    static Config.EmoteDef fromServer(com.google.gson.JsonObject o) {
        String id = o.has("id") ? o.get("id").getAsString() : "";
        Config.EmoteDef d = null;
        for (Built b : BUILTIN) if (b.d.id.equals(id)) d = b.d;
        if (d == null && o.has("frames")) {
            d = new Config.EmoteDef();
            d.id = id; d.name = o.has("name") ? o.get("name").getAsString() : "Emote";
            d.ms = Math.max(200, Math.min(120_000, o.has("ms") ? o.get("ms").getAsInt() : 2000));
            d.emoji = o.has("emoji") ? o.get("emoji").getAsString() : "";
            if (d.emoji.length() > 24) d.emoji = "";
            d.loop = o.has("loop") && o.get("loop").getAsBoolean();
            for (com.google.gson.JsonElement e : o.getAsJsonArray("frames")) {
                com.google.gson.JsonArray a = e.getAsJsonArray();
                if (a.size() != LEN + 1 || d.frames.size() >= 60) return null;
                float[] f = new float[LEN + 1];
                for (int i = 0; i < f.length; i++) {
                    float v = a.get(i).getAsFloat();
                    f[i] = Float.isFinite(v) ? Math.max(-KEEP, Math.min(KEEP, v)) : 0f;
                }
                f[1 + JUMP] = f[1 + JUMP] == KEEP ? 0f : Math.max(-16f, Math.min(16f, f[1 + JUMP]));   // nobody flies away
                d.frames.add(f);
            }
            if (d.frames.isEmpty()) return null;
        }
        return d;
    }

    /** What the game sends when an emote starts (built-in: only the id; own emotes: all frames). */
    static com.google.gson.JsonObject toServer(Config.EmoteDef d) {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("on", true);
        o.addProperty("id", d.id);
        o.addProperty("ms", d.ms); o.addProperty("loop", d.loop);   // the server switches it off by itself after that
        if (isCustom(d)) {
            o.addProperty("name", d.name);
            if (d.emoji != null && !d.emoji.isEmpty()) o.addProperty("emoji", d.emoji);
            com.google.gson.JsonArray fr = new com.google.gson.JsonArray();
            for (float[] f : d.frames) { com.google.gson.JsonArray a = new com.google.gson.JsonArray(); for (float v : f) a.add(v); fr.add(a); }
            o.add("frames", fr);
        }
        return o;
    }

    /** Called after Minecraft posed a humanoid model: your own player (or a menu preview skin) gets the emote pose. */
    public static void apply(HumanoidModel<?> m, HumanoidRenderState s) {
        Object[] pv = PREVIEW.isEmpty() ? null : PREVIEW.get(s);
        Config.EmoteDef d;
        long now = System.currentTimeMillis(), st;
        float w;
        Remote rm = pv != null || REMOTE.isEmpty() ? null : REMOTE.get(s);
        if (rm != null) {   // another player
            d = rm.d;
            st = rm.start;
            w = rm.weight(now);
        } else if (pv != null) {
            d = (Config.EmoteDef) pv[0];
            st = (Long) pv[1];
            long len = Math.max(300, d.ms) + 400;   // previews always repeat (with a short rest between)
            long el = (now - st) % len;
            if (el > Math.max(300, d.ms)) el = Math.max(300, d.ms);
            now = st + el;
            w = 1f;
        } else {
            d = playing;
            if (d == null || !SelfArmor.isMine(s)) return;
            st = start;
            w = Math.min(1f, (now - start) / (float) FADE);
            if (stopAt != 0) w = Math.min(w, 1f - Math.min(1f, (now - stopAt) / (float) FADE));
        }
        if (w <= 0f) return;
        w = w * w * (3 - 2 * w);
        float[] pose = sample(d, now - st);
        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (int i = 0; i < 6; i++) {
            ModelPart pt = parts[i];
            float x = pose[1 + i * 3], y = pose[2 + i * 3], z = pose[3 + i * 3];
            if (x != KEEP) pt.xRot = lerp(pt.xRot, (float) Math.toRadians(x), w);
            if (y != KEEP) pt.yRot = lerp(pt.yRot, (float) Math.toRadians(y), w);
            if (z != KEEP) pt.zRot = lerp(pt.zRot, (float) Math.toRadians(z), w);
        }
        float jump = pose[1 + JUMP] * w;
        if (jump != 0f) for (ModelPart pt : parts) pt.y += jump;
    }

    /** The pose at this time (ms since the start), smoothly between the frames. */
    static float[] sample(Config.EmoteDef d, long ms) {
        List<float[]> fr = d.frames;
        float[] out = new float[LEN + 1];
        if (fr.isEmpty()) { java.util.Arrays.fill(out, KEEP); out[1 + JUMP] = 0; return out; }
        float u = d.ms <= 0 ? 1f : ms / (float) d.ms;
        u = d.loop ? u - (float) Math.floor(u) : Math.min(1f, u);
        float[] a = fr.get(0), b = fr.get(fr.size() - 1);
        for (int i = 0; i + 1 < fr.size(); i++) {
            if (u >= fr.get(i)[0] && u <= fr.get(i + 1)[0]) { a = fr.get(i); b = fr.get(i + 1); break; }
        }
        float span = b[0] - a[0];
        float k = span <= 0 ? 0f : Math.max(0f, Math.min(1f, (u - a[0]) / span));
        k = k * k * (3 - 2 * k);
        for (int i = 1; i <= LEN; i++) {
            float va = a.length > i ? a[i] : KEEP, vb = b.length > i ? b[i] : KEEP;
            out[i] = va == KEEP && vb == KEEP ? KEEP : va == KEEP ? vb : vb == KEEP ? va : va + (vb - va) * k;
        }
        if (out[1 + JUMP] == KEEP) out[1 + JUMP] = 0;
        return out;
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    // ---------------------------------------------------------------- emoji above the head
    static void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!cfg().bubble || mc.player == null || mc.level == null || V.hideGui(mc) || !WorldView.ready()) return;
        long now = System.currentTimeMillis();
        if (playing != null && !mc.options.getCameraType().isFirstPerson())
            bubble(g, mc, playing.emoji, mc.player.getX(), mc.player.getY() + mc.player.getBbHeight() + 0.75, mc.player.getZ(), start,
                stopAt != 0 ? 1f - Math.min(1f, (now - stopAt) / (float) FADE) : 1f);
        if (REMOTES.isEmpty()) return;
        float pt = V.partial(mc);
        net.minecraft.world.phys.Vec3 cam = V.camPos(mc);
        for (net.minecraft.world.entity.player.Player p : mc.level.players()) {
            Remote r = p == mc.player ? null : remoteOf(p.getGameProfile().name());
            if (r == null || p.isInvisible()) continue;
            net.minecraft.world.phys.Vec3 at = p.getPosition(pt);
            double y = at.y + p.getBbHeight() + 1.0, dist = Math.sqrt(cam.distanceToSqr(at.x, y, at.z));   // above the name
            if (dist > 48 || !ModIcons.visible(mc, p, at.x, at.y + p.getBbHeight() + 0.5, at.z)) continue;   // never through walls
            bubble(g, mc, r.d.emoji, at.x, y, at.z, r.start, r.weight(now) * (float) Math.min(1.0, 5.0 / Math.max(1.0, dist)));
        }
    }

    /** One emoji at this place of the world, fade = its size (0 - 1). */
    private static void bubble(GuiGraphics g, Minecraft mc, String emoji, double wx, double wy, double wz, long start, float fade) {
        if (emoji == null || emoji.isEmpty()) return;
        double[] sp = WorldView.toScreen(wx, wy, wz, g.guiWidth(), g.guiHeight());
        if (sp == null) return;        long t = System.currentTimeMillis() - start;
        float pop = Math.min(1f, t / 220f);
        pop = 1f + 0.25f * (float) Math.sin(pop * Math.PI) * (1f - pop) + (pop < 1f ? pop - 1f : 0f);
        float size = 22f * pop * fade;
        if (size < 1f) return;
        float bob = (float) Math.sin(t / 300.0) * 1.5f;
        float x = (float) sp[0], y = (float) sp[1] + bob;
        if (Emoji.has(emoji)) Emoji.draw(g, emoji, x - size / 2f, y - size, size);
        else {
            String s = emoji.length() > 3 ? emoji.substring(0, 3) : emoji;
            g.pose().pushMatrix();
            g.pose().translate(x, y - size / 2f);
            g.pose().scale(2.5f * pop * fade, 2.5f * pop * fade);
            g.drawString(mc.font, s, -mc.font.width(s) / 2, -4, 0xFF3DDC5A, true);
            g.pose().popMatrix();
        }
    }
}
