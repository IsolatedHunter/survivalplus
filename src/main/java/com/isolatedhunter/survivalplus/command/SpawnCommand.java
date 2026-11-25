package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** /spawn — teleports to the main world's spawn point. */
public final class SpawnCommand extends PlayerCommand {

    public SpawnCommand(SurvivalPlus plugin) {
        super(plugin, "survivalplus.spawn");
    }

    @Override
    protected void run(Player player, String[] args) {
        plugin.teleports().teleport(player, () -> Bukkit.getWorlds().getFirst().getSpawnLocation(), "spawn");
    }
}
