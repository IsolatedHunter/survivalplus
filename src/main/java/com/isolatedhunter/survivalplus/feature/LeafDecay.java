package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Leaves no longer attached to a tree vanish within a second instead of minutes. */
final class LeafDecay {

    private static final Set<BlockPos> scheduled = new HashSet<>();

    private LeafDecay() {}

    static void scheduleAround(ServerLevel level, BlockPos pos) {
        if (!SurvivalPlus.config().feature("fast-leaf-decay")) return;
        for (Direction dir : Direction.values()) {
            BlockPos next = pos.relative(dir);
            if (level.getBlockState(next).is(BlockTags.LEAVES) && scheduled.add(next)) {
                // Leaf distances take a few ticks to update after a log is removed.
                SurvivalPlus.scheduler().later(5 + ThreadLocalRandom.current().nextInt(10), () -> {
                    scheduled.remove(next);
                    decay(level, next);
                });
            }
        }
    }

    private static void decay(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockTags.LEAVES) || !state.hasProperty(LeavesBlock.DISTANCE) || !state.hasProperty(LeavesBlock.PERSISTENT)
                || state.getValue(LeavesBlock.PERSISTENT) || state.getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE) {
            return; // player-placed, or still connected to a log
        }
        Block.dropResources(state, level, pos);
        level.removeBlock(pos, false);
        scheduleAround(level, pos);
    }
}
