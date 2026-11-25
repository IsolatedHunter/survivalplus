package com.isolatedhunter.survivalplus.home;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.logging.Level;
import java.util.regex.Pattern;

/** Stores player homes in plugins/SurvivalPlus/homes.yml. */
public final class HomeManager {

    public static final String DEFAULT_HOME = "home";
    private static final Pattern VALID_NAME = Pattern.compile("[a-z0-9_-]{1,16}");

    private final SurvivalPlus plugin;
    private final File file;
    private YamlConfiguration data;

    public HomeManager(SurvivalPlus plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "homes.yml");
        load();
    }

    public void load() {
        data = YamlConfiguration.loadConfiguration(file);
    }

    public static boolean isValidName(String name) {
        return VALID_NAME.matcher(name).matches();
    }

    public Set<String> getHomeNames(UUID player) {
        ConfigurationSection section = data.getConfigurationSection(player.toString());
        return section == null ? Set.of() : new TreeSet<>(section.getKeys(false));
    }

    public boolean hasHome(UUID player, String name) {
        return data.isConfigurationSection(player + "." + name);
    }

    /** Returns the home's location, or empty if it doesn't exist or its world isn't loaded. */
    public Optional<Location> getHome(UUID player, String name) {
        ConfigurationSection s = data.getConfigurationSection(player + "." + name);
        if (s == null) {
            return Optional.empty();
        }
        World world = Bukkit.getWorld(s.getString("world", ""));
        if (world == null) {
            return Optional.empty();
        }
        return Optional.of(new Location(world, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                (float) s.getDouble("yaw"), (float) s.getDouble("pitch")));
    }

    public void setHome(UUID player, String name, Location loc) {
        String path = player + "." + name;
        data.set(path, null);
        ConfigurationSection s = data.createSection(path);
        s.set("world", loc.getWorld().getName());
        s.set("x", loc.getX());
        s.set("y", loc.getY());
        s.set("z", loc.getZ());
        s.set("yaw", loc.getYaw());
        s.set("pitch", loc.getPitch());
        save();
    }

    public boolean deleteHome(UUID player, String name) {
        if (!hasHome(player, name)) {
            return false;
        }
        data.set(player + "." + name, null);
        if (getHomeNames(player).isEmpty()) {
            data.set(player.toString(), null);
        }
        save();
        return true;
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save homes.yml", e);
        }
    }
}
