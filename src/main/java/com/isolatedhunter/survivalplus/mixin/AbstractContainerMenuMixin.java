package com.isolatedhunter.survivalplus.mixin;

import com.isolatedhunter.survivalplus.feature.Sorting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sorting for players without the client mod: double-click / shift+right-click an empty slot. */
@Mixin(AbstractContainerMenu.class)
abstract class AbstractContainerMenuMixin {

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void survivalplus$sortShortcut(int slotIndex, int button, ContainerInput input, Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer sp
                && Sorting.handleClick((AbstractContainerMenu) (Object) this, slotIndex, button, input, sp)) {
            ci.cancel();
        }
    }
}
