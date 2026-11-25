package com.isolatedhunter.survivalplus.util;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import net.kyori.adventure.audience.Audience;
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

    /** A placeholder whose value is inserted as plain text (safe for player names). */
    public static TagResolver ph(String key, Object value) {
        return Placeholder.unparsed(key, String.valueOf(value));
    }
}
