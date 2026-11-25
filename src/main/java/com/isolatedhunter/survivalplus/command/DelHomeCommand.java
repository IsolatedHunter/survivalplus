package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** /delhome <name> */
public final class DelHomeCommand extends PlayerCommand {

    public DelHomeCommand(SurvivalPlus plugin) {
        super(plugin, "survivalplus.home");
    }

    @Override
    protected void run(Player player, String[] args) {
        if (args.length < 1) {
            plugin.messages().send(player, "usage", ph("usage", "/delhome <name>"));
            return;
        }
        String name = args[0].toLowerCase();
        if (plugin.homes().deleteHome(player.getUniqueId(), name)) {
            plugin.messages().send(player, "home-deleted", ph("home", name));
        } else {
            plugin.messages().send(player, "home-not-found", ph("home", name));
        }
    }

    @Override
    protected Collection<String> complete(Player player, String[] args) {
        return args.length <= 1 ? matching(plugin.homes().getHomeNames(player.getUniqueId()), args) : List.of();
    }
}
