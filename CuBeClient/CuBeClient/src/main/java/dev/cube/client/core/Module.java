package dev.cube.client.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for every feature. A module owns its settings, an enabled flag
 * and a keybind (GLFW key code, -1 = unbound). Rendering and event hooks are
 * added by subclasses; the base class does no per-tick work.
 */
public abstract class Module {
    /** Honest implementation state, shown in the GUI and in STATUS.md. */
    public enum Status { PLANNED, PARTIAL, COMPLETE }

    private final String id;
    private final String name;
    private final Category category;
    private final String description;
    private final Status status;
    private final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;
    private int keybind = -1;

    protected Module(String id, String name, Category category, String description, Status status) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.status = status;
    }

    public final String id() { return id; }
    public final String name() { return name; }
    public final Category category() { return category; }
    public final String description() { return description; }
    public final Status status() { return status; }
    public final boolean enabled() { return enabled; }
    public final int keybind() { return keybind; }
    public final void keybind(int key) { this.keybind = key; }
    public final List<Setting<?>> settings() { return Collections.unmodifiableList(settings); }

    protected final <S extends Setting<?>> S register(S setting) {
        settings.add(setting);
        return setting;
    }

    public final void toggle() { setEnabled(!enabled); }

    public final void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        try {
            if (value) onEnable(); else onDisable();
        } catch (RuntimeException e) {
            // A broken module must never crash the game: switch it off again.
            enabled = false;
            dev.cube.client.CubeClient.LOGGER.error("Module {} failed and was disabled", id, e);
        }
    }

    protected void onEnable() { }
    protected void onDisable() { }
}
