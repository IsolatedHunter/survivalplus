package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** /setspawn — sets the main world's spawn point to your location (must be in the main world). */
public final class SetSpawnCommand extends PlayerCommand {

    public SetSpawnCommand(SurvivalPlus plugin) {
        super(plugin, "survivalplus.setspawn");
    }

    @Override
    protected void run(Player player, String[] args) {
        World main = Bukkit.getWorlds().getFirst();
        if (!player.getWorld().equals(main)) {
            player.sendRichMessage("<red>You must be in the main world (" + main.getName() + ") to set spawn.");
            return;
        }
        main.setSpawnLocation(player.getLocation());
        plugin.messages().send(player, "spawn-set");
    }
}
