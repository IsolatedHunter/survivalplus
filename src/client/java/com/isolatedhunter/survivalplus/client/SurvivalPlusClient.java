package com.isolatedhunter.survivalplus.client;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.net.Payloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Optional client side. Every key can be changed in Options > Controls > Key Binds > SurvivalPlus.
 * Does nothing on servers without SurvivalPlus (keys just show a short message).
 */
public final class SurvivalPlusClient implements ClientModInitializer {

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(SurvivalPlus.MOD_ID, "main"));

    /** Sort the inventory/chest under the mouse. Only active inside inventory screens, so middle-click still picks blocks in the world. */
    public static final KeyMapping SORT = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.survivalplus.sort", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_MIDDLE, CATEGORY),
            KeyMappingContext.IN_SCREEN);
    public static final KeyMapping MENU = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.survivalplus.menu", InputConstants.KEY_H, CATEGORY),
            KeyMappingContext.IN_GAME);
    public static final KeyMapping WAYPOINT = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.survivalplus.grave_waypoint", InputConstants.KEY_G, CATEGORY),
            KeyMappingContext.IN_GAME);
    public static final KeyMapping CHAIN = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.survivalplus.chain_toggle", InputConstants.KEY_V, CATEGORY),
            KeyMappingContext.IN_GAME);

    /** null until the player first presses the chain-break key (then the server's sneak rule is replaced). */
    private static @Nullable Boolean chainEnabled;

    @Override
    public void onInitializeClient() {
        ClientNet.register();
        SortControls.register();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(SurvivalPlus.MOD_ID, "grave_waypoint"), GraveWaypoint::extract);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (MENU.consumeClick()) {
                if (requireServer(client)) client.gui.setScreen(new HomesWarpsScreen());
            }
            while (WAYPOINT.consumeClick()) {
                GraveWaypoint.toggle(client);
            }
            while (CHAIN.consumeClick()) {
                if (!requireServer(client)) continue;
                chainEnabled = chainEnabled == null || !chainEnabled;
                ClientPlayNetworking.send(new Payloads.ChainToggle(chainEnabled));
            }
        });

        // The server forgets the toggle when you leave, so send it again after joining.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (chainEnabled != null && ClientPlayNetworking.canSend(Payloads.ChainToggle.TYPE)) {
                ClientPlayNetworking.send(new Payloads.ChainToggle(chainEnabled));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GraveWaypoint.clear());
    }

    /** True if the server has SurvivalPlus; otherwise shows a short message. */
    static boolean requireServer(Minecraft client) {
        if (ClientPlayNetworking.canSend(Payloads.MenuRequest.TYPE)) return true;
        if (client.player != null) {
            client.player.sendOverlayMessage(Component.translatable("survivalplus.client.no_server"));
        }
        return false;
    }
}
