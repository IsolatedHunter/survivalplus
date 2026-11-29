package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.List;
import java.util.Map;

/** Right-click harvest, extra bonemeal and self-planting saplings. */
public final class FarmingFeatures {

    /** crop -> the item that replants it (one is taken from the drops) */
    private static final Map<Block, Item> CROPS = Map.of(
            Blocks.WHEAT, Items.WHEAT_SEEDS,
            Blocks.CARROTS, Items.CARROT,
            Blocks.POTATOES, Items.POTATO,
            Blocks.BEETROOTS, Items.BEETROOT_SEEDS,
            Blocks.NETHER_WART, Items.NETHER_WART);

    private FarmingFeatures() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl) || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            ItemStack held = player.getItemInHand(hand);
            if (held.is(Items.BONE_MEAL)) {
                return bonemeal(sp, sl, pos, state, held) ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            if (hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
                return harvest(sp, sl, pos, state) ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            return InteractionResult.PASS;
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && item.getAge() < 5 && item.getItem().is(ItemTags.SAPLINGS)
                    && SurvivalPlus.config().feature("sapling-replant")) {
                int delay = Math.max(1, SurvivalPlus.config().integer("sapling-replant.delay-seconds")) * 20;
                SurvivalPlus.scheduler().later(delay, () -> plantSapling(item, level));
            }
        });

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (level instanceof ServerLevel sl && (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES))) {
                LeafDecay.scheduleAround(sl, pos);
            }
        });
    }

    // ---------------------------------------------------------------- right-click harvest

    private static boolean harvest(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        Item seed = CROPS.get(state.getBlock());
        IntegerProperty age = BlockUtil.age(state);
        if (seed == null || age == null || state.getValue(age) < BlockUtil.maxAge(age)
                || !SurvivalPlus.config().feature("crop-harvest")) {
            return false;
        }
        // Let protection mods veto it as if the crop were broken.
        if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, null)) {
            return false;
        }
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, player, player.getMainHandItem());
        boolean seedTaken = false;
        for (ItemStack drop : drops) {
            if (!seedTaken && drop.is(seed)) {
                drop.shrink(1);
                seedTaken = true;
            }
            if (!drop.isEmpty()) Block.popResource(level, pos, drop);
        }
        level.setBlockAndUpdate(pos, state.setValue(age, BlockUtil.minAge(age)));
        level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1f, 1f);
        return true;
    }

    // ---------------------------------------------------------------- bonemeal

    private static boolean bonemeal(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, ItemStack held) {
        if (!SurvivalPlus.config().feature("bonemeal-more-plants")) return false;
        boolean grew;
        if (state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS)) {
            grew = growColumn(level, pos, state.getBlock());
        } else if (state.is(Blocks.NETHER_WART)) {
            IntegerProperty age = BlockUtil.age(state);
            grew = age != null && state.getValue(age) < BlockUtil.maxAge(age);
            if (grew) level.setBlockAndUpdate(pos, state.setValue(age, state.getValue(age) + 1));
        } else {
            return false;
        }
        if (grew) {
            held.consume(1, player);
            level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
        }
        return grew;
    }

    /** Adds a block on top of a sugar cane/cactus column shorter than 3 (the natural limit). */
    private static boolean growColumn(ServerLevel level, BlockPos clicked, Block type) {
        BlockPos bottom = clicked, top = clicked;
        while (level.getBlockState(bottom.below()).is(type)) bottom = bottom.below();
        while (level.getBlockState(top.above()).is(type)) top = top.above();
        BlockPos above = top.above();
        if (top.getY() - bottom.getY() + 1 >= 3 || !level.getBlockState(above).isAir()) return false;
        BlockState grown = type.defaultBlockState();
        if (!grown.canSurvive(level, above)) return false;
        level.setBlockAndUpdate(above, grown);
        return true;
    }

    // ---------------------------------------------------------------- saplings

    private static void plantSapling(ItemEntity item, ServerLevel level) {
        if (!item.isAlive() || !item.onGround() || !(item.getItem().getItem() instanceof BlockItem blockItem)) return;
        BlockPos pos = item.blockPosition();
        BlockState sapling = blockItem.getBlock().defaultBlockState();
        if (!level.getBlockState(pos).isAir() || !sapling.canSurvive(level, pos)
                || !level.getBlockState(pos.below()).is(BlockTags.DIRT)) {
            return;
        }
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            if (level.getBlockState(near).is(BlockTags.SAPLINGS)) return; // keep saplings spaced out
        }
        level.setBlockAndUpdate(pos, sapling);
        ItemStack stack = item.getItem().copy();
        stack.shrink(1);
        if (stack.isEmpty()) item.discard();
        else item.setItem(stack);
    }

    static final Direction[] FACES = Direction.values();
}
