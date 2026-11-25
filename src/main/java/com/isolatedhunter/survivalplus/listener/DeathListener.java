package com.isolatedhunter.survivalplus.listener;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** Keep XP on death, and tell players where they died. */
public final class DeathListener implements Listener {

    private final SurvivalPlus plugin;

    public DeathListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        if (plugin.getConfig().getBoolean("features.keep-xp-on-death", true)) {
            event.setKeepLevel(true);
            event.setDroppedExp(0);
        }

        if (plugin.getConfig().getBoolean("features.death-location-message", true)) {
            Location loc = player.getLocation();
            plugin.messages().send(player, "death-location",
                    ph("x", loc.getBlockX()), ph("y", loc.getBlockY()), ph("z", loc.getBlockZ()),
                    ph("world", loc.getWorld().getName()));
        }
    }
}
