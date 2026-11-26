package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.util.InventorySorter;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

/**
 * Sorts your inventory or a chest when you, with nothing on your cursor:
 * double-click an empty slot, or shift + right-click an empty slot.
 * (Middle-click also works on clients that send it.)
 */
public final class SortListener implements Listener {

    private static final Set<InventoryType> SORTABLE = Set.of(
            InventoryType.CHEST, InventoryType.BARREL, InventoryType.SHULKER_BOX, InventoryType.ENDER_CHEST);

    private final SurvivalPlus plugin;

    public SortListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!isSortClick(event)
                || !plugin.getConfig().getBoolean("features.inventory-sort", true)
                || !(event.getWhoClicked() instanceof Player player)
                || player.getGameMode() == GameMode.CREATIVE
                || !player.hasPermission("survivalplus.sort")) {
            return;
        }
        Inventory clicked = event.getClickedInventory();
        if (clicked == null) {
            return;
        }
        boolean own = clicked.getType() == InventoryType.PLAYER;
        if (!own && !SORTABLE.contains(clicked.getType())) {
            return;
        }
        event.setCancelled(true);
        // Sort on the next tick, after the cancelled click has been handled.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (own) {
                InventorySorter.sortPlayer(player);
            } else {
                InventorySorter.sortContainer(clicked);
            }
            player.updateInventory();
        });
    }

    private static boolean isSortClick(InventoryClickEvent event) {
        if (event.getClick() == ClickType.MIDDLE) {
            return true;
        }
        boolean emptySlot = isEmpty(event.getCurrentItem());
        boolean emptyCursor = isEmpty(event.getCursor());
        return emptySlot && emptyCursor
                && (event.getClick() == ClickType.DOUBLE_CLICK || event.getClick() == ClickType.SHIFT_RIGHT)
                && event.getSlotType() != InventoryType.SlotType.ARMOR
                && event.getSlotType() != InventoryType.SlotType.OUTSIDE;
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.isEmpty();
    }
}
