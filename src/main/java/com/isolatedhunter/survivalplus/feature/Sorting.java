package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Perms;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Merges partial stacks and sorts by item id. Used by the click shortcut, /sort and the client mod. */
public final class Sorting {

    private static final Comparator<ItemStack> ORDER = Comparator
            .comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())
            .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());

    private Sorting() {}

    /** Player's main inventory (slots 9-35): not the hotbar, armour or offhand. */
    public static void sortPlayer(Inventory inv) {
        sort(inv, 9, 36);
    }

    public static void sortContainer(Container container) {
        sort(container, 0, container.getContainerSize());
    }

    private static void sort(Container c, int from, int to) {
        List<ItemStack> merged = new ArrayList<>();
        for (int i = from; i < to; i++) {
            ItemStack item = c.getItem(i).copy();
            if (item.isEmpty()) continue;
            for (ItemStack existing : merged) {
                if (item.isEmpty()) break;
                int space = existing.getMaxStackSize() - existing.getCount();
                if (space > 0 && ItemStack.isSameItemSameComponents(existing, item)) {
                    int move = Math.min(space, item.getCount());
                    existing.grow(move);
                    item.shrink(move);
                }
            }
            if (!item.isEmpty()) merged.add(item);
        }
        merged.sort(ORDER);
        for (int i = from; i < to; i++) {
            int index = i - from;
            c.setItem(i, index < merged.size() ? merged.get(index) : ItemStack.EMPTY);
        }
        c.setChanged();
    }

    /** The container (not the player inventory) shown in a sortable menu, or null. */
    public static @Nullable Container containerOf(AbstractContainerMenu menu) {
        if (menu instanceof ChestMenu chest) return chest.getContainer();
        if (menu instanceof ShulkerBoxMenu && !menu.slots.isEmpty()) return menu.slots.get(0).container;
        return null;
    }

    private static boolean allowed(ServerPlayer player) {
        return SurvivalPlus.config() != null && SurvivalPlus.config().feature("inventory-sort")
                && Perms.everyone(player, "sort");
    }

    /** From the client mod's key/button: sort the player inventory, or the open container. */
    public static void sortFromClient(ServerPlayer player, boolean playerInventory) {
        if (!allowed(player)) return;
        AbstractContainerMenu menu = player.containerMenu;
        if (playerInventory) {
            sortPlayer(player.getInventory());
        } else {
            Container c = containerOf(menu);
            if (c == null) return;
            sortContainer(c);
        }
        menu.broadcastChanges();
    }

    /**
     * From a mixin on menu clicks, for players without the client mod: double-click or shift+right-click an
     * empty slot with nothing on the cursor. Returns true if the click was used for sorting.
     */
    public static boolean handleClick(AbstractContainerMenu menu, int slotIndex, int button, ContainerInput input,
                                      ServerPlayer player) {
        boolean shortcut = input == ContainerInput.PICKUP_ALL || (input == ContainerInput.QUICK_MOVE && button == 1);
        if (!shortcut || slotIndex < 0 || slotIndex >= menu.slots.size() || !menu.getCarried().isEmpty()
                || player.isCreative() || !allowed(player)
                || !(menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu || menu instanceof InventoryMenu)) {
            return false;
        }
        Slot slot = menu.slots.get(slotIndex);
        if (slot.hasItem()) return false;
        if (slot.container instanceof Inventory inv) {
            if (slot.getContainerSlot() < 9 || slot.getContainerSlot() >= 36) return false; // hotbar/armour/offhand
            sortPlayer(inv);
        } else if (slot.container == containerOf(menu)) {
            sortContainer(slot.container);
        } else {
            return false; // e.g. crafting grid
        }
        menu.broadcastChanges();
        return true;
    }
}
