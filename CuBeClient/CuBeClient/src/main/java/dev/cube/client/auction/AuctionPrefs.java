package dev.cube.client.auction;

/** Choices of the auction pre-menu that are kept while the game runs. No Minecraft types. */
public final class AuctionPrefs {
    private static boolean show3d = true;
    private static ShowcaseMath.Placement placement = ShowcaseMath.Placement.FOLLOW_VIEW;
    private static double distance = 1.8;

    private AuctionPrefs() {}

    public static synchronized boolean show3d() { return show3d; }
    public static synchronized void setShow3d(boolean v) { show3d = v; }
    public static synchronized ShowcaseMath.Placement placement() { return placement; }
    public static synchronized void setPlacement(ShowcaseMath.Placement p) { if (p != null) placement = p; }
    public static synchronized double distance() { return distance; }
    public static synchronized void setDistance(double d) { distance = ShowcaseMath.clampDistance(d); }
}
