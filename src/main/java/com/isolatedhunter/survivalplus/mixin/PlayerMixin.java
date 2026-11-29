package com.isolatedhunter.survivalplus.mixin;

import com.isolatedhunter.survivalplus.feature.DeathFeatures;
import com.isolatedhunter.survivalplus.grave.Graves;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin {

    /** Graves: take the items just before vanilla would drop them on death. */
    @Inject(method = "dropEquipment", at = @At("HEAD"))
    private void survivalplus$graves(ServerLevel level, CallbackInfo ci) {
        if (!level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
            Graves.handleDrop((Player) (Object) this);
        }
    }

    /** Keep XP on death: don't also drop XP orbs (the levels are copied to the respawned player). */
    @Inject(method = "getBaseExperienceReward", at = @At("HEAD"), cancellable = true)
    private void survivalplus$keepXp(ServerLevel level, CallbackInfoReturnable<Integer> cir) {
        if (DeathFeatures.keepXp()) cir.setReturnValue(0);
    }
}
