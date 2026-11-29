package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Msg;
import com.isolatedhunter.survivalplus.core.Perms;
import com.isolatedhunter.survivalplus.grave.Graves;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.levelgen.WorldgenRandom;

/**
 * Quick stack, pet protection, invisible item frames, villager trade re-roll, phantom reset on bed click,
 * XP bottling and the slime chunk finder.
 */
public final class ExtraFeatures {

    private ExtraFeatures() {}

    public static void register() {
        // ---- pet protection: owners can't hurt their own pets (sneak to allow it) ----
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!SurvivalPlus.config().feature("pet-protection") || !(entity instanceof OwnableEntity pet)
                    || !(source.getEntity() instanceof ServerPlayer attacker)) {
                return true;
            }
            LivingEntity owner = pet.getOwner();
            return owner == null || !owner.getUUID().equals(attacker.getUUID()) || attacker.isShiftKeyDown();
        });

        // ---- invisible item frames: right-click a frame with shears ----
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!(player instanceof ServerPlayer sp) || !(entity instanceof ItemFrame frame)
                    || !player.getItemInHand(hand).is(Items.SHEARS) || !SurvivalPlus.config().feature("invisible-item-frames")) {
                return InteractionResult.PASS;
            }
            frame.setInvisible(!frame.isInvisible());
            level.playSound(null, frame.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.6f, 1.4f);
            sp.sendOverlayMessage(Msg.get(frame.isInvisible() ? "frame-invisible" : "frame-visible"));
            return InteractionResult.SUCCESS;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel)) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            var state = level.getBlockState(pos);
            // ---- phantom reset: clicking any bed counts as rest, so phantoms leave you alone ----
            if (state.getBlock() instanceof net.minecraft.world.level.block.AbstractBedBlock && SurvivalPlus.config().feature("bed-resets-phantoms")) {
                if (sp.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)) > 20 * 60) {
                    sp.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
                    sp.sendOverlayMessage(Msg.get("phantoms-reset"));
                }
                return InteractionResult.PASS; // still sleep / set spawn as normal
            }
            // ---- XP bottling: sneak + right-click an enchanting table with glass bottles ----
            ItemStack held = player.getItemInHand(hand);
            if (state.is(Blocks.ENCHANTING_TABLE) && held.is(Items.GLASS_BOTTLE) && player.isShiftKeyDown()
                    && SurvivalPlus.config().feature("xp-bottling")) {
                int cost = Math.max(1, SurvivalPlus.config().integer("xp-bottling.points-per-bottle"));
                if (totalPoints(sp) < cost) {
                    sp.sendOverlayMessage(Msg.get("xp-bottling-not-enough", "points", cost));
                    return InteractionResult.SUCCESS;
                }
                sp.giveExperiencePoints(-cost);
                held.consume(1, sp);
                ItemStack bottle = new ItemStack(Items.EXPERIENCE_BOTTLE);
                if (!sp.getInventory().add(bottle)) sp.spawnAtLocation(sp.level(), bottle);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1f, 1f);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // ---- slime chunk finder: right-click with a slimeball ----
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)
                    || !player.getItemInHand(hand).is(Items.SLIME_BALL) || !SurvivalPlus.config().feature("slime-chunk-finder")) {
                return InteractionResult.PASS;
            }
            if (sl.dimension() != Level.OVERWORLD) {
                sp.sendOverlayMessage(Msg.get("slime-chunk-overworld-only"));
            } else {
                var chunk = sp.chunkPosition();
                sp.sendOverlayMessage(Msg.get(isSlimeChunk(sl, chunk.x(), chunk.z()) ? "slime-chunk-yes" : "slime-chunk-no"));
            }
            return InteractionResult.SUCCESS;
        });
    }

    /** Same check Minecraft uses to decide where slimes spawn underground. */
    public static boolean isSlimeChunk(ServerLevel level, int chunkX, int chunkZ) {
        return WorldgenRandom.seedSlimeChunk(chunkX, chunkZ, level.getSeed(), 987234911L).nextInt(10) == 0;
    }

    /** Total experience points from the level and progress bar (the totalExperience counter isn't reliable). */
    public static int totalPoints(ServerPlayer p) {
        int level = p.experienceLevel;
        int points;
        if (level <= 16) points = level * level + 6 * level;
        else if (level <= 31) points = (int) (2.5 * level * level - 40.5 * level + 360);
        else points = (int) (4.5 * level * level - 162.5 * level + 2220);
        return points + Math.round(p.experienceProgress * p.getXpNeededForNextLevel());
    }

    // ---------------------------------------------------------------- quick stack

    /**
     * Moves items from your main inventory (not the hotbar) into nearby chests, barrels and shulker boxes that
     * already contain the same item. Returns how many items moved.
     */
    public static int quickStack(ServerPlayer player) {
        if (!SurvivalPlus.config().feature("quick-stack") || !Perms.everyone(player, "quickstack")) {
            Msg.send(player, "feature-disabled");
            return 0;
        }
        ServerLevel level = player.level();
        int radius = Math.max(1, SurvivalPlus.config().integer("quick-stack.radius"));
        Inventory inv = player.getInventory();
        int moved = 0, chests = 0;
        BlockPos center = player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            BlockEntity be = level.getBlockEntity(p);
            if (!(be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity || be instanceof ShulkerBoxBlockEntity)
                    || Graves.isGrave(level, p) || !((BaseContainerBlockEntity) be).canOpen(player)) {
                continue;
            }
            int before = moved;
            moved += depositMatching(inv, (Container) be);
            if (moved > before) {
                chests++;
                level.playSound(null, p, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 1.6f);
            }
        }
        player.containerMenu.broadcastChanges();
        if (moved == 0) Msg.send(player, "quick-stack-none");
        else Msg.send(player, "quick-stack-done", "count", moved, "chests", chests);
        return moved;
    }

    private static int depositMatching(Inventory inv, Container target) {
        int moved = 0;
        for (int i = 9; i < 36; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || !contains(target, stack)) continue;
            // fill existing stacks first, then empty slots
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int s = 0; s < target.getContainerSize() && !stack.isEmpty(); s++) {
                    ItemStack there = target.getItem(s);
                    if (pass == 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack)) {
                        int move = Math.min(stack.getCount(), Math.min(there.getMaxStackSize(), target.getMaxStackSize()) - there.getCount());
                        if (move > 0) {
                            there.grow(move);
                            stack.shrink(move);
                            moved += move;
                        }
                    } else if (pass == 1 && there.isEmpty() && target.canPlaceItem(s, stack)) {
                        target.setItem(s, stack.copy());
                        moved += stack.getCount();
                        stack.setCount(0);
                    }
                }
            }
            inv.setItem(i, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        if (moved > 0) target.setChanged();
        return moved;
    }

    private static boolean contains(Container c, ItemStack stack) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            if (ItemStack.isSameItemSameComponents(c.getItem(i), stack)) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- villager trade re-roll

    /** New trades for the villager the player is trading with, if nobody has traded with it yet. */
    public static void rerollTrades(ServerPlayer player) {
        if (!SurvivalPlus.config().feature("villager-reroll") || !Perms.everyone(player, "reroll")
                || !(player.containerMenu instanceof MerchantMenu)) {
            return;
        }
        // The villager this player has the trading screen open with.
        var found = player.level().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Villager.class),
                v -> v.getTradingPlayer() == player);
        if (found.isEmpty()) return;
        Villager villager = found.getFirst();
        if (villager.getVillagerXp() > 0 || villager.getVillagerData().level() > 1) {
            Msg.send(player, "reroll-locked");
            return;
        }
        villager.setOffers(null); // Minecraft generates a fresh set of trades next time they're asked for
        var offers = villager.getOffers();
        player.sendMerchantOffers(player.containerMenu.containerId, offers, villager.getVillagerData().level(),
                villager.getVillagerXp(), villager.showProgressBar(), villager.canRestock());
        player.level().playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1f, 1f);
    }

    /** For the villager leash mixin. */
    public static boolean villagersLeashable() {
        return SurvivalPlus.config() != null && SurvivalPlus.config().feature("leash-villagers");
    }
}
