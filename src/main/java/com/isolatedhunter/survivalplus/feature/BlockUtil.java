package com.isolatedhunter.survivalplus.feature;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

/** Helpers that work for any crop, whatever its age property is called internally. */
final class BlockUtil {

    private BlockUtil() {}

    static @Nullable IntegerProperty age(BlockState state) {
        for (Property<?> p : state.getProperties()) {
            if (p instanceof IntegerProperty ip && p.getName().equals("age")) return ip;
        }
        return null;
    }

    static int maxAge(IntegerProperty p) {
        return p.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    static int minAge(IntegerProperty p) {
        return p.getPossibleValues().stream().mapToInt(Integer::intValue).min().orElse(0);
    }
}
