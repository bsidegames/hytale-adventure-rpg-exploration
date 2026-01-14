package com.bsidegames.adventurerpg.player;

import com.bsidegames.adventurerpg.BSideAdventureRPG;
import com.bsidegames.adventurerpg.experience.ExperienceData;
import com.bsidegames.adventurerpg.storage.PlayerStorage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Manages all player data with pluggable storage backend.
 */
public class PlayerManager {

    private static PlayerManager instance;

    private final Map<UUID, PlayerData> playerData = new ConcurrentHashMap<>();
    private final PlayerStorage storage;

    private PlayerManager(@Nonnull PlayerStorage storage) {
        this.storage = storage;
        load();
    }

    public static void init(@Nonnull PlayerStorage storage) {
        if (instance == null) {
            instance = new PlayerManager(storage);
        }
    }

    @Nonnull
    public static PlayerManager get() {
        if (instance == null) {
            throw new IllegalStateException("PlayerManager not initialized!");
        }
        return instance;
    }

    @Nullable
    public static PlayerManager getOrNull() {
        return instance;
    }

    /**
     * Get player data, creating new data if not exists.
     */
    @Nonnull
    public PlayerData getPlayerData(@Nonnull UUID playerId) {
        return playerData.computeIfAbsent(playerId, id -> new PlayerData());
    }

    /**
     * Get experience data for a player (convenience method).
     */
    @Nonnull
    public ExperienceData getExperience(@Nonnull UUID playerId) {
        return getPlayerData(playerId).getExperience();
    }

    /**
     * Add XP to a player. Returns true if the player leveled up.
     * Saves immediately after modification.
     */
    public boolean addXp(@Nonnull UUID playerId, long amount) {
        PlayerData data = getPlayerData(playerId);
        boolean leveledUp = data.getExperience().addXp(amount);

        if (leveledUp) {
            BSideAdventureRPG.getInstance()
                .logDebug("Player %s leveled up to %d!", playerId, data.getExperience().getLevel());
        }

        // Save immediately (uses full cache for JSON, single-row for databases)
        saveAll();

        return leveledUp;
    }

    /**
     * Reset a player's XP to 0. Saves immediately.
     */
    public void resetXp(@Nonnull UUID playerId) {
        PlayerData data = getPlayerData(playerId);
        data.getExperience().reset();
        saveAll();
    }

    /**
     * Get a player's current level (convenience method).
     */
    public int getLevel(@Nonnull UUID playerId) {
        return getExperience(playerId).getLevel();
    }

    /**
     * Get a player's progress to the next level (convenience method).
     */
    public float getProgress(@Nonnull UUID playerId) {
        return getExperience(playerId).getProgressToNextLevel();
    }

    /**
     * Save a specific player's data.
     */
    public void save(@Nonnull UUID playerId) {
        // For JSON storage, we save all data together
        // Database backends override save() to do single-row updates
        saveAll();
    }

    /**
     * Save all player data to storage.
     */
    public void saveAll() {
        storage.saveAll(playerData);
    }

    /**
     * Load all player data from storage.
     */
    private void load() {
        Map<UUID, PlayerData> loaded = storage.loadAll();
        playerData.clear();
        playerData.putAll(loaded);
    }

    /**
     * Shutdown and save all data.
     */
    public void shutdown() {
        saveAll();
        storage.shutdown();
        instance = null;
    }
}
