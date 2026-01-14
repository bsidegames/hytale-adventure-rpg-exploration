package com.bsidegames.adventurerpg.config;

/**
 * Global plugin configuration.
 * Stored in config.json, auto-created with defaults if missing.
 */
public class PluginConfig {

    private String _license = "MIT License - https://github.com/bsidegames/hytale-adventure-rpg-exploration";

    private GameplayConfig gameplay = new GameplayConfig();
    private SystemConfig system = new SystemConfig();

    public PluginConfig() {
        // Default constructor for Gson
    }

    public GameplayConfig getGameplay() {
        return gameplay;
    }

    public SystemConfig getSystem() {
        return system;
    }

    // Convenience methods
    public boolean isDebugMode() {
        return system.isDebugMode();
    }

    public String getStorageType() {
        return system.getStorageType();
    }

    public int getMaxLevel() {
        return gameplay.getMaxLevel();
    }

    public boolean isHardcoreMode() {
        return gameplay.isHardcoreMode();
    }

    /**
     * Gameplay-related settings.
     */
    public static class GameplayConfig {
        private int maxLevel = 60;
        private boolean hardcoreMode = true;

        public int getMaxLevel() {
            return maxLevel;
        }

        public void setMaxLevel(int maxLevel) {
            this.maxLevel = maxLevel;
        }

        public boolean isHardcoreMode() {
            return hardcoreMode;
        }

        public void setHardcoreMode(boolean hardcoreMode) {
            this.hardcoreMode = hardcoreMode;
        }
    }

    /**
     * System/technical settings.
     */
    public static class SystemConfig {
        private boolean debugMode = false;
        private String storageType = "JSON";

        public boolean isDebugMode() {
            return debugMode;
        }

        public void setDebugMode(boolean debugMode) {
            this.debugMode = debugMode;
        }

        public String getStorageType() {
            return storageType;
        }

        public void setStorageType(String storageType) {
            this.storageType = storageType;
        }
    }
}
