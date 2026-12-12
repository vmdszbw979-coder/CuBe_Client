package dev.cube.client.module.player;

import dev.cube.client.core.Category;
import dev.cube.client.core.Module;
import dev.cube.client.core.Setting;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Stops accidental item drops from chosen slots. Comfort only: it blocks your own
 * drop key presses, nothing else. The game hook (cancel the drop) is not wired yet.
 */
public final class DropProtectionModule extends Module {
    public static final String BLOCK = "Block";
    public static final String DOUBLE_TAP = "Double tap";

    public final Setting.Choice mode = register(new Setting.Choice("mode", "Mode", DOUBLE_TAP, List.of(BLOCK, DOUBLE_TAP)));
    public final Setting.Num window = register(new Setting.Num("window", "Double tap window (ms)", 600, 200, 2000, 50));
    public final Setting.Bool allSlots = register(new Setting.Bool("all_slots", "Protect all slots", false));
    public final Setting.Bool hotbarOnly = register(new Setting.Bool("hotbar_only", "Only hotbar when protecting all", false));
    public final Setting.Text slots = register(new Setting.Text("slots", "Protected slots (e.g. 0,1,8)", "0", 64));
    public final Setting.Bool notifyOnBlock = register(new Setting.Bool("notify", "Show a notice when blocked", true));

    private Set<Integer> parsed = parseSlots("0");
    private int lastSlot = -1;
    private long lastMs;

    public DropProtectionModule() {
        super("drop_protection", "Drop Protection", Category.PLAYER,
                "Protects chosen slots from accidental drops.", Status.PARTIAL);
        slots.onChange(s -> parsed = parseSlots(s));
    }

    /** @return true when the drop may go through. */
    public boolean allowDrop(int slot, long nowMs) {
        if (!enabled()) return true;
        boolean isProtected = (allSlots.get() && (!hotbarOnly.get() || slot < 9)) || parsed.contains(slot);
        if (!isProtected) return true;
        if (BLOCK.equals(mode.get())) return false;
        if (slot == lastSlot && nowMs - lastMs <= window.get()) {
            lastSlot = -1;
            return true;
        }
        lastSlot = slot;
        lastMs = nowMs;
        return false;
    }

    /** Text for the notice shown after a blocked drop, or empty when notices are off. */
    public String blockedMessage() {
        if (!notifyOnBlock.get()) return "";
        return BLOCK.equals(mode.get()) ? "Drop blocked" : "Press again to drop";
    }

    /** Parses "0, 1,8"; ignores junk and negative numbers. */
    public static Set<Integer> parseSlots(String text) {
        Set<Integer> out = new HashSet<>();
        if (text == null) return out;
        for (String part : text.split(",")) {
            try {
                int v = Integer.parseInt(part.trim());
                if (v >= 0 && v < 100) out.add(v);
            } catch (NumberFormatException ignored) { }
        }
        return out;
    }
}
