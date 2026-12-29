package de.xletxzx.visuals;

/**
 * The cloth of one cape (only numbers, no Minecraft): a chain of points at your back that stays where it is in the world
 * while you move. It is moved in small steps of the same length, so it looks the same with 30 and with 500 FPS.
 * Body frame: x = to your right, y = up along your back, z = behind you, in blocks, 0 = where the cape hangs.
 */
final class Cloth {
    static final int N = 16;                  // pieces
    static final float SEG = 1f / N;          // a cape is 16 pixels = 1 block long
    private static final float H = 1f / 120;  // one step in seconds
    private static final float GRAVITY = 14f, AIR = 3.4f, BACK = 0.125f;   // BACK: from the middle of the body to the cape
    private static final float SOFT = 1 - (float) Math.exp(-H / 0.07f);

    final float[] x = new float[N + 1], y = new float[N + 1], z = new float[N + 1];
    private final float[] ox = new float[N + 1], oy = new float[N + 1], oz = new float[N + 1];   // one step ago
    private final float[] px = new float[N + 1], py = new float[N + 1], pz = new float[N + 1];   // for soft pictures between two steps
    /** What is drawn. */
    final float[] dx = new float[N + 1], dy = new float[N + 1], dz = new float[N + 1];
    private float rest, time, moveR, moveU, moveB, turn, vr, vu, vb, vt, phase, speed;

    Cloth() { reset(); }

    /** Hanging down, still. */
    void reset() {
        for (int i = 0; i <= N; i++) {
            x[i] = ox[i] = px[i] = dx[i] = 0;
            y[i] = oy[i] = py[i] = dy[i] = -i * SEG;
            z[i] = oz[i] = pz[i] = dz[i] = wall(i);
        }
        rest = time = moveR = moveU = moveB = turn = vr = vu = vb = vt = speed = 0;
    }

    /** Your back: the cape never goes through it and stands off a little at the bottom. */
    private static float wall(int i) { return 0.005f + i * SEG * 0.09f; }

    /**
     * dt = seconds since the last picture. right / up / back = how far you moved (blocks), yaw = how far you turned (radians),
     * lean = how far your body leans forward (radians, 90 degrees when you swim), strength 1 = normal, breeze 1 = normal.
     */
    void move(float dt, float right, float up, float back, float yaw, float lean, float strength, float breeze) {
        moveR += right * strength; moveU += up * strength; moveB += back * strength;
        turn += yaw * Math.min(1f, strength);
        time += dt;
        rest += Math.min(dt, 0.1f);   // a hitch: not the whole time is made up for
        // your speed since the last step, softened a little (Minecraft moves players 20 times a second)
        if (rest >= H) {
            float cl = (float) Math.cos(lean), sl = (float) Math.sin(lean), t = Math.max(time, 1e-4f);
            float tr = moveR / t, tu = moveU / t, tb = moveB / t, tt = turn / t;
            moveR = moveU = moveB = turn = time = 0;
            for (; rest >= H; rest -= H) {
                vr += (tr - vr) * SOFT; vu += (tu - vu) * SOFT; vb += (tb - vb) * SOFT; vt += (tt - vt) * SOFT;
                speed += (Math.min((float) Math.sqrt(vr * vr + vu * vu + vb * vb), 12f) - speed) * 0.05f;
                // falling: the air lifts the cape behind you, it does not crumple over your head
                float u = Math.max(vu, -5f), lift = Math.min(4f, Math.max(0, -vu - 3f)) * 5f;
                step(vr * H, (u * cl - vb * sl) * H, (u * sl + vb * cl) * H, vt * H, -GRAVITY * cl, -GRAVITY * sl + lift, breeze);
            }
        }        float f = Math.min(1f, rest / H);
        for (int i = 0; i <= N; i++) {
            dx[i] = px[i] + (x[i] - px[i]) * f;
            dy[i] = py[i] + (y[i] - py[i]) * f;
            dz[i] = pz[i] + (z[i] - pz[i]) * f;
        }
    }

