package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.entity.Player;

import java.util.Set;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** /homes */
public final class HomesCommand extends PlayerCommand {

    public HomesCommand(SurvivalPlus plugin) {
        super(plugin, "survivalplus.home");
    }

    @Override
    protected void run(Player player, String[] args) {
        Set<String> names = plugin.homes().getHomeNames(player.getUniqueId());
        if (names.isEmpty()) {
            plugin.messages().send(player, "home-list-empty");
            return;
        }
        String max = player.hasPermission("survivalplus.homes.unlimited")
                ? "∞" : String.valueOf(plugin.getConfig().getInt("homes.max-homes", 3));
        plugin.messages().send(player, "home-list",
                ph("count", names.size()), ph("max", max), ph("homes", String.join(", ", names)));
    }
}
