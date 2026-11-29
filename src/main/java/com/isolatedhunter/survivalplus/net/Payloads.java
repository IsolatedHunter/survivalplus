package com.isolatedhunter.survivalplus.net;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Messages between the server mod and the optional client mod. Vanilla clients never receive these. */
public final class Payloads {

    private Payloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> makeType(String name) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(SurvivalPlus.MOD_ID, name));
    }

    // ---- client -> server ----

    /** Sort the player inventory (true) or the open chest/barrel/shulker box (false). */
    public record Sort(boolean playerInventory) implements CustomPacketPayload {
        public static final Type<Sort> TYPE = makeType("sort");
        public static final StreamCodec<RegistryFriendlyByteBuf, Sort> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, Sort::playerInventory, Sort::new);
        @Override public Type<Sort> type() { return TYPE; }
    }

    /** Tree feller / vein miner on (no sneaking needed) or off. */
    public record ChainToggle(boolean enabled) implements CustomPacketPayload {
        public static final Type<ChainToggle> TYPE = makeType("chain_toggle");
        public static final StreamCodec<RegistryFriendlyByteBuf, ChainToggle> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, ChainToggle::enabled, ChainToggle::new);
        @Override public Type<ChainToggle> type() { return TYPE; }
    }

    /** Trash slot: delete the item on the cursor, or (restore = true) get the last deleted item back. */
    public record TrashCursor(boolean restore) implements CustomPacketPayload {
        public static final Type<TrashCursor> TYPE = makeType("trash_cursor");
        public static final StreamCodec<RegistryFriendlyByteBuf, TrashCursor> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, TrashCursor::restore, TrashCursor::new);
        @Override public Type<TrashCursor> type() { return TYPE; }
    }

    /** Put matching items into nearby chests. */
    public record QuickStack() implements CustomPacketPayload {
        public static final QuickStack INSTANCE = new QuickStack();
        public static final Type<QuickStack> TYPE = makeType("quick_stack");
        public static final StreamCodec<RegistryFriendlyByteBuf, QuickStack> CODEC = StreamCodec.unit(INSTANCE);
        @Override public Type<QuickStack> type() { return TYPE; }
    }

    /** Re-roll the trades of the villager you're trading with. */
    public record RerollTrades() implements CustomPacketPayload {
        public static final RerollTrades INSTANCE = new RerollTrades();
        public static final Type<RerollTrades> TYPE = makeType("reroll_trades");
        public static final StreamCodec<RegistryFriendlyByteBuf, RerollTrades> CODEC = StreamCodec.unit(INSTANCE);
        @Override public Type<RerollTrades> type() { return TYPE; }
    }

    /** Ask for the homes & warps list for the menu. */
    public record MenuRequest() implements CustomPacketPayload {
        public static final MenuRequest INSTANCE = new MenuRequest();
        public static final Type<MenuRequest> TYPE = makeType("menu_request");
        public static final StreamCodec<RegistryFriendlyByteBuf, MenuRequest> CODEC = StreamCodec.unit(INSTANCE);
        @Override public Type<MenuRequest> type() { return TYPE; }
    }

    // ---- server -> client ----

    public record MenuData(List<String> homes, List<String> warps, int maxHomes) implements CustomPacketPayload {
        public static final Type<MenuData> TYPE = makeType("menu_data");
        public static final StreamCodec<RegistryFriendlyByteBuf, MenuData> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), MenuData::homes,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), MenuData::warps,
                ByteBufCodecs.VAR_INT, MenuData::maxHomes,
                MenuData::new);
        @Override public Type<MenuData> type() { return TYPE; }
    }

    public record GraveMarker(String dimension, BlockPos pos) {
        public static final StreamCodec<ByteBuf, GraveMarker> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, GraveMarker::dimension, BlockPos.STREAM_CODEC, GraveMarker::pos, GraveMarker::new);
    }

    /** All of this player's graves, for the waypoint. Sent on join and whenever it changes. */
    public record Graves(List<GraveMarker> graves) implements CustomPacketPayload {
        public static final Type<Graves> TYPE = makeType("graves");
        public static final StreamCodec<RegistryFriendlyByteBuf, Graves> CODEC = StreamCodec.composite(
                GraveMarker.CODEC.apply(ByteBufCodecs.list()), Graves::graves, Graves::new);
        @Override public Type<Graves> type() { return TYPE; }
    }
}
