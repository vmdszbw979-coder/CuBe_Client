package dev.cube.client.cosmetics;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * What the player has equipped, favourited and saved. Cosmetic only: nothing
 * here touches gameplay. One item per single-slot category.
 */
public final class CosmeticStore {
    public record Item(String id, String name, CosmeticCategory category, Rarity rarity) { }

    private static final Pattern PRESET_NAME = Pattern.compile("[A-Za-z0-9 _-]{1,32}");
    private static final int MAX_RECENT = 20;

    private final Map<String, Item> catalog = new LinkedHashMap<>();
    private final Map<CosmeticCategory, String> equipped = new EnumMap<>(CosmeticCategory.class);
    private final Set<String> favorites = new LinkedHashSet<>();
    private final ArrayDeque<String> recent = new ArrayDeque<>();
    private final Map<String, CosmeticDesign> presets = new LinkedHashMap<>();
    private final Map<String, CosmeticDesign> customDesigns = new LinkedHashMap<>();

    public void addToCatalog(Item item) {
        if (catalog.putIfAbsent(item.id(), item) != null) {
            throw new IllegalStateException("Duplicate cosmetic id: " + item.id());
        }
    }

    public List<Item> items(CosmeticCategory c) {
        return catalog.values().stream().filter(i -> i.category() == c).toList();
    }

    public Optional<Item> get(String id) { return Optional.ofNullable(catalog.get(id)); }

    /** Equips the item; replaces whatever occupied its slot. Returns false for unknown ids. */
    public boolean equip(String id) {
        Item item = catalog.get(id);
        if (item == null) return false;
        equipped.put(item.category(), id);
        recent.remove(id);
        recent.addFirst(id);
        while (recent.size() > MAX_RECENT) recent.removeLast();
        return true;
    }

    public void unequip(CosmeticCategory c) { equipped.remove(c); }

    public Optional<String> equippedIn(CosmeticCategory c) { return Optional.ofNullable(equipped.get(c)); }

    public Map<CosmeticCategory, String> equippedAll() { return Collections.unmodifiableMap(equipped); }

    public boolean toggleFavorite(String id) {
        if (!catalog.containsKey(id)) return false;
        if (!favorites.remove(id)) favorites.add(id);
        return favorites.contains(id);
    }

    public boolean isFavorite(String id) { return favorites.contains(id); }
    public Set<String> favorites() { return Collections.unmodifiableSet(favorites); }
    public List<String> recentlyUsed() { return List.copyOf(recent); }

    // Designs made in the cosmetic editor, per cosmetic id.
    public boolean saveDesign(String cosmeticId, CosmeticDesign d) {
        if (!catalog.containsKey(cosmeticId)) return false;
        customDesigns.put(cosmeticId, d.copy());
        return true;
    }

    public Optional<CosmeticDesign> design(String cosmeticId) {
        CosmeticDesign d = customDesigns.get(cosmeticId);
        return d == null ? Optional.empty() : Optional.of(d.copy());
    }

    public boolean savePreset(String name, CosmeticDesign d) {
        if (name == null || !PRESET_NAME.matcher(name).matches()) return false;
        presets.put(name, d.copy());
        return true;
    }

    public Optional<CosmeticDesign> preset(String name) {
        CosmeticDesign d = presets.get(name);
        return d == null ? Optional.empty() : Optional.of(d.copy());
    }

    public List<String> presetNames() { return List.copyOf(presets.keySet()); }

    public boolean deletePreset(String name) { return presets.remove(name) != null; }
}
