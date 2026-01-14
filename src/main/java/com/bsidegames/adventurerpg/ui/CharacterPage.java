package com.bsidegames.adventurerpg.ui;

import com.bsidegames.adventurerpg.experience.ExperienceData;
import com.bsidegames.adventurerpg.player.PlayerManager;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Character stats page showing experience and entity stats.
 * Opens via /character command, closes with ESC.
 */
public class CharacterPage extends InteractiveCustomUIPage<CharacterPage.PageData> {

    private final UUID playerId;

    public CharacterPage(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, PageData.CODEC);
        this.playerId = playerRef.getUuid();
    }

    @Override
    public void build(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull UICommandBuilder commandBuilder,
            @Nonnull UIEventBuilder eventBuilder,
            @Nonnull Store<EntityStore> store
    ) {
        // Load the UI template
        commandBuilder.append("Pages/BSARPG_CharacterPage.ui");

        // Register click events for navigation
        eventBuilder.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#NavCharacter",
                EventData.of("Nav", "character")
        );
        eventBuilder.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#NavTalents",
                EventData.of("Nav", "talents")
        );
        eventBuilder.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#NavProfessions",
                EventData.of("Nav", "professions")
        );
        eventBuilder.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#NavAchievements",
                EventData.of("Nav", "achievements")
        );

        // Populate experience stats
        PlayerManager manager = PlayerManager.getOrNull();
        if (manager != null) {
            ExperienceData xpData = manager.getExperience(playerId);
            commandBuilder.set("#LevelValue.Text", "Level: " + xpData.getLevel());
            commandBuilder.set("#XpValue.Text", "XP: " + xpData.getCurrentXp() + " / " + xpData.getXpForNextLevel());
            commandBuilder.set("#TotalXpValue.Text", "Total XP: " + xpData.getTotalXp());
        }

        // Populate entity stats (health, stamina, mana)
        EntityStatMap statMap = store.getComponent(ref, EntityStatMap.getComponentType());
        if (statMap != null) {
            setStatLabel(commandBuilder, statMap, DefaultEntityStatTypes.getHealth(), "#HealthValue", "Health");
            setStatLabel(commandBuilder, statMap, DefaultEntityStatTypes.getStamina(), "#StaminaValue", "Stamina");
            setStatLabel(commandBuilder, statMap, DefaultEntityStatTypes.getMana(), "#ManaValue", "Mana");
        }
    }

    private void setStatLabel(UICommandBuilder commandBuilder, EntityStatMap statMap, int statId, String selector, String name) {
        var statValue = statMap.get(statId);
        if (statValue != null) {
            int current = Math.round(statValue.get());
            int max = Math.round(statValue.getMax());
            commandBuilder.set(selector + ".Text", name + ": " + current + " / " + max);
        }
    }

    @Override
    public void handleDataEvent(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull Store<EntityStore> store,
            @Nonnull PageData data
    ) {
        super.handleDataEvent(ref, store, data);

        if (data.nav != null) {
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player != null) {
                switch (data.nav) {
                    case "character":
                        // Already on character page
                        break;
                    case "talents":
                        player.getPageManager().openCustomPage(ref, store, new TalentsPage(playerRef));
                        break;
                    case "professions":
                        player.getPageManager().openCustomPage(ref, store, new ProfessionsPage(playerRef));
                        break;
                    case "achievements":
                        player.getPageManager().openCustomPage(ref, store, new AchievementsPage(playerRef));
                        break;
                }
            }
        }
    }

    public static class PageData {
        public static final BuilderCodec<PageData> CODEC = BuilderCodec.builder(PageData.class, PageData::new)
                .addField(new KeyedCodec<>("Action", Codec.STRING), (d, s) -> d.action = s, d -> d.action)
                .addField(new KeyedCodec<>("Nav", Codec.STRING), (d, s) -> d.nav = s, d -> d.nav)
                .build();

        private String action;
        private String nav;
    }
}
