package com.bsidegames.adventurerpg.config;

import com.bsidegames.adventurerpg.BSideAdventureRPG;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import javax.annotation.Nonnull;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;

/**
 * Manages plugin configuration loading and saving.
 */
public class ConfigManager {

    private static ConfigManager instance;

    private final Path configFile;
    private final Gson gson;
    private PluginConfig config;

    private ConfigManager(@Nonnull Path dataDirectory) {
        this.configFile = dataDirectory.resolve("config.json");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.config = load();
    }

    public static void init(@Nonnull Path dataDirectory) {
        if (instance == null) {
            instance = new ConfigManager(dataDirectory);
        }
    }

    @Nonnull
    public static ConfigManager get() {
        if (instance == null) {
            throw new IllegalStateException("ConfigManager not initialized!");
        }
        return instance;
    }

    /**
     * Get the current plugin configuration.
     */
    @Nonnull
    public PluginConfig getConfig() {
        return config;
    }

    /**
     * Check if debug mode is enabled.
     */
    public static boolean isDebugMode() {
        return instance != null && instance.config.isDebugMode();
    }

    /**
     * Load config from file, creating default if missing.
     */
    private PluginConfig load() {
        try {
            Files.createDirectories(configFile.getParent());

            if (!Files.exists(configFile)) {
                // Create default config
                PluginConfig defaultConfig = new PluginConfig();
                save(defaultConfig);
                BSideAdventureRPG.getInstance().getLogger()
                    .at(Level.INFO)
                    .log("Created default config.json");
                return defaultConfig;
            }

            try (Reader reader = new InputStreamReader(Files.newInputStream(configFile), StandardCharsets.UTF_8)) {
                PluginConfig loaded = gson.fromJson(reader, PluginConfig.class);
                if (loaded != null) {
                    BSideAdventureRPG.getInstance().getLogger()
                        .at(Level.INFO)
                        .log("Loaded config.json (debugMode=%s, storageType=%s, maxLevel=%s)",
                            loaded.isDebugMode(), loaded.getStorageType(), loaded.getMaxLevel());
                    return loaded;
                }
            }
        } catch (Exception e) {
            BSideAdventureRPG.getInstance().getLogger()
                .at(Level.SEVERE)
                .withCause(e)
                .log("Failed to load config.json, using defaults");
        }

        return new PluginConfig();
    }

    /**
     * Save config to file.
     */
    private void save(@Nonnull PluginConfig config) {
        try {
            Files.createDirectories(configFile.getParent());
            try (Writer writer = new OutputStreamWriter(Files.newOutputStream(configFile), StandardCharsets.UTF_8)) {
                gson.toJson(config, writer);
            }
        } catch (Exception e) {
            BSideAdventureRPG.getInstance().getLogger()
                .at(Level.SEVERE)
                .withCause(e)
                .log("Failed to save config.json");
        }
    }

    /**
     * Reload config from file.
     */
    public void reload() {
        this.config = load();
    }

    public void shutdown() {
        instance = null;
    }
}
