package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/** Base class for commands that only players can run. */
abstract class PlayerCommand implements BasicCommand {

    protected final SurvivalPlus plugin;
    private final String permission;

    PlayerCommand(SurvivalPlus plugin, String permission) {
        this.plugin = plugin;
        this.permission = permission;
    }

    @Override
    public final void execute(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player player)) {
            plugin.messages().send(source.getSender(), "players-only");
            return;
        }
        run(player, args);
    }

    protected abstract void run(Player player, String[] args);

    @Override
    public final Collection<String> suggest(CommandSourceStack source, String[] args) {
        return source.getSender() instanceof Player player ? complete(player, args) : List.of();
    }

    protected Collection<String> complete(Player player, String[] args) {
        return List.of();
    }

    @Override
    public @Nullable String permission() {
        return permission;
    }

    /** Filters options to those starting with the last typed argument. */
    protected static List<String> matching(Collection<String> options, String[] args) {
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase();
        return options.stream().filter(o -> o.toLowerCase().startsWith(prefix)).toList();
    }

    protected static List<String> onlinePlayerNames(Player except) {
        return Bukkit.getOnlinePlayers().stream()
                .filter(p -> !p.equals(except) && except.canSee(p))
                .map(Player::getName)
                .toList();
    }
}
