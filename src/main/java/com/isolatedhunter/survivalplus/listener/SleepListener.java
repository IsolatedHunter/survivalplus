package com.isolatedhunter.survivalplus.listener;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import io.papermc.paper.event.player.PlayerDeepSleepEvent;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.isolatedhunter.survivalplus.util.Messages.ph;

/** Skips the night as soon as one player has fallen asleep. */
public final class SleepListener implements Listener {

    private final SurvivalPlus plugin;
    /** world -> full time when we last skipped, so several sleepers don't double-skip */
    private final Map<UUID, Long> lastSkip = new HashMap<>();

    public SleepListener(SurvivalPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeepSleep(PlayerDeepSleepEvent event) {
        if (!plugin.getConfig().getBoolean("features.one-player-sleep", true)) {
            return;
        }
        World world = event.getPlayer().getWorld();
        Long last = lastSkip.get(world.getUID());
        if (last != null && world.getFullTime() - last < 100) {
            return;
        }

        world.setTime(0); // always moves forward to the next morning
        world.setStorm(false);
        world.setThundering(false);
        lastSkip.put(world.getUID(), world.getFullTime());

        world.getPlayers().forEach(p ->
                plugin.messages().send(p, "night-skipped", ph("player", event.getPlayer().getName())));
    }
}
