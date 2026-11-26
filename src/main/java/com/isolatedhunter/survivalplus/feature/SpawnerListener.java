package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.persistence.PersistentDataType;

/** Mine a spawner with a Silk Touch pickaxe to pick it up; placing it keeps the mob type. */
public final class SpawnerListener implements Listener {

    private final SurvivalPlus plugin;
    private final NamespacedKey mobKey;

    public SpawnerListener(SurvivalPlus plugin) {
        this.plugin = plugin;
        this.mobKey = new NamespacedKey(plugin, "spawner_mob");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();
        if (block.getType() != Material.SPAWNER
                || !plugin.getConfig().getBoolean("features.spawner-pickup", true)
                || player.getGameMode() == GameMode.CREATIVE
                || !player.hasPermission("survivalplus.spawners.pickup")
                || !(block.getState() instanceof CreatureSpawner spawner)) {
            return;
        }
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!Tag.ITEMS_PICKAXES.isTagged(tool.getType())) {
            return;
        }
        if (plugin.getConfig().getBoolean("spawners.require-silk-touch", true)
                && tool.getEnchantmentLevel(Enchantment.SILK_TOUCH) == 0) {
            return;
        }

        EntityType mob = spawner.getSpawnedType();
        ItemStack item = ItemStack.of(Material.SPAWNER);
        item.editMeta(BlockStateMeta.class, meta -> {
            meta.setBlockState(spawner);
            if (mob != null) {
                meta.getPersistentDataContainer().set(mobKey, PersistentDataType.STRING, mob.getKey().toString());
                meta.displayName(plugin.messages().component("spawner-name",
                        Placeholder.component("mob", Component.translatable(mob))));
            }
        });
        event.setExpToDrop(0); // no free XP from picking spawners up
        block.getWorld().dropItemNaturally(block.getLocation().toCenterLocation(), item);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (block.getType() != Material.SPAWNER || !event.getItemInHand().hasItemMeta()) {
            return;
        }
        String id = event.getItemInHand().getItemMeta().getPersistentDataContainer()
                .get(mobKey, PersistentDataType.STRING);
        NamespacedKey key = id == null ? null : NamespacedKey.fromString(id);
        EntityType mob = key == null ? null : Registry.ENTITY_TYPE.get(key);
        if (mob != null && block.getState() instanceof CreatureSpawner spawner) {
            // Vanilla only restores spawner data for ops, so set the mob ourselves.
            spawner.setSpawnedType(mob);
            spawner.update();
        }
    }
}
