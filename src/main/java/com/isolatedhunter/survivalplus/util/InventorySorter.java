package com.isolatedhunter.survivalplus.util;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Merges partial stacks and sorts items alphabetically by item type. */
public final class InventorySorter {

    private static final Comparator<ItemStack> ORDER = Comparator
            .comparing((ItemStack i) -> i.getType().getKey().getKey())
            .thenComparing(Comparator.comparingInt(ItemStack::getAmount).reversed());

    private InventorySorter() {}

    /** Sorts a player's main inventory (not the hotbar, armour or offhand). */
    public static void sortPlayer(Player player) {
        ItemStack[] contents = player.getInventory().getStorageContents(); // 0-8 hotbar, 9-35 main
        sortRange(contents, 9, contents.length);
        player.getInventory().setStorageContents(contents);
    }

    /** Sorts every slot of a container such as a chest or barrel. */
    public static void sortContainer(Inventory inventory) {
        ItemStack[] contents = inventory.getStorageContents();
        sortRange(contents, 0, contents.length);
        inventory.setStorageContents(contents);
    }

    private static void sortRange(ItemStack[] contents, int from, int to) {
        List<ItemStack> merged = new ArrayList<>();
        for (int i = from; i < to; i++) {
            ItemStack item = contents[i];
            if (item == null || item.isEmpty()) {
                continue;
            }
            item = item.clone();
            for (ItemStack existing : merged) {
                if (item.getAmount() == 0) break;
                int space = existing.getMaxStackSize() - existing.getAmount();
                if (space > 0 && existing.isSimilar(item)) {
                    int move = Math.min(space, item.getAmount());
                    existing.setAmount(existing.getAmount() + move);
                    item.setAmount(item.getAmount() - move);
                }
            }
            if (item.getAmount() > 0) {
                merged.add(item);
            }
        }
        merged.sort(ORDER);
        for (int i = from; i < to; i++) {
            int index = i - from;
            contents[i] = index < merged.size() ? merged.get(index) : null;
        }
    }
}
