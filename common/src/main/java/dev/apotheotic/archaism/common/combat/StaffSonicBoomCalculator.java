package dev.apotheotic.archaism.common.combat;

import java.util.Set;

/** Source-derived radius, damage, duration and knockback rules for staff Supersonic. */
public final class StaffSonicBoomCalculator {
    public static final int BASE_COOLDOWN_TICKS = 600;
    public static final int CAST_DELAY_TICKS = 10;
    public static final double MINIMUM_TARGET_DISTANCE = 1.0D;
    public static final double MAXIMUM_TARGET_DISTANCE = 5.5D;
    public static final double MAXIMUM_TARGET_DISTANCE_SQUARED =
            MAXIMUM_TARGET_DISTANCE * MAXIMUM_TARGET_DISTANCE;
    public static final float MAGIC_DAMAGE = 14.0F;
    public static final int BASE_EFFECT_DURATION_TICKS = 60;
    public static final int BASE_EFFECT_AMPLIFIER = 1;
    public static final double BASE_KNOCKBACK_STRENGTH = 4.0D;
    public static final double VERTICAL_KNOCKBACK_STRENGTH = 0.45D;
    private static final String DURATION_ENGINE_OWNER = "arena:spell_duration_engine_amulet";

    private StaffSonicBoomCalculator() {}

    /** Bedrock selects a spherical shell from one to 5.5 blocks from the caster. */
    public static boolean isWithinRange(double distanceSquared) {
        return Double.isFinite(distanceSquared)
                && distanceSquared >= MINIMUM_TARGET_DISTANCE * MINIMUM_TARGET_DISTANCE
                && distanceSquared <= MAXIMUM_TARGET_DISTANCE_SQUARED;
    }

    public static int effectDurationTicks(Set<String> activeOwnerKeys) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        double multiplier = owners.contains(DURATION_ENGINE_OWNER) ? 1.2D : 1.0D;
        return (int) Math.floor(BASE_EFFECT_DURATION_TICKS * multiplier);
    }

    public static int effectAmplifier(Set<String> activeOwnerKeys) {
        return BASE_EFFECT_AMPLIFIER + StaffAbilityCalculator.calculateAmplifierBonus(activeOwnerKeys);
    }

    /** Horizontal impulse uses the source's horizontal distance, not the 3D target distance. */
    public static Knockback resolveKnockback(double deltaX, double deltaZ, int amplifierBonus) {
        if (!Double.isFinite(deltaX) || !Double.isFinite(deltaZ)) {
            return new Knockback(0.0D, 0.0D);
        }
        double distance = Math.hypot(deltaX, deltaZ);
        if (distance <= 1.0E-9D) return new Knockback(0.0D, 0.0D);
        double strength = Math.max(1.0D,
                BASE_KNOCKBACK_STRENGTH + Math.max(0, amplifierBonus) - distance);
        return new Knockback(deltaX / distance * strength, deltaZ / distance * strength);
    }

    public record Knockback(double x, double z) {}
}
