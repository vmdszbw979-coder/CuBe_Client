package dev.cube.client.gui;

import java.util.ArrayList;
import java.util.List;

/** Toast notifications: time-limited, at most {@code maxVisible} shown, extras wait in a queue. */
public final class NotificationManager {
    public enum Kind { INFO, SUCCESS, WARNING, ERROR }

    public record Toast(String title, String text, Kind kind, long durationMs) { }

    public static final class Active {
        public final Toast toast;
        public final long shownAtMs;
        Active(Toast t, long now) { toast = t; shownAtMs = now; }

        /** 0..1 fade: quick fade in, fade out in the last 250 ms. */
        public double alpha(long nowMs) {
            long age = nowMs - shownAtMs, left = toast.durationMs() - age;
            if (age < 0 || left <= 0) return 0;
            double in = Math.min(1, age / 200.0), out = Math.min(1, left / 250.0);
            return Math.min(in, out);
        }
    }

    private final int maxVisible;
    private final int maxQueued;
    private final List<Active> visible = new ArrayList<>();
    private final List<Toast> queue = new ArrayList<>();

    public NotificationManager(int maxVisible, int maxQueued) {
        this.maxVisible = Math.max(1, maxVisible);
        this.maxQueued = Math.max(0, maxQueued);
    }

    public boolean push(Toast t, long nowMs) {
        if (t == null || t.durationMs() <= 0) return false;
        // The same message twice in a row is dropped, so spam cannot flood the screen.
        for (Active a : visible) if (a.toast.equals(t)) return false;
        if (visible.size() < maxVisible) { visible.add(new Active(t, nowMs)); return true; }
        if (queue.size() >= maxQueued) return false;
        queue.add(t);
        return true;
    }

    /** Call once per frame. */
    public void tick(long nowMs) {
        visible.removeIf(a -> nowMs - a.shownAtMs >= a.toast.durationMs());
        while (visible.size() < maxVisible && !queue.isEmpty()) visible.add(new Active(queue.remove(0), nowMs));
    }

    public List<Active> visible() { return List.copyOf(visible); }
    public int queued() { return queue.size(); }
}
