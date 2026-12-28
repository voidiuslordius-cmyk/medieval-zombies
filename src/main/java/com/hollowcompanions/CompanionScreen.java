package com.hollowcompanions;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class CompanionScreen extends AbstractContainerScreen<CompanionMenu> {
    private static final String[] MODES = {"Follow", "Stay", "Gather"};
    private final Button[] buttons = new Button[6];

    public CompanionScreen(CompanionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 232;
        inventoryLabelY = 139;
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < buttons.length; i++) {
            final int id = i;
            buttons[i] = addRenderableWidget(Button.builder(Component.empty(),
                            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(leftPos + 98, topPos + 17 + i * 13, 72, 12).build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Companion c = menu.companion;
        if (c != null) {
            String[] labels = {MODES[c.mode()], Companion.HAIR[c.hair()], Companion.HAIR_COLOR[c.hairColor()],
                    Companion.EARS[c.ears()], Companion.OUTFIT[c.outfit()], Companion.COLOR[c.color()]};
            for (int i = 0; i < buttons.length; i++) buttons[i].setMessage(Component.literal(labels[i]));
        }
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2118);
        graphics.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFC6B08A);
        for (Slot slot : menu.slots) {
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF5A4630);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF9A8362);
        }
        graphics.fill(x + 27, y + 17, x + 76, y + 90, 0xFF1B1612);
        Companion c = menu.companion;
        if (c == null) return;
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x + 51, y + 85, 30,
                x + 51 - mouseX, y + 35 - mouseY, c);
        // Friendship bar
        graphics.fill(x + 98, y + 6, x + 170, y + 14, 0xFF3A2A1C);
        graphics.fill(x + 99, y + 7, x + 99 + 70 * c.friendship() / Companion.MAX_FRIENDSHIP, y + 13, 0xFFE0507A);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0x2B2118, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x2B2118, false);
        if (menu.companion != null) {
            graphics.drawString(font, menu.companion.friendship() + "%", 72, 6, 0x8A1E40, false);
        }
    }
}
