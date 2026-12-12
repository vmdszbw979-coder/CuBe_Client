package dev.cube.client.module.visual;

import dev.cube.client.gui.ColorMath;

/** Pure maths for hit/kill/totem effects and item scaling. No Minecraft types. */
public final class EffectMath {
    private EffectMath() { }

    /** Ring radius in blocks and opacity 0..1 at a given age. */
    public record RingState(double radius, double alpha) { }

    public static double lifetimeSec(double speedPercent) {
        return 0.8 / (clamp(speedPercent, 25, 400) / 100.0);
    }

    /** Expanding shockwave ring. Alpha is 0 once the effect is over. */
    public static RingState shockwave(double ageSec, double sizePercent, double speedPercent) {
        double life = lifetimeSec(speedPercent);
        if (ageSec < 0 || ageSec >= life) return new RingState(0, 0);
        double p = ageSec / life;
        double eased = 1 - (1 - p) * (1 - p);
        double maxRadius = 2.0 * clamp(sizePercent, 25, 400) / 100.0;
        return new RingState(maxRadius * eased, 1 - p);
    }

    public static boolean isFinished(double ageSec, double speedPercent) {
        return ageSec >= lifetimeSec(speedPercent);
    }

    /** Number of particles for the density slider (100% = 24). */
    public static int particleCount(double densityPercent) {
        return (int) Math.round(Math.max(0, Math.min(200, 24 * clamp(densityPercent, 0, 400) / 100.0)));
    }

    /** hue in degrees, saturation and brightness in percent. */
    public static int color(double hueDeg, double satPercent, double brightPercent) {
        return ColorMath.hsv(hueDeg / 360.0, clamp(satPercent, 0, 100) / 100.0, clamp(brightPercent, 0, 100) / 100.0);
    }

    /** Percent slider to multiplier, limited to [minPercent, maxPercent]. */
    public static double scaleFactor(double percent, double minPercent, double maxPercent) {
        return clamp(percent, minPercent, maxPercent) / 100.0;
    }

    /**
     * Totem pop: grows from 40% to full size over the first 30% of the animation, then holds.
     * @param progress 0..1 of the whole animation
     */
    public static double totemPopScale(double progress, double sizePercent) {
        double size = scaleFactor(sizePercent, 50, 400);
        double p = clamp(progress / 0.3, 0, 1);
        double eased = 1 - (1 - p) * (1 - p);
        return size * (0.4 + 0.6 * eased);
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
