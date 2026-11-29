package com.isolatedhunter.survivalplus.core;

import com.isolatedhunter.survivalplus.SurvivalPlus;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * config/survivalplus.properties. The default file (with comments) is copied on first start;
 * settings added in later versions are appended to an existing file without touching your values.
 */
public final class Config {

    private static final String RESOURCE = "/survivalplus.properties";

    private final Path path;
    private final Properties defaults = new Properties();
    private Properties values = new Properties();

    public Config(Path configDir) {
        this.path = configDir.resolve("survivalplus.properties");
        try (Reader r = new InputStreamReader(resource(), StandardCharsets.UTF_8)) {
            defaults.load(r);
        } catch (IOException e) {
            throw new IllegalStateException("SurvivalPlus default config is missing from the jar", e);
        }
        reload();
    }

    private static InputStream resource() {
        InputStream in = Config.class.getResourceAsStream(RESOURCE);
        if (in == null) throw new IllegalStateException("Missing " + RESOURCE);
        return in;
    }

    public void reload() {
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                try (InputStream in = resource()) {
                    Files.copy(in, path);
                }
            }
            Properties user = new Properties();
            try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                user.load(r);
            }
            List<String> missing = new ArrayList<>();
            for (String key : defaults.stringPropertyNames()) {
                if (!user.containsKey(key)) missing.add(key);
            }
            if (!missing.isEmpty()) {
                StringBuilder sb = new StringBuilder("\n# --- Added by a SurvivalPlus update ---\n");
                missing.stream().sorted().forEach(k -> sb.append(k).append('=').append(defaults.getProperty(k)).append('\n'));
                Files.writeString(path, sb.toString(), StandardCharsets.UTF_8, StandardOpenOption.APPEND);
            }
            Properties merged = new Properties();
            merged.putAll(defaults);
            merged.putAll(user);
            values = merged;
        } catch (IOException e) {
            SurvivalPlus.LOGGER.error("Could not read {}, using defaults", path, e);
            values = defaults;
        }
    }

    public String str(String key) {
        return values.getProperty(key, defaults.getProperty(key, "")).trim();
    }

    public boolean bool(String key) {
        return Boolean.parseBoolean(str(key));
    }

    public int integer(String key) {
        try {
            return Integer.parseInt(str(key));
        } catch (NumberFormatException e) {
            return Integer.parseInt(defaults.getProperty(key, "0").trim());
        }
    }

    public double decimal(String key) {
        try {
            return Double.parseDouble(str(key));
        } catch (NumberFormatException e) {
            return Double.parseDouble(defaults.getProperty(key, "0").trim());
        }
    }

    /** Shortcut for feature.<name>=true/false */
    public boolean feature(String name) {
        return bool("feature." + name);
    }
}
