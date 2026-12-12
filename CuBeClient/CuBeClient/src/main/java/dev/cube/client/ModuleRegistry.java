package dev.cube.client;

import dev.cube.client.core.Category;
import dev.cube.client.core.Module;
import dev.cube.client.core.ModuleManager;
import dev.cube.client.core.Setting;
import dev.cube.client.module.player.DropProtectionModule;
import dev.cube.client.module.visual.EffectsModule;
import dev.cube.client.module.visual.ScaleModules;

/**
 * Single place where modules are registered. Each feature lives in its own
 * package and is added here. PARTIAL modules have working logic and settings
 * but their Minecraft hooks are not wired yet. PLANNED stubs do nothing when toggled.
 */
final class ModuleRegistry {
    private ModuleRegistry() { }

    static void registerAll(ModuleManager m) {
        m.register(new DropProtectionModule());
        m.register(new EffectsModule());
        m.register(new ScaleModules.HandheldItems());
        m.register(new ScaleModules.DroppedItemScale());
        m.register(new ScaleModules.TotemPopSize());
        m.register(new ScaleModules.DroppedLoot());

        m.register(new Stub("fps_display", "FPS Display", Category.HUD, "Shows the current frame rate."));
        m.register(new Stub("coordinates", "Coordinates", Category.HUD, "Shows your position."));
        m.register(new Stub("keystrokes", "Keystrokes", Category.HUD, "Shows pressed movement keys."));
        m.register(new Stub("fullbright", "Fullbright", Category.VISUAL, "Brightens dark areas."));
        m.register(new Stub("zoom", "Zoom", Category.VISUAL, "Hold a key to zoom in."));
        m.register(new Stub("toggle_sprint", "Toggle Sprint", Category.PLAYER, "Keeps sprint on."));
    }

    /** Honest placeholder: registered and configurable, but PLANNED, with no game logic. */
    private static final class Stub extends Module {
        Stub(String id, String name, Category c, String desc) {
            super(id, name, c, desc, Status.PLANNED);
            register(new Setting.Bool("visible", "Visible", true));
        }
    }
}
