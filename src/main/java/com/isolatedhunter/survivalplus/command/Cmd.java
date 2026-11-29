package com.isolatedhunter.survivalplus.command;

import com.isolatedhunter.survivalplus.core.Msg;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/** Small helpers shared by the command classes. */
final class Cmd {

    static final Pattern VALID_NAME = Pattern.compile("[a-z0-9_-]{1,16}");

    private Cmd() {}

    /** Registers the same command under its name and every alias. */
    static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                         UnaryOperator<LiteralArgumentBuilder<CommandSourceStack>> body, String... names) {
        for (String name : names) {
            dispatcher.register(body.apply(Commands.literal(name)));
        }
    }

    /** The player running the command, or null (after telling the console it can't). */
    static @Nullable ServerPlayer player(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) Msg.send(ctx.getSource(), "players-only");
        return player;
    }
}
