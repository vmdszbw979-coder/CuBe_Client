package dev.cube.client.nametag;

import dev.cube.client.gui.ColorMath;

/**
 * Pure maths for animated name tags: per-character colour and offset at time t.
 * The renderer calls these once per character per frame; nothing allocates
 * except the small {@link Offset} record.
 */
public final class NameTagAnimation {
    private NameTagAnimation() { }

    public enum Style {
        NONE, SHAKING, WAVING, FLIPPING, SCROLLING, GLOWING, RAINBOW, METALLIC, SHIMMER, BLINKING, FIRE, CHROMATIC
    }

    /** dx, dy in text pixels; scaleX in [-1,1] (negative = mirrored while flipping). */
    public record Offset(float dx, float dy, float scaleX) {
        static final Offset NONE = new Offset(0, 0, 1);
    }

    public static Offset offset(Style style, int charIndex, double timeSec, double speed) {
        double t = timeSec * speed;
        return switch (style) {
            case SHAKING -> {
                long step = (long) Math.floor(t * 20);
                yield new Offset((float) (hash(step, charIndex, 1) * 1.2), (float) (hash(step, charIndex, 2) * 1.2), 1);
            }
            case WAVING -> new Offset(0, (float) (Math.sin(t * 4 - charIndex * 0.6) * 2.0), 1);
            case FLIPPING -> new Offset(0, 0, (float) Math.cos(t * 3 - charIndex * 0.35));
            default -> Offset.NONE;
        };
    }

    /** SCROLLING: how many characters the visible window has moved. */
    public static int scrollOffset(double timeSec, double speed, int textLength) {
        if (textLength <= 0) return 0;
        return (int) (Math.floor(timeSec * speed * 4) % textLength + textLength) % textLength;
    }

    public static int color(Style style, int base, int charIndex, double timeSec, double speed) {
        double t = timeSec * speed;
        switch (style) {
            case RAINBOW:
                return ColorMath.withAlpha(ColorMath.hsv(t * 0.2 + charIndex * 0.05, 1, 1), ColorMath.alpha(base));
            case SHIMMER: {
                double f = 0.5 + 0.5 * Math.sin(2 * Math.PI * (t * 0.5 - charIndex * 0.15));
                return ColorMath.lerp(base, 0xFFFFFFFF, f * 0.6);
            }
            case GLOWING: {
                double f = 0.25 + 0.25 * Math.sin(2 * Math.PI * t * 0.5);
                return ColorMath.lerp(base, 0xFFFFFFFF, f);
            }
            case BLINKING:
                return ((long) Math.floor(t * 2)) % 2 == 0 ? base : ColorMath.withAlpha(base, 0x40);
            case FIRE: {
                long step = (long) Math.floor(t * 8);
                double heat = 0.5 + 0.5 * hash(step, charIndex, 3);
                int c = ColorMath.Gradient.of(0xFFB71C1C, 0xFFFF6A00, 0xFFFFD84A).sample(heat);
                return ColorMath.withAlpha(c, ColorMath.alpha(base));
            }
            case METALLIC: {
                double v = 0.55 + 0.35 * Math.sin(2 * Math.PI * (t * 0.3 + charIndex * 0.2));
                int gray = ColorMath.argb(ColorMath.alpha(base), 170, 175, 185);
                return ColorMath.brightness(ColorMath.lerp(gray, base, 0.25), v + 0.35);
            }
            case CHROMATIC: {
                double[] hsv = ColorMath.toHsv(base);
                double h = hsv[0] + 0.15 * Math.sin(2 * Math.PI * (t * 0.3 + charIndex * 0.08));
                return ColorMath.withAlpha(ColorMath.hsv(h, Math.max(0.5, hsv[1]), Math.max(0.7, hsv[2])), ColorMath.alpha(base));
            }
            default:
                return base;
        }
    }

    /** Deterministic pseudo-random value in [-1, 1] so shaking/fire look stable per step. */
    private static double hash(long step, int idx, int salt) {
        long h = step * 0x9E3779B97F4A7C15L + idx * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L;
        h ^= (h >>> 33);
        h *= 0xFF51AFD7ED558CCDL;
        h ^= (h >>> 33);
        return ((h & 0xFFFFFF) / (double) 0xFFFFFF) * 2 - 1;
    }
}
