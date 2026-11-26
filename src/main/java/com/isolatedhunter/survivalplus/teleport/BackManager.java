package com.isolatedhunter.survivalplus.teleport;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Remembers where players were before teleporting (or where they died) for /back. */
public final class BackManager implements Listener {

    private final SurvivalPlus plugin;
    private final Map<UUID, Location> previous = new ConcurrentHashMap<>();

    public BackManager(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    public @Nullable Location get(UUID player) {
        return previous.get(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        if (cause == PlayerTeleportEvent.TeleportCause.COMMAND || cause == PlayerTeleportEvent.TeleportCause.PLUGIN) {
            previous.put(event.getPlayer().getUniqueId(), event.getFrom().clone());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        if (plugin.getConfig().getBoolean("back.on-death", true)) {
            previous.put(event.getEntity().getUniqueId(), event.getEntity().getLocation().clone());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        previous.remove(event.getPlayer().getUniqueId());
    }
}
