package dev.cube.client.auction.mc;

import com.cubecleaner.auction.Lang;
import com.cubecleaner.auction.client.gui.AuctionScreen;
import com.cubecleaner.auction.core.AmountParser;
import com.cubecleaner.auction.core.AuctionDuration;
import com.cubecleaner.auction.core.AuctionManager;
import com.cubecleaner.auction.core.StartResult;
import dev.cube.client.auction.AuctionPrefs;
import dev.cube.client.auction.InventoryGrid;
import dev.cube.client.auction.ShowcaseMath;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Pre-menu for a new auction: pick any item from your inventory, choose duration and minimum bid,
 * and decide whether the item should also be shown in 3D in the world.
 * Uses vanilla widgets only (buttons, edit box, checkbox) so it follows the game's own input handling.
 */
public final class AuctionPrepScreen extends Screen {
    private static final int W = 380, H = 238, SLOT = 18;

    private final AuctionManager manager = AuctionManager.get();
    private int selected = -1;                 // inventory slot, -1 = nothing chosen yet
    private int px, py, gridX, gridY, rightX, rightW;
    private EditBox minBidBox;
    private Component error = Component.empty();

    public AuctionPrepScreen() {
        super(Component.translatable("cubeclient.auction.title"));
        // Start with the held item selected, like the original window did.
        if (net.minecraft.client.Minecraft.getInstance().player != null) {
            int held = net.minecraft.client.Minecraft.getInstance().player.getInventory().getSelectedSlot();
            if (!stackAt(held).isEmpty()) selected = held;
        }
    }

