package dev.cube.client.util;

/** Horizontal speed in blocks per second from two position samples. */
public final class Speedometer {
    private Speedometer() { }

    public static double blocksPerSecond(double dx, double dz, double dtSeconds) {
        if (dtSeconds <= 0) return 0;
        return Math.sqrt(dx * dx + dz * dz) / dtSeconds;
    }
}
