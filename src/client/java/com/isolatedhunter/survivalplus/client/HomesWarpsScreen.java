package com.isolatedhunter.survivalplus.client;

import com.isolatedhunter.survivalplus.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Click a home or warp to teleport there; set a new home or delete one. Uses the normal commands underneath. */
final class HomesWarpsScreen extends Screen {

    private static final int ROW = 22;
    private static final int PER_PAGE = 7;

    private @Nullable Payloads.MenuData data;
    private int page;
    private @Nullable EditBox nameBox;

    HomesWarpsScreen() {
        super(Component.translatable("survivalplus.client.menu_title"));
        ClientPlayNetworking.send(Payloads.MenuRequest.INSTANCE);
    }

    void setData(Payloads.MenuData data) {
        this.data = data;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = 40;
        if (data != null) {
            List<String> homes = data.homes(), warps = data.warps();
            int rows = Math.max(homes.size(), warps.size());
            int pages = Math.max(1, (rows + PER_PAGE - 1) / PER_PAGE);
            page = Math.min(page, pages - 1);
            for (int i = 0; i < PER_PAGE; i++) {
                int index = page * PER_PAGE + i;
                int y = top + 14 + i * ROW;
                if (index < homes.size()) {
                    String home = homes.get(index);
                    addRenderableWidget(Button.builder(Component.literal(home), b -> run("home " + home))
                            .bounds(cx - 160, y, 128, 20).build());
                    addRenderableWidget(Button.builder(Component.literal("✕"), b -> {
                                run("delhome " + home);
                                ClientPlayNetworking.send(Payloads.MenuRequest.INSTANCE);
                            })
                            .bounds(cx - 30, y, 20, 20)
                            .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                                    Component.translatable("survivalplus.client.delete_home", home)))
                            .build());
                }
                if (index < warps.size()) {
                    String warp = warps.get(index);
                    addRenderableWidget(Button.builder(Component.literal(warp), b -> run("warp " + warp))
                            .bounds(cx + 10, y, 150, 20).build());
                }
            }
            int bottom = top + 14 + PER_PAGE * ROW + 6;
            if (pages > 1) {
                addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); })
                        .bounds(cx - 160, bottom, 20, 20).build()).active = page > 0;
                addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); })
                        .bounds(cx + 140, bottom, 20, 20).build()).active = page < pages - 1;
            }
            String previous = nameBox == null ? "" : nameBox.getValue();
            nameBox = new EditBox(font, cx - 110, bottom, 120, 20, Component.translatable("survivalplus.client.home_name"));
            nameBox.setMaxLength(16);
            nameBox.setHint(Component.translatable("survivalplus.client.home_name"));
            nameBox.setValue(previous);
            addRenderableWidget(nameBox);
            addRenderableWidget(Button.builder(Component.translatable("survivalplus.client.set_home"), b -> {
                String name = nameBox.getValue().trim().toLowerCase();
                run(name.isEmpty() ? "sethome" : "sethome " + name);
                nameBox.setValue("");
                ClientPlayNetworking.send(Payloads.MenuRequest.INSTANCE);
            }).bounds(cx + 14, bottom, 96, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(cx - 50, height - 28, 100, 20).build());
    }

    private void run(String command) {
        if (minecraft != null && minecraft.getConnection() != null) {
            minecraft.getConnection().sendCommand(command);
            if (command.startsWith("home ") || command.startsWith("warp ")) onClose();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
        super.extractRenderState(graphics, mouseX, mouseY, partial);
        int cx = width / 2;
        graphics.centeredText(font, title.getString(), cx, 16, 0xFFFFFFFF);
        if (data == null) {
            graphics.centeredText(font, Component.translatable("survivalplus.client.loading").getString(), cx, 60, 0xFFAAAAAA);
            return;
        }
        String max = data.maxHomes() < 0 ? "∞" : String.valueOf(data.maxHomes());
        graphics.text(font, Component.translatable("survivalplus.client.homes", data.homes().size(), max), cx - 160, 40, 0xFFFFFF55);
        graphics.text(font, Component.translatable("survivalplus.client.warps"), cx + 10, 40, 0xFF55FFFF);
        if (data.homes().isEmpty()) graphics.text(font, Component.translatable("survivalplus.client.no_homes"), cx - 160, 58, 0xFFAAAAAA);
        if (data.warps().isEmpty()) graphics.text(font, Component.translatable("survivalplus.client.no_warps"), cx + 10, 58, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
