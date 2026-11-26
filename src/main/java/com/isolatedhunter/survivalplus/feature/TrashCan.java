package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Objects;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/**
 * A bin that destroys whatever is in it when closed. Open it with /trash, or right-click a trash sign
 * (a sign with "[Trash]" on its first line, made by someone with survivalplus.trash.create).
 */
public final class TrashCan implements Listener {

    /** Marks inventories as trash cans. */
    private static final class TrashHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private final SurvivalPlus plugin;
    private final NamespacedKey signKey;

    public TrashCan(SurvivalPlus plugin) {
        this.plugin = plugin;
        this.signKey = new NamespacedKey(plugin, "trash_sign");
    }

    public void open(Player player) {
        TrashHolder holder = new TrashHolder();
        holder.inventory = Bukkit.createInventory(holder, 54, plugin.messages().component("trash-title"));
        player.openInventory(holder.inventory);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        Inventory inventory = event.getInventory();
        if (!(inventory.getHolder() instanceof TrashHolder)) {
            return;
        }
        int count = Arrays.stream(inventory.getContents()).filter(Objects::nonNull)
                .mapToInt(ItemStack::getAmount).sum();
        inventory.clear();
        if (count > 0) {
            plugin.messages().send(event.getPlayer(), "trash-emptied", ph("count", count));
        }
    }

    // ---- trash signs ----

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSignWrite(SignChangeEvent event) {
        Component first = event.line(0);
        String text = first == null ? "" : PlainTextComponentSerializer.plainText().serialize(first).trim();
        if (!text.equalsIgnoreCase("[trash]") || !plugin.getConfig().getBoolean("features.trash", true)) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("survivalplus.trash.create")) {
            event.line(0, Component.empty());
            plugin.messages().send(player, "no-permission");
            return;
        }
        event.line(0, plugin.messages().component("trash-sign-line1"));
        event.line(1, plugin.messages().component("trash-sign-line2"));
        event.line(2, Component.empty());
        event.line(3, Component.empty());

        Block block = event.getBlock();
        // The sign is saved after this event, so mark it on the next tick.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (block.getState() instanceof Sign sign) {
                sign.getPersistentDataContainer().set(signKey, PersistentDataType.BYTE, (byte) 1);
                sign.setWaxed(true); // stops anyone editing it
                sign.update();
            }
        });
        plugin.messages().send(player, "trash-sign-created");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSignClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null
                || !Tag.ALL_SIGNS.isTagged(block.getType())
                || !(block.getState() instanceof Sign sign)
                || !sign.getPersistentDataContainer().has(signKey)) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || !plugin.getConfig().getBoolean("features.trash", true)) {
            return;
        }
        if (!player.hasPermission("survivalplus.trash")) {
            plugin.messages().send(player, "no-permission");
            return;
        }
        open(player);
    }
}
