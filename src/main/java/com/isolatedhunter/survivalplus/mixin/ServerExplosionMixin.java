package com.isolatedhunter.survivalplus.mixin;

import com.isolatedhunter.survivalplus.grave.Graves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Explosions can't destroy graves. */
@Mixin(ServerExplosion.class)
abstract class ServerExplosionMixin {

    @Shadow @Final private ServerLevel level;

    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"), cancellable = true)
    private void survivalplus$protectGraves(CallbackInfoReturnable<List<BlockPos>> cir) {
        List<BlockPos> positions = cir.getReturnValue();
        if (positions.stream().anyMatch(p -> Graves.isGrave(level, p))) {
            List<BlockPos> kept = new ArrayList<>(positions);
            kept.removeIf(p -> Graves.isGrave(level, p));
            cir.setReturnValue(kept);
        }
    }
}
