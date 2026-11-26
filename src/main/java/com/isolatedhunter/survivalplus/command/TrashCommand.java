package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.feature.TrashCan;
import org.bukkit.entity.Player;

/** /trash — opens a bin; anything left inside is destroyed when you close it. */
public final class TrashCommand extends PlayerCommand {

    private final TrashCan trash;

    public TrashCommand(SurvivalPlus plugin, TrashCan trash) {
        super(plugin, "survivalplus.trash");
        this.trash = trash;
    }

    @Override
    protected void run(Player player, String[] args) {
        if (!plugin.getConfig().getBoolean("features.trash", true)) {
            plugin.messages().send(player, "feature-disabled");
            return;
        }
        trash.open(player);
    }
}
