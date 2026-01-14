package com.bsidegames.adventurerpg.experience;

import com.bsidegames.adventurerpg.BSideAdventureRPG;
import com.bsidegames.adventurerpg.config.ConfigManager;
import com.bsidegames.adventurerpg.player.PlayerManager;
import com.bsidegames.adventurerpg.ui.ExperienceHud;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathSystems;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.Modifier;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.StaticModifier;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * ECS system that listens for death events and grants XP when a player kills an entity.
 * XP is scaled based on the entity's max health.
 *
 * Uses DeathSystems.OnDeathSystem for clean death detection (fires when DeathComponent is added).
 */
public class ExperienceDamageSystem extends DeathSystems.OnDeathSystem {

    // XP tiers based on mob max health (from asset analysis)
    // Critter: 7-25 HP, Small: 29-49 HP, Medium: 54-81 HP
    // Large: 103-126 HP, Elite: 145-226 HP, Boss: 283-400 HP
    private static final int XP_CRITTER = 5;
    private static final int XP_SMALL = 10;
    private static final int XP_MEDIUM = 20;
    private static final int XP_LARGE = 35;
    private static final int XP_ELITE = 60;
    private static final int XP_BOSS = 100;

    // Stamina bonus configuration
    private static final String STAMINA_MODIFIER_KEY = "LEVEL_STAMINA_BONUS";
    // +2 stamina every 5 levels (e.g., Level 5: +2, Level 10: +4, Level 15: +6)

    // Track HUDs for each player so we can refresh them
    private final Map<UUID, ExperienceHud> playerHuds = new ConcurrentHashMap<>();

    public void registerHud(@Nonnull UUID playerId, @Nonnull ExperienceHud hud) {
        playerHuds.put(playerId, hud);
    }

    public void unregisterHud(@Nonnull UUID playerId) {
        playerHuds.remove(playerId);
    }

    /**
     * Apply stamina bonus based on player level.
     * Call this when player joins or levels up.
     */
    public void applyStaminaBonus(@Nonnull PlayerRef playerRef, int level) {
        Ref<EntityStore> entityRef = playerRef.getReference();
        if (entityRef == null || !entityRef.isValid()) {
            return;
        }

        Store<EntityStore> store = entityRef.getStore();
        EntityStatMap statMap = store.getComponent(entityRef, EntityStatMap.getComponentType());
        if (statMap == null) {
            return;
        }

        int staminaStat = DefaultEntityStatTypes.getStamina();
        float bonusAmount = (level / 5) * 2.0f;  // +2 stamina every 5 levels

        if (bonusAmount > 0) {
            StaticModifier modifier = new StaticModifier(
                Modifier.ModifierTarget.MAX,
                StaticModifier.CalculationType.ADDITIVE,
                bonusAmount
            );
            statMap.putModifier(staminaStat, STAMINA_MODIFIER_KEY, modifier);

            BSideAdventureRPG.getInstance()
                .logDebug("Applied stamina bonus +%s to %s (Level %s)", (int) bonusAmount, playerRef.getUuid(), level);
        } else {
            // Level 1 = no bonus, remove any existing modifier
            statMap.removeModifier(staminaStat, STAMINA_MODIFIER_KEY);
        }
    }

    /**
     * Remove stamina bonus (called on death when XP is reset).
     */
    public void removeStaminaBonus(@Nonnull PlayerRef playerRef) {
        Ref<EntityStore> entityRef = playerRef.getReference();
        if (entityRef == null || !entityRef.isValid()) {
            return;
        }

        Store<EntityStore> store = entityRef.getStore();
        EntityStatMap statMap = store.getComponent(entityRef, EntityStatMap.getComponentType());
        if (statMap == null) {
            return;
        }

        int staminaStat = DefaultEntityStatTypes.getStamina();
        statMap.removeModifier(staminaStat, STAMINA_MODIFIER_KEY);

        BSideAdventureRPG.getInstance()
            .logDebug("Removed stamina bonus from %s", playerRef.getUuid());
    }

    @Nonnull
    @Override
    public ComponentType<EntityStore, DeathComponent> componentType() {
        return DeathComponent.getComponentType();
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        // Match all entities with EntityStatMap (needed for health-based XP calc)
        return EntityStatMap.getComponentType();
    }

