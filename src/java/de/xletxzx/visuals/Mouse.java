package de.xletxzx.visuals;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Mouse buttons for our own menus. Asking only once per frame "is the button held right now?" misses very short
 * clicks (touchpad tap, low FPS). So every press is also counted (MouseClickMixin) and never gets lost.
 */
public final class Mouse {
    private Mouse() {}

    private static volatile int left, right;
    private static volatile long lastLeft;

    static void press(boolean isLeft) {
        if (isLeft) { left++; lastLeft = System.currentTimeMillis(); } else right++;
    }

    /** The left button was pressed a moment ago. */
    public static boolean justClicked() { return System.currentTimeMillis() - lastLeft < 300; }

    /** Every screen that asks for a button has its own one of these and calls down() once per frame. */
    public static final class Poll {
        private final int button;
        private int seen, up = 2;      // up = how many calls the button has been free
        private long last;

        public Poll(int button) { this.button = button; }

        public boolean down() {
            long w = V.window(Minecraft.getInstance()), now = System.currentTimeMillis();
            boolean held = w != 0 && GLFW.glfwGetMouseButton(w, button) == GLFW.GLFW_PRESS;
            int c = button == 0 ? left : right;
            if (now - last > 1000) { seen = c; up = 2; }   // not asked for a while: old clicks belong to another screen
            last = now;
            boolean missed = c != seen && up >= 2;          // pressed and released between two frames
            seen = c;
            if (held || missed) { up = 0; return true; }
            if (up < 2) up++;
            return false;
        }
    }
}
