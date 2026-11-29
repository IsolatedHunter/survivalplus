package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Config;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Tree feller (axe + log) and vein miner (pickaxe + ore). Normally needs sneaking; players with the client mod
 * can switch it on (no sneak needed) or off with a key. Every extra block uses durability; it stops before the
 * tool would break.
 */
public final class ChainBreak {

    private static final List<TagKey<Block>> ORE_GROUPS = List.of(
            BlockItemTags.COAL_ORES.block(), BlockItemTags.IRON_ORES.block(), BlockItemTags.COPPER_ORES.block(),
            BlockItemTags.GOLD_ORES.block(), BlockItemTags.REDSTONE_ORES.block(), BlockItemTags.LAPIS_ORES.block(),
            BlockItemTags.DIAMOND_ORES.block(), BlockItemTags.EMERALD_ORES.block());

    /** players currently being chain-broken for (so our own breaks don't chain again) */
    private static final Set<UUID> active = new HashSet<>();
    /** set by the client toggle key: true = always on, false = off; absent = sneak to use */
    private static final Map<UUID, Boolean> toggles = new HashMap<>();

    private ChainBreak() {}

    public static void setToggle(UUID player, boolean on) {
        toggles.put(player, on);
    }

    public static void forget(UUID player) {
        toggles.remove(player);
    }

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)
                    || active.contains(sp.getUUID()) || sp.isCreative() || !enabledFor(sp)) {
                return;
            }
            Config cfg = SurvivalPlus.config();
            ItemStack tool = sp.getMainHandItem();
            if (cfg.feature("tree-feller") && tool.is(ItemTags.AXES) && state.is(BlockTags.LOGS)) {
                Block type = state.getBlock();
                List<BlockPos> logs = collect(sl, pos, s -> s.is(type), cfg.integer("chain-break.max-logs"));
                if (isNaturalTree(sl, logs)) breakAll(sp, logs, ItemTags.AXES);
            } else if (cfg.feature("vein-miner") && tool.is(ItemTags.PICKAXES)) {
                Predicate<BlockState> group = oreGroup(state);
                if (group != null) breakAll(sp, collect(sl, pos, group, cfg.integer("chain-break.max-ores")), ItemTags.PICKAXES);
            }
        });
    }

    private static boolean enabledFor(ServerPlayer player) {
        Boolean toggle = toggles.get(player.getUUID());
        if (toggle != null) return toggle;
        return !SurvivalPlus.config().bool("chain-break.require-sneak") || player.isShiftKeyDown();
    }

    private static @Nullable Predicate<BlockState> oreGroup(BlockState state) {
        for (TagKey<Block> tag : ORE_GROUPS) {
            if (state.is(tag)) return s -> s.is(tag);
        }
        if (state.is(Blocks.NETHER_QUARTZ_ORE)) return s -> s.is(Blocks.NETHER_QUARTZ_ORE);
        return null;
    }

    /** Matching blocks connected to the (already broken) origin, including diagonals, nearest first. */
    private static List<BlockPos> collect(ServerLevel level, BlockPos origin, Predicate<BlockState> matches, int max) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Set.of(origin));
        Deque<BlockPos> queue = new ArrayDeque<>(List.of(origin));
        while (!queue.isEmpty() && found.size() < max) {
            BlockPos current = queue.poll();
            for (BlockPos next : BlockPos.betweenClosed(current.offset(-1, -1, -1), current.offset(1, 1, 1))) {
                BlockPos n = next.immutable();
                if (seen.add(n) && matches.test(level.getBlockState(n))) {
                    found.add(n);
                    queue.add(n);
                    if (found.size() >= max) break;
                }
            }
        }
        return found;
    }

    /** A real tree touches natural leaves (or nether wart blocks); log cabins don't, so they're safe. */
    private static boolean isNaturalTree(ServerLevel level, List<BlockPos> logs) {
        for (BlockPos log : logs) {
            for (Direction dir : Direction.values()) {
                BlockState s = level.getBlockState(log.relative(dir));
                if (s.is(BlockTags.LEAVES) && s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT)) return true;
                if (s.is(BlockTags.WART_BLOCKS)) return true;
            }
        }
        return false;
    }

    private static void breakAll(ServerPlayer player, List<BlockPos> blocks, TagKey<net.minecraft.world.item.Item> toolTag) {
        active.add(player.getUUID());
        try {
            for (BlockPos pos : blocks) {
                ItemStack tool = player.getMainHandItem();
                if (!tool.is(toolTag) || (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 2)) break;
                // Same as the player breaking it: protection mods, drops, XP and durability all apply.
                player.gameMode.destroyBlock(pos);
            }
        } finally {
            active.remove(player.getUUID());
        }
    }
}
