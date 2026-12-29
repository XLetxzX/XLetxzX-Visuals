package de.xletxzx.visuals.menu;

/**
 * Background "Frost Night" (user 2026-12-28): a nearly black winter night. Snow and icicles hang at the top edge, a cold
 * light shines down in the middle, stars twinkle in it, fine snow falls and a little violet glows at the bottom.
 * Only numbers and rectangles, so it is the same in every Minecraft version.
 */
final class FrostNight {
    private FrostNight() {}

    /** A rectangle with colour a at the top and b at the bottom (ARGB). */
    interface Fill { void rect(int x1, int y1, int x2, int y2, int a, int b); }

    private static float hash(int n) {
        int x = n * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        x ^= (x >>> 16);
        return (x & 0xFFFF) / 65535f;
    }

    private static int col(double a, int rgb) { return ((int) Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }

    static void draw(int w, int h, double sec, Fill f) {
        f.rect(0, 0, w, h, 0xFF06070C, 0xFF0B0A13);
        // light from above (strongest in the middle), violet from below, a breath of green at the left: soft columns
        double breathe = 0.9 + 0.1 * Math.sin(sec * 0.7);
        int step = Math.max(2, w / 160);
        for (int x = 0; x < w; x += step) {
            double u = (x + step / 2.0) / w, m = (u - 0.5) / 0.17, wide = (u - 0.5) / 0.36;
            int x2 = Math.min(w, x + step);
            double top = (92 * Math.exp(-m * m) + 40 * Math.exp(-wide * wide)) * breathe;
            f.rect(x, 0, x2, (int) (h * (0.30 + 0.16 * Math.exp(-wide * wide))), col(top, 0xA9C6E6), col(0, 0xA9C6E6));
            double v = (u - 0.72 - 0.05 * Math.sin(sec * 0.13)) / 0.26;
            f.rect(x, h * 55 / 100, x2, h, col(0, 0x5A46C8), col(58 * Math.exp(-v * v), 0x5A46C8));
            double g = (u - 0.02) / 0.10;
            if (g < 2.5) {
                double a = 26 * Math.exp(-g * g);
                f.rect(x, h / 5, x2, h / 2, col(0, 0x2FA08C), col(a, 0x2FA08C));
                f.rect(x, h / 2, x2, h * 4 / 5, col(a, 0x2FA08C), col(0, 0x2FA08C));
            }
        }
        // small stars, more of them near the light
        for (int i = 0; i < 70; i++) {
            float r = hash(i + 700);
            double u = i % 2 == 0 ? r : 0.5 + (r - 0.5) * 0.55;
            int x = (int) (u * w), y = (int) (hash(i + 800) * h * (i % 2 == 0 ? 0.95 : 0.4));
            dot(f, x, y, 1, 70 + 60 * Math.sin(sec * 1.4 + i * 1.9), 0xDDE8FF);
        }
        // the bright ones with four rays
        int unit = Math.max(1, Math.round(h / 360f));
        for (int i = 0; i < 16; i++) {
            double s = 0.5 + 0.5 * Math.sin(sec * (0.8 + hash(i + 7) * 0.9) + hash(i) * 6.28);
            double u = i < 10 ? 0.5 + (hash(i + 400) - 0.5) * 0.42 : hash(i + 400);
            int x = (int) (u * w), y = (int) (h * (0.05 + hash(i + 500) * (i < 10 ? 0.24 : 0.8)));
            int len = (int) Math.round((2 + 3 * hash(i + 60)) * unit * (0.5 + 0.5 * s));
            for (int k = 1; k <= len; k++) {
                double a = 200 * s * (1 - k / (len + 1.0));
                dot(f, x - k, y, 1, a, 0xDCEBFF); dot(f, x + k, y, 1, a, 0xDCEBFF);
                dot(f, x, y - k, 1, a, 0xDCEBFF); dot(f, x, y + k, 1, a, 0xDCEBFF);
            }
            dot(f, x, y, 1, 90 + 165 * s, 0xFFFFFF);
        }
        // fine snow, three distances; between two pixels it is shared, so it glides
        for (int i = 0; i < 75; i++) {
            int far = i % 3;
            double speed = h * (0.022 + 0.018 * far + 0.012 * hash(i + 9)), y = (hash(i + 50) * h + sec * speed) % h;
            double x = hash(i + 20) * w + Math.sin(sec * (0.35 + 0.3 * hash(i + 31)) + i) * w * 0.012;
            snow(f, x, y, far == 2 ? unit + 1 : unit, 70 + 55 * far);
        }
        ice(w, h, sec, f);
    }

    private static void dot(Fill f, int x, int y, int size, double alpha, int rgb) {
        if (alpha < 3) return;
        int c = col(alpha, rgb);
        f.rect(x, y, x + size, y + size, c, c);
    }

    private static void snow(Fill f, double x, double y, int size, double alpha) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double q = y - yi;
        int a = col(alpha * (1 - q), 0xEAF2FF), b = col(alpha * q, 0xEAF2FF), full = col(alpha, 0xEAF2FF);
        f.rect(xi, yi, xi + size, yi + 1, a, a);
        if (size > 1) f.rect(xi, yi + 1, xi + size, yi + size, full, full);
        f.rect(xi, yi + size, xi + size, yi + size + 1, b, b);
    }

    /** Snow along the top edge and icicles of different length under it; now and then one of them glints. */
    private static void ice(int w, int h, double sec, Fill f) {
        int cap = Math.max(2, h / 130), i = 0;
        for (int x = 0; x < w; x += 2) {
            int y = cap + (int) Math.round((Math.sin(x * 0.045) + Math.sin(x * 0.113 + 2)) * cap * 0.35);
            f.rect(x, 0, Math.min(w, x + 2), Math.max(1, y), 0xE6F4F8FF, 0xC8C2D3EA);
        }
        for (double x = 1; x < w; i++) {
            float r = hash(i + 1500);
            int half = Math.max(1, Math.round(h / 240f * (0.6f + hash(i + 1600))));
            int len = (int) (h * (0.012 + 0.055 * r * r)) + 2;
            int cx = (int) x + half;
            double glint = Math.max(0, Math.sin(sec * 0.9 + i * 2.3) - 0.9) * 10;
            for (int k = -half; k <= half; k++) {
                int l = (int) (len * (1 - Math.abs(k) / (half + 1.0)));
                if (l < 1) continue;
                f.rect(cx + k, cap - 1, cx + k + 1, cap - 1 + l, col(k <= 0 ? 215 : 160, 0xE4EFFF), col(k <= 0 ? 95 : 55, 0x9DBCE4));
            }
            if (glint > 0) dot(f, cx, cap - 1 + len, 1, 255 * glint, 0xFFFFFF);
            x += half * 2 + 1 + h / 90.0 * hash(i + 1700) * 2.2;
        }
    }
}