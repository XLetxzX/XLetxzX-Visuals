package de.xletxzx.visuals;

import java.awt.image.BufferedImage;
import java.io.*;
import java.util.stream.IntStream;
import javax.imageio.*;

/**
 * Draws the 3D skies (Sky3D of the mod) into pictures without Minecraft: to look at them and for the small pictures of the menu.
 *   javac -d out Sky3D.java Sky3DPreview.java
 *   java -cp out de.xletxzx.visuals.Sky3DPreview (folder with 37p.jpg ...) (out folder) (width) (height) (opening) (az) (el) (seconds) [name or all] [thumb]
 */
public class Sky3DPreview {
    static final int FIRST = 37, S = 2;   // number of the first 3D sky in skies.txt; S = finer than the picture

    public static void main(String[] a) throws Exception {
        File in = new File(a[0]), out = new File(a[1]);
        out.mkdirs();
        int w = Integer.parseInt(a[2]), h = Integer.parseInt(a[3]);
        double fov = Math.toRadians(Double.parseDouble(a[4])), az = Double.parseDouble(a[5]), el = Double.parseDouble(a[6]), t = Double.parseDouble(a[7]);
        for (int k = 0; k < Sky3D.NAMES.length; k++) {
            String name = Sky3D.NAMES[k];
            if (a.length > 8 && !a[8].equals("all") && !a[8].equals(name)) continue;
            Sky3D.Out o = new Sky3D.Out();
            for (int i = 0; i < 60; i++) Sky3D.build(name, t + i * .02, o);
            long t0 = System.nanoTime();
            for (int i = 0; i < 40; i++) Sky3D.build(name, t + i * .02, o);
            long each = (System.nanoTime() - t0) / 40000;
            Sky3D.build(name, t, o);
            BufferedImage p = draw(ImageIO.read(new File(in, FIRST + k + "p.jpg")), o, w, h, fov, az, el, name.equals("Ringed Planet"));
            if (a.length > 9) {
                ImageWriter iw = ImageIO.getImageWritersByFormatName("jpg").next();
                ImageWriteParam q = iw.getDefaultWriteParam(); q.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); q.setCompressionQuality(.85f);
                File f = new File(out, FIRST + k + "t.jpg"); f.delete();
                try (var s = ImageIO.createImageOutputStream(f)) { iw.setOutput(s); iw.write(null, new IIOImage(p, null, null), q); }
            } else ImageIO.write(p, "png", new File(out, name.replace(' ', '-') + ".png"));
            System.out.println(name + ": " + o.n + " squares, " + each + " us");
        }
    }

    static float hash(int x, int y, int z, int s) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177 + s * 144665; h = (h ^ (h >>> 13)) * 1103515245; h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0xFFFFFF;
    }

    static BufferedImage draw(BufferedImage map, Sky3D.Out o, int W, int H, double fov, double az, double el, boolean stars) {
        int w = W * S, h = H * S, mw = map.getWidth(), mh = map.getHeight();
        int[] mp = map.getRGB(0, 0, mw, mh, null, 0, mw);
        float[] px = new float[w * h * 3];
        double f = w / 2.0 / Math.tan(fov / 2), se = Math.sin(el), ce = Math.cos(el), sa = Math.sin(az), ca = Math.cos(az);
        double[] F = {ce * sa, se, ce * ca}, R = {-ca, 0, sa}, U = {-se * sa, ce, -se * ca};   // forward, right, up
        IntStream.range(0, h).parallel().forEach(j -> {
            for (int i = 0; i < w; i++) {
                double a = (i + .5 - w / 2.0) / f, b = (h / 2.0 - j - .5) / f, x = F[0] + a * R[0] + b * U[0], y = F[1] + b * U[1], z = F[2] + a * R[2] + b * U[2], l = Math.sqrt(x * x + y * y + z * z);
                double lon = Math.atan2(x / l, z / l) / Math.PI / 2; if (lon < 0) lon++;
                double lat = Math.asin(y / l), v = lat >= 0 ? .8 * (1 - lat / (Math.PI / 2)) : .8 + .2 * (-lat / (Math.PI / 2)), mx = lon * mw - .5, my = Math.max(0, Math.min(mh - 1.001, v * mh - .5));
                int x0 = (int) Math.floor(mx), y0 = (int) my; double fx = mx - x0, fy = my - y0;
                for (int c = 0; c < 3; c++) {
                    double s = 0;
                    for (int q = 0; q < 4; q++) s += (mp[(y0 + (q >> 1)) * mw + Math.floorMod(x0 + (q & 1), mw)] >> 16 - c * 8 & 255) * ((q & 1) == 0 ? 1 - fx : fx) * (q >> 1 == 0 ? 1 - fy : fy);
                    px[(j * w + i) * 3 + c] = (float) s;
                }
            }
        });
        if (stars) for (int i = 0; i < 1500; i++) {
            float sy = hash(i, 1, 3, 77) * 1.08f - .08f, an = hash(i, 2, 3, 77) * (float) (Math.PI * 2), r0 = (float) Math.sqrt(Math.max(0, 1 - sy * sy)), m = hash(i, 4, 3, 77); m = m * m * m * m;
            double sx = r0 * Math.sin(an), sz = r0 * Math.cos(an), d = sx * F[0] + sy * F[1] + sz * F[2]; if (sy < .05 || d < .1) continue;
            double cx = w / 2.0 + f * (sx * R[0] + sz * R[2]) / d, cy = h / 2.0 - f * (sx * U[0] + sy * U[1] + sz * U[2]) / d, r = Math.tan(Math.toRadians(.17 + .42 * m)) * f, al = .4 + .6 * Math.max(m, hash(i, 6, 3, 77) * .75);
            for (int y = (int) (cy - r); y <= cy + r; y++) for (int x = (int) (cx - r); x <= cx + r; x++) if (x >= 0 && y >= 0 && x < w && y < h) {
                double e = Math.hypot(x - cx, y - cy) / r; if (e < 1) over(px, y * w + x, 0xFFFFFF, (float) (Math.min(1, Math.exp(-e * e * 9) * 1.35) * al));
            }
        }
        int wrong = 0;
        for (int n = 0; n < o.n; n++) {
            int q = o.order[n]; double[] X = new double[4], Y = new double[4]; boolean bad = false;
            for (int e = 0; e < 4 && !bad; e++) {
                double x = o.pos[q * 12 + e * 3], y = o.pos[q * 12 + e * 3 + 1], z = o.pos[q * 12 + e * 3 + 2], d = x * F[0] + y * F[1] + z * F[2];
                if (d < 1) bad = true;
                X[e] = w / 2.0 + f * (x * R[0] + z * R[2]) / d; Y[e] = h / 2.0 - f * (x * U[0] + y * U[1] + z * U[2]) / d;
            }
            if (bad) continue;
            double area = 0;
            for (int e = 0; e < 4; e++) { int g = e + 1 & 3; area += X[e] * Y[g] - X[g] * Y[e]; }
            if (area > 1) wrong++;   // the game would not show this one
            for (int k = 1; k < 3; k++) tri(px, w, h, X, Y, o.col, q * 4, 0, k, k + 1, o.soft[q]);
        }
        if (wrong > 0) System.out.println("  turned the wrong way: " + wrong);
        BufferedImage r = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int c = 0;
            for (int k = 0; k < 3; k++) { float s = 0; for (int j = 0; j < S * S; j++) s += px[((y * S + j / S) * w + x * S + j % S) * 3 + k]; c = c << 8 | Math.max(0, Math.min(255, (int) (s / S / S + .5f))); }
            r.setRGB(x, y, c);
        }
        return r;
    }

    static void over(float[] px, int i, int c, float a) { for (int k = 0; k < 3; k++) px[i * 3 + k] += ((c >> 16 - k * 8 & 255) - px[i * 3 + k]) * a; }

    private static final int[][] UV = {{-1, 1}, {-1, -1}, {1, -1}, {1, 1}};
    static void tri(float[] px, int w, int h, double[] X, double[] Y, int[] col, int k, int a, int b, int c, boolean soft) {
        double ar = (X[b] - X[a]) * (Y[c] - Y[a]) - (X[c] - X[a]) * (Y[b] - Y[a]); if (Math.abs(ar) < 1e-9) return;
        int x0 = (int) Math.max(0, Math.min(X[a], Math.min(X[b], X[c]))), x1 = (int) Math.min(w - 1, Math.max(X[a], Math.max(X[b], X[c])) + 1), y0 = (int) Math.max(0, Math.min(Y[a], Math.min(Y[b], Y[c]))), y1 = (int) Math.min(h - 1, Math.max(Y[a], Math.max(Y[b], Y[c])) + 1);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            double px0 = x + .5 - X[a], py0 = y + .5 - Y[a], u = (px0 * (Y[c] - Y[a]) - (X[c] - X[a]) * py0) / ar, v = ((X[b] - X[a]) * py0 - px0 * (Y[b] - Y[a])) / ar, t = 1 - u - v;
            if (u < 0 || v < 0 || t <= 0) continue;
            float al = 0; int out = 0;
            for (int s = 24; s >= 0; s -= 8) { double m = (col[k + a] >>> s & 255) * t + (col[k + b] >>> s & 255) * u + (col[k + c] >>> s & 255) * v; if (s == 24) al = (float) (m / 255); else out |= (int) m << s; }
            if (soft) {
                double p = UV[a][0] * t + UV[b][0] * u + UV[c][0] * v, q = UV[a][1] * t + UV[b][1] * u + UV[c][1] * v, d = Math.sqrt(p * p + q * q), g = Math.max(0, Math.min(1, (1 - d) / .25));
                al *= Math.min(1, Math.exp(-d * d * 9) * 1.35) * g * g * (3 - 2 * g);
            }
            over(px, y * w + x, out, al);
        }
    }
}
