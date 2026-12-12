package dev.cube.client.pet;

/**
 * Movement and squash/stretch of the Slime pet cosmetic. Pure maths, no Minecraft
 * types, so it is unit-tested. The renderer reads position, yaw and the scale
 * values every frame; the client hook feeds it the owner's position and the ground
 * height under the pet. Purely visual: it never collides with or affects anything.
 *
 * Behaviour: the slime idles with a soft breathing wobble, and when the owner gets
 * further than followDistance it crouches (anticipation), hops towards the owner,
 * lands with a squash and repeats. Far away it teleports beside the owner.
 */
public final class SlimePet {
    public enum Phase { IDLE, CROUCH, AIR, LAND }

    // tuning (blocks, seconds)
    public double followDistance = 2.2;
    public double stopDistance = 1.2;
    public double teleportDistance = 24;
    public double jumpSpeed = 6.2;
    public double gravity = 22;
    public double maxHop = 3.6;
    public double crouchTime = 0.10;
    public double landTime = 0.12;

    // state
    public double x, y, z;
    public double yaw;           // radians, direction the face points
    private double vy;
    private double hopVx, hopVz;
    private Phase phase = Phase.IDLE;
    private double phaseTime;
    private double idleClock;
    private double squash;       // spring position: + stretched, - squashed
    private double squashVel;
    private boolean placed;

    public Phase phase() { return phase; }
    public boolean onGround() { return phase != Phase.AIR; }

    /** Scale on the vertical axis (1 = normal). */
    public double scaleY() { return clamp(1 + squash + breathing(), 0.45, 1.6); }
    /** Scale on the horizontal axes, volume-preserving against scaleY. */
    public double scaleXZ() { double sy = scaleY(); return clamp(1 / Math.sqrt(sy), 0.8, 1.45); }

    private double breathing() { return phase == Phase.IDLE ? Math.sin(idleClock * 3.0) * 0.03 : 0; }

    public void teleportTo(double nx, double ny, double nz) {
        x = nx; y = ny; z = nz; vy = 0; hopVx = hopVz = 0;
        phase = Phase.IDLE; phaseTime = 0; squash = 0; squashVel = 0; placed = true;
    }

    /** Advance by dt seconds towards the owner at (tx,tz); groundY is the floor under the pet. */
    public void update(double dt, double tx, double tz, double ownerY, double groundY) {
        if (dt <= 0 || Double.isNaN(dt)) return;
        dt = Math.min(dt, 0.1);                       // a lag spike must not launch the pet
        if (!placed) { teleportTo(tx + 1, ownerY, tz + 1); }

        double dx = tx - x, dz = tz - z;
        double dist = Math.hypot(dx, dz);
        if (dist > teleportDistance || Math.abs(ownerY - y) > teleportDistance) {
            double a = yaw + Math.PI;                 // appear behind the owner
            teleportTo(tx + Math.sin(a) * 1.5, ownerY, tz + Math.cos(a) * 1.5);
            return;
        }
        idleClock += dt;
        phaseTime += dt;
        if (dist > 1e-3 && phase != Phase.AIR) yaw = turn(yaw, Math.atan2(dx, dz), dt * 9);

        switch (phase) {
            case IDLE -> {
                y = groundY;
                if (dist > followDistance) enter(Phase.CROUCH);
            }
            case CROUCH -> {
                y = groundY;
                squash = lerp(squash, -0.32, Math.min(1, dt / crouchTime * 1.5));
                squashVel = 0;
                if (phaseTime >= crouchTime) {
                    double air = 2 * jumpSpeed / gravity;
                    double hop = clamp(dist - stopDistance, 0.4, maxHop);
                    double sp = hop / air;
                    hopVx = dist > 1e-6 ? dx / dist * sp : 0;
                    hopVz = dist > 1e-6 ? dz / dist * sp : 0;
                    vy = jumpSpeed;
                    squash = 0.25; squashVel = 0;     // launch stretch
                    enter(Phase.AIR);
                }
            }
            case AIR -> {
                x += hopVx * dt; z += hopVz * dt;
                vy -= gravity * dt;
                y += vy * dt;
                yaw = turn(yaw, Math.atan2(hopVx, hopVz), dt * 5);
                double stretch = clamp(vy / jumpSpeed, -1, 1) * 0.22;   // long going up, rounder when falling
                squash = lerp(squash, stretch, Math.min(1, dt * 14));
                if (y <= groundY && vy < 0) {
                    y = groundY; vy = 0; hopVx = hopVz = 0;
                    squash = -0.38; squashVel = 0;    // landing impact
                    enter(Phase.LAND);
                }
            }
            case LAND -> {
                y = groundY;
                springToZero(dt);
                if (phaseTime >= landTime) enter(Phase.IDLE);
            }
        }
        if (phase == Phase.IDLE) springToZero(dt);
    }

    private void enter(Phase p) { phase = p; phaseTime = 0; }

    private void springToZero(double dt) {
        double k = 160, c = 11;                        // underdamped: a little jelly wobble
        squashVel += (-k * squash - c * squashVel) * dt;
        squash += squashVel * dt;
    }

    private static double turn(double from, double to, double t) {
        double d = ((to - from + Math.PI) % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI) - Math.PI;
        return from + d * Math.min(1, t);
    }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
