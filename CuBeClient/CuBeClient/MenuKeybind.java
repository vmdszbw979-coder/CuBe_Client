package dev.cube.client.gui.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cube.client.CubeClient;
import dev.cube.client.gui.MenuKey;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Opens the CuBe menu with Z. The key is a normal Minecraft key binding, so it shows up in
 * Options > Controls > Key Binds under "CuBe Client" and can be changed there.
 */
public final class MenuKeybind {
    private static KeyMapping key;

    private MenuKeybind() {}

    public static void init() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("cubeclient", "main"));
        key = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.cubeclient.menu", InputConstants.Type.KEYSYM, MenuKey.DEFAULT, category));
        ClientTickEvents.END_CLIENT_TICK.register(MenuKeybind::tick);
        CubeClient.LOGGER.info("Menu key registered (default Z, change it in Controls)");
    }

    private static void tick(Minecraft mc) {
        try {
            while (key.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new CubeMenuScreen());
            }
        } catch (RuntimeException e) {
            CubeClient.LOGGER.error("Menu key handler failed", e);
        }
    }
}
