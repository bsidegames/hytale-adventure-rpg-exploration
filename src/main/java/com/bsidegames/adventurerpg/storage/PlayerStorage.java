package com.bsidegames.adventurerpg.storage;

import com.bsidegames.adventurerpg.player.PlayerData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;

/**
 * Interface for player data persistence.
 * Implementations can use JSON files, SQLite, MySQL, etc.
 */
public interface PlayerStorage {

    /**
     * Load all player data from storage.
     * Called once at startup.
     */
    @Nonnull
    Map<UUID, PlayerData> loadAll();

    /**
     * Load a single player's data.
     * Returns null if not found.
     */
    @Nullable
    PlayerData load(@Nonnull UUID playerId);

    /**
     * Save a single player's data.
     * Called after every data modification.
     */
    void save(@Nonnull UUID playerId, @Nonnull PlayerData data);

    /**
     * Save all player data.
     * Called on shutdown.
     */
    void saveAll(@Nonnull Map<UUID, PlayerData> data);

    /**
     * Delete a player's data from storage.
     */
    void delete(@Nonnull UUID playerId);

    /**
     * Cleanup resources (close connections, etc).
     */
    void shutdown();
}
