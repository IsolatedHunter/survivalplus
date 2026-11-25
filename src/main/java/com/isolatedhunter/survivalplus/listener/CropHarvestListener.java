package com.isolatedhunter.survivalplus.listener;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.Map;

/** Right-click a fully grown crop to harvest it and replant automatically. Sneak to disable. */
public final class CropHarvestListener implements Listener {

    /** crop block -> item used to replant it (one is taken from the drops) */
    private static final Map<Material, Material> CROPS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.BEETROOTS, Material.BEETROOT_SEEDS,
            Material.NETHER_WART, Material.NETHER_WART);

    private final SurvivalPlus plugin;

    public CropHarvestListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (!plugin.getConfig().getBoolean("features.crop-harvest", true)
                || event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        if (block == null || player.isSneaking() || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        Material seed = CROPS.get(block.getType());
        if (seed == null || !(block.getBlockData() instanceof Ageable crop) || crop.getAge() < crop.getMaximumAge()) {
            return;
        }

        // Let protection/claim plugins veto the harvest as if the crop were broken.
        BlockBreakEvent breakEvent = new BlockBreakEvent(block, player);
        if (!breakEvent.callEvent()) {
            return;
        }
        event.setCancelled(true);

        ItemStack tool = player.getInventory().getItemInMainHand();
        Collection<ItemStack> drops = block.getDrops(tool, player);
        boolean seedTaken = false;
        for (ItemStack drop : drops) {
            if (!seedTaken && drop.getType() == seed) {
                drop.setAmount(drop.getAmount() - 1);
                seedTaken = true;
            }
            if (drop.getAmount() > 0) {
                block.getWorld().dropItemNaturally(block.getLocation().toCenterLocation(), drop);
            }
        }

        crop.setAge(0);
        block.setBlockData(crop);
        player.swingMainHand();
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_CROP_BREAK, 1f, 1f);
    }
}
