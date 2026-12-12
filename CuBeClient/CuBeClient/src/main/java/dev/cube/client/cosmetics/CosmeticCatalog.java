package dev.cube.client.cosmetics;

import java.util.*;
import java.util.stream.Collectors;

/** Query/sort view over the loaded models: group filter, text search, rarity sort, paging. */
public final class CosmeticCatalog {
    public enum Sort { RARITY_DESC, RARITY_ASC, NAME }

    private final List<CosmeticModel> all;
    private final Map<String, CosmeticModel> byId = new LinkedHashMap<>();

    public CosmeticCatalog(Collection<CosmeticModel> models) {
        this.all = List.copyOf(models);
        for (CosmeticModel m : all) byId.put(m.id, m);
    }

    public int size() { return all.size(); }
    public Optional<CosmeticModel> get(String id) { return Optional.ofNullable(byId.get(id)); }

    public int count(ShopGroup g) {
        return g == null ? all.size() : (int) all.stream().filter(m -> m.group() == g).count();
    }

    public List<CosmeticModel> query(ShopGroup group, String search, Sort sort) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        Comparator<CosmeticModel> byName = Comparator.comparing(m -> m.name.toLowerCase(Locale.ROOT));
        Comparator<CosmeticModel> cmp = switch (sort == null ? Sort.RARITY_DESC : sort) {
            case RARITY_DESC -> Comparator.<CosmeticModel>comparingInt(m -> -m.rarityEnum().ordinal()).thenComparing(byName);
            case RARITY_ASC -> Comparator.<CosmeticModel>comparingInt(m -> m.rarityEnum().ordinal()).thenComparing(byName);
            case NAME -> byName;
        };
        return all.stream()
                .filter(m -> group == null || m.group() == group)
                .filter(m -> q.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(q) || m.rarity.contains(q) || m.category.contains(q))
                .sorted(cmp).collect(Collectors.toList());
    }

    public static <T> List<T> page(List<T> items, int page, int perPage) {
        if (perPage < 1) return List.of();
        int from = Math.max(0, page) * perPage;
        if (from >= items.size()) return List.of();
        return items.subList(from, Math.min(items.size(), from + perPage));
    }

    public static int pageCount(int items, int perPage) { return perPage < 1 ? 0 : (items + perPage - 1) / perPage; }
}
