package dev.cube.client.cosmetics;

import dev.cube.client.gui.ColorMath;

import java.util.ArrayList;
import java.util.List;

/**
 * User-made look of one cosmetic: several colour layers, each with a gradient,
 * direction, animation, transparency, brightness and saturation.
 * {@link #colorAt} is what the renderer samples for every vertex or pixel.
 */
public final class CosmeticDesign {
    public enum Direction { TOP_TO_BOTTOM, BOTTOM_TO_TOP, LEFT_TO_RIGHT, RIGHT_TO_LEFT }

    public enum Animation { NONE, RAINBOW, FLOW, PULSE, SHIMMER, WAVE, GLOW }

    public static final class Layer {
        public ColorMath.Gradient gradient;
        public Direction direction = Direction.TOP_TO_BOTTOM;
        public Animation animation = Animation.NONE;
        public double speed = 1.0;          // 0.1 .. 5
        public double alpha = 1.0;          // 0 .. 1
        public double brightness = 1.0;     // 0 .. 2
        public double saturation = 1.0;     // 0 .. 2

        public Layer(ColorMath.Gradient gradient) { this.gradient = gradient; }

        public Layer copy() {
            Layer l = new Layer(gradient);
            l.direction = direction; l.animation = animation; l.speed = speed;
            l.alpha = alpha; l.brightness = brightness; l.saturation = saturation;
            return l;
        }

        /** @param x horizontal position in [0,1]; @param y vertical position in [0,1] (0 = top). */
        public int colorAt(double x, double y, double timeSec) {
            double pos = switch (direction) {
                case TOP_TO_BOTTOM -> y;
                case BOTTOM_TO_TOP -> 1 - y;
                case LEFT_TO_RIGHT -> x;
                case RIGHT_TO_LEFT -> 1 - x;
            };
            double t = timeSec * clamp(speed, 0.1, 5);
            int c;
            switch (animation) {
                case RAINBOW -> c = ColorMath.hsv(pos + t * 0.2, 1, 1);
                case FLOW -> {
                    double p = (pos + t * 0.25) % 1.0;
                    // Mirror so the loop has no hard seam.
                    c = gradient.sample(p < 0.5 ? p * 2 : (1 - p) * 2);
                }
                case WAVE -> c = gradient.sample(0.5 + 0.5 * Math.sin(2 * Math.PI * (pos - t * 0.3)));
                default -> c = gradient.sample(pos);
            }
            double factor = brightness;
            switch (animation) {
                case PULSE -> factor *= 0.75 + 0.25 * Math.sin(2 * Math.PI * t * 0.5);
                case SHIMMER -> c = ColorMath.lerp(c, 0xFFFFFFFF,
                        0.35 * Math.max(0, Math.sin(2 * Math.PI * (pos * 2 - t * 0.5))));
                case GLOW -> c = ColorMath.lerp(c, 0xFFFFFFFF, 0.2 + 0.2 * Math.sin(2 * Math.PI * t * 0.4));
                default -> { }
            }
            c = ColorMath.saturation(c, clamp(saturation, 0, 2));
            c = ColorMath.brightness(c, clamp(factor, 0, 2));
            int a = (int) Math.round(ColorMath.alpha(c) * clamp(alpha, 0, 1));
            return ColorMath.withAlpha(c, a);
        }
    }

    public final List<Layer> layers = new ArrayList<>();

    public CosmeticDesign addLayer(Layer l) {
        layers.add(l);
        return this;
    }

    public CosmeticDesign copy() {
        CosmeticDesign d = new CosmeticDesign();
        for (Layer l : layers) d.layers.add(l.copy());
        return d;
    }

    /** Layers are drawn bottom to top, composited with normal alpha blending. */
    public int colorAt(double x, double y, double timeSec) {
        int out = 0;
        for (Layer l : layers) out = over(l.colorAt(x, y, timeSec), out);
        return out;
    }

    private static int over(int src, int dst) {
        double sa = ColorMath.alpha(src) / 255.0, da = ColorMath.alpha(dst) / 255.0;
        double oa = sa + da * (1 - sa);
        if (oa <= 0) return 0;
        int r = (int) Math.round((ColorMath.red(src) * sa + ColorMath.red(dst) * da * (1 - sa)) / oa);
        int g = (int) Math.round((ColorMath.green(src) * sa + ColorMath.green(dst) * da * (1 - sa)) / oa);
        int b = (int) Math.round((ColorMath.blue(src) * sa + ColorMath.blue(dst) * da * (1 - sa)) / oa);
        return ColorMath.argb((int) Math.round(oa * 255), r, g, b);
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
