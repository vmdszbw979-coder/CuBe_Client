package dev.cube.client.util;

/**
 * Auto Reconnect timing: waits longer after every failed attempt (2, 4, 8 ... seconds,
 * capped) and gives up after a limit, so a server is never hammered with requests.
 */
public final class ReconnectPolicy {
    private final int maxAttempts;
    private final long baseDelayMs;
    private final long maxDelayMs;
    private int attempts;

    public ReconnectPolicy(int maxAttempts, long baseDelayMs, long maxDelayMs) {
        this.maxAttempts = Math.max(1, maxAttempts);
        this.baseDelayMs = Math.max(500, baseDelayMs);
        this.maxDelayMs = Math.max(this.baseDelayMs, maxDelayMs);
    }

    public boolean canRetry() { return attempts < maxAttempts; }
    public int attempts() { return attempts; }

    /** Delay before the next attempt; counts the attempt. Returns -1 when the limit is reached. */
    public long nextDelayMs() {
        if (!canRetry()) return -1;
        long delay = baseDelayMs << Math.min(attempts, 20);
        attempts++;
        return Math.min(delay, maxDelayMs);
    }

    public void reset() { attempts = 0; }
}
