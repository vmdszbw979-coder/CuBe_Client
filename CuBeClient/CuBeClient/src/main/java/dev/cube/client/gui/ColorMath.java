package dev.cube.client.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** ARGB colour helpers shared by the GUI, name tags and the cosmetic editor. */
public final class ColorMath {
    private ColorMath() { }

    public static int argb(int a, int r, int g, int b) {
        return (clamp8(a) << 24) | (clamp8(r) << 16) | (clamp8(g) << 8) | clamp8(b);
    }

    public static int alpha(int c) { return c >>> 24; }
    public static int red(int c) { return (c >> 16) & 0xFF; }
    public static int green(int c) { return (c >> 8) & 0xFF; }
    public static int blue(int c) { return c & 0xFF; }

    public static int withAlpha(int c, int a) { return (clamp8(a) << 24) | (c & 0xFFFFFF); }

    public static int lerp(int c1, int c2, double t) {
        t = Math.max(0, Math.min(1, t));
        return argb(
                (int) Math.round(alpha(c1) + (alpha(c2) - alpha(c1)) * t),
                (int) Math.round(red(c1) + (red(c2) - red(c1)) * t),
                (int) Math.round(green(c1) + (green(c2) - green(c1)) * t),
                (int) Math.round(blue(c1) + (blue(c2) - blue(c1)) * t));
    }

    /** h in [0,1), s and v in [0,1]. Returns opaque ARGB. */
    public static int hsv(double h, double s, double v) {
        h = h - Math.floor(h);
        double c = v * s;
        double x = c * (1 - Math.abs((h * 6) % 2 - 1));
        double m = v - c;
        double r, g, b;
        int sector = (int) (h * 6);
        switch (sector) {
            case 0 -> { r = c; g = x; b = 0; }
            case 1 -> { r = x; g = c; b = 0; }
            case 2 -> { r = 0; g = c; b = x; }
            case 3 -> { r = 0; g = x; b = c; }
            case 4 -> { r = x; g = 0; b = c; }
            default -> { r = c; g = 0; b = x; }
        }
        return argb(255, (int) Math.round((r + m) * 255), (int) Math.round((g + m) * 255), (int) Math.round((b + m) * 255));
    }

    /** Returns {h, s, v} for an ARGB colour. */
    public static double[] toHsv(int c) {
        double r = red(c) / 255.0, g = green(c) / 255.0, b = blue(c) / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        double d = max - min, h;
        if (d == 0) h = 0;
        else if (max == r) h = (((g - b) / d) % 6) / 6.0;
        else if (max == g) h = (((b - r) / d) + 2) / 6.0;
        else h = (((r - g) / d) + 4) / 6.0;
        if (h < 0) h += 1;
        return new double[]{h, max == 0 ? 0 : d / max, max};
    }

    public static int brightness(int c, double factor) {
        double[] hsv = toHsv(c);
        return withAlpha(hsv(hsv[0], hsv[1], Math.max(0, Math.min(1, hsv[2] * factor))), alpha(c));
    }

    public static int saturation(int c, double factor) {
        double[] hsv = toHsv(c);
        return withAlpha(hsv(hsv[0], Math.max(0, Math.min(1, hsv[1] * factor)), hsv[2]), alpha(c));
    }

    /** Parses "#RRGGBB", "RRGGBB" or "#AARRGGBB". Returns null when invalid. */
    public static Integer parseHex(String s) {
        if (s == null) return null;
        String t = s.startsWith("#") ? s.substring(1) : s;
        if (!t.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) return null;
        long v = Long.parseLong(t, 16);
        return t.length() == 6 ? (int) (0xFF000000L | v) : (int) v;
    }

    public static String toHex(int c) { return String.format("#%06X", c & 0xFFFFFF); }

    private static int clamp8(int v) { return Math.max(0, Math.min(255, v)); }

    /** Multi-stop gradient; stops are positions in [0,1]. */
    public static final class Gradient {
        public record Stop(double pos, int color) { }

        private final List<Stop> stops = new ArrayList<>();

        public Gradient(List<Stop> stops) {
            if (stops == null || stops.isEmpty()) throw new IllegalArgumentException("need at least one stop");
            this.stops.addAll(stops);
            this.stops.sort(Comparator.comparingDouble(Stop::pos));
        }

        public static Gradient of(int... colors) {
            if (colors.length == 1) return new Gradient(List.of(new Stop(0, colors[0])));
            List<Stop> s = new ArrayList<>();
            for (int i = 0; i < colors.length; i++) s.add(new Stop(i / (double) (colors.length - 1), colors[i]));
            return new Gradient(s);
        }

        public int sample(double t) {
            t = Math.max(0, Math.min(1, t));
            Stop prev = stops.get(0);
            if (t <= prev.pos()) return prev.color();
            for (int i = 1; i < stops.size(); i++) {
                Stop cur = stops.get(i);
                if (t <= cur.pos()) {
                    double span = cur.pos() - prev.pos();
                    return span == 0 ? cur.color() : lerp(prev.color(), cur.color(), (t - prev.pos()) / span);
                }
                prev = cur;
            }
            return prev.color();
        }
    }
}
