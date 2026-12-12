package dev.cube.client;

import dev.cube.client.auction.AuctionPrefs;
import dev.cube.client.auction.InventoryGrid;
import dev.cube.client.auction.ShowcaseMath;

public class AuctionTests {
    static int pass, fail;
    static void check(boolean ok, String n) { if (ok) { pass++; System.out.println("PASS " + n); } else { fail++; System.out.println("FAIL " + n); } }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-9; }

    public static void main(String[] a) {
        // yaw 0 faces +Z
        double[] t = ShowcaseMath.target(10, 64, 20, 1.62, 0, 2, 0, 0);
        check(near(t[0], 10) && near(t[1], 65.62) && near(t[2], 22), "yaw 0: item 2 blocks south, at eye height");
        // yaw 90 faces -X
        t = ShowcaseMath.target(0, 0, 0, 1.6, 90, 2, 0, 0);
        check(near(t[0], -2) && Math.abs(t[2]) < 1e-9, "yaw 90: item to the west");
        // right side at yaw 0 is -X
        t = ShowcaseMath.target(0, 0, 0, 1.6, 0, 2, 0.5, 0);
        check(near(t[0], -0.5) && near(t[2], 2), "right of player at yaw 0 is -X");
        // up offset
        t = ShowcaseMath.target(0, 0, 0, 1.6, 0, 1, 0, 0.3);
        check(near(t[1], 1.9), "up offset");
        check(ShowcaseMath.clampDistance(0) == 1.0 && ShowcaseMath.clampDistance(99) == 4.0 && ShowcaseMath.clampDistance(Double.NaN) == 1.8, "distance clamped");
        check(ShowcaseMath.Placement.FOLLOW_VIEW.next() == ShowcaseMath.Placement.STAY_HERE && ShowcaseMath.Placement.STAY_HERE.next() == ShowcaseMath.Placement.FOLLOW_VIEW, "placement toggles");

        // grid: top row = main inv slot 9, bottom row = hotbar
        check(InventoryGrid.slotAt(0, 0) == 9 && InventoryGrid.slotAt(2, 8) == 35 && InventoryGrid.slotAt(3, 0) == 0 && InventoryGrid.slotAt(3, 8) == 8, "grid corners");
        check(InventoryGrid.slotAt(4, 0) == -1 && InventoryGrid.slotAt(0, 9) == -1 && InventoryGrid.slotAt(-1, 0) == -1, "outside grid");
        boolean round = true;
        for (int s = 0; s < 36; s++) round &= InventoryGrid.slotAt(InventoryGrid.rowOf(s), InventoryGrid.colOf(s)) == s;
        check(round, "slot -> cell -> slot round trip for all 36 slots");
        check(InventoryGrid.rowOf(36) == -1 && InventoryGrid.colOf(-1) == -1, "invalid slot");

        AuctionPrefs.setDistance(100);
        check(AuctionPrefs.distance() == 4.0 && AuctionPrefs.show3d(), "prefs keep clamped distance, 3D on by default");
        System.out.println(pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }
}
