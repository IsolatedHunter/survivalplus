package com.isolatedhunter.survivalplus.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A saved position: dimension id, coordinates and facing. */
public record Loc(String dim, double x, double y, double z, float yaw, float pitch) {

    public static Loc of(ServerPlayer player) {
        return new Loc(player.level().dimension().identifier().toString(),
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
    }

    public static Loc of(Level level, BlockPos pos) {
        return new Loc(level.dimension().identifier().toString(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
    }

    public @Nullable ServerLevel level(MinecraftServer server) {
        Identifier id = Identifier.tryParse(dim);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    public BlockPos blockPos() {
        return BlockPos.containing(x, y, z);
    }

    public String shortDim() {
        return dim.startsWith("minecraft:") ? dim.substring(10) : dim;
    }
}
