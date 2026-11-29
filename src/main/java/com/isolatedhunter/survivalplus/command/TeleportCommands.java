package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Msg;
import com.isolatedhunter.survivalplus.core.Perms;
import com.isolatedhunter.survivalplus.data.Loc;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelData;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** Homes, warps, spawn, /back and /tpa. */
public final class TeleportCommands {

    private TeleportCommands() {}

    private static TreeMap<String, Loc> homesOf(UUID player) {
        return SurvivalPlus.data().homes.get().computeIfAbsent(player, k -> new TreeMap<>());
    }

    public static Set<String> homeNames(UUID player) {
        TreeMap<String, Loc> homes = SurvivalPlus.data().homes.get().get(player);
        return homes == null ? Set.of() : homes.keySet();
    }

    public static Set<String> warpNames() {
        return SurvivalPlus.data().warps.get().keySet();
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        // ---- homes ----
        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "home"))
                .executes(ctx -> setHome(ctx, "home"))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> setHome(ctx, StringArgumentType.getString(ctx, "name")))), "sethome");

        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "home"))
                .executes(ctx -> home(ctx, null))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(
                                ctx.getSource().getPlayer() == null ? Set.of() : homeNames(ctx.getSource().getPlayer().getUUID()), sb))
                        .executes(ctx -> home(ctx, StringArgumentType.getString(ctx, "name")))), "home", "h");

        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "home"))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(
                                ctx.getSource().getPlayer() == null ? Set.of() : homeNames(ctx.getSource().getPlayer().getUUID()), sb))
                        .executes(ctx -> delHome(ctx, StringArgumentType.getString(ctx, "name")))), "delhome");

        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "home")).executes(TeleportCommands::listHomes), "homes");

        // ---- warps ----
        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "warp"))
                .executes(TeleportCommands::listWarps)
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(warpNames(), sb))
                        .executes(ctx -> warp(ctx, StringArgumentType.getString(ctx, "name")))), "warp");
        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "warp")).executes(TeleportCommands::listWarps), "warps");
        Cmd.register(d, b -> b.requires(s -> Perms.op(s, "setwarp"))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> setWarp(ctx, StringArgumentType.getString(ctx, "name")))), "setwarp");
        Cmd.register(d, b -> b.requires(s -> Perms.op(s, "setwarp"))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(warpNames(), sb))
                        .executes(ctx -> delWarp(ctx, StringArgumentType.getString(ctx, "name")))), "delwarp");

        // ---- spawn & back ----
        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "spawn")).executes(TeleportCommands::spawn), "spawn");
        Cmd.register(d, b -> b.requires(s -> Perms.op(s, "setspawn")).executes(TeleportCommands::setSpawn), "setspawn");
        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "back")).executes(TeleportCommands::back), "back");

        // ---- tpa ----
        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "tpa"))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> tpa(ctx, false))), "tpa");
        Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "tpa"))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> tpa(ctx, true))), "tpahere");
        for (boolean accept : new boolean[]{true, false}) {
            Cmd.register(d, b -> b.requires(s -> Perms.everyone(s, "tpa"))
                    .executes(ctx -> respond(ctx, null, accept))
                    .then(Commands.argument("player", StringArgumentType.word())
                            .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(
                                    ctx.getSource().getPlayer() == null ? java.util.List.of()
                                            : SurvivalPlus.tpa().requesterNames(ctx.getSource().getPlayer()), sb))
                            .executes(ctx -> respond(ctx, StringArgumentType.getString(ctx, "player"), accept))),
                    accept ? new String[]{"tpaccept", "tpyes"} : new String[]{"tpdeny", "tpno"});
        }
    }

    // ---------------------------------------------------------------- homes

    private static int setHome(CommandContext<CommandSourceStack> ctx, String rawName) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        String name = rawName.toLowerCase();
        if (!Cmd.VALID_NAME.matcher(name).matches()) {
            Msg.send(p, "invalid-name");
            return 0;
        }
        TreeMap<String, Loc> homes = homesOf(p.getUUID());
        int max = SurvivalPlus.config().integer("homes.max-homes");
        if (!homes.containsKey(name) && homes.size() >= max && !Perms.op(p, "homes.unlimited")) {
            Msg.send(p, "home-limit", "max", max);
            return 0;
        }
        homes.put(name, Loc.of(p));
        SurvivalPlus.data().homes.save();
        Msg.send(p, "home-set", "home", name);
        return 1;
    }

    private static int home(CommandContext<CommandSourceStack> ctx, String rawName) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        TreeMap<String, Loc> homes = homesOf(p.getUUID());
        if (homes.isEmpty()) {
            Msg.send(p, "home-list-empty");
            return 0;
        }
        String name = rawName != null ? rawName.toLowerCase() : homes.size() == 1 ? homes.firstKey() : "home";
        Loc loc = homes.get(name);
        if (loc == null) {
            Msg.send(p, "home-not-found", "home", name);
            return 0;
        }
        if (loc.level(p.level().getServer()) == null) {
            Msg.send(p, "home-world-missing", "home", name);
            return 0;
        }
        SurvivalPlus.teleports().teleport(p, () -> loc, name);
        return 1;
    }

    private static int delHome(CommandContext<CommandSourceStack> ctx, String rawName) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        String name = rawName.toLowerCase();
        if (homesOf(p.getUUID()).remove(name) == null) {
            Msg.send(p, "home-not-found", "home", name);
            return 0;
        }
        SurvivalPlus.data().homes.save();
        Msg.send(p, "home-deleted", "home", name);
        return 1;
    }

    private static int listHomes(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        TreeMap<String, Loc> homes = homesOf(p.getUUID());
        if (homes.isEmpty()) {
            Msg.send(p, "home-list-empty");
            return 0;
        }
        String max = Perms.op(p, "homes.unlimited") ? "unlimited" : String.valueOf(SurvivalPlus.config().integer("homes.max-homes"));
        Msg.send(p, "home-list", "count", homes.size(), "max", max, "homes", String.join(", ", homes.keySet()));
        return homes.size();
    }

    // ---------------------------------------------------------------- warps

    private static int warp(CommandContext<CommandSourceStack> ctx, String rawName) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        String name = rawName.toLowerCase();
        Loc loc = SurvivalPlus.data().warps.get().get(name);
        if (loc == null) {
            Msg.send(p, "warp-not-found", "warp", name);
            return 0;
        }
        SurvivalPlus.teleports().teleport(p, () -> loc, name);
        return 1;
    }

    private static int listWarps(CommandContext<CommandSourceStack> ctx) {
        Set<String> warps = warpNames();
        if (warps.isEmpty()) {
            Msg.send(ctx.getSource(), "warp-list-empty");
        } else {
            Msg.send(ctx.getSource(), "warp-list", "warps", String.join(", ", warps));
        }
        return warps.size();
    }

    private static int setWarp(CommandContext<CommandSourceStack> ctx, String rawName) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        String name = rawName.toLowerCase();
        if (!Cmd.VALID_NAME.matcher(name).matches()) {
            Msg.send(p, "invalid-name");
            return 0;
        }
        SurvivalPlus.data().warps.get().put(name, Loc.of(p));
        SurvivalPlus.data().warps.save();
        Msg.send(p, "warp-set", "warp", name);
        return 1;
    }

    private static int delWarp(CommandContext<CommandSourceStack> ctx, String rawName) {
        String name = rawName.toLowerCase();
        if (SurvivalPlus.data().warps.get().remove(name) == null) {
            Msg.send(ctx.getSource(), "warp-not-found", "warp", name);
            return 0;
        }
        SurvivalPlus.data().warps.save();
        Msg.send(ctx.getSource(), "warp-deleted", "warp", name);
        return 1;
    }

    // ---------------------------------------------------------------- spawn & back

    private static int spawn(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        MinecraftServer server = ctx.getSource().getServer();
        SurvivalPlus.teleports().teleport(p, () -> {
            LevelData.RespawnData data = server.getRespawnData();
            ServerLevel level = server.getLevel(data.globalPos().dimension());
            if (level == null) return null;
            var pos = data.globalPos().pos();
            return new Loc(level.dimension().identifier().toString(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                    data.yaw(), data.pitch());
        }, "spawn");
        return 1;
    }

    private static int setSpawn(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        ctx.getSource().getServer().setRespawnData(new LevelData.RespawnData(
                GlobalPos.of(p.level().dimension(), p.blockPosition()), p.getYRot(), p.getXRot()));
        Msg.send(p, "spawn-set");
        return 1;
    }

    private static int back(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        Loc loc = SurvivalPlus.teleports().back(p.getUUID());
        if (loc == null || loc.level(ctx.getSource().getServer()) == null) {
            Msg.send(p, "back-none");
            return 0;
        }
        SurvivalPlus.teleports().teleport(p, () -> loc, "your previous location");
        return 1;
    }

    // ---------------------------------------------------------------- tpa

    private static int tpa(CommandContext<CommandSourceStack> ctx, boolean here) throws CommandSyntaxException {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        SurvivalPlus.tpa().send(p, EntityArgument.getPlayer(ctx, "player"), here);
        return 1;
    }

    private static int respond(CommandContext<CommandSourceStack> ctx, String name, boolean accept) {
        ServerPlayer p = Cmd.player(ctx);
        if (p == null) return 0;
        SurvivalPlus.tpa().respond(p, name, accept);
        return 1;
    }

    /** Homes of a player, for the client menu. */
    public static Map<String, Loc> homes(UUID player) {
        return homesOf(player);
    }
}
