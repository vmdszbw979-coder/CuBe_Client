package dev.cube.client.auction;

/**
 * Maps the on-screen grid of the item picker to player inventory slots.
 * Player inventory: slots 0-8 are the hotbar, 9-35 the main inventory.
 * On screen: three main rows on top, the hotbar row at the bottom (like the vanilla inventory).
 */
public final class InventoryGrid {
    public static final int COLS = 9, ROWS = 4, SLOTS = 36;
    private InventoryGrid() {}

    /** @return inventory slot for a grid cell, or -1 outside the grid */
    public static int slotAt(int row, int col) {
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) return -1;
        return row == 3 ? col : 9 + row * COLS + col;
    }

    public static int rowOf(int slot) { return slot < 0 || slot >= SLOTS ? -1 : slot < 9 ? 3 : (slot - 9) / COLS; }
    public static int colOf(int slot) { return slot < 0 || slot >= SLOTS ? -1 : slot < 9 ? slot : (slot - 9) % COLS; }
}
