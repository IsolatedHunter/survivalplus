package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;

/** /tpaccept [player] and /tpdeny [player] — with no name, answers the newest request. */
public final class TpaResponseCommand extends PlayerCommand {

    private final boolean accept;

    public TpaResponseCommand(SurvivalPlus plugin, boolean accept) {
        super(plugin, "survivalplus.tpa");
        this.accept = accept;
    }

    @Override
    protected void run(Player player, String[] args) {
        plugin.tpa().respond(player, args.length > 0 ? args[0] : null, accept);
    }

    @Override
    protected Collection<String> complete(Player player, String[] args) {
        return args.length <= 1 ? matching(plugin.tpa().requesterNames(player), args) : List.of();
    }
}
