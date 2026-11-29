package com.isolatedhunter.survivalplus.client;

import com.isolatedhunter.survivalplus.client.mixin.AbstractContainerScreenAccessor;
import com.isolatedhunter.survivalplus.net.Payloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * A small trash slot beside the hotbar on inventory and container screens.
 * Click with an item to delete it; right-click with an empty cursor to get the last deleted item back.
 */
final class TrashSlotWidget extends AbstractWidget {

    private static final int SIZE = 18;
    private final AbstractContainerScreen<?> screen;

    TrashSlotWidget(AbstractContainerScreen<?> screen) {
        super(0, 0, SIZE, SIZE, Component.translatable("survivalplus.client.trash_slot"));
        this.screen = screen;
        setTooltip(Tooltip.create(Component.translatable("survivalplus.client.trash_slot")
                .append("\n").append(Component.translatable("survivalplus.client.trash_slot_help"))));
        reposition();
    }

    /** Just outside the right edge of the window, level with the hotbar (follows the recipe book moving the screen). */
    private void reposition() {
        AbstractContainerScreenAccessor acs = (AbstractContainerScreenAccessor) screen;
        setX(acs.survivalplus$leftPos() + acs.survivalplus$imageWidth() + 4);
        setY(acs.survivalplus$topPos() + acs.survivalplus$imageHeight() - 25);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        reposition();
        int x = getX(), y = getY();
        // slot frame like a vanilla inventory slot
        g.fill(x, y, x + SIZE, y + SIZE, 0xFF373737);
        g.fill(x + 1, y + 1, x + SIZE, y + SIZE, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, 0xFF8B8B8B);
        // little bin: lid, handle and body with stripes
        int bin = isHovered() ? 0xFFB02020 : 0xFF505050;
        g.fill(x + 7, y + 3, x + 11, y + 4, bin);
        g.fill(x + 4, y + 4, x + 14, y + 5, bin);
        g.fill(x + 5, y + 6, x + 13, y + 15, bin);
        g.fill(x + 7, y + 7, x + 8, y + 14, 0xFF8B8B8B);
        g.fill(x + 10, y + 7, x + 11, y + 14, 0xFF8B8B8B);
        if (isHovered()) g.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, 0x60FFFFFF);
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo button) {
        return button.button() == InputConstants.MOUSE_BUTTON_LEFT || button.button() == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        ItemStack carried = screen.getMenu().getCarried();
        boolean restore = event.button() == InputConstants.MOUSE_BUTTON_RIGHT && carried.isEmpty();
        if (!restore && carried.isEmpty()) return;
        ClientPlayNetworking.send(new Payloads.TrashCursor(restore));
        if (!restore) screen.getMenu().setCarried(ItemStack.EMPTY); // show it gone straight away
        // Releasing the mouse outside the window would otherwise throw the cursor item on the ground.
        ((AbstractContainerScreenAccessor) screen).survivalplus$setSkipNextRelease(true);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
