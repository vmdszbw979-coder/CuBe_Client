package dev.cube.client.optimizer;

/**
 * Rolling frame-time statistics for the FPS dashboard. Fixed-size ring buffer,
 * so memory use is constant and recording a frame allocates nothing.
 */
public final class FrameMonitor {
    private final double[] frameMs;
    private int count;
    private int next;

    public FrameMonitor(int window) {
        if (window < 2) throw new IllegalArgumentException("window must be >= 2");
        this.frameMs = new double[window];
    }

    public void recordNanos(long frameNanos) {
        if (frameNanos <= 0) return;
        frameMs[next] = frameNanos / 1_000_000.0;
        next = (next + 1) % frameMs.length;
        if (count < frameMs.length) count++;
    }

    public boolean hasData() { return count > 0; }

    /** Most recent frame time in milliseconds. */
    public double lastFrameMs() {
        if (count == 0) return 0;
        return frameMs[(next - 1 + frameMs.length) % frameMs.length];
    }

    public double currentFps() {
        double ms = lastFrameMs();
        return ms <= 0 ? 0 : 1000.0 / ms;
    }

    public double averageFrameMs() {
        if (count == 0) return 0;
        double sum = 0;
        for (int i = 0; i < count; i++) sum += frameMs[i];
        return sum / count;
    }

    public double averageFps() {
        double ms = averageFrameMs();
        return ms <= 0 ? 0 : 1000.0 / ms;
    }

    /** Lowest FPS in the window, i.e. the slowest frame. */
    public double minFps() {
        if (count == 0) return 0;
        double worst = 0;
        for (int i = 0; i < count; i++) worst = Math.max(worst, frameMs[i]);
        return worst <= 0 ? 0 : 1000.0 / worst;
    }

    public void reset() {
        count = 0;
        next = 0;
    }
}
