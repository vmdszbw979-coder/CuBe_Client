package dev.cube.client;

import dev.cube.client.pet.SlimePet;

public class PetTests {
    static int pass, fail;
    static void check(boolean ok, String name) { if (ok) { pass++; System.out.println("PASS " + name); } else { fail++; System.out.println("FAIL " + name); } }

    public static void main(String[] a) {
        // follows a distant owner by hopping, ends close, never goes below ground
        SlimePet p = new SlimePet();
        p.teleportTo(0, 64, 0);
        boolean sawAir = false, sawCrouch = false, below = false, bad = false;
        for (int i = 0; i < 60 * 8; i++) {
            p.update(1 / 60.0, 10, 0, 64, 64);
            sawAir |= p.phase() == SlimePet.Phase.AIR;
            sawCrouch |= p.phase() == SlimePet.Phase.CROUCH;
            below |= p.y < 64 - 1e-9;
            bad |= Double.isNaN(p.x) || Double.isNaN(p.y) || p.scaleY() < 0.45 || p.scaleY() > 1.6;
        }
        check(sawCrouch && sawAir, "crouches then hops");
        check(!below, "never below ground");
        check(!bad, "no NaN, scale within limits");
        check(Math.hypot(10 - p.x, 0 - p.z) < 3.0, "ends near the owner");

        // stays put when owner is close
        SlimePet q = new SlimePet();
        q.teleportTo(0, 64, 0);
        for (int i = 0; i < 120; i++) q.update(1 / 60.0, 1.0, 0, 64, 64);
        check(q.x == 0 && q.z == 0 && q.phase() != SlimePet.Phase.AIR, "idle when close");

        // teleports when far away
        SlimePet t = new SlimePet();
        t.teleportTo(0, 64, 0);
        t.update(1 / 60.0, 100, 100, 64, 64);
        check(Math.hypot(100 - t.x, 100 - t.z) < 3, "teleports beside owner when too far");

        // a huge dt is clamped (lag spike)
        SlimePet l = new SlimePet();
        l.teleportTo(0, 64, 0);
        l.update(5.0, 6, 0, 64, 64);
        check(l.y < 70 && !Double.isNaN(l.x), "lag spike clamped");

        // squash volume roughly preserved
        double sy = 0.6; SlimePet v = new SlimePet();
        check(v.scaleXZ() * v.scaleXZ() * v.scaleY() > 0.9 && v.scaleXZ() * v.scaleXZ() * v.scaleY() < 1.1, "volume ~1 at rest");

        // landing squashes (scaleY < 1 right after landing)
        SlimePet s = new SlimePet();
        s.teleportTo(0, 64, 0);
        boolean squashed = false, prevAir = false;
        for (int i = 0; i < 60 * 3; i++) {
            s.update(1 / 60.0, 8, 0, 64, 64);
            if (prevAir && s.phase() == SlimePet.Phase.LAND) squashed |= s.scaleY() < 0.8;
            prevAir = s.phase() == SlimePet.Phase.AIR;
        }
        check(squashed, "squashes on landing");

        // ground raise: pet follows a step up
        SlimePet g = new SlimePet();
        g.teleportTo(0, 64, 0);
        for (int i = 0; i < 60; i++) g.update(1 / 60.0, 0.5, 0, 65, 65);
        check(Math.abs(g.y - 65) < 1e-6, "snaps to new ground height when idle");

        System.out.println(pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }
}
