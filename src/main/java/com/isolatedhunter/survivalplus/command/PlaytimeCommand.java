package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.util.Messages;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/**
 * /playtime [player] — total time played.
 * /seen <player> — when a player was last online.
 */
public final class PlaytimeCommand implements BasicCommand {

    private final SurvivalPlus plugin;
    private final boolean seen;

    public PlaytimeCommand(SurvivalPlus plugin, boolean seen) {
        this.plugin = plugin;
        this.seen = seen;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        OfflinePlayer target;
        if (args.length > 0) {
            target = findPlayer(args[0]);
            if (target == null) {
                plugin.messages().send(sender, "player-never-joined", ph("player", args[0]));
                return;
            }
        } else if (!seen && sender instanceof Player self) {
            target = self;
        } else {
            plugin.messages().send(sender, "usage", ph("usage", seen ? "/seen <player>" : "/playtime <player>"));
            return;
        }

        String name = target.getName() == null ? args[0] : target.getName();
        if (seen) {
            if (target.isOnline()) {
                plugin.messages().send(sender, "seen-online", ph("player", name));
            } else {
                long ago = System.currentTimeMillis() - target.getLastSeen();
                plugin.messages().send(sender, "seen-offline", ph("player", name), ph("time", Messages.duration(ago)));
            }
            return;
        }

        long ticks;
        try {
            ticks = target.getStatistic(Statistic.PLAY_ONE_MINUTE); // despite the name, this counts ticks
        } catch (RuntimeException e) {
            ticks = 0;
        }
        plugin.messages().send(sender, "playtime", ph("player", name), ph("time", Messages.duration(ticks * 50L)));
    }

    /** Online player, or an offline player who has joined before (never looks names up online). */
    private static @Nullable OfflinePlayer findPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(name);
        return offline != null && offline.hasPlayedBefore() ? offline : null;
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length > 1) {
            return List.of();
        }
        String prefix = args.length == 0 ? "" : args[0].toLowerCase();
        return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .filter(n -> n.toLowerCase().startsWith(prefix)).toList();
    }

    @Override
    public @Nullable String permission() {
        return seen ? "survivalplus.seen" : "survivalplus.playtime";
    }
}
