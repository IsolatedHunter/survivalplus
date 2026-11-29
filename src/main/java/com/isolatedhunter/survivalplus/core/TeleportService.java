package com.isolatedhunter.survivalplus.core;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.data.Loc;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Teleports with a warmup (stand still for N seconds), a cooldown, and /back history. */
public final class TeleportService {

    private static final class Pending {
        final BlockPos start;
        final Supplier<@Nullable Loc> destination;
        final String name;
        int ticksLeft;

        Pending(BlockPos start, Supplier<@Nullable Loc> destination, String name, int ticksLeft) {
            this.start = start;
            this.destination = destination;
            this.name = name;
            this.ticksLeft = ticksLeft;
        }
    }

    private final Map<UUID, Pending> pending = new HashMap<>();
    private final Map<UUID, Long> lastTeleport = new HashMap<>();
    private final Map<UUID, Loc> back = new HashMap<>();

    /** @param destination resolved when the warmup ends, so moving targets (/tpa) are followed */
    public void teleport(ServerPlayer player, Supplier<@Nullable Loc> destination, String name) {
        Config cfg = SurvivalPlus.config();
        UUID id = player.getUUID();
        if (pending.containsKey(id)) {
            Msg.send(player, "teleport-pending");
            return;
        }
        long cooldownMs = cfg.integer("teleport.cooldown-seconds") * 1000L;
        Long last = lastTeleport.get(id);
        if (cooldownMs > 0 && last != null && !Perms.op(player, "bypass.cooldown")) {
            long remaining = last + cooldownMs - System.currentTimeMillis();
            if (remaining > 0) {
                Msg.send(player, "teleport-cooldown", "seconds", (remaining + 999) / 1000);
                return;
            }
        }
        int warmup = cfg.integer("teleport.warmup-seconds");
        if (warmup <= 0 || Perms.op(player, "bypass.warmup")) {
            complete(player, destination.get(), name);
            return;
        }
        Msg.send(player, "teleport-warmup", "seconds", warmup, "destination", name);
        pending.put(id, new Pending(player.blockPosition(), destination, name, warmup * 20));
    }

    /** Called every server tick. */
    public void tick(MinecraftServer server) {
        boolean cancelOnMove = SurvivalPlus.config().bool("teleport.cancel-on-move");
        Iterator<Map.Entry<UUID, Pending>> it = pending.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Pending> e = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            Pending p = e.getValue();
            if (player == null || player.isRemoved()) {
                it.remove();
            } else if (cancelOnMove && !player.blockPosition().equals(p.start)) {
                it.remove();
                Msg.send(player, "teleport-cancelled");
            } else if (--p.ticksLeft <= 0) {
                it.remove();
                complete(player, p.destination.get(), p.name);
            }
        }
    }

    private void complete(ServerPlayer player, @Nullable Loc target, String name) {
        ServerLevel level = target == null ? null : target.level(player.level().getServer());
        if (level == null) {
            Msg.send(player, "teleport-failed");
            return;
        }
        rememberBack(player);
        player.teleport(new TeleportTransition(level, new Vec3(target.x(), target.y(), target.z()), Vec3.ZERO,
                target.yaw(), target.pitch(), TeleportTransition.DO_NOTHING));
        player.resetFallDistance();
        lastTeleport.put(player.getUUID(), System.currentTimeMillis());
        Msg.send(player, "teleport-success", "destination", name);
    }

    public void rememberBack(ServerPlayer player) {
        back.put(player.getUUID(), Loc.of(player));
    }

    public void rememberBack(ServerPlayer player, Loc loc) {
        back.put(player.getUUID(), loc);
    }

    public @Nullable Loc back(UUID player) {
        return back.get(player);
    }

    public void forget(UUID player) {
        pending.remove(player);
        back.remove(player);
    }

    public void clear() {
        pending.clear();
        lastTeleport.clear();
        back.clear();
    }
}