    @Override
    public void onComponentAdded(
        @Nonnull Ref<EntityStore> ref,
        @Nonnull DeathComponent component,
        @Nonnull Store<EntityStore> store,
        @Nonnull CommandBuffer<EntityStore> commandBuffer
    ) {
        // Check if dead entity is a player -> reset XP
        Player targetPlayer = store.getComponent(ref, Player.getComponentType());
        if (targetPlayer != null) {
            PlayerRef targetPlayerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (targetPlayerRef != null && targetPlayerRef.isValid()) {
                resetXpOnDeath(targetPlayerRef);
            }
            return;
        }

        // Non-player died - check if killed by a player
        Damage deathInfo = component.getDeathInfo();
        if (deathInfo == null) {
            return;
        }

        if (!(deathInfo.getSource() instanceof Damage.EntitySource entitySource)) {
            return;
        }

        Ref<EntityStore> killerRef = entitySource.getRef();
        if (killerRef == null || !killerRef.isValid()) {
            return;
        }

        Player killerPlayer = store.getComponent(killerRef, Player.getComponentType());
        if (killerPlayer == null) {
            return;
        }

        PlayerRef killerPlayerRef = store.getComponent(killerRef, PlayerRef.getComponentType());
        if (killerPlayerRef == null || !killerPlayerRef.isValid()) {
            return;
        }

        // Calculate XP based on max health
        EntityStatMap statMap = store.getComponent(ref, EntityStatMap.getComponentType());
        if (statMap == null) {
            return;
        }

        float maxHealth = statMap.get(DefaultEntityStatTypes.getHealth()).getMax();
        int xpAmount = calculateXp(maxHealth);

        grantXp(killerPlayerRef, xpAmount);
    }

    /**
     * Calculate XP reward based on entity's max health.
     * Tiers derived from Hytale asset analysis.
     */
    private int calculateXp(float maxHealth) {
        if (maxHealth <= 25) return XP_CRITTER;      // Critters: Chick, Frog, Bat, Mouse
        if (maxHealth <= 49) return XP_SMALL;        // Small: Chicken, Fox, Rat, Zombie
        if (maxHealth <= 81) return XP_MEDIUM;       // Medium: Goblin, Trork, Wolf, Spider
        if (maxHealth <= 140) return XP_LARGE;       // Large: Bear, Outlander, Scorpion
        if (maxHealth <= 260) return XP_ELITE;       // Elite: Crocodile, Yeti, Rex
        return XP_BOSS;                              // Boss: Dragon, Shadow Knight, Golem Guardian
    }

    private void resetXpOnDeath(@Nonnull PlayerRef playerRef) {
        // Check if hardcore mode is enabled
        if (!ConfigManager.get().getConfig().isHardcoreMode()) {
            return;
        }

        UUID playerId = playerRef.getUuid();
        PlayerManager manager = PlayerManager.getOrNull();

        if (manager == null) {
            return;
        }

        ExperienceData data = manager.getExperience(playerId);
        int oldLevel = data.getLevel();

        // Reset to level 1 with 0 XP (saves immediately)
        manager.resetXp(playerId);

        BSideAdventureRPG.getInstance()
            .logDebug("Reset XP for %s on death (was Level %s)", playerId, oldLevel);

        // Remove stamina bonus
        removeStaminaBonus(playerRef);

        // Refresh the player's HUD
        ExperienceHud hud = playerHuds.get(playerId);
        if (hud != null) {
            hud.refresh();
        }

        // Notify the player
        playerRef.sendMessage(Message.raw("You died and lost all your experience!"));
    }

    /**
     * Grant XP to a player. Handles HUD refresh and level-up bonuses.
     * This method is public so it can be called from objective completion handlers.
     */
    public void grantXp(@Nonnull PlayerRef playerRef, int amount) {
        UUID playerId = playerRef.getUuid();
        PlayerManager manager = PlayerManager.getOrNull();

        if (manager == null) {
            return;
        }

        boolean leveledUp = manager.addXp(playerId, amount);
        ExperienceData data = manager.getExperience(playerId);

        BSideAdventureRPG.getInstance()
            .logDebug("Granted %s XP to %s (Level %s, Progress: %s%%)",
                amount, playerId, data.getLevel(), String.format("%.1f", data.getProgressToNextLevel() * 100));

        // Refresh the player's HUD
        ExperienceHud hud = playerHuds.get(playerId);
        if (hud != null) {
            hud.refresh();
        }

        // Handle level-up
        if (leveledUp) {
            // Apply stamina bonus for new level
            applyStaminaBonus(playerRef, data.getLevel());

            // Broadcast level-up message to all players
            String username = playerRef.getUsername();
            Message levelUpMessage = Message.raw(username + " has reached level " + data.getLevel() + "!");
            for (PlayerRef player : Universe.get().getPlayers()) {
                player.sendMessage(levelUpMessage);
            }
        }
    }
}
