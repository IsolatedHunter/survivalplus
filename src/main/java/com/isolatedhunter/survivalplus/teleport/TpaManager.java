package com.isolatedhunter.survivalplus.teleport;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** Tracks /tpa and /tpahere requests. */
public final class TpaManager implements Listener {

    /** @param here true for /tpahere (target goes to requester), false for /tpa (requester goes to target) */
    private record Request(UUID requester, boolean here, long expiresAt) {}

    private final SurvivalPlus plugin;
    /** target -> (requester -> request), in the order they were received */
    private final Map<UUID, LinkedHashMap<UUID, Request>> incoming = new HashMap<>();

    public TpaManager(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    public void sendRequest(Player requester, Player target, boolean here) {
        if (requester.equals(target)) {
            plugin.messages().send(requester, "tpa-self");
            return;
        }
        long timeoutMs = plugin.getConfig().getLong("tpa.request-timeout-seconds", 60) * 1000L;
        LinkedHashMap<UUID, Request> requests = incoming.computeIfAbsent(target.getUniqueId(), k -> new LinkedHashMap<>());
        requests.remove(requester.getUniqueId()); // re-insert so it becomes the newest
        requests.put(requester.getUniqueId(),
                new Request(requester.getUniqueId(), here, System.currentTimeMillis() + timeoutMs));

        plugin.messages().send(requester, "tpa-sent", ph("player", target.getName()));
        plugin.messages().send(target, here ? "tpahere-received" : "tpa-received", ph("player", requester.getName()));
    }

    /** Names of online players who have a pending request to this target (for tab-completion). */
    public List<String> requesterNames(Player target) {
        List<String> names = new ArrayList<>();
        for (Request r : activeRequests(target)) {
            Player p = Bukkit.getPlayer(r.requester());
            if (p != null) {
                names.add(p.getName());
            }
        }
        return names;
    }

    /** Accepts or denies a request. If requesterName is null, the newest request is used. */
    public void respond(Player target, @Nullable String requesterName, boolean accept) {
        Request request = findRequest(target, requesterName);
        Player requester = request == null ? null : Bukkit.getPlayer(request.requester());
        if (request == null || requester == null) {
            plugin.messages().send(target, "tpa-none");
            return;
        }
        incoming.get(target.getUniqueId()).remove(request.requester());

        if (!accept) {
            plugin.messages().send(target, "tpa-denied", ph("player", requester.getName()));
            plugin.messages().send(requester, "tpa-denied-requester", ph("player", target.getName()));
            return;
        }

        plugin.messages().send(target, "tpa-accepted", ph("player", requester.getName()));
        plugin.messages().send(requester, "tpa-accepted-requester", ph("player", target.getName()));

        Player traveller = request.here() ? target : requester;
        Player destination = request.here() ? requester : target;
        plugin.teleports().teleport(traveller,
                () -> destination.isOnline() ? destination.getLocation() : (Location) null,
                destination.getName());
    }

    private @Nullable Request findRequest(Player target, @Nullable String requesterName) {
        List<Request> active = activeRequests(target);
        if (requesterName == null) {
            return active.isEmpty() ? null : active.getLast();
        }
        for (Request r : active) {
            Player p = Bukkit.getPlayer(r.requester());
            if (p != null && p.getName().equalsIgnoreCase(requesterName)) {
                return r;
            }
        }
        return null;
    }

    /** Removes expired requests and returns the rest, oldest first. */
    private List<Request> activeRequests(Player target) {
        LinkedHashMap<UUID, Request> requests = incoming.get(target.getUniqueId());
        if (requests == null) {
            return List.of();
        }
        long now = System.currentTimeMillis();
        requests.values().removeIf(r -> r.expiresAt() < now || Bukkit.getPlayer(r.requester()) == null);
        return new ArrayList<>(requests.values());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        incoming.remove(id);
        incoming.values().forEach(m -> m.remove(id));
    }
}
