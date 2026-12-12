package dev.cube.client.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Registry of all modules. Rejects duplicate ids so no module exists twice. */
public final class ModuleManager {
    private final Map<String, Module> modules = new LinkedHashMap<>();

    public void register(Module module) {
        if (modules.putIfAbsent(module.id(), module) != null) {
            throw new IllegalStateException("Duplicate module id: " + module.id());
        }
    }

    public Optional<Module> get(String id) { return Optional.ofNullable(modules.get(id)); }

    public List<Module> all() { return Collections.unmodifiableList(new ArrayList<>(modules.values())); }

    public List<Module> inCategory(Category c) {
        return modules.values().stream().filter(m -> m.category() == c).toList();
    }

    /** Case-insensitive search over name and description for the ClickGUI search box. */
    public List<Module> search(String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        if (q.isEmpty()) return all();
        return modules.values().stream()
                .filter(m -> m.name().toLowerCase(Locale.ROOT).contains(q)
                        || m.description().toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    public void onKeyPressed(int key) {
        if (key < 0) return;
        for (Module m : modules.values()) {
            if (m.keybind() == key) m.toggle();
        }
    }
}
