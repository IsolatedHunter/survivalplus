package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/** Bonemeal also grows sugar cane, cactus and nether wart. */
public final class BonemealListener implements Listener {

    private static final int MAX_COLUMN_HEIGHT = 3; // same as natural growth

    private final SurvivalPlus plugin;

    public BonemealListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (!plugin.getConfig().getBoolean("features.bonemeal-more-plants", true)
                || event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() == null
                || event.getClickedBlock() == null) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItem(event.getHand());
        if (held.getType() != Material.BONE_MEAL) {
            return;
        }
        Block block = event.getClickedBlock();
        boolean grew = switch (block.getType()) {
            case SUGAR_CANE, CACTUS -> growColumn(block);
            case NETHER_WART -> growAgeable(block);
            default -> false;
        };
        if (!grew) {
            return;
        }
        event.setCancelled(true);
        if (player.getGameMode() != GameMode.CREATIVE) {
            held.setAmount(held.getAmount() - 1);
        }
        player.swingHand(event.getHand());
        block.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, block.getLocation().toCenterLocation(), 12, 0.4, 0.4, 0.4);
        block.getWorld().playSound(block.getLocation(), Sound.ITEM_BONE_MEAL_USE, 1f, 1f);
    }

    /** Adds one block on top of a sugar cane or cactus column that is shorter than 3. */
    private static boolean growColumn(Block clicked) {
        Material type = clicked.getType();
        Block bottom = clicked;
        while (bottom.getRelative(BlockFace.DOWN).getType() == type) bottom = bottom.getRelative(BlockFace.DOWN);
        Block top = clicked;
        while (top.getRelative(BlockFace.UP).getType() == type) top = top.getRelative(BlockFace.UP);
        int height = top.getY() - bottom.getY() + 1;
        Block above = top.getRelative(BlockFace.UP);
        if (height >= MAX_COLUMN_HEIGHT || !above.getType().isAir()) {
            return false;
        }
        above.setType(type);
        return true;
    }

    private static boolean growAgeable(Block block) {
        if (!(block.getBlockData() instanceof Ageable crop) || crop.getAge() >= crop.getMaximumAge()) {
            return false;
        }
        crop.setAge(crop.getAge() + 1);
        block.setBlockData(crop);
        return true;
    }
}
