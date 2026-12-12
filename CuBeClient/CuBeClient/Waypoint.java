package dev.cube.client.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** Personal waypoints. Pure data and maths; the HUD or world renderer draws them. */
public final class Waypoint {
    public record Point(String name, String dimension, double x, double y, double z, int colorArgb) { }

    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N} _-]{1,24}");
    private static final int MAX = 200;
    private final List<Point> points = new ArrayList<>();

    public boolean add(Point p) {
        if (p == null || !NAME.matcher(p.name()).matches() || points.size() >= MAX) return false;
        if (find(p.name(), p.dimension()).isPresent()) return false;
        points.add(p);
        return true;
    }

    public boolean remove(String name, String dimension) {
        return points.removeIf(p -> p.name().equalsIgnoreCase(name) && p.dimension().equals(dimension));
    }

    public Optional<Point> find(String name, String dimension) {
        return points.stream().filter(p -> p.name().equalsIgnoreCase(name) && p.dimension().equals(dimension)).findFirst();
    }

    public List<Point> all() { return List.copyOf(points); }

    /** Waypoints of one dimension, nearest first. */
    public List<Point> nearest(String dimension, double px, double py, double pz) {
        return points.stream().filter(p -> p.dimension().equals(dimension))
                .sorted(Comparator.comparingDouble(p -> distance(p, px, py, pz))).toList();
    }

    public static double distance(Point p, double px, double py, double pz) {
        double dx = p.x() - px, dy = p.y() - py, dz = p.z() - pz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Yaw (Minecraft convention) the player must face to look at the waypoint. */
    public static double yawTo(Point p, double px, double pz) {
        return Math.toDegrees(Math.atan2(-(p.x() - px), p.z() - pz));
    }

    /** Signed smallest turn in degrees (-180..180) from the current yaw to the target yaw. */
    public static double angleDelta(double currentYaw, double targetYaw) {
        double d = ((targetYaw - currentYaw + 180) % 360 + 360) % 360 - 180;
        return d;
    }
}
