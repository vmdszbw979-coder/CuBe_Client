package dev.cube.client.optimizer;

/**
 * Suggests a render distance from the measured average FPS. Changes one chunk
 * at a time with a cooldown (hysteresis) so the view does not flicker, and
 * never goes above the limit the player chose.
 */
public final class DynamicRenderDistance {
    private final int minChunks;
    private final int userMaxChunks;
    private final long cooldownMs;
    private long lastChange = Long.MIN_VALUE / 2;

    public DynamicRenderDistance(int minChunks, int userMaxChunks, long cooldownMs) {
        if (minChunks < 2 || userMaxChunks < minChunks) throw new IllegalArgumentException("bad range");
        this.minChunks = minChunks;
        this.userMaxChunks = userMaxChunks;
        this.cooldownMs = cooldownMs;
    }

    /** @return the render distance to use now (equal to {@code current} when nothing should change). */
    public int suggest(double avgFps, double targetFps, int current, long nowMs) {
        if (avgFps <= 0 || nowMs - lastChange < cooldownMs) return clamp(current);
        int next = current;
        if (avgFps < targetFps * 0.9) next = current - 1;
        else if (avgFps > targetFps * 1.5) next = current + 1;
        next = clamp(next);
        if (next != current) lastChange = nowMs;
        return next;
    }

    private int clamp(int v) { return Math.max(minChunks, Math.min(userMaxChunks, v)); }
}
