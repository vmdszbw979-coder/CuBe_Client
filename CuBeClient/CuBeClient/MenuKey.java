package dev.cube.client.gui;

/** Key that opens the CuBe menu. Default Z (GLFW 90). The player can rebind it; invalid codes are ignored. */
public final class MenuKey {
    public static final int DEFAULT = 90; // GLFW_KEY_Z
    private static int key = DEFAULT;

    private MenuKey() {}

    public static int get() { return key; }

    /** Accepts printable/function key codes only. ESC (256) and unbound (-1) are refused so the menu can always be opened. */
    public static boolean set(int code) {
        if (code < 32 || code == 256 || code > 348) return false;
        key = code;
        return true;
    }

    public static void reset() { key = DEFAULT; }
    public static boolean matches(int code) { return code == key; }
}
