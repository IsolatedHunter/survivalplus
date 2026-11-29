package com.isolatedhunter.survivalplus;

import com.isolatedhunter.survivalplus.command.MiscCommands;
import com.isolatedhunter.survivalplus.command.TeleportCommands;
import com.isolatedhunter.survivalplus.core.Config;
import com.isolatedhunter.survivalplus.core.Scheduler;
import com.isolatedhunter.survivalplus.core.TeleportService;
import com.isolatedhunter.survivalplus.core.TpaManager;
import com.isolatedhunter.survivalplus.data.DataStores;
import com.isolatedhunter.survivalplus.feature.ChainBreak;
import com.isolatedhunter.survivalplus.feature.DeathFeatures;
import com.isolatedhunter.survivalplus.feature.ExtraFeatures;
import com.isolatedhunter.survivalplus.feature.FarmingFeatures;
import com.isolatedhunter.survivalplus.feature.Trash;
import com.isolatedhunter.survivalplus.feature.WorldFeatures;
import com.isolatedhunter.survivalplus.grave.Graves;
import com.isolatedhunter.survivalplus.net.Net;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * SurvivalPlus: works on the server by itself (players don't need anything installed).
 * Players who also install it get keybinds, a sort button, a grave waypoint and a homes & warps menu.
 */
public final class SurvivalPlus implements ModInitializer {

    public static final String MOD_ID = "survivalplus";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static Config config;
    private static final Scheduler scheduler = new Scheduler();
    private static final TeleportService teleports = new TeleportService();
    private static final TpaManager tpa = new TpaManager();
    private static @Nullable DataStores data;
    private static @Nullable Graves graves;

    public static Config config() { return config; }
    public static Scheduler scheduler() { return scheduler; }
    public static TeleportService teleports() { return teleports; }
    public static TpaManager tpa() { return tpa; }
    public static DataStores data() { return data; }
    public static @Nullable Graves graves() { return graves; }

    @Override
    public void onInitialize() {
        config = new Config(FabricLoader.getInstance().getConfigDir());
        Net.registerTypes();
        Net.registerServer();

        // Per-world data lives in <world>/survivalplus/.
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            Path folder = server.getWorldPath(LevelResource.ROOT).resolve(MOD_ID);
            data = new DataStores(folder);
            graves = new Graves(folder);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            scheduler.clear();
            teleports.clear();
            tpa.clear();
            data = null;
            graves = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            scheduler.tick();
            teleports.tick(server);
        });

        ServerPlayerEvents.JOIN.register(SurvivalPlus::rememberPlayer);
        ServerPlayerEvents.LEAVE.register(player -> {
            rememberPlayer(player);
            teleports.forget(player.getUUID());
            tpa.forget(player.getUUID());
            ChainBreak.forget(player.getUUID());
            Trash.forget(player.getUUID());
        });

        registerGraveInteractions();
        DeathFeatures.register();
        FarmingFeatures.register();
        ChainBreak.register();
        WorldFeatures.register();
        Trash.register();
        ExtraFeatures.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
            TeleportCommands.register(dispatcher);
            MiscCommands.register(dispatcher);
        });

        LOGGER.info("SurvivalPlus loaded");
    }

    private static void rememberPlayer(ServerPlayer player) {
        if (data == null) return;
        data.players.get().put(player.getUUID(),
                new DataStores.PlayerInfo(player.getGameProfile().name(), System.currentTimeMillis()));
        data.players.save();
    }

    private static void registerGraveInteractions() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer sp) || graves == null) return InteractionResult.PASS;
            Graves.Grave grave = graves.at(level, hit.getBlockPos());
            if (grave == null) return InteractionResult.PASS;
            graves.tryCollect(sp, grave); // never opens the (empty) chest
            return InteractionResult.SUCCESS;
        });
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
            if (!(player instanceof ServerPlayer sp) || graves == null) return true;
            Graves.Grave grave = graves.at(level, pos);
            if (grave == null) return true;
            graves.tryCollect(sp, grave);
            return false;
        });
    }

    public static void reload() {
        config.reload();
        if (data != null) data.reload();
        if (graves != null) graves.reload();
    }
}
