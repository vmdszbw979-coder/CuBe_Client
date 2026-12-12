package dev.cube.client.cosmetics;

import java.util.Locale;

/** The five shop groups from the catalogue design. Derived from a model's category id. */
public enum ShopGroup {
    WINGS_CAPES("Wings & Capes", "wings", "capes"),
    HATS("Hats & Headwear", "hats"),
    PETS("Pets & Companions", "pets"),
    BACK("Backpacks & Accessories", "back"),
    AURAS_FACE_FEET("Auras, Face & Footwear", "face", "auras_shoes");

    public final String label;
    private final String[] categories;

    ShopGroup(String label, String... categories) {
        this.label = label;
        this.categories = categories;
    }

    public static ShopGroup of(String category) {
        String c = category == null ? "" : category.toLowerCase(Locale.ROOT);
        for (ShopGroup g : values()) for (String x : g.categories) if (x.equals(c)) return g;
        return null;
    }
}
