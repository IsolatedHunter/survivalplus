package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** Gives players a compass pointing to where they died when they respawn. */
public final class DeathCompassListener implements Listener {

    private final SurvivalPlus plugin;
    private final NamespacedKey key;
    private final Map<UUID, Location> deaths = new HashMap<>();

    public DeathCompassListener(SurvivalPlus plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "death_compass");
    }

    private boolean isDeathCompass(ItemStack item) {
        return item != null && item.getType() == Material.COMPASS && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(key);
    }

    // HIGH runs before graves (HIGHEST), so old death compasses don't end up in the grave.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isDeathCompass);
        if (plugin.getConfig().getBoolean("features.death-compass", true)) {
            deaths.put(event.getEntity().getUniqueId(), event.getEntity().getLocation().clone());
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Location death = deaths.remove(player.getUniqueId());
        if (death == null) {
            return;
        }
        // Wait a tick so the player is fully respawned before changing their inventory.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            player.getInventory().removeItem(player.getInventory().all(Material.COMPASS).values().stream()
                    .filter(this::isDeathCompass).toArray(ItemStack[]::new));
            player.getInventory().addItem(createCompass(death)).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        });
    }

    private ItemStack createCompass(Location death) {
        ItemStack compass = ItemStack.of(Material.COMPASS);
        compass.editMeta(CompassMeta.class, meta -> {
            meta.setLodestone(death);
            meta.setLodestoneTracked(false);
            meta.displayName(plugin.messages().component("death-compass-name"));
            meta.lore(List.of(plugin.messages().component("death-compass-lore",
                    ph("x", death.getBlockX()), ph("y", death.getBlockY()), ph("z", death.getBlockZ()),
                    ph("world", death.getWorld().getName()))));
            meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        });
        return compass;
    }
}
