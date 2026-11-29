package com.isolatedhunter.survivalplus.mixin;

import com.isolatedhunter.survivalplus.feature.ExtraFeatures;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets villagers (not wandering traders) be put on a lead. Boats can already be leashed in vanilla 26.3. */
@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {

    @Inject(method = "canBeLeashed", at = @At("HEAD"), cancellable = true)
    private void survivalplus$leashVillagers(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Villager && ExtraFeatures.villagersLeashable()) cir.setReturnValue(true);
    }
}
