package dev.apotheotic.archaism.common.combat;

/** Source-backed values for the 30-second Infernal Heart staff aura (mode27). */
public final class StaffInfernalChargeCalculator {
    public static final int BASE_COOLDOWN_TICKS = 1600;
    public static final int CAST_DELAY_TICKS = 7;
    public static final int ACTIVE_DURATION_TICKS = 600;
    public static final double MINIMUM_RADIUS = 1.0D;
    public static final double MAXIMUM_RADIUS = 5.0D;
    public static final double MINIMUM_DISTANCE_SQUARED = MINIMUM_RADIUS * MINIMUM_RADIUS;
    public static final double MAXIMUM_DISTANCE_SQUARED = MAXIMUM_RADIUS * MAXIMUM_RADIUS;
    public static final float DAMAGE_PER_TICK = 1.0F;
    public static final int FIRE_DURATION_TICKS = 100;
    public static final int DAMAGE_INTERVAL_TICKS = 60;
    public static final float LIFE_STEAL_FRACTION = 0.1F;

    private StaffInfernalChargeCalculator() {}

    public static boolean isTargetInRange(double distanceSquared) {
        return Double.isFinite(distanceSquared)
                && distanceSquared >= MINIMUM_DISTANCE_SQUARED
                && distanceSquared <= MAXIMUM_DISTANCE_SQUARED;
    }

    /** Source LIFE_STEAL_TAGS adds ten percent of the damage actually applied. */
    public static float calculateLifeStealHealing(float appliedDamage) {
        if (!Float.isFinite(appliedDamage) || appliedDamage <= 0.0F) return 0.0F;
        return appliedDamage * LIFE_STEAL_FRACTION;
    }

    public static long expiryTick(long startTick) {
        return startTick + ACTIVE_DURATION_TICKS;
    }

    public static long firstDamageTick(long activationTick) {
        return activationTick + DAMAGE_INTERVAL_TICKS;
    }

    public static long nextDamageTick(long damageTick) {
        return damageTick + DAMAGE_INTERVAL_TICKS;
    }
}
