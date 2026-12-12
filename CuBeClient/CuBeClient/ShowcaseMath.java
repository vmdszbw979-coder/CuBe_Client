package dev.cube.client.auction;

/**
 * Where the 3D auction item floats. Pure maths, no Minecraft types, unit-tested.
 * Minecraft yaw: 0 = looking towards +Z (south), 90 = towards -X (west).
 */
public final class ShowcaseMath {
    private ShowcaseMath() {}

    public enum Placement { FOLLOW_VIEW, STAY_HERE;
        public Placement next() { return this == FOLLOW_VIEW ? STAY_HERE : FOLLOW_VIEW; }
    }

    /**
     * Point in front of the player at eye height.
     * @param side positive = to the player's right
     * @param up   offset above the eyes
     */
    public static double[] target(double px, double py, double pz, double eyeHeight,
                                  double yawDeg, double dist, double side, double up) {
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);      // forward
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);     // right
        return new double[] { px + fx * dist + rx * side, py + eyeHeight + up, pz + fz * dist + rz * side };
    }

    /** Clamp the user-chosen distance to a range that never clips into the player or hides the view. */
    public static double clampDistance(double d) {
        if (Double.isNaN(d)) return 1.8;
        return Math.max(1.0, Math.min(4.0, d));
    }
}
