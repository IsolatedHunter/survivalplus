package com.isolatedhunter.survivalplus.feature;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Mobs and players killed by a player have a chance to drop their head. */
public final class MobHeadListener implements Listener {

    // Wither skeletons already drop skulls in vanilla, so they're not listed.
    private static final Map<EntityType, Material> HEADS = Map.of(
            EntityType.ZOMBIE, Material.ZOMBIE_HEAD,
            EntityType.SKELETON, Material.SKELETON_SKULL,
            EntityType.CREEPER, Material.CREEPER_HEAD,
            EntityType.PIGLIN, Material.PIGLIN_HEAD,
            EntityType.ENDER_DRAGON, Material.DRAGON_HEAD);

    private final SurvivalPlus plugin;

    public MobHeadListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();
        if (killer == null || !plugin.getConfig().getBoolean("features.mob-heads", true)) {
            return;
        }

        ItemStack head;
        double chance;
        if (entity instanceof Player victim) {
            if (victim.equals(killer)) return;
            chance = plugin.getConfig().getDouble("mob-heads.player-chance", 0.25);
            head = ItemStack.of(Material.PLAYER_HEAD);
            head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(victim));
        } else {
            Material type = HEADS.get(entity.getType());
            if (type == null) return;
            int looting = killer.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.LOOTING);
            chance = plugin.getConfig().getDouble("mob-heads.mob-chance", 0.025)
                    + looting * plugin.getConfig().getDouble("mob-heads.looting-bonus", 0.01);
            head = ItemStack.of(type);
        }

        if (ThreadLocalRandom.current().nextDouble() < chance) {
            event.getDrops().add(head);
        }
    }
}
