package com.isolatedhunter.survivalplus.client;

import com.isolatedhunter.survivalplus.client.mixin.AbstractContainerScreenAccessor;
import com.isolatedhunter.survivalplus.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Sort key (middle-click by default) and small sort buttons on inventory, chest and shulker box screens. */
final class SortControls {

    private SortControls() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?> acs && !(screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
                    && ClientPlayNetworking.canSend(Payloads.TrashCursor.TYPE)) {
                Screens.getWidgets(screen).add(new TrashSlotWidget(acs));
            }
            if (screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen merchant
                    && ClientPlayNetworking.canSend(Payloads.RerollTrades.TYPE)) {
                AbstractContainerScreenAccessor m = (AbstractContainerScreenAccessor) merchant;
                Screens.getWidgets(screen).add(Button.builder(Component.literal("\u27f3"),
                                b -> ClientPlayNetworking.send(Payloads.RerollTrades.INSTANCE))
                        .bounds(m.survivalplus$leftPos() + m.survivalplus$imageWidth() - 20, m.survivalplus$topPos() - 16, 20, 14)
                        .tooltip(Tooltip.create(Component.translatable("survivalplus.client.reroll")))
                        .build());
            }
            if (!isSortable(screen) || !ClientPlayNetworking.canSend(Payloads.Sort.TYPE)) return;
            AbstractContainerScreenAccessor acs = (AbstractContainerScreenAccessor) screen;
            int right = acs.survivalplus$leftPos() + acs.survivalplus$imageWidth();
            int top = acs.survivalplus$topPos();
            int bottom = top + acs.survivalplus$imageHeight();
            if (!(screen instanceof InventoryScreen)) {
                Screens.getWidgets(screen).add(sortButton(right - 18, top + 4, false));
            }
            // The player's inventory label sits 94 pixels above the bottom of every container screen.
            int playerRow = screen instanceof InventoryScreen ? top + 4 : bottom - 96;
            Screens.getWidgets(screen).add(sortButton(right - 18, playerRow, true));
            Screens.getWidgets(screen).add(Button.builder(Component.literal("\u21ea"),
                            b -> ClientPlayNetworking.send(Payloads.QuickStack.INSTANCE))
                    .bounds(right - 32, playerRow, 12, 10)
                    .tooltip(Tooltip.create(Component.translatable("survivalplus.client.quick_stack")))
                    .build());

            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                if (SurvivalPlusClient.SORT.matchesMouse(event)) {
                    sortHovered(s);
                    return false;
                }
                return true;
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (SurvivalPlusClient.SORT.matches(event)) {
                    sortHovered(s);
                    return false;
                }
                if (SurvivalPlusClient.QUICK_STACK.matches(event)) {
                    ClientPlayNetworking.send(Payloads.QuickStack.INSTANCE);
                    return false;
                }
                return true;
            });
        });
    }

    private static boolean isSortable(Screen screen) {
        return screen instanceof InventoryScreen || screen instanceof ContainerScreen || screen instanceof ShulkerBoxScreen;
    }

    private static Button sortButton(int x, int y, boolean playerInventory) {
        Component tip = Component.translatable(playerInventory ? "survivalplus.client.sort_inventory" : "survivalplus.client.sort_container");
        return Button.builder(Component.literal("⇅"), b -> ClientPlayNetworking.send(new Payloads.Sort(playerInventory)))
                .bounds(x, y, 12, 10)
                .tooltip(Tooltip.create(tip))
                .build();
    }

    /** Sorts whichever part of the screen the mouse is over (your inventory or the chest). */
    private static void sortHovered(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?>)) return;
        Slot slot = ((AbstractContainerScreenAccessor) screen).survivalplus$hoveredSlot();
        boolean playerInventory = screen instanceof InventoryScreen || (slot != null && slot.container instanceof Inventory);
        if (slot == null && !(screen instanceof InventoryScreen)) playerInventory = false;
        ClientPlayNetworking.send(new Payloads.Sort(playerInventory));
    }
}
