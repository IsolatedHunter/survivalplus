package com.isolatedhunter.survivalplus.mixin;

import com.isolatedhunter.survivalplus.feature.WorldFeatures;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Vanilla only lets operators place spawners with their mob kept; allow it for spawners picked up by SurvivalPlus. */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {

    @WrapOperation(method = "updateCustomBlockEntityTag",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntityType;onlyOpCanSetNbt()Z"))
    private static boolean survivalplus$allowPickedUpSpawners(BlockEntityType<?> type, Operation<Boolean> original,
                                                              @Local(argsOnly = true) ItemStack stack) {
        return !WorldFeatures.isPickedUpSpawner(stack) && original.call(type);
    }
}
