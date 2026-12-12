package dev.cube.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import dev.cube.client.CubeClient;
import dev.cube.client.core.Module;
import dev.cube.client.core.ModuleManager;
import dev.cube.client.core.Setting;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Profiles are JSON files in {configDir}/profiles/{name}.json.
 * Writes are atomic (temp file + move) so a crash cannot corrupt a profile.
 * Only module state is stored here; secrets (e.g. Spotify tokens) never are.
 */
public final class ConfigManager {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9 _-]{1,32}");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path profileDir;
    private final ModuleManager modules;
    private String activeProfile = "default";

    public ConfigManager(Path configDir, ModuleManager modules) {
        this.profileDir = configDir.resolve("profiles");
        this.modules = modules;
    }

    public String activeProfile() { return activeProfile; }

    public static boolean isValidName(String name) {
        return name != null && VALID_NAME.matcher(name).matches();
    }

    public List<String> listProfiles() {
        if (!Files.isDirectory(profileDir)) return List.of();
        try (Stream<Path> s = Files.list(profileDir)) {
            return s.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5))
                    .sorted().toList();
        } catch (IOException e) {
            CubeClient.LOGGER.error("Could not list profiles", e);
            return List.of();
        }
    }

    public boolean save(String name) {
        if (!isValidName(name)) return false;
        try {
            Files.createDirectories(profileDir);
            Path tmp = profileDir.resolve(name + ".json.tmp");
            Files.writeString(tmp, GSON.toJson(snapshot()), StandardCharsets.UTF_8);
            Files.move(tmp, profileDir.resolve(name + ".json"),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            activeProfile = name;
            return true;
        } catch (IOException e) {
            CubeClient.LOGGER.error("Could not save profile {}", name, e);
            return false;
        }
    }

    public boolean load(String name) {
        if (!isValidName(name)) return false;
        Path file = profileDir.resolve(name + ".json");
        if (!Files.isRegularFile(file)) return false;
        try {
            apply(GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonObject.class));
            activeProfile = name;
            return true;
        } catch (IOException | JsonParseException e) {
            CubeClient.LOGGER.error("Could not load profile {}", name, e);
            return false;
        }
    }

    public boolean delete(String name) {
        if (!isValidName(name)) return false;
        try {
            return Files.deleteIfExists(profileDir.resolve(name + ".json"));
        } catch (IOException e) {
            CubeClient.LOGGER.error("Could not delete profile {}", name, e);
            return false;
        }
    }

    public boolean rename(String from, String to) {
        if (!isValidName(from) || !isValidName(to)) return false;
        Path src = profileDir.resolve(from + ".json");
        Path dst = profileDir.resolve(to + ".json");
        if (!Files.isRegularFile(src) || Files.exists(dst)) return false;
        try {
            Files.move(src, dst);
            if (activeProfile.equals(from)) activeProfile = to;
            return true;
        } catch (IOException e) {
            CubeClient.LOGGER.error("Could not rename profile {}", from, e);
            return false;
        }
    }

    /** Export a profile to any path chosen by the user. */
    public boolean exportTo(String name, Path target) {
        if (!isValidName(name)) return false;
        try {
            Files.copy(profileDir.resolve(name + ".json"), target, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            CubeClient.LOGGER.error("Export failed", e);
            return false;
        }
    }

    /** Import a profile file; its content is validated by parsing before it is stored. */
    public boolean importFrom(Path source, String name) {
        if (!isValidName(name)) return false;
        try {
            JsonObject parsed = GSON.fromJson(Files.readString(source, StandardCharsets.UTF_8), JsonObject.class);
            if (parsed == null || !parsed.has("modules")) return false;
            Files.createDirectories(profileDir);
            Files.writeString(profileDir.resolve(name + ".json"), GSON.toJson(parsed), StandardCharsets.UTF_8);
            return true;
        } catch (IOException | JsonParseException e) {
            CubeClient.LOGGER.error("Import failed", e);
            return false;
        }
    }

    // ------------------------------------------------------------ internals

    private JsonObject snapshot() {
        JsonObject root = new JsonObject();
        root.addProperty("clientVersion", "2.26.2");
        root.addProperty("menuKey", dev.cube.client.gui.MenuKey.get());
        JsonObject mods = new JsonObject();
        for (Module m : modules.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled());
            o.addProperty("keybind", m.keybind());
            JsonObject s = new JsonObject();
            for (Setting<?> setting : m.settings()) {
                Object v = setting.get();
                if (v instanceof Boolean b) s.add(setting.id(), new JsonPrimitive(b));
                else if (v instanceof Number n) s.add(setting.id(), new JsonPrimitive(n));
                else s.add(setting.id(), new JsonPrimitive(String.valueOf(v)));
            }
            o.add("settings", s);
            mods.add(m.id(), o);
        }
        root.add("modules", mods);
        return root;
    }

    private void apply(JsonObject root) {
        if (root == null || !root.has("modules")) throw new JsonParseException("missing modules");
        if (root.has("menuKey") && root.get("menuKey").isJsonPrimitive() && root.get("menuKey").getAsJsonPrimitive().isNumber())
            dev.cube.client.gui.MenuKey.set(root.get("menuKey").getAsInt());
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("modules").entrySet()) {
            modules.get(e.getKey()).ifPresent(m -> {
                JsonObject o = e.getValue().getAsJsonObject();
                if (o.has("keybind")) m.keybind(o.get("keybind").getAsInt());
                if (o.has("settings")) {
                    JsonObject s = o.getAsJsonObject("settings");
                    for (Setting<?> setting : new ArrayList<>(m.settings())) {
                        if (s.has(setting.id())) {
                            JsonPrimitive p = s.get(setting.id()).getAsJsonPrimitive();
                            Object raw = p.isBoolean() ? p.getAsBoolean()
                                    : p.isNumber() ? p.getAsNumber() : p.getAsString();
                            setting.setFromObject(raw);
                        }
                    }
                }
                if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
            });
        }
    }
}
