package dev.cube.client.util;

import java.util.ArrayDeque;

/** Clicks per second over a sliding one-second window. */
public final class CpsCounter {
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();

    public void click(long nowMs) {
        clicks.addLast(nowMs);
        prune(nowMs);
    }

    public int cps(long nowMs) {
        prune(nowMs);
        return clicks.size();
    }

    private void prune(long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() >= 1000) clicks.pollFirst();
    }
}
