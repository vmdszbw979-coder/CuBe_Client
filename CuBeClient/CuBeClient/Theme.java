package dev.cube.client.gui;

import java.util.List;
import java.util.Optional;

/** GUI colour schemes. All colours ARGB. The pixel look uses hard edges, so no gradients are needed. */
public record Theme(String id, String name, int background, int panel, int card, int border,
                    int accent, int accentDark, int text, int textMuted, int success, int danger) {

    public static final Theme MIDNIGHT = new Theme("midnight", "Midnight",
            0xFF0B0E17, 0xFF0F1422, 0xFF141B2E, 0xFF1C2540, 0xFF2457FF, 0xFF12307A,
            0xFFDFE6F5, 0xFF8D99B8, 0xFF3DDC84, 0xFFE24B4A);
    public static final Theme EMBER = new Theme("ember", "Ember",
            0xFF140D0B, 0xFF1C1210, 0xFF261815, 0xFF3A2520, 0xFFFF6A00, 0xFF7A3300,
            0xFFF5E6DF, 0xFFA8928A, 0xFF3DDC84, 0xFFE24B4A);
    public static final Theme FOREST = new Theme("forest", "Forest",
            0xFF0A1410, 0xFF0F1D17, 0xFF14271E, 0xFF1F3A2D, 0xFF3DDC84, 0xFF1F7A46,
            0xFFE0F5E8, 0xFF8DB8A0, 0xFF3DDC84, 0xFFE24B4A);
    public static final Theme VIOLET = new Theme("violet", "Violet",
            0xFF100B17, 0xFF161022, 0xFF1E162E, 0xFF30244A, 0xFFB36BFF, 0xFF4B2A7A,
            0xFFEEE3FA, 0xFF9C8DB8, 0xFF3DDC84, 0xFFE24B4A);
    public static final Theme LIGHT = new Theme("light", "Light",
            0xFFEEF1F7, 0xFFFFFFFF, 0xFFF4F6FB, 0xFFD3D9E6, 0xFF2457FF, 0xFFBFD0FF,
            0xFF1A2236, 0xFF5E6A88, 0xFF1F9D5A, 0xFFC93B3A);

    public static List<Theme> all() { return List.of(MIDNIGHT, EMBER, FOREST, VIOLET, LIGHT); }

    public static Optional<Theme> byId(String id) {
        return all().stream().filter(t -> t.id().equals(id)).findFirst();
    }

    /** WCAG contrast ratio between two opaque colours (1..21). */
    public static double contrast(int c1, int c2) {
        double l1 = luminance(c1), l2 = luminance(c2);
        double hi = Math.max(l1, l2), lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    private static double luminance(int c) {
        return 0.2126 * lin(ColorMath.red(c)) + 0.7152 * lin(ColorMath.green(c)) + 0.0722 * lin(ColorMath.blue(c));
    }

    private static double lin(int v8) {
        double v = v8 / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
