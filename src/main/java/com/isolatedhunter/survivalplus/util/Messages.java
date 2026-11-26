package com.isolatedhunter.survivalplus.util;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** Sends MiniMessage-formatted messages from the "messages" section of config.yml. */
public final class Messages {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final SurvivalPlus plugin;

    public Messages(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    public void send(Audience to, String key, TagResolver... placeholders) {
        String text = plugin.getConfig().getString("messages." + key);
        if (text == null || text.isEmpty()) {
            return; // empty message in config = disabled
        }
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        to.sendMessage(MM.deserialize(prefix + text, placeholders));
    }

    /** A message as a component without the chat prefix (for item names and lore). */
    public Component component(String key, TagResolver... placeholders) {
        return MM.deserialize(plugin.getConfig().getString("messages." + key, ""), placeholders);
    }

    /** A placeholder whose value is inserted as plain text (safe for player names). */
    public static TagResolver ph(String key, Object value) {
        return Placeholder.unparsed(key, String.valueOf(value));
    }

    /** Formats a duration like "2d 3h 15m" (or "40s" if under a minute). */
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
