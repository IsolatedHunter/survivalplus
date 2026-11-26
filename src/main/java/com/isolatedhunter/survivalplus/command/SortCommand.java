package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.util.InventorySorter;
import org.bukkit.entity.Player;

/** /sort — sorts your inventory (same as middle-clicking it). */
public final class SortCommand extends PlayerCommand {

    public SortCommand(SurvivalPlus plugin) {
        super(plugin, "survivalplus.sort");
    }

    @Override
    protected void run(Player player, String[] args) {
        InventorySorter.sortPlayer(player);
        plugin.messages().send(player, "sorted");
    }
}
