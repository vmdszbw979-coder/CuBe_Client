package dev.cube.client.cosmetics;

public enum CosmeticCategory {
    WINGS("Wings"), CAPES("Capes"), HATS("Hats"), PETS("Pets"), BODIES("Bodies"),
    ACCESSORIES("Accessories"), FACE_ACCESSORIES("Face accessories"), GLASSES("Glasses"),
    BANDANAS("Bandanas"), BAGS("Bags"), AURAS("Auras"), SUITS("Suits"), SHOES("Shoes"),
    OVERLAYS("Overlays"), SHADES("Shades"), BUILDS("Builds"), PLAYER_EFFECTS("Player effects"),
    BUNDLES("Bundles"), OUTFITS("Outfits");

    public final String label;

    CosmeticCategory(String label) { this.label = label; }

    /** Categories that exactly one item can occupy at a time. Bundles and outfits expand into several items. */
    public boolean isSingleSlot() { return this != BUNDLES && this != OUTFITS; }
}
