package dev.apotheotic.archaism.common.combat;

import java.util.Set;

/** Resolves deterministic player-victim abilities from their source owner tags. */
public final class VictimHitAbilityCalculator {
    private static final String BLAZE_SKULL_MASK = "arena:blaze_skull_mask_face";
    private static final String REGENERATION_NECKLACE = "arena:regeneration_necklace_necklace";
    private static final String AMBAR_TOTEM = "new:ambar_totem_charm";
    private static final String SKULL_ROSE = "arena:skull_rose_head";
    private static final Set<String> UNCONDITIONAL_FIRE_AURAS = Set.of(
            "arena:molten_skull_rose_head",
            "arena:obsidian_rose_talisman",
            "arena:lava_waders_feet",
            "arena:terraspark_boots_feet"
    );

    private VictimHitAbilityCalculator() {}

    public static Outcome calculate(Set<String> activeOwnerKeys) {
        return calculate(activeOwnerKeys, false);
    }

    public static Outcome calculate(Set<String> activeOwnerKeys, boolean attackerPresent) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        boolean igniteNearby = (attackerPresent && owners.contains(SKULL_ROSE))
                || UNCONDITIONAL_FIRE_AURAS.stream().anyMatch(owners::contains);
        return new Outcome(
                owners.contains(BLAZE_SKULL_MASK),
                owners.contains(REGENERATION_NECKLACE),
                igniteNearby,
                attackerPresent && owners.contains("arena:frozen_shield_charm"),
                attackerPresent && owners.contains("arena:end_of_the_time_charm"),
                attackerPresent && owners.contains("arena:sculk_belt_body"),
                owners.contains(AMBAR_TOTEM)
        );
    }

    public record Outcome(
            boolean igniteAttacker,
            boolean grantSpeedToVictim,
            boolean igniteNearbyEntities,
            boolean applyFrozenShieldSlow,
            boolean applyEndOfTimeSlow,
            boolean applySculkBeltAura,
            boolean grantHealthBoost
    ) {}
}
