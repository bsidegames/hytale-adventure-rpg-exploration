package com.bsidegames.adventurerpg.ui;

import com.bsidegames.adventurerpg.experience.ExperienceData;
import com.bsidegames.adventurerpg.player.PlayerManager;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Custom HUD that displays player experience bar and level.
 */
public class ExperienceHud extends CustomUIHud {

    private final UUID playerId;
    private int lastLevel = -1;
    private float lastProgress = -1f;

    public ExperienceHud(@Nonnull PlayerRef playerRef) {
        super(playerRef);
        this.playerId = playerRef.getUuid();
    }

    @Override
    protected void build(@Nonnull UICommandBuilder commandBuilder) {
        // Load the experience bar UI file
        commandBuilder.append("Hud/BSARPG_ExperienceBar.ui");

        // Update with current values
        updateDisplay(commandBuilder);
    }

    /**
     * Update the HUD display with current experience values.
     */
    private void updateDisplay(@Nonnull UICommandBuilder commandBuilder) {
        PlayerManager manager = PlayerManager.getOrNull();
        if (manager == null) return;

        ExperienceData data = manager.getExperience(playerId);
        int level = data.getLevel();
        float progress = data.getProgressToNextLevel();

        // Update level label
        commandBuilder.set("#ExperienceLabel.Text", "Lv " + level);

        // Update progress bar
        commandBuilder.set("#ExperienceProgressBar.Value", progress);

        lastLevel = level;
        lastProgress = progress;
    }

    /**
     * Refresh the HUD if experience has changed.
     * Call this after granting XP.
     */
    public void refresh() {
        PlayerManager manager = PlayerManager.getOrNull();
        if (manager == null) return;

        ExperienceData data = manager.getExperience(playerId);
        int level = data.getLevel();
        float progress = data.getProgressToNextLevel();

        // Only update if values changed
        if (level != lastLevel || Math.abs(progress - lastProgress) > 0.001f) {
            UICommandBuilder commandBuilder = new UICommandBuilder();
            updateDisplay(commandBuilder);
            update(false, commandBuilder);
        }
    }

    /**
     * Force refresh the HUD display.
     */
    public void forceRefresh() {
        UICommandBuilder commandBuilder = new UICommandBuilder();
        updateDisplay(commandBuilder);
        update(false, commandBuilder);
    }
}
