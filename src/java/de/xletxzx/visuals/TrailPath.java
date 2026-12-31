package de.xletxzx.visuals;

/**
 * The way of the mouse for the Mouse Trail: only numbers, nothing of Minecraft in here (so it can be checked without the game).
 * Remembers where the mouse was and turns that into a soft curve.
 */
final class TrailPath {
    static final int MAX = 256;
    private final float[] x = new float[MAX], y = new float[MAX];
    private final long[] at = new long[MAX];   // milliseconds
    private int first, count;

    // the finished curve, newest point first
    final float[] px = new float[MAX], py = new float[MAX], age = new float[MAX];   // age: 0 = at the mouse, 1 = gone
    int n;

    void clear() { count = 0; n = 0; }

    private int i(int k) { return (first + k) % MAX; }   // k = 0: the oldest one

    /** The mouse is here now. Returns how far it went since the last point. */
    float add(float mx, float my, long now) {
        if (count == 0) { put(mx, my, now); return 0; }
        int l = i(count - 1);
        float d = (float) Math.hypot(mx - x[l], my - y[l]);
        if (d < 0.6f) return 0;
        if (now - at[l] > 150) put(x[l], y[l], now - 16);   // it rested: the line starts new from here, the old one has faded out
        put(mx, my, now);
        return d;
    }

    private void put(float mx, float my, long now) {
        if (count == MAX) { first = (first + 1) % MAX; count--; }
        int k = i(count++);
        x[k] = mx; y[k] = my; at[k] = now;
    }

    /** Builds the curve from the mouse back to the end of the trail. life = how long a point is seen (ms), max = most pieces. */
    void build(float mx, float my, long now, float life, int max) {
        n = 0;
        while (count > 1 && now - at[i(1)] > life) { first = (first + 1) % MAX; count--; }   // one old point stays, so the end glides
        if (count < 1) return;
        // 0 = the mouse itself, then the points from new to old
        int m = count + 1;
        float len = 0;
        for (int k = 1; k < m; k++) len += dist(k - 1, k, mx, my);
        if (len < 1f) return;
        int want = Math.max(4, Math.min(Math.min(max, MAX) - 1, Math.round(len / 3f)));
        float step = len / want, need = 0, done = 0;
        int k = 1;
        float d = dist(0, 1, mx, my);
        for (int s = 0; s <= want; s++, need += step) {
            while (k < m - 1 && done + d < need) { done += d; k++; d = dist(k - 1, k, mx, my); }
            float t = d <= 0 ? 0 : Math.max(0, Math.min(1, (need - done) / d));
            int a = Math.max(0, k - 2), b = k - 1, c = k, e = Math.min(m - 1, k + 1);
            float g = (gone(b, now, life) * (1 - t) + gone(c, now, life) * t);
            if (g >= 1f) {   // the end of the trail lies inside this piece
                if (n > 0 && age[n - 1] < 1f) set(a, b, c, e, t, 1f, mx, my);
                break;
            }
            set(a, b, c, e, t, g, mx, my);
        }
    }

    private void set(int a, int b, int c, int e, float t, float g, float mx, float my) {
        px[n] = curve(gx(a, mx), gx(b, mx), gx(c, mx), gx(e, mx), t);
        py[n] = curve(gy(a, my), gy(b, my), gy(c, my), gy(e, my), t);
        age[n++] = g;
    }

    private float gx(int k, float mx) { return k == 0 ? mx : x[i(count - k)]; }
    private float gy(int k, float my) { return k == 0 ? my : y[i(count - k)]; }
    private float gone(int k, long now, float life) { return k == 0 ? 0 : Math.max(0, (now - at[i(count - k)]) / life); }
    private float dist(int a, int b, float mx, float my) { return (float) Math.hypot(gx(a, mx) - gx(b, mx), gy(a, my) - gy(b, my)); }

    /** Catmull-Rom: a round line through b and c. */
    private static float curve(float a, float b, float c, float e, float t) {
        float t2 = t * t, t3 = t2 * t;
        return 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - e) * t2 + (3 * b - a - 3 * c + e) * t3);
    }
}
