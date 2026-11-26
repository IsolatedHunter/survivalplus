package com.isolatedhunter.survivalplus.grave;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.feature.DeathCompassListener;
import com.isolatedhunter.survivalplus.util.Messages;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** Puts a player's items in a grave chest when they die. Right-click or break the chest to collect them. */
public final class GraveListener implements Listener {

    private final SurvivalPlus plugin;
    private final GraveManager graves;
    private final DeathCompassListener deathCompass;

    public GraveListener(SurvivalPlus plugin, GraveManager graves, DeathCompassListener deathCompass) {
        this.plugin = plugin;
        this.graves = graves;
        this.deathCompass = deathCompass;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        if (!plugin.getConfig().getBoolean("features.graves", true) || event.getKeepInventory()) {
            return;
        }
        List<ItemStack> items = event.getDrops().stream().filter(i -> i != null && !i.isEmpty()).toList();
        if (items.isEmpty()) {
            return;
        }
        Player player = event.getEntity();
        Block spot = findSpot(player.getLocation());
        if (spot == null) {
            return; // nowhere to put it: items drop normally
        }
        spot.setType(Material.CHEST);
        graves.create(player.getUniqueId(), player.getName(), spot, items);
        deathCompass.pointTo(player.getUniqueId(), spot.getLocation().toCenterLocation());
        event.getDrops().clear();
        plugin.messages().send(player, "grave-created",
                ph("x", spot.getX()), ph("y", spot.getY()), ph("z", spot.getZ()),
                ph("minutes", plugin.getConfig().getInt("graves.protection-minutes", 15)));
    }

    /** First free (air, water, grass, ...) block at or above the death spot, inside the world. */
    private @Nullable Block findSpot(Location loc) {
        World world = loc.getWorld();
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight() - 1;
        int startY = Math.clamp(loc.getBlockY(), minY, maxY);
        for (int y = startY; y <= maxY; y++) {
            Block b = world.getBlockAt(loc.getBlockX(), y, loc.getBlockZ());
            if ((b.getType().isAir() || b.isReplaceable()) && graves.at(b) == null) {
                return b;
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        GraveManager.Grave grave = graves.at(event.getClickedBlock());
        if (grave == null) {
            return;
        }
        event.setCancelled(true); // never open the (empty) chest
        if (event.getHand() == EquipmentSlot.HAND) {
            tryCollect(event.getPlayer(), grave, event.getClickedBlock());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBreak(BlockBreakEvent event) {
        GraveManager.Grave grave = graves.at(event.getBlock());
        if (grave != null) {
            event.setCancelled(true);
            tryCollect(event.getPlayer(), grave, event.getBlock());
        }
    }

    private void tryCollect(Player player, GraveManager.Grave grave, Block block) {
        long protectionMs = plugin.getConfig().getLong("graves.protection-minutes", 15) * 60_000L;
        long remaining = grave.createdAt() + protectionMs - System.currentTimeMillis();
        boolean owner = player.getUniqueId().equals(grave.owner());
        if (!owner && remaining > 0 && !player.hasPermission("survivalplus.graves.bypass")) {
            plugin.messages().send(player, "grave-locked",
                    ph("player", grave.ownerName()), ph("time", Messages.duration(remaining)));
            return;
        }

        graves.remove(grave);
        block.setType(Material.AIR);
        for (ItemStack item : grave.items()) {
            player.getInventory().addItem(item.clone()).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        }
        // The grave is empty now, so the owner's death compass has done its job.
        Player ownerOnline = plugin.getServer().getPlayer(grave.owner());
        if (ownerOnline != null) {
            deathCompass.removeCompasses(ownerOnline);
        }
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1f, 1f);
        plugin.messages().send(player, "grave-collected", ph("player", grave.ownerName()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(b -> graves.at(b) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(b -> graves.at(b) != null);
    }
}
