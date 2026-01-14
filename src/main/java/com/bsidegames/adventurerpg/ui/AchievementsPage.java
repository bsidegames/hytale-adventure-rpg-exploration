package com.bsidegames.adventurerpg.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

/**
 * Achievements page displaying available objectives.
 * <p>
 * <b>Coming Soon:</b> Dynamic achievement tracking is not yet implemented.
 * Currently displays placeholder content.
 */
public class AchievementsPage extends InteractiveCustomUIPage<AchievementsPage.PageData> {

    public AchievementsPage(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, PageData.CODEC);
    }

    @Override
    public void build(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull UICommandBuilder commandBuilder,
            @Nonnull UIEventBuilder eventBuilder,
            @Nonnull Store<EntityStore> store
    ) {
        commandBuilder.append("Pages/BSARPG_AchievementsPage.ui");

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

        // Achievement tracking not yet implemented - UI shows placeholder content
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
                        player.getPageManager().openCustomPage(ref, store, new CharacterPage(playerRef));
                        break;
                    case "talents":
                        player.getPageManager().openCustomPage(ref, store, new TalentsPage(playerRef));
                        break;
                    case "professions":
                        player.getPageManager().openCustomPage(ref, store, new ProfessionsPage(playerRef));
                        break;
                    case "achievements":
                        // Already on achievements page
                        break;
                }
            }
        }
    }

    public static class PageData {
        public static final BuilderCodec<PageData> CODEC = BuilderCodec.builder(PageData.class, PageData::new)
                .addField(new KeyedCodec<>("Nav", Codec.STRING), (d, s) -> d.nav = s, d -> d.nav)
                .build();

        private String nav;
    }
}
