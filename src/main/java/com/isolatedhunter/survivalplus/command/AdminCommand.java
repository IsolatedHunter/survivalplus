package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** /survivalplus reload — works from the console too. */
public final class AdminCommand implements BasicCommand {

    private final SurvivalPlus plugin;

    public AdminCommand(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reload();
            plugin.messages().send(source.getSender(), "reloaded");
        } else {
            plugin.messages().send(source.getSender(), "usage", ph("usage", "/survivalplus reload"));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1 && "reload".startsWith(args.length == 0 ? "" : args[0].toLowerCase())
                ? List.of("reload") : List.of();
    }

    @Override
    public @Nullable String permission() {
        return "survivalplus.admin";
    }
}
