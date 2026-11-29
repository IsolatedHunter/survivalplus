package com.isolatedhunter.survivalplus.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.isolatedhunter.survivalplus.SurvivalPlus;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

/** Loads and saves one JSON file in the world's survivalplus/ folder. */
public final class JsonStore<T> {

    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path file;
    private final TypeToken<T> type;
    private final Supplier<T> empty;
    private T value;

    public JsonStore(Path folder, String name, TypeToken<T> type, Supplier<T> empty) {
        this.file = folder.resolve(name);
        this.type = type;
        this.empty = empty;
        load();
    }

    public void load() {
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                T loaded = GSON.fromJson(r, type.getType());
                value = loaded != null ? loaded : empty.get();
                return;
            } catch (IOException | RuntimeException e) {
                SurvivalPlus.LOGGER.error("Could not read {}; starting empty (the old file is kept as .broken)", file, e);
                try {
                    Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                }
            }
        }
        value = empty.get();
    }

    public T get() {
        return value;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(value, type.getType(), w);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            SurvivalPlus.LOGGER.error("Could not save {}", file, e);
        }
    }
}
