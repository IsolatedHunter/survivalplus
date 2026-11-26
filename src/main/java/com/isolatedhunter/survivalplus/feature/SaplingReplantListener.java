package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.ItemStack;

/** Saplings left lying on dirt or grass plant themselves after a few seconds. */
public final class SaplingReplantListener implements Listener {

    /** Don't plant within this many blocks of another sapling, to avoid dense thickets. */
    private static final int SPACING = 2;

    private final SurvivalPlus plugin;

    public SaplingReplantListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (!plugin.getConfig().getBoolean("features.sapling-replant", true)
                || !Tag.ITEMS_SAPLINGS.isTagged(event.getEntity().getItemStack().getType())) {
            return;
        }
        Item item = event.getEntity();
        long delayTicks = Math.max(1, plugin.getConfig().getLong("sapling-replant.delay-seconds", 8)) * 20L;
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> tryPlant(item), delayTicks);
    }

    private void tryPlant(Item item) {
        if (!item.isValid() || !item.isOnGround()) {
            return; // picked up, despawned, or still falling
        }
        ItemStack stack = item.getItemStack();
        Material type = stack.getType();
        if (!type.isBlock()) {
            return;
        }
        Block block = item.getLocation().getBlock();
        BlockData data = type.createBlockData();
        if (!block.getType().isAir() || !data.isSupported(block) || hasSaplingNearby(block)) {
            return;
        }
        block.setBlockData(data);
        if (stack.getAmount() <= 1) {
            item.remove();
        } else {
            stack.setAmount(stack.getAmount() - 1);
            item.setItemStack(stack);
        }
    }

    private static boolean hasSaplingNearby(Block center) {
        for (int dx = -SPACING; dx <= SPACING; dx++)
            for (int dz = -SPACING; dz <= SPACING; dz++)
                for (int dy = -1; dy <= 1; dy++)
                    if (Tag.SAPLINGS.isTagged(center.getRelative(dx, dy, dz).getType())) return true;
        return false;
    }
}
