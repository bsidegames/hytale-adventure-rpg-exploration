package com.bsidegames.adventurerpg.experience;

import com.bsidegames.adventurerpg.config.ConfigManager;

import javax.annotation.Nonnull;

/**
 * Stores experience data for a single player.
 * Only totalXp is persisted - level is calculated on demand.
 */
public class ExperienceData {

    private long totalXp;

    public ExperienceData() {
        this.totalXp = 0;
    }

    public ExperienceData(long totalXp) {
        this.totalXp = Math.max(0, totalXp);
    }

    public long getTotalXp() {
        return totalXp;
    }

    public void setTotalXp(long totalXp) {
        this.totalXp = Math.max(0, totalXp);
    }

    /**
     * Get player's level calculated from total XP.
     */
    public int getLevel() {
        return getLevelForXp(totalXp);
    }

    /**
     * Get XP progress within current level (XP since last level up).
     */
    public long getCurrentXp() {
        int level = getLevel();
        long xpAtCurrentLevel = getTotalXpForLevel(level);
        return totalXp - xpAtCurrentLevel;
    }

    /**
     * Get XP required for the next level (from current level).
     */
    public long getXpForNextLevel() {
        int level = getLevel();
        return getTotalXpForLevel(level + 1) - getTotalXpForLevel(level);
    }

    /**
     * Get progress to next level as a float between 0.0 and 1.0.
     */
    public float getProgressToNextLevel() {
        long required = getXpForNextLevel();
        if (required <= 0) return 0f;
        return Math.min(1.0f, (float) getCurrentXp() / required);
    }

    /**
     * Add XP. Returns true if leveled up.
     */
    public boolean addXp(long amount) {
        if (amount <= 0) return false;

        int oldLevel = getLevel();
        totalXp += amount;
        int newLevel = getLevel();

        return newLevel > oldLevel;
    }

    /**
     * Reset to level 1 with 0 XP.
     */
    public void reset() {
        totalXp = 0;
    }

    // --- Static formula methods ---

    /**
     * Calculate total XP required to reach a specific level.
     * Formula: Sum of XP for each level = 25 * (level-1)^1.5
     */
    public static long getTotalXpForLevel(int level) {
        if (level <= 1) return 0;

        long total = 0;
        for (int i = 2; i <= level; i++) {
            total += getXpForLevelUp(i);
        }
        return total;
    }

    /**
     * Get XP needed to level up TO a specific level.
     * Formula: 25 * (level-1)^1.5
     */
    public static long getXpForLevelUp(int level) {
        if (level <= 1) return 0;
        return Math.round(25 * Math.pow(level - 1, 1.5));
    }

    /**
     * Calculate level from total XP.
     */
    public static int getLevelForXp(long totalXp) {
        if (totalXp <= 0) return 1;

        int maxLevel = getMaxLevel();
        int level = 1;

        while (true) {
            long nextLevelXp = getTotalXpForLevel(level + 1);
            if (totalXp < nextLevelXp) {
                return level;
            }
            level++;

            // Cap at configured max level
            if (level >= maxLevel) return maxLevel;
        }
    }

    /**
     * Get the configured maximum level.
     */
    public static int getMaxLevel() {
        try {
            return ConfigManager.get().getConfig().getMaxLevel();
        } catch (Exception e) {
            return 100; // Fallback if config not loaded yet
        }
    }

    @Nonnull
    @Override
    public String toString() {
        return "ExperienceData{totalXp=" + totalXp + ", level=" + getLevel() + "}";
    }
}
