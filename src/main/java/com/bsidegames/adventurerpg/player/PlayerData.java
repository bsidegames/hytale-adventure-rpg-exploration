package com.bsidegames.adventurerpg.player;

import com.bsidegames.adventurerpg.experience.ExperienceData;

import javax.annotation.Nonnull;

/**
 * Unified player data container.
 * Holds all persistent player state (experience, future talents, professions, etc.)
 */
public class PlayerData {

    private ExperienceData experience;

    public PlayerData() {
        this.experience = new ExperienceData();
    }

    @Nonnull
    public ExperienceData getExperience() {
        return experience;
    }

    public void setExperience(@Nonnull ExperienceData experience) {
        this.experience = experience;
    }

    @Nonnull
    @Override
    public String toString() {
        return "PlayerData{experience=" + experience + "}";
    }
}
