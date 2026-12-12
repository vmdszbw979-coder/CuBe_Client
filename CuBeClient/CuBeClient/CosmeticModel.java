package dev.cube.client.cosmetics;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A data-driven cosmetic model (see assets/cubeclient/cosmetics/models.json, produced by tools/gen_models.py).
 * Plain data holders so Gson can fill them; no Minecraft types.
 * Units: 1/16 block, y up, z forward, relative to the attachment point.
 */
public final class CosmeticModel {
    public String id, name, category, slot, rarity, attach, builtin;
    public List<Part> parts = new ArrayList<>();
    public List<Variant> variants = new ArrayList<>();
    public Emitter emitter;
    public PetMove pet;
    public Map<String, Object> anim, bob;

    public static final class Part {
        public String t;               // "box" | "plane"
        public double[] at, size, pivot, rot;
        public String color, glow, grp;
        public Double alpha;
        public List<String> rows;      // plane only: pixel rows
        public Map<String, String> pal; // plane only: char -> #RRGGBB
        public Map<String, Object> anim;
    }

    public static final class Variant { public String name; public double hue, sat = 1; }

    public static final class Emitter {
        public String type;            // rise | orbit | trail
        public List<String> color;
        public int count;
        public double[] at;
        public double radius, height;
    }

    public static final class PetMove { public String style; public double speed, bob; }

    public Rarity rarityEnum() {
        for (Rarity r : Rarity.values()) if (r.name().equalsIgnoreCase(rarity)) return r;
        return null;
    }

    public ShopGroup group() { return ShopGroup.of(category); }
}
