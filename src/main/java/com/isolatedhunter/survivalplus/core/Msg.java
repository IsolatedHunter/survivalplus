package com.isolatedhunter.survivalplus.core;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.regex.Pattern;

/** Messages from the "msg." keys in the config. Colours use & codes (&a green, &c red, &e yellow, &l bold ...). */
public final class Msg {

    private static final Pattern CODES = Pattern.compile("&([0-9a-fk-orA-FK-OR])");

    private Msg() {}

    /** Text with & colour codes turned into a chat component. */
    public static MutableComponent colour(String text) {
        return Component.literal(CODES.matcher(text).replaceAll("§$1"));
    }

    /** The message for a key with {placeholders} filled in from name/value pairs, without the prefix. */
    public static String raw(String key, Object... placeholders) {
        String text = SurvivalPlus.config().str("msg." + key);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace("{" + placeholders[i] + "}", String.valueOf(placeholders[i + 1]));
        }
        return text;
    }

    public static MutableComponent get(String key, Object... placeholders) {
        return colour(raw(key, placeholders));
    }

    private static MutableComponent withPrefix(String key, Object... placeholders) {
        return colour(SurvivalPlus.config().str("msg.prefix") + raw(key, placeholders));
    }

    public static void send(ServerPlayer player, String key, Object... placeholders) {
        if (!raw(key).isEmpty()) player.sendSystemMessage(withPrefix(key, placeholders));
    }

    public static void send(CommandSourceStack source, String key, Object... placeholders) {
        if (!raw(key).isEmpty()) source.sendSystemMessage(withPrefix(key, placeholders));
    }

    /** Prefix + message + extra components (e.g. clickable buttons). */
    public static void send(ServerPlayer player, String key, Component extra, Object... placeholders) {
        player.sendSystemMessage(withPrefix(key, placeholders).append(extra));
    }

    /** Formats a duration like "2d 3h 15m" (or "40s" under a minute). */
    public static String duration(long millis) {
        long s = Math.max(0, millis / 1000);
        long d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60;
        StringBuilder sb = new StringBuilder();
        if (d > 0) sb.append(d).append("d ");
        if (h > 0) sb.append(h).append("h ");
        if (m > 0) sb.append(m).append("m");
        return sb.isEmpty() ? (s % 60) + "s" : sb.toString().trim();
    }
}
