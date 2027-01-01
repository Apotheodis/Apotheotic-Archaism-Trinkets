package dev.apotheotic.archaism.common.combat;

/** Pure source-derived bounds and health math shared by area staff abilities. */
public final class StaffAuraCalculator {
    public static final double MINIMUM_AURA_DISTANCE = 1.0D;
    public static final double MAXIMUM_AURA_DISTANCE = 7.0D;
    public static final double MAXIMUM_AURA_DISTANCE_SQUARED =
            MAXIMUM_AURA_DISTANCE * MAXIMUM_AURA_DISTANCE;
    public static final float LIFESTEAL_DAMAGE = 2.0F;
    public static final int SACRED_AURA_REGENERATION_DURATION_TICKS = 60;
    public static final int SACRED_AURA_REGENERATION_AMPLIFIER = 2;
    public static final float SACRED_AURA_UNDEAD_DAMAGE = 6.0F;

    private StaffAuraCalculator() {}

    /** Bedrock getEntitiesInAura uses a spherical minDistance=1/maxDistance=7 query. */
    public static boolean isWithinAura(double distanceSquared) {
        return Double.isFinite(distanceSquared)
                && distanceSquared >= MINIMUM_AURA_DISTANCE * MINIMUM_AURA_DISTANCE
                && distanceSquared <= MAXIMUM_AURA_DISTANCE_SQUARED;
    }

    /** Returns one health point per eligible target, clamped to the player's available health. */
    public static float calculateHealingAmount(float currentHealth, float maximumHealth, int eligibleTargets) {
        if (!Float.isFinite(currentHealth) || !Float.isFinite(maximumHealth)
                || maximumHealth <= 0.0F || eligibleTargets <= 0) {
            return 0.0F;
        }
        float missingHealth = Math.max(0.0F, maximumHealth - currentHealth);
        return Math.min(missingHealth, (float) eligibleTargets);
    }

    /** Source places its downward ray origin 0.9 blocks above each target's entity position. */
    public static double fangRayStartY(double targetY) {
        return Double.isFinite(targetY) ? targetY + 0.9D : Double.NaN;
    }
}
