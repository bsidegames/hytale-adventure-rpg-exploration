package com.bsidegames.adventurerpg.objectives;

import com.hypixel.hytale.builtin.adventure.objectives.config.completion.ObjectiveCompletionAsset;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

import javax.annotation.Nonnull;

/**
 * Configuration asset for the GiveExperience objective completion handler.
 * Used in objective JSON files with: { "Type": "GiveExperience", "Amount": 100 }
 */
public class GiveExperienceCompletionAsset extends ObjectiveCompletionAsset {

    public static final BuilderCodec<GiveExperienceCompletionAsset> CODEC = BuilderCodec
        .builder(GiveExperienceCompletionAsset.class, GiveExperienceCompletionAsset::new, BASE_CODEC)
        .append(
            new KeyedCodec<>("Amount", Codec.INTEGER),
            (asset, amount) -> asset.amount = amount,
            asset -> asset.amount
        )
        .add()
        .build();

    private int amount = 50;  // Default XP amount

    protected GiveExperienceCompletionAsset() {
    }

    public GiveExperienceCompletionAsset(int amount) {
        this.amount = amount;
    }

    public int getAmount() {
        return amount;
    }

    @Nonnull
    @Override
    public String toString() {
        return "GiveExperienceCompletionAsset{amount=" + amount + "}";
    }
}
