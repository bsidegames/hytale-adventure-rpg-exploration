package com.bsidegames.adventurerpg.storage;

import javax.annotation.Nonnull;
import java.nio.file.Path;

/**
 * Factory for creating storage backend instances.
 */
public class StorageFactory {

    private StorageFactory() {
        // Utility class
    }

    /**
     * Create a storage backend of the specified type.
     *
     * @param type Storage backend type
     * @param dataDirectory Directory for data files (used by JSON/SQLite backends)
     * @return Storage implementation
     */
    @Nonnull
    public static PlayerStorage create(@Nonnull StorageType type, @Nonnull Path dataDirectory) {
        return switch (type) {
            case JSON -> new JsonPlayerStorage(dataDirectory);
            case SQLITE -> throw new UnsupportedOperationException("SQLite storage not yet implemented");
            case MYSQL -> throw new UnsupportedOperationException("MySQL storage not yet implemented");
            case POSTGRESQL -> throw new UnsupportedOperationException("PostgreSQL storage not yet implemented");
        };
    }
}
