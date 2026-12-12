package dev.cube.client.util;

/** Counts consecutive hits; the combo ends after a timeout or when you are hit. */
public final class ComboTracker {
    private final long timeoutMs;
    private int combo;
    private long lastHit = Long.MIN_VALUE / 2;

    public ComboTracker(long timeoutMs) { this.timeoutMs = timeoutMs; }

    public void hit(long nowMs) {
        combo = (nowMs - lastHit <= timeoutMs) ? combo + 1 : 1;
        lastHit = nowMs;
    }

    public void gotHit() { combo = 0; }

    public int combo(long nowMs) {
        return nowMs - lastHit <= timeoutMs ? combo : 0;
    }
}
