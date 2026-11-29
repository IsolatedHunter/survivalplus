package com.isolatedhunter.survivalplus.test;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import com.isolatedhunter.survivalplus.feature.Sorting;
import com.isolatedhunter.survivalplus.feature.WorldFeatures;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Run with ./gradlew runGameTest -PacceptEula */
@SuppressWarnings("removal") // the mock player helper is deprecated but still the simplest way to test
public final class SurvivalPlusGameTests {

    /** Like GameTestHelper.makeMockServerPlayerInLevel, but in survival (the helper's player is always creative). */
    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "test-survival"), false);
        ServerPlayer player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        // Players can't be hurt until their client says it has loaded; a real client sends this packet.
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        return player;
    }

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) h.fail(Component.literal(what));
    }

    @GameTest
    public void sortingMergesAndOrders(GameTestHelper h) {
        SimpleContainer c = new SimpleContainer(9);
        c.setItem(0, new ItemStack(Items.STONE, 10));
        c.setItem(3, new ItemStack(Items.APPLE, 5));
        c.setItem(5, new ItemStack(Items.STONE, 60));
        Sorting.sortContainer(c);
        check(h, c.getItem(0).is(Items.APPLE) && c.getItem(0).getCount() == 5, "apple first");
        check(h, c.getItem(1).is(Items.STONE) && c.getItem(1).getCount() == 64, "stone merged to 64");
        check(h, c.getItem(2).is(Items.STONE) && c.getItem(2).getCount() == 6, "stone remainder 6");
        check(h, c.getItem(3).isEmpty(), "rest empty");
        h.succeed();
    }

    @GameTest
    public void doubleClickEmptySlotSortsInventory(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        p.getInventory().setItem(20, new ItemStack(Items.STONE, 3));
        p.getInventory().setItem(30, new ItemStack(Items.APPLE, 1));
        // In the player's inventory screen, menu slots 9-35 are inventory slots 9-35.
        p.inventoryMenu.clicked(15, 0, ContainerInput.PICKUP_ALL, p);
        check(h, p.getInventory().getItem(9).is(Items.APPLE), "apple moved to first slot");
        check(h, p.getInventory().getItem(10).is(Items.STONE), "stone second");
        h.succeed();
    }

    @GameTest
    public void rightClickHarvestReplants(GameTestHelper h) {
        BlockPos rel = new BlockPos(1, 2, 1);
        h.setBlock(rel.below(), Blocks.FARMLAND);
        h.setBlock(rel, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        BlockPos abs = h.absolutePos(rel);
        UseBlockCallback.EVENT.invoker().interact(p, h.getLevel(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        check(h, h.getBlockState(rel).is(Blocks.WHEAT), "still wheat");
        check(h, ((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(rel)) == 0, "replanted at age 0");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void graveKeepsItemsAndSurvivesExplosion(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        Vec3 spot = h.absoluteVec(new Vec3(1.5, 2, 1.5));
        p.teleportTo(spot.x, spot.y, spot.z);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 7));
        p.kill(h.getLevel());
        BlockPos grave = BlockPos.containing(spot);
        check(h, p.isDeadOrDying(), "player died");
        check(h, p.getInventory().isEmpty(), "inventory moved out of the player");
        check(h, h.getLevel().getBlockState(grave).is(Blocks.CHEST),
                "grave chest placed at " + grave + " (player at " + p.blockPosition() + ", graves=" + SurvivalPlus.graves().of(p.getUUID()).size()
                        + ", block=" + h.getLevel().getBlockState(grave) + ")");
        check(h, SurvivalPlus.graves().at(h.getLevel(), grave) != null, "grave saved");
        check(h, SurvivalPlus.graves().at(h.getLevel(), grave).items().size() == 1, "one stack stored");
        h.getLevel().explode(null, spot.x + 1, spot.y, spot.z, 3f, Level.ExplosionInteraction.TNT);
        check(h, h.getLevel().getBlockState(grave).is(Blocks.CHEST), "grave survived explosion");
        h.succeed();
    }

    @GameTest
    public void pickedUpSpawnerKeepsMobForNonOps(GameTestHelper h) {
        BlockPos rel = new BlockPos(1, 2, 1);
        ServerLevel level = h.getLevel();
        // A spawner item as SurvivalPlus creates it when picked up.
        h.setBlock(rel, Blocks.SPAWNER);
        SpawnerBlockEntity source = (SpawnerBlockEntity) h.getBlockEntity(rel, SpawnerBlockEntity.class);
        source.setEntityId(EntityTypes.ZOMBIE, level.getRandom());
        ItemStack item = new ItemStack(Items.SPAWNER);
        item.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(source.getType(), source.saveCustomOnly(level.registryAccess())));
        CustomData.update(DataComponents.CUSTOM_DATA, item, t -> t.putBoolean(WorldFeatures.SPAWNER_TAG, true));

        BlockPos rel2 = new BlockPos(2, 2, 1);
        h.setBlock(rel2, Blocks.SPAWNER);
        ServerPlayer nonOp = h.makeMockServerPlayerInLevel();
        boolean applied = BlockItem.updateCustomBlockEntityTag(level, nonOp, h.absolutePos(rel2), item);
        check(h, applied, "spawner data applied for a non-op player");
        String id = ((SpawnerBlockEntity) h.getBlockEntity(rel2, SpawnerBlockEntity.class)).saveCustomOnly(level.registryAccess())
                .getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id", "");
        check(h, id.equals("minecraft:zombie"), "spawner kept zombie, got " + id);
        h.succeed();
    }

    @GameTest
    public void treeFellerChopsWholeTree(GameTestHelper h) {
        for (int y = 2; y <= 5; y++) h.setBlock(new BlockPos(2, y, 2), Blocks.OAK_LOG);
        h.setBlock(new BlockPos(3, 5, 2), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false));
        ServerPlayer p = survivalPlayer(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_AXE));
        p.setShiftKeyDown(true);
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(2, 2, 2)));
        for (int y = 2; y <= 5; y++) {
            check(h, h.getBlockState(new BlockPos(2, y, 2)).isAir(), "log at y=" + y + " chopped");
        }
        h.succeed();
    }

    @GameTest
    public void logCabinIsNotFelled(GameTestHelper h) {
        for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(2, y, 2), Blocks.OAK_LOG);
        ServerPlayer p = survivalPlayer(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_AXE));
        p.setShiftKeyDown(true);
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(2, 2, 2)));
        check(h, h.getBlockState(new BlockPos(2, 3, 2)).is(Blocks.OAK_LOG), "logs without leaves are left alone");
        h.succeed();
    }

    @GameTest
    public void homeCommandsWork(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        var commands = h.getLevel().getServer().getCommands();
        commands.performPrefixedCommand(p.createCommandSourceStack(), "sethome base");
        var homes = SurvivalPlus.data().homes.get().get(p.getUUID());
        check(h, homes != null && homes.containsKey("base"), "home saved");
        commands.performPrefixedCommand(p.createCommandSourceStack(), "delhome base");
        check(h, !SurvivalPlus.data().homes.get().get(p.getUUID()).containsKey("base"), "home deleted");
        h.succeed();
    }

    @GameTest
    public void trashSlotDeletesAndRestores(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        p.containerMenu.setCarried(new ItemStack(Items.DIRT, 12));
        com.isolatedhunter.survivalplus.feature.Trash.handleCursor(p, false);
        check(h, p.containerMenu.getCarried().isEmpty(), "cursor item deleted");
        com.isolatedhunter.survivalplus.feature.Trash.handleCursor(p, true);
        check(h, p.containerMenu.getCarried().is(Items.DIRT) && p.containerMenu.getCarried().getCount() == 12, "item restored");
        com.isolatedhunter.survivalplus.feature.Trash.handleCursor(p, true);
        check(h, p.containerMenu.getCarried().getCount() == 12, "restore does nothing while holding an item");
        h.succeed();
    }
}
