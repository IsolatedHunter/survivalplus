package com.isolatedhunter.survivalplus.data;

import com.google.gson.reflect.TypeToken;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** Everything SurvivalPlus saves, in <world>/survivalplus/. */
public final class DataStores {

    public record PlayerInfo(String name, long lastSeen) {}

    /** player -> home name -> location */
    public final JsonStore<Map<UUID, TreeMap<String, Loc>>> homes;
    /** warp name -> location */
    public final JsonStore<TreeMap<String, Loc>> warps;
    /** last known name and logout time, for /seen and /playtime of offline players */
    public final JsonStore<Map<UUID, PlayerInfo>> players;
    /** positions of trash signs, as "dimension x y z" */
    public final JsonStore<Set<String>> trashSigns;

    public DataStores(Path folder) {
        homes = new JsonStore<>(folder, "homes.json", new TypeToken<>() {}, HashMap::new);
        warps = new JsonStore<>(folder, "warps.json", new TypeToken<>() {}, TreeMap::new);
        players = new JsonStore<>(folder, "players.json", new TypeToken<>() {}, HashMap::new);
        trashSigns = new JsonStore<>(folder, "trash-signs.json", new TypeToken<>() {}, HashSet::new);
    }

    public void reload() {
        homes.load();
        warps.load();
        players.load();
        trashSigns.load();
    }
}
