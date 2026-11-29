package com.isolatedhunter.survivalplus.core;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.data.Loc;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** /tpa and /tpahere requests. */
public final class TpaManager {

    /** here = true for /tpahere (target goes to requester) */
    private record Request(UUID requester, boolean here, long expiresAt) {}

    /** target -> requester -> request, oldest first */
    private final Map<UUID, LinkedHashMap<UUID, Request>> incoming = new HashMap<>();

    public void send(ServerPlayer requester, ServerPlayer target, boolean here) {
        if (requester.getUUID().equals(target.getUUID())) {
            Msg.send(requester, "tpa-self");
            return;
        }
        long timeout = SurvivalPlus.config().integer("tpa.request-timeout-seconds") * 1000L;
        LinkedHashMap<UUID, Request> map = incoming.computeIfAbsent(target.getUUID(), k -> new LinkedHashMap<>());
        map.remove(requester.getUUID());
        map.put(requester.getUUID(), new Request(requester.getUUID(), here, System.currentTimeMillis() + timeout));

        Msg.send(requester, "tpa-sent", "player", target.getGameProfile().name());
        MutableComponent buttons = Component.literal(" ")
                .append(button("tpa-accept-button", "/tpaccept " + requester.getGameProfile().name()))
                .append(Component.literal(" "))
                .append(button("tpa-deny-button", "/tpdeny " + requester.getGameProfile().name()));
        Msg.send(target, here ? "tpahere-received" : "tpa-received", buttons, "player", requester.getGameProfile().name());
    }

    private static MutableComponent button(String key, String command) {
        return Msg.get(key).withStyle(s -> s.withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(command))));
    }

    public List<String> requesterNames(ServerPlayer target) {
        List<String> names = new ArrayList<>();
        MinecraftServer server = target.level().getServer();
        for (Request r : active(target)) {
            ServerPlayer p = server.getPlayerList().getPlayer(r.requester());
            if (p != null) names.add(p.getGameProfile().name());
        }
        return names;
    }

    public void respond(ServerPlayer target, @Nullable String requesterName, boolean accept) {
        MinecraftServer server = target.level().getServer();
        Request request = null;
        for (Request r : active(target)) {
            ServerPlayer p = server.getPlayerList().getPlayer(r.requester());
            if (p != null && (requesterName == null || p.getGameProfile().name().equalsIgnoreCase(requesterName))) {
                request = r; // keep looping so "no name" picks the newest
            }
        }
        ServerPlayer requester = request == null ? null : server.getPlayerList().getPlayer(request.requester());
        if (requester == null) {
            Msg.send(target, "tpa-none");
            return;
        }
        incoming.get(target.getUUID()).remove(request.requester());
        String tName = target.getGameProfile().name(), rName = requester.getGameProfile().name();
        if (!accept) {
            Msg.send(target, "tpa-denied", "player", rName);
            Msg.send(requester, "tpa-denied-requester", "player", tName);
            return;
        }
        Msg.send(target, "tpa-accepted", "player", rName);
        Msg.send(requester, "tpa-accepted-requester", "player", tName);
        ServerPlayer traveller = request.here() ? target : requester;
        ServerPlayer destination = request.here() ? requester : target;
        SurvivalPlus.teleports().teleport(traveller,
                () -> destination.isRemoved() ? null : Loc.of(destination), destination.getGameProfile().name());
    }

    private List<Request> active(ServerPlayer target) {
        LinkedHashMap<UUID, Request> map = incoming.get(target.getUUID());
        if (map == null) return List.of();
        long now = System.currentTimeMillis();
        MinecraftServer server = target.level().getServer();
        map.values().removeIf(r -> r.expiresAt() < now || server.getPlayerList().getPlayer(r.requester()) == null);
        return new ArrayList<>(map.values());
    }

    public void forget(UUID player) {
        incoming.remove(player);
        incoming.values().forEach(m -> m.remove(player));
    }

    public void clear() {
        incoming.clear();
    }
}
