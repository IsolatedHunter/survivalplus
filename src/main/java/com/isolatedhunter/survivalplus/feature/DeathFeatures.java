package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Config;
import com.isolatedhunter.survivalplus.core.Msg;
import com.isolatedhunter.survivalplus.data.Loc;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.LodestoneTracker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Keep XP on death, death-location message, /back on death and the death compass. */
public final class DeathFeatures {

    private static final String COMPASS_TAG = "survivalplus_death_compass";
    private static final Map<UUID, Loc> deathSpot = new HashMap<>();
    private static final Map<UUID, Loc> graveSpot = new HashMap<>();

    private DeathFeatures() {}

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayer player)) return;
            Config cfg = SurvivalPlus.config();
            Loc loc = Loc.of(player);
            if (cfg.bool("back.on-death")) SurvivalPlus.teleports().rememberBack(player, loc);
            if (cfg.feature("death-compass")) deathSpot.put(player.getUUID(), loc);
            if (cfg.feature("death-location-message")) {
                Msg.send(player, "death-location", "x", (int) Math.floor(loc.x()), "y", (int) Math.floor(loc.y()),
                        "z", (int) Math.floor(loc.z()), "world", loc.shortDim());
            }
        });

        // Keep XP: copy levels to the respawned player (the dropped orbs are removed by a mixin).
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            if (!alive && SurvivalPlus.config().feature("keep-xp-on-death")) {
                newPlayer.experienceLevel = oldPlayer.experienceLevel;
                newPlayer.experienceProgress = oldPlayer.experienceProgress;
                newPlayer.totalExperience = oldPlayer.totalExperience;
            }
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive) return;
            UUID id = newPlayer.getUUID();
            Loc grave = graveSpot.remove(id);
            Loc death = deathSpot.remove(id);
            Loc target = grave != null ? grave : death;
            if (target != null && SurvivalPlus.config().feature("death-compass")) {
                removeDeathCompasses(newPlayer.getInventory());
                ItemStack compass = createCompass(target);
                if (!newPlayer.getInventory().add(compass)) newPlayer.spawnAtLocation(newPlayer.level(), compass);
            }
        });
    }

    /** Called when a grave is created, so the compass points at the chest. */
    public static void pointCompassAt(UUID player, Loc grave) {
        graveSpot.put(player, grave);
    }

    public static boolean keepXp() {
        return SurvivalPlus.config() != null && SurvivalPlus.config().feature("keep-xp-on-death");
    }

    private static ItemStack createCompass(Loc target) {
        ItemStack compass = new ItemStack(Items.COMPASS);
        var dim = ResourceKey.create(Registries.DIMENSION, Identifier.parse(target.dim()));
        compass.set(DataComponents.LODESTONE_TRACKER,
                new LodestoneTracker(Optional.of(GlobalPos.of(dim, target.blockPos())), false));
        compass.set(DataComponents.CUSTOM_NAME, Msg.get("death-compass-name").withStyle(s -> s.withItalic(false)));
        Component lore = Msg.get("death-compass-lore", "x", target.blockPos().getX(), "y", target.blockPos().getY(),
                "z", target.blockPos().getZ(), "world", target.shortDim()).withStyle(s -> s.withItalic(false));
        compass.set(DataComponents.LORE, new ItemLore(List.of(lore)));
        CustomData.update(DataComponents.CUSTOM_DATA, compass, tag -> tag.putBoolean(COMPASS_TAG, true));
        return compass;
    }

    public static boolean isDeathCompass(ItemStack stack) {
        return stack.is(Items.COMPASS)
                && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr(COMPASS_TAG, false);
    }

    public static void removeDeathCompasses(Inventory inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isDeathCompass(inv.getItem(i))) inv.removeItemNoUpdate(i);
        }
        if (inv.player.containerMenu != null && isDeathCompass(inv.player.containerMenu.getCarried())) {
            inv.player.containerMenu.setCarried(ItemStack.EMPTY);
        }
    }
}