    private void step(float mr, float mu, float mb, float turn, float gy, float gz, float breeze) {
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn), drag = (float) Math.exp(-AIR * H);
        phase += H * (2.0f + 0.9f * speed);
        float wave = breeze * (1.0f + 1.5f * Math.min(8f, speed));
        for (int i = 0; i <= N; i++) { px[i] = x[i]; py[i] = y[i]; pz[i] = z[i]; }
        for (int i = 1; i <= N; i++) {
            // you moved and turned, the cloth did not: seen from your back it goes the other way
            float ax = x[i] - mr, az = z[i] - mb + BACK, bx = ox[i] - mr, bz = oz[i] - mb + BACK;
            float nx = ax * c + az * s, nz = -ax * s + az * c - BACK, ny = y[i] - mu;
            float lx = bx * c + bz * s, lz = -bx * s + bz * c - BACK, ly = oy[i] - mu;
            float f = i * SEG;
            // waves run down the cloth, stronger at the bottom and when you are fast
            float wz = wave * f * ((float) Math.sin(phase - i * 0.42f) + 0.4f * (float) Math.sin(phase * 1.7f - i * 0.8f));
            float wx = wave * 0.35f * f * (float) Math.sin(phase * 0.6f - i * 0.25f);
            ox[i] = nx; oy[i] = ny; oz[i] = nz;
            x[i] = nx + (nx - lx) * drag + wx * H * H;
            y[i] = ny + (ny - ly) * drag + gy * H * H;
            z[i] = nz + (nz - lz) * drag + (gz + wz) * H * H;
        }
        for (int it = 0; it < 10; it++) {
            for (int i = 1; i <= N; i++) {
                // every piece keeps its length (the first point hangs at your neck)
                float ex = x[i] - x[i - 1], ey = y[i] - y[i - 1], ez = z[i] - z[i - 1];
                float d = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
                if (d < 1e-6f) { ey = -1e-6f; d = 1e-6f; }
                float m = (d - SEG) / d * (i == 1 ? 1f : 0.5f);
                if (i > 1) { x[i - 1] += ex * m; y[i - 1] += ey * m; z[i - 1] += ez * m; }
                x[i] -= ex * m; y[i] -= ey * m; z[i] -= ez * m;
            }
            // cloth does not fold sharply
            for (int i = 2; i <= N; i++) {
                x[i] += (2 * x[i - 1] - x[i - 2] - x[i]) * 0.03f;
                y[i] += (2 * y[i - 1] - y[i - 2] - y[i]) * 0.03f;
                z[i] += (2 * z[i - 1] - z[i - 2] - z[i]) * 0.03f;
            }
            for (int i = 1; i <= N; i++) limit(i);
        }
        // exact length at the end, from the neck down: a piece that would go into your back lies along it
        for (int i = 1; i <= N; i++) {
            float ex = x[i] - x[i - 1], ey = y[i] - y[i - 1], ez = z[i] - z[i - 1];
            float d = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
            if (d < 1e-6f) { ey = -1; d = 1; }
            ex *= SEG / d; ey *= SEG / d; ez *= SEG / d;
            float low = Math.min(SEG, wall(i) - z[i - 1]);
            if (ez < low) {
                ez = low;
                float r = (float) Math.sqrt(Math.max(0, SEG * SEG - ez * ez)), h = (float) Math.sqrt(ex * ex + ey * ey);
                if (h < 1e-6f) { ex = 0; ey = -r; } else { ex *= r / h; ey *= r / h; }
            }
            x[i] = x[i - 1] + ex; y[i] = y[i - 1] + ey; z[i] = z[i - 1] + ez;
        }
    }

    /** Not into your back, not over your head, not far to the side. */
    private void limit(int i) {
        float f = i * SEG;
        if (z[i] < wall(i)) z[i] = wall(i);
        if (y[i] > 0.15f * f) y[i] = 0.15f * f;
        float side = 0.45f * f;
        if (x[i] > side) x[i] = side; else if (x[i] < -side) x[i] = -side;
    }
}