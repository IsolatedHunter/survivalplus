package com.isolatedhunter.survivalplus.client;

import com.isolatedhunter.survivalplus.net.Payloads;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

/** On-screen marker showing the direction and distance to your nearest grave. */
final class GraveWaypoint {

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private static List<Payloads.GraveMarker> graves = List.of();
    private static boolean visible = true;

    private GraveWaypoint() {}

    static void set(List<Payloads.GraveMarker> list) {
        graves = List.copyOf(list);
    }

    static void clear() {
        graves = List.of();
    }

    static void toggle(Minecraft client) {
        visible = !visible;
        if (client.player != null) {
            client.player.sendOverlayMessage(Component.translatable(
                    visible ? "survivalplus.client.waypoint_on" : "survivalplus.client.waypoint_off"));
        }
    }

    static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!visible || graves.isEmpty() || player == null) return;

        String dim = player.level().dimension().identifier().toString();
        Payloads.GraveMarker nearest = null;
        double best = Double.MAX_VALUE;
        for (Payloads.GraveMarker g : graves) {
            if (!g.dimension().equals(dim)) continue;
            double d = player.distanceToSqr(g.pos().getX() + 0.5, g.pos().getY() + 0.5, g.pos().getZ() + 0.5);
            if (d < best) {
                best = d;
                nearest = g;
            }
        }

        Component text;
        if (nearest == null) {
            text = Component.translatable("survivalplus.client.grave_other_dimension", graves.getFirst().dimension());
        } else {
            double dx = nearest.pos().getX() + 0.5 - player.getX();
            double dz = nearest.pos().getZ() + 0.5 - player.getZ();
            float target = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
            float relative = Mth.wrapDegrees(target - player.getYRot());
            String arrow = ARROWS[Math.floorMod(Math.round(relative / 45f), 8)];
            int distance = (int) Math.sqrt(best);
            text = Component.translatable("survivalplus.client.grave_waypoint", arrow, distance,
                    nearest.pos().getX(), nearest.pos().getY(), nearest.pos().getZ());
        }
        int width = mc.font.width(text);
        int x = (graphics.guiWidth() - width) / 2;
        int y = 4;
        graphics.fill(x - 3, y - 2, x + width + 3, y + 10, 0x80000000);
        graphics.text(mc.font, text, x, y, 0xFFFF5555, true);
    }
}
