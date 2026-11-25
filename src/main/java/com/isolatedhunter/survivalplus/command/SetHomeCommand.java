package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.home.HomeManager;
import org.bukkit.entity.Player;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** /sethome [name] */
public final class SetHomeCommand extends PlayerCommand {

    public SetHomeCommand(SurvivalPlus plugin) {
        super(plugin, "survivalplus.home");
    }

    @Override
    protected void run(Player player, String[] args) {
        String name = args.length > 0 ? args[0].toLowerCase() : HomeManager.DEFAULT_HOME;
        if (!HomeManager.isValidName(name)) {
            plugin.messages().send(player, "invalid-home-name");
            return;
        }
        HomeManager homes = plugin.homes();
        int max = plugin.getConfig().getInt("homes.max-homes", 3);
        boolean replacing = homes.hasHome(player.getUniqueId(), name);
        if (!replacing && !player.hasPermission("survivalplus.homes.unlimited")
                && homes.getHomeNames(player.getUniqueId()).size() >= max) {
            plugin.messages().send(player, "home-limit", ph("max", max));
            return;
        }
        homes.setHome(player.getUniqueId(), name, player.getLocation());
        plugin.messages().send(player, "home-set", ph("home", name));
    }
}
