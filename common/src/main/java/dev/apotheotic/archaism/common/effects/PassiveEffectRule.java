package dev.apotheotic.archaism.common.effects;

import java.util.Objects;

/** A faithfully extracted Bedrock passive-effect rule; its condition is retained verbatim. */
public record PassiveEffectRule(
        String ownerKey,
        String effectId,
        int amplifierLevel,
        int durationTicks,
        String conditionExpression,
        String sourceScript
) {
    public PassiveEffectRule {
        Objects.requireNonNull(ownerKey, "ownerKey");
        Objects.requireNonNull(effectId, "effectId");
        Objects.requireNonNull(conditionExpression, "conditionExpression");
        Objects.requireNonNull(sourceScript, "sourceScript");
        if (amplifierLevel < 1) throw new IllegalArgumentException("Effect level must be positive");
        if (durationTicks < 1) throw new IllegalArgumentException("Effect duration must be positive");
    }
}
