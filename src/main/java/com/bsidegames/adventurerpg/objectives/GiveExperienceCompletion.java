package com.bsidegames.adventurerpg.objectives;

import com.bsidegames.adventurerpg.BSideAdventureRPG;
import com.bsidegames.adventurerpg.experience.ExperienceDamageSystem;
import com.hypixel.hytale.builtin.adventure.objectives.Objective;
import com.hypixel.hytale.builtin.adventure.objectives.completion.ObjectiveCompletion;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.logging.Level;

/**
 * Objective completion handler that grants experience points to players.
 * Used in objective JSON files with: { "Type": "GiveExperience", "Amount": 100 }
 */
public class GiveExperienceCompletion extends ObjectiveCompletion {

    public GiveExperienceCompletion(@Nonnull GiveExperienceCompletionAsset asset) {
        super(asset);
    }

    @Nonnull
    public GiveExperienceCompletionAsset getAsset() {
        return (GiveExperienceCompletionAsset) super.getAsset();
    }

    @Override
    public void handle(@Nonnull Objective objective, @Nonnull ComponentAccessor<EntityStore> componentAccessor) {
        int xpAmount = getAsset().getAmount();

        BSideAdventureRPG plugin = BSideAdventureRPG.getInstance();
        if (plugin == null) {
            return;
        }

        ExperienceDamageSystem xpSystem = plugin.getExperienceDamageSystem();
        if (xpSystem == null) {
            plugin.getLogger().at(Level.WARNING).log("ExperienceDamageSystem not available for objective completion");
            return;
        }

        // Grant XP to each participant
        objective.forEachParticipant(participantRef -> {
            Player playerComponent = componentAccessor.getComponent(participantRef, Player.getComponentType());
            if (playerComponent != null) {
                PlayerRef playerRef = componentAccessor.getComponent(participantRef, PlayerRef.getComponentType());
                if (playerRef != null && playerRef.isValid()) {
                    // Grant XP using the existing system (handles HUD refresh and level-ups)
                    xpSystem.grantXp(playerRef, xpAmount);

                    // Send notification
                    playerRef.sendMessage(Message.raw("Quest complete! +" + xpAmount + " XP"));

                    plugin.logDebug("Granted %s XP to %s from objective completion", xpAmount, playerRef.getUuid());
                }
            }
        });
    }

    @Nonnull
    @Override
    public String toString() {
        return "GiveExperienceCompletion{amount=" + getAsset().getAmount() + "}";
    }
}
