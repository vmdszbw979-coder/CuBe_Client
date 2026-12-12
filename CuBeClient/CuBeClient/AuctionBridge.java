package dev.cube.client.auction.mc;

import com.cubecleaner.auction.client.gui.AuctionScreen;
import com.cubecleaner.auction.core.AuctionManager;
import com.cubecleaner.auction.core.AuctionStatus;
import dev.cube.client.CubeClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Connects CuBe Client to CuBe_Cleaner's Auction mod.
 * This class (and everything in this package) touches the auction mod's classes, so it is only
 * ever loaded when that mod is installed: see {@link #init()} and the check in CubeClient.
 *
 * What it adds on top of the auction mod:
 *  - a pre-menu where you pick ANY item from your inventory (the auction mod only used the main hand)
 *    and decide whether the item is shown in 3D in the world;
 *  - the 3D showcase itself (see {@link Showcase}).
 */
public final class AuctionBridge {
    public static final String AUCTION_MOD_ID = "cubecleaners_auction";

    private AuctionBridge() {}

    public static boolean available() {
        return FabricLoader.getInstance().isModLoaded(AUCTION_MOD_ID);
    }

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(AuctionBridge::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Showcase.clear());
        CubeClient.LOGGER.info("Auction mod found: item picker and 3D showcase enabled");
    }

    private static void tick(Minecraft mc) {
        try {
            AuctionManager manager = AuctionManager.get();
            // The auction mod opens its own window on its key. While no auction is set up yet we show our
            // pre-menu instead; running/finished auctions keep using the original window.
            if (mc.screen instanceof AuctionScreen && manager.state().status() == AuctionStatus.IDLE) {
                mc.setScreen(new AuctionPrepScreen());
            }
            Showcase.tick(mc, manager);
        } catch (RuntimeException e) {
            CubeClient.LOGGER.error("Auction bridge tick failed", e);
        }
    }
}
