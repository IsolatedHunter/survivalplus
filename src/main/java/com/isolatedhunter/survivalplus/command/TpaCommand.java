package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** /tpa <player> and /tpahere <player> */
public final class TpaCommand extends PlayerCommand {

    private final boolean here;

    public TpaCommand(SurvivalPlus plugin, boolean here) {
        super(plugin, "survivalplus.tpa");
        this.here = here;
    }

    @Override
    protected void run(Player player, String[] args) {
        if (args.length < 1) {
            plugin.messages().send(player, "usage", ph("usage", here ? "/tpahere <player>" : "/tpa <player>"));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null || !player.canSee(target)) {
            plugin.messages().send(player, "player-not-found", ph("player", args[0]));
            return;
        }
        plugin.tpa().sendRequest(player, target, here);
    }

    @Override
    protected Collection<String> complete(Player player, String[] args) {
        return args.length <= 1 ? matching(onlinePlayerNames(player), args) : List.of();
    }
}
