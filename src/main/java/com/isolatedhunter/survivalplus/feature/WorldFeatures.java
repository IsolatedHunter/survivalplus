package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Config;
import com.isolatedhunter.survivalplus.core.Msg;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** One-player sleep, mob heads and spawner pickup. */
public final class WorldFeatures {

    public static final String SPAWNER_TAG = "survivalplus_spawner";

    // Wither skeletons already drop skulls in vanilla.
    private static final Map<EntityType<?>, Item> HEADS = Map.of(
            EntityTypes.ZOMBIE, Items.ZOMBIE_HEAD,
            EntityTypes.SKELETON, Items.SKELETON_SKULL,
            EntityTypes.CREEPER, Items.CREEPER_HEAD,
            EntityTypes.PIGLIN, Items.PIGLIN_HEAD,
            EntityTypes.ENDER_DRAGON, Items.DRAGON_HEAD);

    private WorldFeatures() {}

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(WorldFeatures::skipNightIfSomeoneSleeps);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity.level() instanceof ServerLevel level) || !(source.getEntity() instanceof ServerPlayer killer)
                    || !SurvivalPlus.config().feature("mob-heads")) {
                return;
            }
            Config cfg = SurvivalPlus.config();
            ItemStack head;
            double chance;
            if (entity instanceof ServerPlayer victim) {
                if (victim == killer) return;
                head = new ItemStack(Items.PLAYER_HEAD);
                head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(victim.getGameProfile()));
                chance = cfg.decimal("mob-heads.player-chance");
            } else {
                Item item = HEADS.get(entity.getType());
                if (item == null) return;
                head = new ItemStack(item);
                var looting = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING);
                chance = cfg.decimal("mob-heads.mob-chance")
                        + EnchantmentHelper.getItemEnchantmentLevel(looting, killer.getMainHandItem()) * cfg.decimal("mob-heads.looting-bonus");
            }
            if (ThreadLocalRandom.current().nextDouble() < chance) entity.spawnAtLocation(level, head);
        });

        // Spawner pickup: handled before the break so no XP drops (stops XP farming by re-placing spawners).
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl) || !state.is(Blocks.SPAWNER)
                    || !(be instanceof SpawnerBlockEntity spawner) || sp.isCreative()
                    || !SurvivalPlus.config().feature("spawner-pickup")
                    || !com.isolatedhunter.survivalplus.core.Perms.everyone(sp, "spawners.pickup")) {
                return true;
            }
            ItemStack tool = sp.getMainHandItem();
            var silk = sl.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
            if (!tool.is(ItemTags.PICKAXES) || (SurvivalPlus.config().bool("spawners.require-silk-touch")
                    && EnchantmentHelper.getItemEnchantmentLevel(silk, tool) == 0)) {
                return true;
            }
            var data = spawner.saveCustomOnly(sl.registryAccess());
            ItemStack item = new ItemStack(Items.SPAWNER);
            item.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(spawner.getType(), data));
            CustomData.update(DataComponents.CUSTOM_DATA, item, tag -> tag.putBoolean(SPAWNER_TAG, true));
            String mobId = data.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id", "");
            Identifier mob = Identifier.tryParse(mobId);
            if (mob != null) {
                BuiltInRegistries.ENTITY_TYPE.getOptional(mob)
                        .ifPresent(type -> item.set(DataComponents.ITEM_NAME, spawnerName(type.getDescription())));
            }

            level.destroyBlock(pos, false, sp);
            tool.hurtAndBreak(1, sp, EquipmentSlot.MAINHAND);
            Block.popResource(level, pos, item);
            return false;
        });
    }

    private static MutableComponent spawnerName(Component mob) {
        String[] parts = Msg.raw("spawner-name").split("\\{mob}", 2);
        MutableComponent name = Msg.colour(parts[0]).append(mob);
        return parts.length > 1 ? name.append(Msg.colour(parts[1])) : name;
    }

    /** True if this item is a spawner picked up by SurvivalPlus (so non-ops may place it with its mob). */
    public static boolean isPickedUpSpawner(ItemStack stack) {
        return stack.is(Items.SPAWNER)
                && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr(SPAWNER_TAG, false);
    }

    private static void skipNightIfSomeoneSleeps(ServerLevel level) {
        if (!SurvivalPlus.config().feature("one-player-sleep") || level.players().isEmpty()) return;
        // Vanilla has already had its turn this tick; if someone is still in deep sleep, it wasn't enough.
        ServerPlayer sleeper = null;
        for (ServerPlayer p : level.players()) {
            if (p.isSleepingLongEnough()) {
                sleeper = p;
                break;
            }
        }
        if (sleeper == null) return;
        if (level.getGameRules().get(GameRules.ADVANCE_TIME)) {
            level.dimensionType().defaultClock().ifPresent(clock ->
                    level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.WAKE_UP_FROM_SLEEP));
        }
        for (ServerPlayer p : level.players()) {
            if (p.isSleeping()) p.stopSleepInBed(false, true);
        }
        if (level.getGameRules().get(GameRules.ADVANCE_WEATHER) && level.isRaining()) level.resetWeatherCycle();
        String name = sleeper.getGameProfile().name();
        for (Player p : level.players()) {
            if (p instanceof ServerPlayer sp) Msg.send(sp, "night-skipped", "player", name);
        }
    }
}
