package dev.cube.client;

import dev.cube.client.config.ConfigManager;
import dev.cube.client.core.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CubeClient implements ClientModInitializer {
    public static final String NAME = "CuBe Client";
    public static final String VERSION = "2.26.2";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private static CubeClient instance;
    private final ModuleManager modules = new ModuleManager();
    private ConfigManager config;

    public static CubeClient get() { return instance; }
    public ModuleManager modules() { return modules; }
    public ConfigManager config() { return config; }

    @Override
    public void onInitializeClient() {
        instance = this;
        config = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve("cubeclient"), modules);

        ModuleRegistry.registerAll(modules);

        // Load the default profile if one exists; first launch simply keeps defaults.
        if (!config.load("default")) {
            LOGGER.info("{} {}: no default profile yet, using built-in defaults", NAME, VERSION);
        }
        dev.cube.client.gui.mc.MenuKeybind.init();   // Z opens the menu, rebindable in Controls
        if (FabricLoader.getInstance().isModLoaded("cubecleaners_auction")) {
            dev.cube.client.auction.mc.AuctionBridge.init();   // only loaded when the auction mod is installed
        }
        LOGGER.info("{} {} started with {} modules", NAME, VERSION, modules.all().size());
    }
}
