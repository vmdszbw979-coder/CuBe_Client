package dev.cube.client.gui.mc;

import dev.cube.client.CubeClient;
import dev.cube.client.core.Category;
import dev.cube.client.core.Module;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * First in-game CuBe menu: category tabs on the left, module cards with an ON/OFF button on the right.
 * Uses vanilla buttons only. Settings editing, search, themes and cosmetics come in later steps.
 */
public final class CubeMenuScreen extends Screen {
    private static final int W = 440, H = 260, TAB_W = 120, ROW_H = 34, PER_PAGE = 5;
    private static Category current = Category.HUD;
    private static int page = 0;

    private int px, py;

    public CubeMenuScreen() {
        super(Component.literal("CuBe Client " + CubeClient.VERSION));
    }

    @Override
    protected void init() {
        px = (this.width - W) / 2;
        py = (this.height - H) / 2;

        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            final Category c = cats[i];
            Button b = Button.builder(Component.literal(c.displayName()), btn -> { current = c; page = 0; rebuildWidgets(); })
                    .bounds(px + 8, py + 34 + i * 20, TAB_W - 8, 18).build();
            b.active = c != current;
            addRenderableWidget(b);
        }

        List<Module> mods = CubeClient.get().modules().inCategory(current);
        int pages = Math.max(1, (mods.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        int from = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < mods.size(); i++) {
            final Module m = mods.get(from + i);
            int y = py + 34 + i * ROW_H;
            addRenderableWidget(Button.builder(stateLabel(m), btn -> { m.toggle(); btn.setMessage(stateLabel(m)); })
                    .bounds(px + W - 70, y + 4, 60, 20).build());
        }
        Button prev = Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); })
                .bounds(px + TAB_W + 12, py + H - 28, 24, 18).build();
        prev.active = page > 0;
        Button next = Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); })
                .bounds(px + TAB_W + 40, py + H - 28, 24, 18).build();
        next.active = page < pages - 1;
        addRenderableWidget(prev);
        addRenderableWidget(next);
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(px + W - 70, py + H - 28, 60, 18).build());
    }

    private static Component stateLabel(Module m) {
        return Component.literal(m.enabled() ? "ON" : "OFF");
    }

    @Override
    public void onClose() {
        try { CubeClient.get().config().save("default"); } catch (RuntimeException e) { CubeClient.LOGGER.error("Saving profile failed", e); }
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0x99060812);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(px - 2, py - 2, px + W + 2, py + H + 2, 0xFF34406A);
        g.fill(px, py, px + W, py + H, 0xF00F1422);
        g.fill(px, py + 26, px + W, py + 28, 0xFF222B47);
        g.fill(px + TAB_W, py + 28, px + TAB_W + 1, py + H, 0xFF222B47);
        g.drawString(this.font, this.title, px + 10, py + 9, 0xFFE8EDFF);
        g.drawString(this.font, Component.literal("Free. Nothing here costs anything."), px + W - 190, py + 9, 0xFF3DDC84);

        List<Module> mods = CubeClient.get().modules().inCategory(current);
        int from = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < mods.size(); i++) {
            Module m = mods.get(from + i);
            int y = py + 34 + i * ROW_H;
            g.fill(px + TAB_W + 8, y, px + W - 8, y + ROW_H - 4, 0xFF141B2E);
            g.drawString(this.font, m.name(), px + TAB_W + 14, y + 4, 0xFFFFFFFF);
            String status = switch (m.status()) {
                case COMPLETE -> "complete";
                case PARTIAL -> "partial";
                case PLANNED -> "planned";
            };
            int col = switch (m.status()) { case COMPLETE -> 0xFF3DDC84; case PARTIAL -> 0xFFFFC83D; case PLANNED -> 0xFF8D9BC4; };
            g.drawString(this.font, status, px + TAB_W + 14, y + 16, col);
        }
        if (mods.isEmpty()) g.drawString(this.font, "No modules in this category yet.", px + TAB_W + 14, py + 40, 0xFF8D9BC4);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
