package com.isolatedhunter.survivalplus.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read-only access to where a container screen is drawn and which slot the mouse is over. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos") int survivalplus$leftPos();
    @Accessor("topPos") int survivalplus$topPos();
    @Accessor("imageWidth") int survivalplus$imageWidth();
    @Accessor("imageHeight") int survivalplus$imageHeight();
    @Accessor("hoveredSlot") @Nullable Slot survivalplus$hoveredSlot();
    /** Set after clicking the trash slot so releasing the mouse there doesn't throw the item out. */
    @Accessor("skipNextRelease") void survivalplus$setSkipNextRelease(boolean skip);
}
