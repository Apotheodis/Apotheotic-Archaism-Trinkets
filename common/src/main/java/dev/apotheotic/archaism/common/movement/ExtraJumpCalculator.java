package dev.apotheotic.archaism.common.movement;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Deterministic translation of the 25 Bedrock jumpConfigs in masks.js.
 *
 * <p>Bedrock uses the same jump-button event for both extraDash and extraJumps.
 * The category is retained as source metadata; both consume one ordered use.
 */
public final class ExtraJumpCalculator {
    private static final double DEFAULT_JUMP_SCALE = Math.sqrt(2.0D);
    private static final List<AbilityConfig> CONFIGS = List.of(
            config("arena:fallen_feather_talisman", AbilityType.DASH, 1, 0.35D, 4.3D),
            config("arena:fallen_angel_mask_face", AbilityType.DASH, 3, 0.35D, 4.3D),
            config("arena:fox_mask_face", AbilityType.DASH, 1, 0.65D, 4.3D),
            config("arena:archaic_marble_wings_archaiccharm", AbilityType.JUMP, 3, 1.25D, DEFAULT_JUMP_SCALE),
            config("arena:fallen_wings_archaiccharm", AbilityType.JUMP, 3, 1.25D, DEFAULT_JUMP_SCALE),
            config("arena:archaic_hemlock_wings_archaiccharm", AbilityType.JUMP, 4, 1.2D, DEFAULT_JUMP_SCALE),
            config("arena:cat_mask_face", AbilityType.JUMP, 1, 1.0D, DEFAULT_JUMP_SCALE),
            config("arena:angelic_mask_face", AbilityType.JUMP, 3, 0.6D, DEFAULT_JUMP_SCALE),
            config("arena:alylicia_doll_doll", AbilityType.JUMP, 1, 0.65D, DEFAULT_JUMP_SCALE),
            config("arena:sweet_dreams_pendant_necklace", AbilityType.JUMP, 1, 0.65D, DEFAULT_JUMP_SCALE),
            config("arena:nights_devouring_mask_face", AbilityType.JUMP, 1, 0.6D, DEFAULT_JUMP_SCALE),
            config("eu:little_cloud_talisman", AbilityType.JUMP, 1, 0.65D, DEFAULT_JUMP_SCALE),
            config("ip:camel_pet_amulet", AbilityType.DASH, 1, 0.35D, 5.3D),
            config("arena:terraspark_boots_feet", AbilityType.DASH, 3, 0.8D, 4.3D),
            config("arena:lightning_boots_feet", AbilityType.DASH, 1, 0.35D, 5.3D),
            config("arena:frostspark_boots_feet", AbilityType.DASH, 1, 0.35D, 5.3D),
            config("arena:hermes_boots_t_feet", AbilityType.DASH, 1, 0.35D, 4.3D),
            config("arena:spectre_boots_feet", AbilityType.DASH, 1, 0.65D, 4.3D),
            config("arena:fairy_boots_feet", AbilityType.DASH, 1, 0.65D, 4.3D),
            config("arena:rocket_boots_feet", AbilityType.JUMP, 1, 0.65D, DEFAULT_JUMP_SCALE),
            config("mnra_cata:astro_jelly_in_a_bottle_amulet", AbilityType.JUMP, 1, 0.85D, DEFAULT_JUMP_SCALE),
            config("arena:cloud_in_a_bottle_talisman", AbilityType.JUMP, 1, 0.65D, DEFAULT_JUMP_SCALE),
            config("twm:cloud_steps_boots_feet", AbilityType.JUMP, 1, 0.65D, DEFAULT_JUMP_SCALE),
            config("twm:strong_celestial_ring_witherring", AbilityType.JUMP, 2, 0.65D, DEFAULT_JUMP_SCALE),
            config("twm:strong_celestial_ring_witherringdown", AbilityType.JUMP, 2, 0.65D, DEFAULT_JUMP_SCALE)
    );

    private ExtraJumpCalculator() {}

    private static AbilityConfig config(String owner, AbilityType type, int maxUses,
                                        double verticalKnockback, double horizontalScale) {
        return new AbilityConfig(owner, type, maxUses, verticalKnockback, horizontalScale);
    }

