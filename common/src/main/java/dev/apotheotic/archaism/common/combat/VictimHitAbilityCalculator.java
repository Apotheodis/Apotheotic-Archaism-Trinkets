package dev.apotheotic.archaism.common.combat;

import java.util.Set;

/** Resolves deterministic player-victim abilities from their source owner tags. */
public final class VictimHitAbilityCalculator {
    private static final String BLAZE_SKULL_MASK = "arena:blaze_skull_mask_face";
    private static final String REGENERATION_NECKLACE = "arena:regeneration_necklace_necklace";

    private VictimHitAbilityCalculator() {}

    public static Outcome calculate(Set<String> activeOwnerKeys) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        return new Outcome(
                owners.contains(BLAZE_SKULL_MASK),
                owners.contains(REGENERATION_NECKLACE)
        );
    }

    public record Outcome(boolean igniteAttacker, boolean grantSpeedToVictim) {}
}
