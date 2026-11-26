package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Tree feller: sneak + break a log with an axe to chop the whole tree.
 * Vein miner: sneak + break an ore with a pickaxe to mine the connected ore.
 * Each extra block costs tool durability, and it stops before the tool would break.
 */
public final class ChainBreakListener implements Listener {

    private static final List<Tag<Material>> ORE_GROUPS = List.of(
            Tag.COAL_ORES, Tag.IRON_ORES, Tag.COPPER_ORES, Tag.GOLD_ORES, Tag.REDSTONE_ORES,
            Tag.LAPIS_ORES, Tag.DIAMOND_ORES, Tag.EMERALD_ORES);
    private static final BlockFace[] FACES = {
            BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private final SurvivalPlus plugin;
    /** players we are currently breaking blocks for, so our own breaks don't chain again */
    private final Set<UUID> active = new HashSet<>();

    public ChainBreakListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (active.contains(player.getUniqueId()) || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        if (plugin.getConfig().getBoolean("chain-break.require-sneak", true) && !player.isSneaking()) {
            return;
        }
        Block origin = event.getBlock();
        Material type = origin.getType();
        Material tool = player.getInventory().getItemInMainHand().getType();

        if (plugin.getConfig().getBoolean("features.tree-feller", true)
                && Tag.ITEMS_AXES.isTagged(tool) && Tag.LOGS.isTagged(type)) {
            List<Block> logs = collect(origin, m -> m == type, plugin.getConfig().getInt("chain-break.max-logs", 128));
            if (isNaturalTree(logs)) {
                breakAll(player, origin, logs, Tag.ITEMS_AXES::isTagged);
            }
        } else if (plugin.getConfig().getBoolean("features.vein-miner", true)
                && Tag.ITEMS_PICKAXES.isTagged(tool)) {
            Predicate<Material> group = oreGroup(type);
            if (group != null) {
                List<Block> ores = collect(origin, group, plugin.getConfig().getInt("chain-break.max-ores", 64));
                breakAll(player, origin, ores, Tag.ITEMS_PICKAXES::isTagged);
            }
        }
    }

    private static @Nullable Predicate<Material> oreGroup(Material type) {
        for (Tag<Material> tag : ORE_GROUPS) {
            if (tag.isTagged(type)) return tag::isTagged;
        }
        if (type == Material.NETHER_QUARTZ_ORE) return m -> m == Material.NETHER_QUARTZ_ORE;
        return null;
    }

    /** Connected blocks (including diagonals) matching the predicate, nearest first. */
    private static List<Block> collect(Block origin, Predicate<Material> matches, int max) {
        List<Block> found = new ArrayList<>();
        Set<Block> seen = new HashSet<>(Set.of(origin));
        Deque<Block> queue = new ArrayDeque<>(List.of(origin));
        while (!queue.isEmpty() && found.size() < max) {
            Block block = queue.poll();
            found.add(block);
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        Block next = block.getRelative(dx, dy, dz);
                        if (seen.add(next) && matches.test(next.getType())) {
                            queue.add(next);
                        }
                    }
        }
        return found;
    }

    /** A real tree touches natural leaves (or nether wart blocks); log cabins don't, so they're safe. */
    private static boolean isNaturalTree(List<Block> logs) {
        for (Block log : logs) {
            for (BlockFace face : FACES) {
                Block next = log.getRelative(face);
                if (next.getBlockData() instanceof Leaves leaves && !leaves.isPersistent()) return true;
                Material m = next.getType();
                if (m == Material.NETHER_WART_BLOCK || m == Material.WARPED_WART_BLOCK) return true;
            }
        }
        return false;
    }

    private void breakAll(Player player, Block origin, List<Block> blocks, Predicate<Material> toolType) {
        Material type = origin.getType();
        active.add(player.getUniqueId());
        try {
            for (Block block : blocks) {
                if (block.equals(origin)) continue; // the original block breaks normally
                if (!toolStillUsable(player.getInventory().getItemInMainHand(), toolType)) break;
                if (block.getType().isAir()) continue;
                player.breakBlock(block); // fires BlockBreakEvent (protection plugins), drops items, uses durability
            }
        } finally {
            active.remove(player.getUniqueId());
        }
    }

    private static boolean toolStillUsable(ItemStack tool, Predicate<Material> toolType) {
        if (!toolType.test(tool.getType())) {
            return false;
        }
        if (tool.getItemMeta() instanceof Damageable damageable && damageable.hasMaxDamage()) {
            return damageable.getMaxDamage() - damageable.getDamage() > 2;
        }
        int max = tool.getType().getMaxDurability();
        return max <= 0 || !(tool.getItemMeta() instanceof Damageable d) || max - d.getDamage() > 2;
    }
}