    /** Ordered uses exactly as the Bedrock script constructs its jumpList. */
    public static List<AbilityUse> buildSequence(Set<String> activeOwnerKeys) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        List<AbilityUse> sequence = new ArrayList<>();
        for (AbilityConfig config : CONFIGS) {
            if (!owners.contains(config.ownerKey())) continue;
            for (int i = 0; i < config.maxUses(); i++) {
                sequence.add(new AbilityUse(config.ownerKey(), config.type(),
                        config.verticalKnockback(), config.horizontalScale(), i + 1));
            }
        }
        return List.copyOf(sequence);
    }

    /** Builds an ordered, independent use sequence for one input channel. */
    public static List<AbilityUse> buildSequence(Set<String> activeOwnerKeys, AbilityType type) {
        if (type == null) throw new IllegalArgumentException("type cannot be null");
        return buildSequence(activeOwnerKeys).stream()
                .filter(use -> use.type() == type)
                .toList();
    }

    /** Resolves a dash-key press. Dash charges are independent from extra jumps. */
    public static Attempt resolveDash(Set<String> activeOwnerKeys, int usedDashes,
                                      boolean falling, boolean cursedActive,
                                      double velocityX, double velocityZ) {
        return resolveTyped(activeOwnerKeys, AbilityType.DASH, usedDashes, falling,
                cursedActive, velocityX, velocityZ);
    }

    /** Resolves an ordinary jump-button press. Jump charges are independent from dashes. */
    public static Attempt resolveExtraJump(Set<String> activeOwnerKeys, int usedJumps,
                                           boolean falling, boolean cursedActive,
                                           double velocityX, double velocityZ) {
        return resolveTyped(activeOwnerKeys, AbilityType.JUMP, usedJumps, falling,
                cursedActive, velocityX, velocityZ);
    }

    private static Attempt resolveTyped(Set<String> activeOwnerKeys, AbilityType type, int usedCount,
                                        boolean falling, boolean cursedActive,
                                        double velocityX, double velocityZ) {
        if (usedCount < 0) throw new IllegalArgumentException("usedCount cannot be negative");
        if (!Double.isFinite(velocityX) || !Double.isFinite(velocityZ)) {
            throw new IllegalArgumentException("velocity must be finite");
        }
        if (cursedActive) return Attempt.denied(Denial.CURSED);
        if (!falling) return Attempt.denied(Denial.NOT_FALLING);
        List<AbilityUse> sequence = buildSequence(activeOwnerKeys, type);
        if (usedCount >= sequence.size()) return Attempt.denied(Denial.NO_USES_REMAINING);
        AbilityUse use = sequence.get(usedCount);
        double horizontalSpeed = Math.sqrt(velocityX * velocityX + velocityZ * velocityZ);
        return new Attempt(true, Denial.NONE, use,
                use.horizontalScale() * horizontalSpeed,
                use.verticalKnockback(), usedCount + 1);
    }

    /**
     * Resolves one airborne jump-button press. The server should call this only
     * after validating the player and then persist nextUsedCount.
     */
    public static Attempt resolve(Set<String> activeOwnerKeys, int usedCount,
                                  boolean falling, boolean cursedActive,
                                  double velocityX, double velocityZ) {
        if (usedCount < 0) throw new IllegalArgumentException("usedCount cannot be negative");
        if (!Double.isFinite(velocityX) || !Double.isFinite(velocityZ)) {
            throw new IllegalArgumentException("velocity must be finite");
        }
        if (cursedActive) return Attempt.denied(Denial.CURSED);
        if (!falling) return Attempt.denied(Denial.NOT_FALLING);
        List<AbilityUse> sequence = buildSequence(activeOwnerKeys);
        if (usedCount >= sequence.size()) return Attempt.denied(Denial.NO_USES_REMAINING);
        AbilityUse use = sequence.get(usedCount);
        double horizontalSpeed = Math.sqrt(velocityX * velocityX + velocityZ * velocityZ);
        return new Attempt(true, Denial.NONE, use,
                use.horizontalScale() * horizontalSpeed,
                use.verticalKnockback(), usedCount + 1);
    }

    /** Bedrock resets the use counter whenever the player is grounded. */
    public static int resetIfGrounded(int usedCount, boolean onGround) {
        if (usedCount < 0) throw new IllegalArgumentException("usedCount cannot be negative");
        return onGround ? 0 : usedCount;
    }

    public static int totalUses(Set<String> activeOwnerKeys) {
        return buildSequence(activeOwnerKeys).size();
    }

    public static int configuredOwnerCount() {
        return CONFIGS.size();
    }

    public enum AbilityType { DASH, JUMP }
    public enum Denial { NONE, CURSED, NOT_FALLING, NO_USES_REMAINING, NO_DIRECTION }

    public record AbilityConfig(String ownerKey, AbilityType type, int maxUses,
                                double verticalKnockback, double horizontalScale) {
        public AbilityConfig {
            if (ownerKey == null || ownerKey.isBlank() || type == null || maxUses < 1
                    || !Double.isFinite(verticalKnockback) || verticalKnockback < 0.0D
                    || !Double.isFinite(horizontalScale) || horizontalScale <= 0.0D) {
                throw new IllegalArgumentException("Invalid movement ability config");
            }
        }
    }

    public record AbilityUse(String ownerKey, AbilityType type, double verticalKnockback,
                             double horizontalScale, int useIndex) {}

    public record Attempt(boolean allowed, Denial denial, AbilityUse use,
                          double horizontalKnockback, double verticalKnockback,
                          int nextUsedCount) {
        private static Attempt denied(Denial reason) {
            return new Attempt(false, reason, null, 0.0D, 0.0D, -1);
        }
    }
}
