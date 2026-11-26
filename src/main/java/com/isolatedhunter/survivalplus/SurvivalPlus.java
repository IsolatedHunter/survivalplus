package com.isolatedhunter.survivalplus;

import com.isolatedhunter.survivalplus.command.AdminCommand;
import com.isolatedhunter.survivalplus.command.BackCommand;
import com.isolatedhunter.survivalplus.command.DelHomeCommand;
import com.isolatedhunter.survivalplus.command.HomeCommand;
import com.isolatedhunter.survivalplus.command.HomesCommand;
import com.isolatedhunter.survivalplus.command.PlaytimeCommand;
import com.isolatedhunter.survivalplus.command.SetHomeCommand;
import com.isolatedhunter.survivalplus.command.SetSpawnCommand;
import com.isolatedhunter.survivalplus.command.SortCommand;
import com.isolatedhunter.survivalplus.command.SpawnCommand;
import com.isolatedhunter.survivalplus.command.TpaCommand;
import com.isolatedhunter.survivalplus.command.TpaResponseCommand;
import com.isolatedhunter.survivalplus.command.TrashCommand;
import com.isolatedhunter.survivalplus.feature.BonemealListener;
import com.isolatedhunter.survivalplus.feature.ChainBreakListener;
import com.isolatedhunter.survivalplus.feature.CropHarvestListener;
import com.isolatedhunter.survivalplus.feature.DeathCompassListener;
import com.isolatedhunter.survivalplus.feature.DeathListener;
import com.isolatedhunter.survivalplus.feature.LeafDecayListener;
import com.isolatedhunter.survivalplus.feature.MobHeadListener;
import com.isolatedhunter.survivalplus.feature.SaplingReplantListener;
import com.isolatedhunter.survivalplus.feature.SleepListener;
import com.isolatedhunter.survivalplus.feature.SortListener;
import com.isolatedhunter.survivalplus.feature.SpawnerListener;
import com.isolatedhunter.survivalplus.feature.TrashCan;
import com.isolatedhunter.survivalplus.grave.GraveListener;
import com.isolatedhunter.survivalplus.grave.GraveManager;
import com.isolatedhunter.survivalplus.home.HomeManager;
import com.isolatedhunter.survivalplus.teleport.BackManager;
import com.isolatedhunter.survivalplus.teleport.TeleportService;
import com.isolatedhunter.survivalplus.teleport.TpaManager;
import com.isolatedhunter.survivalplus.util.Messages;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class SurvivalPlus extends JavaPlugin {

    private Messages messages;
    private HomeManager homes;
    private GraveManager graves;
    private TeleportService teleports;
    private TpaManager tpa;
    private BackManager back;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        // Add settings introduced in newer versions to an existing config.yml (keeps your values).
        getConfig().options().copyDefaults(true);
        saveConfig();

        messages = new Messages(this);
        homes = new HomeManager(this);
        graves = new GraveManager(this);
        teleports = new TeleportService(this);
        tpa = new TpaManager(this);
        back = new BackManager(this);
        DeathCompassListener deathCompass = new DeathCompassListener(this);
        TrashCan trash = new TrashCan(this);

        // Features can be switched off in config.yml under "features".
        for (Listener listener : List.of(
                teleports, tpa, back,
                new CropHarvestListener(this),
                new SleepListener(this),
                new DeathListener(this),
                deathCompass,
                new GraveListener(this, graves, deathCompass),
                new ChainBreakListener(this),
                new LeafDecayListener(this),
                new BonemealListener(this),
                new SaplingReplantListener(this),
                new SortListener(this),
                new MobHeadListener(this),
                new SpawnerListener(this),
                trash)) {
            getServer().getPluginManager().registerEvents(listener, this);
        }

        registerCommand("sethome", "Set a home at your location", new SetHomeCommand(this));
        registerCommand("home", "Teleport to one of your homes", List.of("h"), new HomeCommand(this));
        registerCommand("delhome", "Delete one of your homes", new DelHomeCommand(this));
        registerCommand("homes", "List your homes", new HomesCommand(this));
        registerCommand("spawn", "Teleport to spawn", new SpawnCommand(this));
        registerCommand("setspawn", "Set the server spawn to your location", new SetSpawnCommand(this));
        registerCommand("back", "Return to your previous location", new BackCommand(this));
        registerCommand("tpa", "Ask to teleport to a player", new TpaCommand(this, false));
        registerCommand("tpahere", "Ask a player to teleport to you", new TpaCommand(this, true));
        registerCommand("tpaccept", "Accept a teleport request", List.of("tpyes"), new TpaResponseCommand(this, true));
        registerCommand("tpdeny", "Deny a teleport request", List.of("tpno"), new TpaResponseCommand(this, false));
        registerCommand("trash", "Open a trash can to destroy items", List.of("bin", "disposal"), new TrashCommand(this, trash));
        registerCommand("sort", "Sort your inventory", new SortCommand(this));
        registerCommand("playtime", "Show how long a player has played", List.of("pt"), new PlaytimeCommand(this, false));
        registerCommand("seen", "Show when a player was last online", new PlaytimeCommand(this, true));
        registerCommand("survivalplus", "SurvivalPlus admin commands", List.of("sp"), new AdminCommand(this));

        getLogger().info("SurvivalPlus enabled.");
    }

    @Override
    public void onDisable() {
        if (teleports != null) {
            teleports.cancelAll();
        }
    }

    /** Reloads config.yml, homes.yml and graves.yml from disk. */
    public void reload() {
        reloadConfig();
        homes.load();
        graves.load();
    }

    public Messages messages() { return messages; }
    public HomeManager homes() { return homes; }
    public TeleportService teleports() { return teleports; }
    public TpaManager tpa() { return tpa; }
    public BackManager back() { return back; }
}
