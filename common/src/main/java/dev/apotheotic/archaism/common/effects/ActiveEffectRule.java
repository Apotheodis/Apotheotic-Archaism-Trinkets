package dev.apotheotic.archaism.common.effects;

import java.util.Objects;

/** One source-defined status effect applied to the victim of a player's hit. */
public record ActiveEffectRule(
        String ownerKey,
        String effectId,
        int amplifierLevel,
        int durationTicks,
        String conditionExpression,
        String sourceScript
) {
    public ActiveEffectRule {
        Objects.requireNonNull(ownerKey, "ownerKey");
        Objects.requireNonNull(effectId, "effectId");
        Objects.requireNonNull(conditionExpression, "conditionExpression");
        Objects.requireNonNull(sourceScript, "sourceScript");
        if (amplifierLevel < 1) throw new IllegalArgumentException("Effect level must be positive");
        if (durationTicks < 1) throw new IllegalArgumentException("Effect duration must be positive");
    }
}
