package com.isolatedhunter.survivalplus.grave;

import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Msg;
import com.isolatedhunter.survivalplus.core.Perms;
import com.isolatedhunter.survivalplus.data.JsonStore;
import com.isolatedhunter.survivalplus.data.Loc;
import com.isolatedhunter.survivalplus.feature.DeathFeatures;
import com.isolatedhunter.survivalplus.net.Net;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Grave chests: a dead player's items are stored here (and in graves.json) instead of dropping. */
public final class Graves {

    public record Grave(String id, UUID owner, String ownerName, long created,
                        String dim, int x, int y, int z, List<JsonElement> items) {
        boolean at(Level level, BlockPos pos) {
            return x == pos.getX() && y == pos.getY() && z == pos.getZ()
                    && dim.equals(level.dimension().identifier().toString());
        }
    }

    private final JsonStore<List<Grave>> store;

    public Graves(Path folder) {
        store = new JsonStore<>(folder, "graves.json", new TypeToken<>() {}, ArrayList::new);
    }

    public void reload() {
        store.load();
    }

    public @Nullable Grave at(Level level, BlockPos pos) {
        for (Grave g : store.get()) {
            if (g.at(level, pos)) return g;
        }
        return null;
    }

    public List<Grave> of(UUID owner) {
        return store.get().stream().filter(g -> g.owner().equals(owner)).toList();
    }

    /**
     * Called (from a mixin) just before a dead player's inventory would drop. Moves everything into a grave.
     * Leaves the inventory alone if there's nowhere to put the grave, so items drop as normal.
     */
    public void onDeathDrop(ServerPlayer player) {
        Inventory inv = player.getInventory();
        DeathFeatures.removeDeathCompasses(inv);
        if (!SurvivalPlus.config().feature("graves")) return;

        ServerLevel level = player.level();
        BlockPos spot = findSpot(level, player.blockPosition());
        if (spot == null) return;

        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        List<JsonElement> items = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                inv.removeItemNoUpdate(i); // Curse of Vanishing: destroyed, as in vanilla
                continue;
            }
            var encoded = ItemStack.CODEC.encodeStart(ops, stack);
            if (encoded.result().isEmpty()) continue; // leave it in the inventory so it drops normally
            items.add(encoded.result().get());
            inv.removeItemNoUpdate(i);
        }
        if (items.isEmpty()) return;

        level.setBlockAndUpdate(spot, Blocks.CHEST.defaultBlockState());
        store.get().add(new Grave(UUID.randomUUID().toString(), player.getUUID(), player.getGameProfile().name(),
                System.currentTimeMillis(), level.dimension().identifier().toString(),
                spot.getX(), spot.getY(), spot.getZ(), items));
        store.save();
        DeathFeatures.pointCompassAt(player.getUUID(), Loc.of(level, spot));
        Msg.send(player, "grave-created", "x", spot.getX(), "y", spot.getY(), "z", spot.getZ(),
                "minutes", SurvivalPlus.config().integer("graves.protection-minutes"));
        Net.sendGraves(player);
    }

    /** First free block (air, water, grass...) at or above the death spot. */
    private @Nullable BlockPos findSpot(ServerLevel level, BlockPos death) {
        int minY = level.getMinY(), maxY = level.getMaxY();
        BlockPos.MutableBlockPos pos = death.mutable();
        pos.setY(Math.clamp(death.getY(), minY, maxY));
        for (; pos.getY() <= maxY; pos.move(0, 1, 0)) {
            BlockState state = level.getBlockState(pos);
            if ((state.isAir() || state.canBeReplaced()) && at(level, pos) == null) return pos.immutable();
        }
        return null;
    }

    /** Right-click or break: give the items back if allowed. */
    public void tryCollect(ServerPlayer player, Grave grave) {
        long protectionMs = SurvivalPlus.config().integer("graves.protection-minutes") * 60_000L;
        long remaining = grave.created() + protectionMs - System.currentTimeMillis();
        boolean owner = player.getUUID().equals(grave.owner());
        if (!owner && remaining > 0 && !Perms.op(player, "graves.bypass")) {
            Msg.send(player, "grave-locked", "player", grave.ownerName(), "time", Msg.duration(remaining));
            return;
        }
        store.get().remove(grave);
        store.save();
        ServerLevel level = player.level();
        BlockPos pos = new BlockPos(grave.x(), grave.y(), grave.z());
        ServerLevel graveLevel = new Loc(grave.dim(), 0, 0, 0, 0, 0).level(level.getServer());
        if (graveLevel != null) graveLevel.removeBlock(pos, false);

        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        for (JsonElement json : grave.items()) {
            ItemStack.CODEC.parse(ops, json).result().ifPresent(stack -> {
                if (!player.getInventory().add(stack)) player.spawnAtLocation(level, stack);
            });
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1f, 1f);
        Msg.send(player, "grave-collected", "player", grave.ownerName());

        MinecraftServer server = level.getServer();
        ServerPlayer ownerOnline = server.getPlayerList().getPlayer(grave.owner());
        if (ownerOnline != null) {
            DeathFeatures.removeDeathCompasses(ownerOnline.getInventory());
            Net.sendGraves(ownerOnline);
        }
    }

    public static boolean isGrave(Level level, BlockPos pos) {
        return SurvivalPlus.graves() != null && SurvivalPlus.graves().at(level, pos) != null;
    }

    /** For the mixin: true if this player is a server player whose items should be handled. */
    public static void handleDrop(Player player) {
        if (player instanceof ServerPlayer sp && SurvivalPlus.graves() != null) {
            SurvivalPlus.graves().onDeathDrop(sp);
        }
    }
}
