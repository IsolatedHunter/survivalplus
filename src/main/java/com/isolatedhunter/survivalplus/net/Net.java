package com.isolatedhunter.survivalplus.net;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.command.TeleportCommands;
import com.isolatedhunter.survivalplus.core.Msg;
import com.isolatedhunter.survivalplus.core.Perms;
import com.isolatedhunter.survivalplus.feature.ChainBreak;
import com.isolatedhunter.survivalplus.feature.Sorting;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Server side of the client-mod connection. Everything here is skipped for players without the client mod. */
public final class Net {

    private Net() {}

    /** Payload types must be registered on both sides (called from the common entrypoint). */
    public static void registerTypes() {
        PayloadTypeRegistry.serverboundPlay().register(Payloads.Sort.TYPE, Payloads.Sort.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Payloads.ChainToggle.TYPE, Payloads.ChainToggle.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Payloads.MenuRequest.TYPE, Payloads.MenuRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Payloads.TrashCursor.TYPE, Payloads.TrashCursor.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Payloads.QuickStack.TYPE, Payloads.QuickStack.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Payloads.RerollTrades.TYPE, Payloads.RerollTrades.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.MenuData.TYPE, Payloads.MenuData.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.Graves.TYPE, Payloads.Graves.CODEC);
    }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Sort.TYPE,
                (payload, ctx) -> Sorting.sortFromClient(ctx.player(), payload.playerInventory()));

        ServerPlayNetworking.registerGlobalReceiver(Payloads.TrashCursor.TYPE,
                (payload, ctx) -> com.isolatedhunter.survivalplus.feature.Trash.handleCursor(ctx.player(), payload.restore()));

        ServerPlayNetworking.registerGlobalReceiver(Payloads.QuickStack.TYPE,
                (payload, ctx) -> com.isolatedhunter.survivalplus.feature.ExtraFeatures.quickStack(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.RerollTrades.TYPE,
                (payload, ctx) -> com.isolatedhunter.survivalplus.feature.ExtraFeatures.rerollTrades(ctx.player()));

        ServerPlayNetworking.registerGlobalReceiver(Payloads.ChainToggle.TYPE, (payload, ctx) -> {
            ChainBreak.setToggle(ctx.player().getUUID(), payload.enabled());
            ctx.player().sendOverlayMessage(Msg.get(payload.enabled() ? "chain-on" : "chain-off"));
        });

        ServerPlayNetworking.registerGlobalReceiver(Payloads.MenuRequest.TYPE, (payload, ctx) -> {
            ServerPlayer p = ctx.player();
            List<String> homes = Perms.everyone(p, "home") ? new ArrayList<>(TeleportCommands.homeNames(p.getUUID())) : List.of();
            List<String> warps = Perms.everyone(p, "warp") ? new ArrayList<>(TeleportCommands.warpNames()) : List.of();
            int max = Perms.op(p, "homes.unlimited") ? -1 : SurvivalPlus.config().integer("homes.max-homes");
            ServerPlayNetworking.send(p, new Payloads.MenuData(homes, warps, max));
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendGraves(handler.player));
    }

    public static void sendGraves(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, Payloads.Graves.TYPE) || SurvivalPlus.graves() == null) return;
        List<Payloads.GraveMarker> markers = SurvivalPlus.graves().of(player.getUUID()).stream()
                .map(g -> new Payloads.GraveMarker(g.dim(), new BlockPos(g.x(), g.y(), g.z()))).toList();
        ServerPlayNetworking.send(player, new Payloads.Graves(markers));
    }
}
