package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.home.HomeManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** /home [name] — with no name, uses "home" or your only home. */
public final class HomeCommand extends PlayerCommand {

    public HomeCommand(SurvivalPlus plugin) {
        super(plugin, "survivalplus.home");
    }

    @Override
    protected void run(Player player, String[] args) {
        Set<String> names = plugin.homes().getHomeNames(player.getUniqueId());
        String name;
        if (args.length > 0) {
            name = args[0].toLowerCase();
        } else if (names.size() == 1) {
            name = names.iterator().next();
        } else {
            name = HomeManager.DEFAULT_HOME;
        }

        if (!names.contains(name)) {
            if (names.isEmpty()) {
                plugin.messages().send(player, "home-list-empty");
            } else {
                plugin.messages().send(player, "home-not-found", ph("home", name));
            }
            return;
        }
        Optional<Location> home = plugin.homes().getHome(player.getUniqueId(), name);
        if (home.isEmpty()) {
            plugin.messages().send(player, "home-world-missing", ph("home", name));
            return;
        }
        Location target = home.get();
        plugin.teleports().teleport(player, () -> target, name);
    }

    @Override
    protected Collection<String> complete(Player player, String[] args) {
        return args.length <= 1 ? matching(plugin.homes().getHomeNames(player.getUniqueId()), args) : java.util.List.of();
    }
}
