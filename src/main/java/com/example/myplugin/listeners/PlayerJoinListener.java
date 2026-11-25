package com.example.myplugin.listeners;

import com.example.myplugin.MyPlugin;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class PlayerJoinListener implements Listener {

    private final MyPlugin plugin;

    public PlayerJoinListener(MyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.getConfig().getBoolean("join-message.enabled", true)) {
            return;
        }
        String template = plugin.getConfig().getString("join-message.text", "Welcome, <player>!");
        event.getPlayer().sendMessage(MiniMessage.miniMessage().deserialize(
                template, Placeholder.unparsed("player", event.getPlayer().getName())));
    }
}
