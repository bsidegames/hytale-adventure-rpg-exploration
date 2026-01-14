package com.bsidegames.adventurerpg;

import com.bsidegames.adventurerpg.command.CharacterCommand;
import com.bsidegames.adventurerpg.config.ConfigManager;
import com.bsidegames.adventurerpg.experience.ExperienceData;
import com.bsidegames.adventurerpg.experience.ExperienceDamageSystem;
import com.bsidegames.adventurerpg.objectives.GiveExperienceCompletion;
import com.bsidegames.adventurerpg.objectives.GiveExperienceCompletionAsset;
import com.bsidegames.adventurerpg.player.PlayerManager;
import com.bsidegames.adventurerpg.storage.PlayerStorage;
import com.bsidegames.adventurerpg.storage.StorageFactory;
import com.bsidegames.adventurerpg.storage.StorageType;
import com.bsidegames.adventurerpg.ui.ExperienceHud;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.HudManager;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.universe.world.World;

import javax.annotation.Nonnull;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Main plugin class for B-Side Adventure RPG.
 */
public class BSideAdventureRPG extends JavaPlugin {

    private static BSideAdventureRPG instance;
    private ExperienceDamageSystem experienceDamageSystem;

    public BSideAdventureRPG(@Nonnull JavaPluginInit init) {
        super(init);
        instance = this;
        getLogger().at(Level.INFO).log("Plugin loaded!");
    }

    @Override
    protected void setup() {
        getLogger().at(Level.INFO).log("Plugin setup!");

        // Initialize data directory and config
        Path dataDir = getFile().getParent().resolve("BSideAdventureRPG");
        ConfigManager.init(dataDir);

        // Initialize player data storage
        PlayerStorage storage = StorageFactory.create(StorageType.JSON, dataDir);
        PlayerManager.init(storage);

        // Register ECS damage system for XP tracking
        experienceDamageSystem = new ExperienceDamageSystem();
        getEntityStoreRegistry().registerSystem(experienceDamageSystem);

        // Register commands
        getCommandRegistry().registerCommand(new CharacterCommand());

        // Register event listeners
        getEventRegistry().registerGlobal(PlayerReadyEvent.class, this::onPlayerReady);
        getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, this::onPlayerDisconnect);

