package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.core.Msg;
import com.isolatedhunter.survivalplus.core.Perms;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** A bin that deletes whatever is left in it when closed. Open with /trash or by right-clicking a trash sign. */
public final class Trash {

    private Trash() {}

    /** A normal 6-row chest screen (works on vanilla clients) whose contents are deleted on close. */
    private static final class TrashMenu extends ChestMenu {
        private final SimpleContainer bin;

        TrashMenu(int id, Inventory inventory, SimpleContainer bin) {
            super(MenuType.GENERIC_9x6, id, inventory, bin, 6);
            this.bin = bin;
        }

        @Override
        public void removed(Player player) {
            int count = 0;
            for (int i = 0; i < bin.getContainerSize(); i++) count += bin.getItem(i).getCount();
            bin.clearContent();
            super.removed(player);
            if (count > 0 && player instanceof ServerPlayer sp) Msg.send(sp, "trash-emptied", "count", count);
        }
    }

    public static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new TrashMenu(id, inventory, new SimpleContainer(54)),
                Msg.get("trash-title")));
    }

    private static String key(Level level, BlockPos pos) {
        return level.dimension().identifier() + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    /** /trash sign: turns the sign the player is looking at into a trash sign. */
    public static boolean makeSign(ServerPlayer player) {
        HitResult hit = player.pick(5.0, 0f, false);
        if (!(hit instanceof BlockHitResult bhr) || hit.getType() != HitResult.Type.BLOCK
                || !(player.level().getBlockEntity(bhr.getBlockPos()) instanceof SignBlockEntity sign)) {
            Msg.send(player, "trash-sign-look");
            return false;
        }
        Component l1 = Msg.get("trash-sign-line1"), l2 = Msg.get("trash-sign-line2");
        for (SignTextSlot side : SignTextSlot.values()) {
            sign.updateText(t -> t.asMutable().setLine(0, l1).setLine(1, l2)
                    .setLine(2, Component.empty()).setLine(3, Component.empty()).asImmutable(), side);
        }
        sign.setWaxed(true); // stops anyone editing it
        sign.setChanged();
        BlockState state = player.level().getBlockState(bhr.getBlockPos());
        player.level().sendBlockUpdated(bhr.getBlockPos(), state, state, 3);
        SurvivalPlus.data().trashSigns.get().add(key(player.level(), bhr.getBlockPos()));
        SurvivalPlus.data().trashSigns.save();
        Msg.send(player, "trash-sign-created");
        return true;
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel)
                    || !SurvivalPlus.data().trashSigns.get().contains(key(level, hit.getBlockPos()))) {
                return InteractionResult.PASS;
            }
            if (SurvivalPlus.config().feature("trash") && Perms.everyone(sp, "trash")) open(sp);
            return InteractionResult.SUCCESS;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (level instanceof ServerLevel && SurvivalPlus.data().trashSigns.get().remove(key(level, pos))) {
                SurvivalPlus.data().trashSigns.save();
            }
        });
    }
}
