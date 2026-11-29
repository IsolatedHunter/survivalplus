package com.isolatedhunter.survivalplus.client;

import com.isolatedhunter.survivalplus.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

final class ClientNet {

    private ClientNet() {}

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Graves.TYPE,
                (payload, ctx) -> GraveWaypoint.set(payload.graves()));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.MenuData.TYPE, (payload, ctx) -> {
            if (ctx.client().gui.screen() instanceof HomesWarpsScreen screen) screen.setData(payload);
        });
    }
}
