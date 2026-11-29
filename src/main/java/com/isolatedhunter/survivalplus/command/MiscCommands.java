package com.isolatedhunter.survivalplus.command;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Msg;
import com.isolatedhunter.survivalplus.core.Perms;
import com.isolatedhunter.survivalplus.data.DataStores;
import com.isolatedhunter.survivalplus.feature.Sorting;
import com.isolatedhunter.survivalplus.feature.Trash;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/** /sort, /trash, /playtime, /seen and /survivalplus reload. */
public final class MiscCommands {

    private MiscCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "sort")).executes(ctx -> {
            ServerPlayer p = Cmd.player(ctx);
            if (p == null) return 0;
            if (!SurvivalPlus.config().feature("inventory-sort")) {
                Msg.send(p, "feature-disabled");
                return 0;
            }
            Sorting.sortPlayer(p.getInventory());
            p.containerMenu.broadcastChanges();
            Msg.send(p, "sorted");
            return 1;
        }), "sort");

        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "quickstack")).executes(ctx -> {
            ServerPlayer p = Cmd.player(ctx);
            return p == null ? 0 : com.isolatedhunter.survivalplus.feature.ExtraFeatures.quickStack(p);
        }), "quickstack", "qs");

        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "trash"))
                .executes(ctx -> {
                    ServerPlayer p = Cmd.player(ctx);
                    if (p == null) return 0;
                    if (!SurvivalPlus.config().feature("trash")) {
                        Msg.send(p, "feature-disabled");
                        return 0;
                    }
                    Trash.open(p);
                    return 1;
                })
                .then(Commands.literal("sign").requires(s -> Perms.op(s, "trash.create")).executes(ctx -> {
                    ServerPlayer p = Cmd.player(ctx);
                    return p != null && Trash.makeSign(p) ? 1 : 0;
                })), "trash", "bin");

        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "playtime"))
                .executes(ctx -> playtime(ctx, null))
                .then(Commands.argument("player", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(ctx.getSource().getOnlinePlayerNames(), sb))
                        .executes(ctx -> playtime(ctx, StringArgumentType.getString(ctx, "player")))), "playtime", "pt");

        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "seen"))
                .then(Commands.argument("player", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(ctx.getSource().getOnlinePlayerNames(), sb))
                        .executes(ctx -> seen(ctx, StringArgumentType.getString(ctx, "player")))), "seen");

        Cmd.register(d, b -> b.requires(s -> Perms.op(s, "admin"))
                .then(Commands.literal("reload").executes(ctx -> {
                    SurvivalPlus.reload();
                    Msg.send(ctx.getSource(), "reloaded");
                    return 1;
                })), "survivalplus", "sp");
    }

    /** UUID and saved info for a name, from players who have joined since SurvivalPlus was installed. */
    private static Map.Entry<UUID, DataStores.PlayerInfo> findOffline(String name) {
        for (var e : SurvivalPlus.data().players.get().entrySet()) {
            if (e.getValue().name().equalsIgnoreCase(name)) return e;
        }
        return null;
    }

    private static int playtime(CommandContext<CommandSourceStack> ctx, String name) {
        MinecraftServer server = ctx.getSource().getServer();
        ServerPlayer online = name == null ? ctx.getSource().getPlayer() : server.getPlayerList().getPlayerByName(name);
        if (name == null && online == null) {
            Msg.send(ctx.getSource(), "players-only");
            return 0;
        }
        long ticks;
        String shown;
        if (online != null) {
            ticks = online.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
            shown = online.getGameProfile().name();
        } else {
            var offline = findOffline(name);
            if (offline == null) {
                Msg.send(ctx.getSource(), "player-never-joined", "player", name);
                return 0;
            }
            ticks = readOfflinePlayTime(server, offline.getKey());
            shown = offline.getValue().name();
        }
        Msg.send(ctx.getSource(), "playtime", "player", shown, "time", Msg.duration(ticks * 50L));
        return 1;
    }

    private static long readOfflinePlayTime(MinecraftServer server, UUID id) {
        Path file = server.getWorldPath(LevelResource.PLAYER_STATS_DIR).resolve(id + ".json");
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject custom = root.getAsJsonObject("stats").getAsJsonObject("minecraft:custom");
            return custom.get("minecraft:play_time").getAsLong();
        } catch (Exception e) {
            return 0;
        }
    }

    private static int seen(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer online = ctx.getSource().getServer().getPlayerList().getPlayerByName(name);
        if (online != null) {
            Msg.send(ctx.getSource(), "seen-online", "player", online.getGameProfile().name());
            return 1;
        }
        var offline = findOffline(name);
        if (offline == null) {
            Msg.send(ctx.getSource(), "player-never-joined", "player", name);
            return 0;
        }
        Msg.send(ctx.getSource(), "seen-offline", "player", offline.getValue().name(),
                "time", Msg.duration(System.currentTimeMillis() - offline.getValue().lastSeen()));
        return 1;
    }
}