    private ItemStack stackAt(int slot) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null || slot < 0 || slot >= InventoryGrid.SLOTS) return ItemStack.EMPTY;
        return player.getInventory().getItem(slot);
    }

    @Override
    protected void init() {
        px = (this.width - W) / 2;
        py = (this.height - H) / 2;
        gridX = px + 12;
        gridY = py + 40;
        rightX = gridX + SLOT * InventoryGrid.COLS + 14;
        rightW = px + W - 12 - rightX;

        // Inventory grid: one flat button per slot; icons are drawn on top in render().
        for (int row = 0; row < InventoryGrid.ROWS; row++) {
            for (int col = 0; col < InventoryGrid.COLS; col++) {
                final int slot = InventoryGrid.slotAt(row, col);
                int x = gridX + col * SLOT;
                int y = gridY + row * SLOT + (row == 3 ? 4 : 0);
                Button b = Button.builder(Component.empty(), btn -> { selected = slot; error = Component.empty(); })
                        .bounds(x, y, SLOT, SLOT).build();
                b.active = !stackAt(slot).isEmpty();
                addRenderableWidget(b);
            }
        }

        // Duration buttons (labels come from the auction mod's own language file).
        AuctionDuration[] ds = AuctionDuration.values();
        int bw = rightW / ds.length;
        for (int i = 0; i < ds.length; i++) {
            final AuctionDuration d = ds[i];
            Component label = Lang.t(d.shortKey());
            if (d == manager.draftDuration()) label = Component.empty().append(label).withStyle(ChatFormatting.YELLOW);
            addRenderableWidget(Button.builder(label, b -> { manager.setDraftDuration(d); rebuildWidgets(); })
                    .bounds(rightX + i * bw, py + 40, bw, 18).build());
        }

        // Minimum bid (digits only, same limits as the original window).
        minBidBox = new EditBox(this.font, rightX, py + 78, rightW, 18, Lang.t("gui.min_bid"));
        minBidBox.setMaxLength(AmountParser.MAX_DIGITS);
        minBidBox.setFilter(AmountParser::isValidInput);
        minBidBox.setHint(Lang.t("gui.min_bid.hint"));
        minBidBox.setValue(manager.draftMinBid());
        minBidBox.setResponder(text -> { manager.setDraftMinBid(text); error = Component.empty(); });
        addRenderableWidget(minBidBox);

        // 3D options
        addRenderableWidget(Checkbox.builder(Component.translatable("cubeclient.auction.show3d"), this.font)
                .pos(rightX, py + 106).selected(AuctionPrefs.show3d())
                .onValueChange((box, value) -> AuctionPrefs.setShow3d(value)).build());
        addRenderableWidget(Button.builder(placementLabel(), b -> {
                    AuctionPrefs.setPlacement(AuctionPrefs.placement().next());
                    b.setMessage(placementLabel());
                }).bounds(rightX, py + 132, rightW, 18).build());

        // Actions
        addRenderableWidget(Button.builder(Component.translatable("cubeclient.auction.start"), b -> onStart())
                .bounds(px + W - 12 - 150 - 6 - 70, py + H - 30, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("cubeclient.auction.cancel"), b -> onClose())
                .bounds(px + W - 12 - 70, py + H - 30, 70, 20).build());
    }

    private Component placementLabel() {
        return Component.translatable(AuctionPrefs.placement() == ShowcaseMath.Placement.FOLLOW_VIEW
                ? "cubeclient.auction.placement.follow" : "cubeclient.auction.placement.stay");
    }

    private void onStart() {
        ItemStack stack = stackAt(selected);
        if (stack.isEmpty()) { error = Component.translatable("cubeclient.auction.error.pick"); return; }
        long bid = AmountParser.parseMinimumBid(minBidBox.getValue());
        StartResult result = manager.start(stack.copy(), bid, manager.draftDuration());
        switch (result) {
            case OK -> {
                Showcase.request(AuctionPrefs.show3d());
                this.minecraft.setScreen(new AuctionScreen());   // the original window now shows the running auction
            }
            case NO_ITEM -> error = Lang.t("gui.error.no_item");
            case INVALID_BID -> error = Lang.t("gui.error.invalid_bid");
            case ALREADY_RUNNING -> error = Lang.t("gui.error.running");
        }
    }

    /** Keep the world visible around the window, like the original auction window does. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // panel
        g.fill(px - 2, py - 2, px + W + 2, py + H + 2, 0xFF34406A);
        g.fill(px, py, px + W, py + H, 0xE60F1422);
        g.fill(px, py + 28, px + W, py + 30, 0xFF222B47);
        g.drawString(this.font, this.title, px + 12, py + 10, 0xFFE8EDFF);

        // section labels
        g.drawString(this.font, Component.translatable("cubeclient.auction.choose_item"), gridX, py + 32, 0xFF8D9BC4);
        g.drawString(this.font, Component.translatable("cubeclient.auction.duration"), rightX, py + 32, 0xFF8D9BC4);
        g.drawString(this.font, Lang.t("gui.min_bid"), rightX, py + 68, 0xFF8D9BC4);

        super.render(g, mouseX, mouseY, partialTick);   // widgets

        // item icons on top of the slot buttons
        for (int slot = 0; slot < InventoryGrid.SLOTS; slot++) {
            ItemStack s = stackAt(slot);
            if (s.isEmpty()) continue;
            int row = InventoryGrid.rowOf(slot), col = InventoryGrid.colOf(slot);
            int x = gridX + col * SLOT + 1, y = gridY + row * SLOT + (row == 3 ? 4 : 0) + 1;
            g.renderItem(s, x, y);
            g.renderItemDecorations(this.font, s, x, y);
        }
        // selection frame
        if (selected >= 0) {
            int row = InventoryGrid.rowOf(selected), col = InventoryGrid.colOf(selected);
            int x = gridX + col * SLOT, y = gridY + row * SLOT + (row == 3 ? 4 : 0);
            int c = 0xFF7FA0FF;
            g.fill(x, y, x + SLOT, y + 2, c); g.fill(x, y + SLOT - 2, x + SLOT, y + SLOT, c);
            g.fill(x, y, x + 2, y + SLOT, c); g.fill(x + SLOT - 2, y, x + SLOT, y + SLOT, c);
        }
        // chosen item line
        ItemStack chosen = stackAt(selected);
        Component line = chosen.isEmpty()
                ? Component.translatable("cubeclient.auction.none_selected")
                : Component.translatable("cubeclient.auction.selected", chosen.getHoverName(), chosen.getCount());
        g.drawString(this.font, line, gridX, gridY + SLOT * 4 + 12, chosen.isEmpty() ? 0xFF8D9BC4 : 0xFFFFFFFF);

        if (!error.getString().isEmpty()) {
            g.drawString(this.font, error, px + 12, py + H - 24, 0xFFFF6B6B);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