        // Register GiveExperience completion handler with ObjectivePlugin (if available)
        registerObjectiveIntegration();
    }

    /**
     * Register integration with the Objectives plugin.
     * This allows objectives to grant XP using { "Type": "GiveExperience", "Amount": 100 }
     */
    private void registerObjectiveIntegration() {
        try {
            // Use reflection to check if ObjectivePlugin is available
            Class<?> objectivePluginClass = Class.forName("com.hypixel.hytale.builtin.adventure.objectives.ObjectivePlugin");
            Object objectivePlugin = objectivePluginClass.getMethod("get").invoke(null);

            if (objectivePlugin != null) {
                // Register GiveExperience completion type
                objectivePluginClass.getMethod(
                    "registerCompletion",
                    String.class,
                    Class.class,
                    com.hypixel.hytale.codec.Codec.class,
                    java.util.function.Function.class
                ).invoke(
                    objectivePlugin,
                    "GiveExperience",
                    GiveExperienceCompletionAsset.class,
                    GiveExperienceCompletionAsset.CODEC,
                    (java.util.function.Function<GiveExperienceCompletionAsset, GiveExperienceCompletion>) GiveExperienceCompletion::new
                );

                getLogger().at(Level.INFO).log("Registered GiveExperience objective completion handler");
            }
        } catch (ClassNotFoundException e) {
            getLogger().at(Level.INFO).log("ObjectivePlugin not available - skipping objective integration");
        } catch (Exception e) {
            getLogger().at(Level.WARNING).withCause(e).log("Failed to register objective integration");
        }
    }

    @Override
    protected void start() {
        getLogger().at(Level.INFO).log("Plugin started!");
        getLogger().at(Level.INFO).log("MIT Licensed - A Hytale modding showcase by B-Side Games");
    }

    @Override
    protected void shutdown() {
        getLogger().at(Level.INFO).log("Plugin shutdown!");

        // Save player data
        PlayerManager manager = PlayerManager.getOrNull();
        if (manager != null) {
            manager.shutdown();
        }

        // Cleanup config manager
        ConfigManager.get().shutdown();
    }

    /**
     * Log a debug message (only if debugMode is enabled in config).
     */
    public void logDebug(String format, Object... args) {
        if (ConfigManager.isDebugMode()) {
            getLogger().at(Level.INFO).log(format, args);
        }
    }

    private void onPlayerReady(@Nonnull PlayerReadyEvent event) {
        Player player = event.getPlayer();
        PlayerRef playerRef = player.getPlayerRef();

        logDebug("Player ready (readyId=%d)", event.getReadyId());

        // Only on first ready
        if (event.getReadyId() != 0) {
            return;
        }

        // Show experience HUD (display-only overlay)
        try {
            logDebug("Showing ExperienceHud for player");
            HudManager hudManager = player.getHudManager();
            ExperienceHud hud = new ExperienceHud(playerRef);
            hudManager.setCustomHud(playerRef, hud);

            // Register HUD with damage system for updates
            experienceDamageSystem.registerHud(playerRef.getUuid(), hud);
        } catch (Exception e) {
            getLogger().at(Level.SEVERE).withCause(e).log("Failed to show ExperienceHud");
        }

        // Apply stamina bonus based on player's current level
        try {
            ExperienceData data = PlayerManager.getOrNull().getExperience(playerRef.getUuid());
            experienceDamageSystem.applyStaminaBonus(playerRef, data.getLevel());
        } catch (Exception e) {
            getLogger().at(Level.SEVERE).withCause(e).log("Failed to apply stamina bonus");
        }

        // Auto-assign Crafting Basics quest line if not already active/completed
        tryStartCraftingBasicsQuest(player, playerRef);
    }

    private void onPlayerDisconnect(@Nonnull PlayerDisconnectEvent event) {
        PlayerRef playerRef = event.getPlayerRef();
        experienceDamageSystem.unregisterHud(playerRef.getUuid());

        // Save player data on disconnect
        PlayerManager manager = PlayerManager.getOrNull();
        if (manager != null) {
            manager.save(playerRef.getUuid());
        }
    }

    /**
     * Auto-assign the Crafting Basics quest line to a player if they haven't
     * already started or completed it.
     */
    @SuppressWarnings("unchecked")
    private void tryStartCraftingBasicsQuest(@Nonnull Player player, @Nonnull PlayerRef playerRef) {
        try {
            Class<?> pluginClass = Class.forName(
                "com.hypixel.hytale.builtin.adventure.objectives.ObjectivePlugin");
            Object objectivePlugin = pluginClass.getMethod("get").invoke(null);

            if (objectivePlugin == null) return;

            String questLineId = "BSide_QuestLine_CraftingBasics";

            // Check if player can do the quest line (not already active)
            Method canDoMethod = pluginClass.getMethod("canPlayerDoObjectiveLine",
                Player.class, String.class);
            boolean canDo = (boolean) canDoMethod.invoke(objectivePlugin, player, questLineId);

            if (!canDo) {
                logDebug("Quest line already active for player %s", playerRef.getUsername());
                return;
            }

            // Check if already completed via ObjectiveHistoryComponent
            Ref<EntityStore> entityRef = playerRef.getReference();
            Store<EntityStore> store = entityRef.getStore();

            Method getHistoryType = pluginClass.getMethod("getObjectiveHistoryComponentType");
            Object historyType = getHistoryType.invoke(objectivePlugin);

            // Use reflection to call store.getComponent() to avoid generic type issues
            Method getComponentMethod = Store.class.getMethod("getComponent", Ref.class, ComponentType.class);
            Object historyComponent = getComponentMethod.invoke(store, entityRef, historyType);

            if (historyComponent != null) {
                Method getLineHistory = historyComponent.getClass()
                    .getMethod("getObjectiveLineHistoryMap");
                Map<String, ?> lineHistory = (Map<String, ?>) getLineHistory.invoke(historyComponent);

                if (lineHistory.containsKey(questLineId)) {
                    logDebug("Quest line already completed by player %s", playerRef.getUsername());
                    return;
                }
            }

            // Start the quest line
            World world = store.getExternalData().getWorld();
            Set<UUID> playerUUIDs = new HashSet<>();
            playerUUIDs.add(playerRef.getUuid());

            Method startLineMethod = pluginClass.getMethod("startObjectiveLine",
                Store.class, String.class, Set.class, UUID.class, UUID.class);

            startLineMethod.invoke(objectivePlugin, store, questLineId, playerUUIDs,
                world.getWorldConfig().getUuid(), null);

            getLogger().at(Level.INFO).log("Started Crafting Basics quest for player %s",
                playerRef.getUsername());

        } catch (ClassNotFoundException e) {
            // Objectives plugin not available - silently skip
        } catch (Exception e) {
            getLogger().at(Level.WARNING).withCause(e)
                .log("Failed to auto-assign quest line");
        }
    }

    public static BSideAdventureRPG getInstance() {
        return instance;
    }

    /**
     * Get the ExperienceDamageSystem for granting XP from external sources.
     */
    public ExperienceDamageSystem getExperienceDamageSystem() {
        return experienceDamageSystem;
    }
}
