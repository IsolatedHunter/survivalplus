package com.isolatedhunter.survivalplus.teleport;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** Handles teleport warmups (stand still for N seconds) and cooldowns. */
public final class TeleportService implements Listener {

    private final SurvivalPlus plugin;
    private final Map<UUID, BukkitTask> pending = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastTeleport = new ConcurrentHashMap<>();

    public TeleportService(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    /**
     * Teleports a player after the configured warmup.
     *
     * @param destination resolved when the warmup ends, so moving targets (e.g. /tpa) are followed;
     *                    may return null if the destination is gone
     */
    public void teleport(Player player, Supplier<Location> destination, String destinationName) {
        UUID id = player.getUniqueId();
        if (pending.containsKey(id)) {
            plugin.messages().send(player, "teleport-pending");
            return;
        }

        long cooldownMs = plugin.getConfig().getLong("teleport.cooldown-seconds", 30) * 1000L;
        Long last = lastTeleport.get(id);
        if (cooldownMs > 0 && last != null && !player.hasPermission("survivalplus.bypass.cooldown")) {
            long remainingMs = last + cooldownMs - System.currentTimeMillis();
            if (remainingMs > 0) {
                plugin.messages().send(player, "teleport-cooldown", ph("seconds", (remainingMs + 999) / 1000));
                return;
            }
        }

        int warmup = plugin.getConfig().getInt("teleport.warmup-seconds", 3);
        if (warmup <= 0 || player.hasPermission("survivalplus.bypass.warmup")) {
            complete(player, destination, destinationName);
            return;
        }

        plugin.messages().send(player, "teleport-warmup",
                ph("seconds", warmup), ph("destination", destinationName));
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            pending.remove(id);
            complete(player, destination, destinationName);
        }, warmup * 20L);
        pending.put(id, task);
    }

    private void complete(Player player, Supplier<Location> destination, String destinationName) {
        Location target = destination.get();
        if (!player.isOnline() || target == null) {
            plugin.messages().send(player, "teleport-failed");
            return;
        }
        player.teleportAsync(target, PlayerTeleportEvent.TeleportCause.COMMAND).thenAccept(success -> {
            if (success) {
                lastTeleport.put(player.getUniqueId(), System.currentTimeMillis());
                plugin.messages().send(player, "teleport-success", ph("destination", destinationName));
            } else {
                plugin.messages().send(player, "teleport-failed");
            }
        });
    }

    public void cancelAll() {
        pending.values().forEach(BukkitTask::cancel);
        pending.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock() || !plugin.getConfig().getBoolean("teleport.cancel-on-move", true)) {
            return;
        }
        BukkitTask task = pending.remove(event.getPlayer().getUniqueId());
        if (task != null) {
            task.cancel();
            plugin.messages().send(event.getPlayer(), "teleport-cancelled");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        BukkitTask task = pending.remove(event.getPlayer().getUniqueId());
        if (task != null) {
            task.cancel();
        }
    }
}
