package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** /back — return to where you were before your last teleport or death. */
public final class BackCommand extends PlayerCommand {

    public BackCommand(SurvivalPlus plugin) {
        super(plugin, "survivalplus.back");
    }

    @Override
    protected void run(Player player, String[] args) {
        Location target = plugin.back().get(player.getUniqueId());
        if (target == null || !target.isWorldLoaded()) {
            plugin.messages().send(player, "back-none");
            return;
        }
        plugin.teleports().teleport(player, () -> target, "your previous location");
    }
}
