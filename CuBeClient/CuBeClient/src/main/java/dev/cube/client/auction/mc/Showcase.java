package dev.cube.client.auction.mc;

import com.cubecleaner.auction.core.AuctionManager;
import com.cubecleaner.auction.core.AuctionState;
import com.cubecleaner.auction.core.AuctionStatus;
import dev.cube.client.auction.AuctionPrefs;
import dev.cube.client.auction.ShowcaseMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Shows the auction item floating and spinning in the world.
 *
 * Implementation: a CLIENT-SIDE ItemEntity that only exists in your own game. The server never
 * learns about it, nobody else sees it, it cannot be picked up and it is not targetable. It is
 * removed when the auction result has been shown, when you leave the world or when you disconnect.
 */
final class Showcase {
    /** Fixed, very high entity id so it can never collide with a server-assigned id. */
    private static final int ENTITY_ID = 0x7FFFFE00;

    private static ItemEntity entity;
    private static ClientLevel entityLevel;
    private static boolean wanted;            // chosen in the pre-menu when the auction started
    private static Vec3 fixedPos;             // used by the "stays here" placement

    private Showcase() {}

    /** Called by the pre-menu right when an auction is started. */
    static void request(boolean show3d) {
        wanted = show3d;
        fixedPos = null;
    }

    static void clear() {
        removeEntity();
        wanted = false;
        fixedPos = null;
    }

    static void tick(Minecraft mc, AuctionManager manager) {
        AuctionState state = manager.state();
        boolean show = wanted
                && state.status() != AuctionStatus.IDLE
                && manager.isHudVisible()
                && mc.player != null && mc.level != null
                && !state.item().isEmpty();
        if (!show) {
            removeEntity();
            if (state.status() == AuctionStatus.IDLE) wanted = false;
            return;
        }
        if (entity != null && entityLevel != mc.level) {   // changed world: the old entity is gone with it
            entity = null;
            entityLevel = null;
        }
        Vec3 target = targetPos(mc);
        if (entity == null) {
            ItemStack one = state.item().copyWithCount(1);   // one clean item, not a stack of copies
            entity = new ItemEntity(mc.level, target.x, target.y, target.z, one);
            entity.setId(ENTITY_ID);
            entity.setNoGravity(true);
            entity.setNeverPickUp();
            entity.setDeltaMovement(Vec3.ZERO);
            mc.level.addEntity(entity);
            entityLevel = mc.level;
        }
        entity.setOldPosAndRot();       // keeps movement smooth between ticks
        entity.setPos(target.x, target.y, target.z);
        entity.setDeltaMovement(Vec3.ZERO);
    }

    private static Vec3 targetPos(Minecraft mc) {
        if (AuctionPrefs.placement() == ShowcaseMath.Placement.STAY_HERE && fixedPos != null) return fixedPos;
        double[] t = ShowcaseMath.target(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                mc.player.getEyeHeight(), mc.player.getYRot(), AuctionPrefs.distance(), 0.0, -0.35);
        Vec3 v = new Vec3(t[0], t[1], t[2]);
        if (AuctionPrefs.placement() == ShowcaseMath.Placement.STAY_HERE) fixedPos = v;
        return v;
    }

    private static void removeEntity() {
        if (entity != null && entityLevel != null) {
            try {
                entityLevel.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
            } catch (RuntimeException ignored) {
                // world already gone
            }
        }
        entity = null;
        entityLevel = null;
    }
}
