package com.isolatedhunter.survivalplus;

import com.isolatedhunter.survivalplus.command.AdminCommand;
import com.isolatedhunter.survivalplus.command.DelHomeCommand;
import com.isolatedhunter.survivalplus.command.HomeCommand;
import com.isolatedhunter.survivalplus.command.HomesCommand;
import com.isolatedhunter.survivalplus.command.SetHomeCommand;
import com.isolatedhunter.survivalplus.command.SetSpawnCommand;
import com.isolatedhunter.survivalplus.command.SpawnCommand;
import com.isolatedhunter.survivalplus.command.TpaCommand;
import com.isolatedhunter.survivalplus.command.TpaResponseCommand;
import com.isolatedhunter.survivalplus.home.HomeManager;
import com.isolatedhunter.survivalplus.listener.CropHarvestListener;
import com.isolatedhunter.survivalplus.listener.DeathListener;
import com.isolatedhunter.survivalplus.listener.SleepListener;
import com.isolatedhunter.survivalplus.teleport.TeleportService;
import com.isolatedhunter.survivalplus.teleport.TpaManager;
import com.isolatedhunter.survivalplus.util.Messages;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class SurvivalPlus extends JavaPlugin {

    private Messages messages;
    private HomeManager homes;
    private TeleportService teleports;
    private TpaManager tpa;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        messages = new Messages(this);
        homes = new HomeManager(this);
        teleports = new TeleportService(this);
        tpa = new TpaManager(this);

        for (Listener listener : List.of(
                teleports, tpa,
                new CropHarvestListener(this),
                new SleepListener(this),
                new DeathListener(this))) {
            getServer().getPluginManager().registerEvents(listener, this);
        }

        registerCommand("sethome", "Set a home at your location", new SetHomeCommand(this));
        registerCommand("home", "Teleport to one of your homes", List.of("h"), new HomeCommand(this));
        registerCommand("delhome", "Delete one of your homes", new DelHomeCommand(this));
        registerCommand("homes", "List your homes", new HomesCommand(this));
        registerCommand("spawn", "Teleport to spawn", new SpawnCommand(this));
        registerCommand("setspawn", "Set the server spawn to your location", new SetSpawnCommand(this));
        registerCommand("tpa", "Ask to teleport to a player", new TpaCommand(this, false));
        registerCommand("tpahere", "Ask a player to teleport to you", new TpaCommand(this, true));
        registerCommand("tpaccept", "Accept a teleport request", List.of("tpyes"), new TpaResponseCommand(this, true));
        registerCommand("tpdeny", "Deny a teleport request", List.of("tpno"), new TpaResponseCommand(this, false));
        registerCommand("survivalplus", "SurvivalPlus admin commands", List.of("sp"), new AdminCommand(this));

        getLogger().info("SurvivalPlus enabled.");
    }

    @Override
    public void onDisable() {
        if (teleports != null) {
            teleports.cancelAll();
        }
    }

    /** Reloads config.yml and homes.yml from disk. */
    public void reload() {
        reloadConfig();
        homes.load();
    }

    public Messages messages() { return messages; }
    public HomeManager homes() { return homes; }
    public TeleportService teleports() { return teleports; }
    public TpaManager tpa() { return tpa; }
}
