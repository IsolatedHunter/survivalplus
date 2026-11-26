package com.isolatedhunter.survivalplus.grave;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Stores grave contents in plugins/SurvivalPlus/graves.yml so they survive restarts. */
public final class GraveManager {

    public record Grave(String id, UUID owner, String ownerName, long createdAt,
                        UUID world, int x, int y, int z, List<ItemStack> items) {}

    private final SurvivalPlus plugin;
    private final File file;
    private final Map<String, Grave> byLocation = new HashMap<>();

    public GraveManager(SurvivalPlus plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "graves.yml");
        load();
    }

    private static String key(UUID world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }

    public @Nullable Grave at(Block block) {
        return byLocation.get(key(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ()));
    }

    public Grave create(UUID owner, String ownerName, Block block, List<ItemStack> items) {
        Grave grave = new Grave(UUID.randomUUID().toString(), owner, ownerName, System.currentTimeMillis(),
                block.getWorld().getUID(), block.getX(), block.getY(), block.getZ(), List.copyOf(items));
        byLocation.put(key(grave.world(), grave.x(), grave.y(), grave.z()), grave);
        save();
        return grave;
    }

    public void remove(Grave grave) {
        byLocation.remove(key(grave.world(), grave.x(), grave.y(), grave.z()));
        save();
    }

    public void load() {
        byLocation.clear();
        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection all = data.getConfigurationSection("graves");
        if (all == null) {
            return;
        }
        for (String id : all.getKeys(false)) {
            ConfigurationSection s = all.getConfigurationSection(id);
            if (s == null) continue;
            try {
                List<ItemStack> items = new ArrayList<>();
                for (String encoded : s.getStringList("items")) {
                    items.add(ItemStack.deserializeBytes(Base64.getDecoder().decode(encoded)));
                }
                Grave g = new Grave(id, UUID.fromString(s.getString("owner")), s.getString("owner-name", "?"),
                        s.getLong("created"), UUID.fromString(s.getString("world")),
                        s.getInt("x"), s.getInt("y"), s.getInt("z"), items);
                byLocation.put(key(g.world(), g.x(), g.y(), g.z()), g);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Skipping unreadable grave " + id, e);
            }
        }
    }

    private void save() {
        YamlConfiguration data = new YamlConfiguration();
        for (Grave g : byLocation.values()) {
            ConfigurationSection s = data.createSection("graves." + g.id());
            s.set("owner", g.owner().toString());
            s.set("owner-name", g.ownerName());
            s.set("created", g.createdAt());
            s.set("world", g.world().toString());
            World w = Bukkit.getWorld(g.world());
            s.set("world-name", w == null ? "?" : w.getName()); // for humans reading the file
            s.set("x", g.x());
            s.set("y", g.y());
            s.set("z", g.z());
            s.set("items", g.items().stream()
                    .map(i -> Base64.getEncoder().encodeToString(i.serializeAsBytes())).toList());
        }
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save graves.yml", e);
        }
    }
}
