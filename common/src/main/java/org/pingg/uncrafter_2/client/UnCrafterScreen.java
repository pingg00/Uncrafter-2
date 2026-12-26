package org.pingg.uncrafter_2.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.pingg.uncrafter_2.UnCrafterMenu;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.UncraftLogic;

import java.util.Locale;

import static org.pingg.uncrafter_2.UnCrafterMenu.PANEL_H;
import static org.pingg.uncrafter_2.UnCrafterMenu.PANEL_W;
import static org.pingg.uncrafter_2.UnCrafterMenu.PANEL_X;
import static org.pingg.uncrafter_2.UnCrafterMenu.VARIANT_COLS;
import static org.pingg.uncrafter_2.UnCrafterMenu.VARIANT_ROWS;

/** Uncrafter screen with the recipe variant panel on the left. */
public class UnCrafterScreen extends AbstractContainerScreen<UnCrafterMenu> {
    private static final Identifier TEXTURE = ModContent.id("textures/gui/uncrafter.png");

    private static final int PANEL_U = 176, SPRITE_V = 90;
    private static final int SCROLLER_X = 64, SCROLLER_TOP = 8, SCROLLER_H = 15, TRACK_H = 70;

    private boolean draggingScroller;

    public UnCrafterScreen(UnCrafterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 176;
        inventoryLabelY = imageHeight - 94;
    }

    public int panelLeft() {
        return leftPos + PANEL_X;
    }

    public int panelTop() {
        return topPos;
    }

    private void sendButton(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private boolean isOverPanel(double mouseX, double mouseY) {
        int x = leftPos + PANEL_X, y = topPos;
        return mouseX >= x && mouseX < x + PANEL_W && mouseY >= y && mouseY < y + PANEL_H;
    }

    private boolean isOverScrollTrack(double mouseX, double mouseY) {
        int x = leftPos + PANEL_X + SCROLLER_X - 1, y = topPos + SCROLLER_TOP - 1;
        return mouseX >= x && mouseX < x + 8 && mouseY >= y && mouseY < y + TRACK_H + 2;
    }

    private void scrollToMouse(double mouseY) {
        int max = menu.getMaxScrollRow();
        if (max == 0) return;
        double position = (mouseY - topPos - SCROLLER_TOP - SCROLLER_H / 2.0) / (TRACK_H - SCROLLER_H);
        int row = (int) Math.round(Math.max(0, Math.min(1, position)) * max);
        if (row != menu.getScrollRow()) sendButton(UnCrafterMenu.BUTTON_SCROLL_TO + row);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop) {
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop) && !isOverPanel(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && isOverScrollTrack(event.x(), event.y()) && menu.getMaxScrollRow() > 0) {
            draggingScroller = true;
            scrollToMouse(event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingScroller) {
            scrollToMouse(event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingScroller = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isOverPanel(mouseX, mouseY) && scrollY != 0) {
            sendButton(scrollY > 0 ? UnCrafterMenu.BUTTON_SCROLL_UP : UnCrafterMenu.BUTTON_SCROLL_DOWN);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        sprite(g, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int panelX = leftPos + PANEL_X, panelY = topPos;
        sprite(g, panelX, panelY, PANEL_U, 0, PANEL_W, PANEL_H);

        int selected = menu.getSelectedVariant();
        int row = selected / VARIANT_COLS - menu.getScrollRow();
        if (menu.getVariantCount() > 0 && row >= 0 && row < VARIANT_ROWS) {
            int col = selected % VARIANT_COLS;
            sprite(g, panelX + 7 + col * 18, panelY + 7 + row * 18, PANEL_U + 12, SPRITE_V, 18, 18);
        }

        int max = menu.getMaxScrollRow();
        int scrollerY = panelY + SCROLLER_TOP + (max == 0 ? 0 : menu.getScrollRow() * (TRACK_H - SCROLLER_H) / max);
        sprite(g, panelX + SCROLLER_X, scrollerY, max > 0 ? PANEL_U : PANEL_U + 6, SPRITE_V, 6, SCROLLER_H);
    }

    private void sprite(GuiGraphics g, int x, int y, int u, int v, int width, int height) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, u, v, width, height, 256, 256);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);

        if (menu.isLocked()) {
            Component left = Component.translatable("gui.uncrafter_2.takes_left", menu.getTakesLeft());
            g.drawString(font, left, 127 - font.width(left) / 2, 77, 0xFF404040, false);
        }

        UncraftLogic.Reason reason = menu.getFailReason();
        if (reason != UncraftLogic.Reason.NONE && !menu.isLocked()) {
            Component msg = Component.translatable(
                    "gui.uncrafter_2.reason." + reason.name().toLowerCase(Locale.ROOT), menu.getFailArg());
            g.drawWordWrap(font, msg, 8, 63, 86, 0xFF8B2020);
        } else {
            int xp = menu.getXpCost();
            if (xp > 0) {
                var player = minecraft.player;
                boolean enough = player.getAbilities().instabuild || player.experienceLevel >= xp;
                g.drawString(font, Component.translatable("gui.uncrafter_2.xp_cost", xp), 8, 63, enough ? 0xFF404040 : 0xFFA02020, false);
            }
            if (menu.getLossPercent() > 0) {
                g.drawString(font, Component.translatable("gui.uncrafter_2.loss", menu.getLossPercent() + "%"), 8, 72, 0xFF404040, false);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
