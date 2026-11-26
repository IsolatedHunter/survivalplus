package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.LeavesDecayEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Leaves that are no longer attached to a tree disappear within a second instead of minutes. */
public final class LeafDecayListener implements Listener {

    private static final BlockFace[] FACES = {
            BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private final SurvivalPlus plugin;
    private final Set<Block> scheduled = new HashSet<>();

    public LeafDecayListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (Tag.LOGS.isTagged(block.getType()) || Tag.LEAVES.isTagged(block.getType())) {
            scheduleNeighbours(block);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDecay(LeavesDecayEvent event) {
        scheduleNeighbours(event.getBlock());
    }

    private void scheduleNeighbours(Block block) {
        if (!plugin.getConfig().getBoolean("features.fast-leaf-decay", true)) {
            return;
        }
        for (BlockFace face : FACES) {
            Block next = block.getRelative(face);
            if (Tag.LEAVES.isTagged(next.getType()) && scheduled.add(next)) {
                // Leaf distances take a few ticks to update after a log is removed, so wait a little.
                long delay = 5 + ThreadLocalRandom.current().nextInt(10);
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    scheduled.remove(next);
                    decay(next);
                }, delay);
            }
        }
    }

    private void decay(Block block) {
        if (!(block.getBlockData() instanceof Leaves leaves) || leaves.isPersistent()
                || leaves.getDistance() < leaves.getMaximumDistance()) {
            return; // player-placed, or still connected to a log
        }
        if (new LeavesDecayEvent(block).callEvent()) { // our onDecay then continues the chain
            block.breakNaturally();
        }
    }
}
