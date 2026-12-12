package dev.cube.client.emotes;

import java.util.ArrayList;
import java.util.List;

/**
 * Selection wheel with a fixed number of slots. Slot 0 is straight up, the
 * rest follow clockwise. Slots hold emote ids; null means empty.
 */
public final class EmoteWheel {
    private final List<String> slots;

    public EmoteWheel(int slotCount) {
        if (slotCount < 2 || slotCount > 16) throw new IllegalArgumentException("slotCount 2..16");
        slots = new ArrayList<>(java.util.Collections.nCopies(slotCount, null));
    }

    public int size() { return slots.size(); }

    public boolean assign(int slot, String emoteId) {
        if (slot < 0 || slot >= slots.size()) return false;
        slots.set(slot, emoteId);
        return true;
    }

    public String emoteAt(int slot) {
        return slot < 0 || slot >= slots.size() ? null : slots.get(slot);
    }

    /**
     * @param dx pointer offset from the wheel centre, +x right
     * @param dy pointer offset from the wheel centre, +y DOWN (screen coordinates)
     * @param deadZone radius in which nothing is selected
     * @return slot index or -1 when inside the dead zone
     */
    public int slotAt(double dx, double dy, double deadZone) {
        if (Math.hypot(dx, dy) < deadZone) return -1;
        double angle = Math.atan2(dx, -dy);            // 0 = up, clockwise positive
        if (angle < 0) angle += 2 * Math.PI;
        double sector = 2 * Math.PI / slots.size();
        // Slot centres sit on the axes, so shift by half a sector.
        return (int) (((angle + sector / 2) % (2 * Math.PI)) / sector);
    }
}
