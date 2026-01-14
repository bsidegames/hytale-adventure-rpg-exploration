package com.bsidegames.adventurerpg.storage;

import com.bsidegames.adventurerpg.BSideAdventureRPG;
import com.bsidegames.adventurerpg.player.PlayerData;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * JSON file-based storage implementation for player data.
 */
public class JsonPlayerStorage implements PlayerStorage {

    private final Path dataFile;
    private final Gson gson;

    public JsonPlayerStorage(@Nonnull Path dataDirectory) {
        this.dataFile = dataDirectory.resolve("player_data.json");
        this.gson = new GsonBuilder().setPrettyPrinting().create();

        // Ensure directory exists
        try {
            Files.createDirectories(dataDirectory);
        } catch (IOException e) {
            BSideAdventureRPG.getInstance().getLogger()
                .at(Level.SEVERE)
                .withCause(e)
                .log("Failed to create data directory");
        }
    }

    @Nonnull
    @Override
    public Map<UUID, PlayerData> loadAll() {
        Map<UUID, PlayerData> result = new ConcurrentHashMap<>();

        if (!Files.exists(dataFile)) {
            BSideAdventureRPG.getInstance()
                .logDebug("No player data file found, starting fresh");
            return result;
        }

        try (Reader reader = new InputStreamReader(Files.newInputStream(dataFile), StandardCharsets.UTF_8)) {
            Type type = new TypeToken<Map<String, PlayerData>>() {}.getType();
            Map<String, PlayerData> loaded = gson.fromJson(reader, type);

            if (loaded != null) {
                for (Map.Entry<String, PlayerData> entry : loaded.entrySet()) {
                    try {
                        UUID uuid = UUID.fromString(entry.getKey());
                        result.put(uuid, entry.getValue());
                    } catch (IllegalArgumentException e) {
                        BSideAdventureRPG.getInstance().getLogger()
                            .at(Level.WARNING)
                            .log("Invalid UUID in player data: %s", entry.getKey());
                    }
                }
                BSideAdventureRPG.getInstance()
                    .logDebug("Loaded player data for %s players", result.size());
            }
        } catch (Exception e) {
            BSideAdventureRPG.getInstance().getLogger()
                .at(Level.SEVERE)
                .withCause(e)
                .log("Failed to load player data");
        }

        return result;
    }

    @Nullable
    @Override
    public PlayerData load(@Nonnull UUID playerId) {
        // For JSON storage, we always load all data
        // Individual load could be optimized for database backends
        Map<UUID, PlayerData> all = loadAll();
        return all.get(playerId);
    }

    @Override
    public void save(@Nonnull UUID playerId, @Nonnull PlayerData data) {
        // For JSON storage, single-player save is not efficient
        // This method exists for interface compatibility
        // Database backends can do single-row updates efficiently
        // For JSON, we rely on saveAll() being called with the full cache

        // Note: This is a no-op for JSON storage - actual saving happens via saveAll()
        // which is called by PlayerManager with its full in-memory cache
    }

    @Override
    public void saveAll(@Nonnull Map<UUID, PlayerData> data) {
        try {
            Files.createDirectories(dataFile.getParent());

            // Convert UUID keys to strings for JSON
            Map<String, PlayerData> toSave = new HashMap<>();
            for (Map.Entry<UUID, PlayerData> entry : data.entrySet()) {
                toSave.put(entry.getKey().toString(), entry.getValue());
            }

            try (Writer writer = new OutputStreamWriter(Files.newOutputStream(dataFile), StandardCharsets.UTF_8)) {
                gson.toJson(toSave, writer);
            }

            BSideAdventureRPG.getInstance()
                .logDebug("Saved player data for %s players", data.size());
        } catch (Exception e) {
            BSideAdventureRPG.getInstance().getLogger()
                .at(Level.SEVERE)
                .withCause(e)
                .log("Failed to save player data");
        }
    }

    @Override
    public void delete(@Nonnull UUID playerId) {
        Map<UUID, PlayerData> all = loadAll();
        all.remove(playerId);
        saveAll(all);
    }

    @Override
    public void shutdown() {
        // Nothing to cleanup for file-based storage
    }
}
