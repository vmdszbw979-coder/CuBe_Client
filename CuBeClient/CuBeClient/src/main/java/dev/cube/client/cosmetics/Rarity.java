package dev.cube.client.cosmetics;

/** Visual label only. Everything is free; rarity never changes gameplay. */
public enum Rarity {
    COMMON("Common", 0xFF5F6A8A),
    RARE("Rare", 0xFF378ADD),
    EPIC("Epic", 0xFFB36BFF),
    LEGENDARY("Legendary", 0xFFFFB21E),
    MYTHIC("Mythic", 0xFFFF4D8D);

    public final String label;
    public final int color;

    Rarity(String label, int color) {
        this.label = label;
        this.color = color;
    }
}
