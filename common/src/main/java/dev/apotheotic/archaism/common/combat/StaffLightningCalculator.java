package dev.apotheotic.archaism.common.combat;

/** Source-derived damage, range and pitch progression for Thunder Bolt staff spells. */
public final class StaffLightningCalculator {
    public static final double BASE_RANGE = 7.0D;
    public static final double RANGE_PER_AMPLIFIER_BONUS = 0.5D;
    public static final double MAX_CHAIN_RANGE = 16.0D;
    public static final double DAMAGE_DECAY = 0.85D;
    public static final double RANGE_GROWTH = 1.15D;
    public static final double PITCH_DECAY = 0.95D;

    private StaffLightningCalculator() {}

    public static Parameters initial(int level, int amplifierBonus) {
        int safeLevel = Math.max(0, level);
        int safeBonus = Math.max(0, amplifierBonus);
        return new Parameters(
                safeLevel * 3.0D + 4.0D + safeBonus * 2.0D,
                BASE_RANGE + safeBonus * RANGE_PER_AMPLIFIER_BONUS,
                1.0D
        );
    }

    public static Parameters next(Parameters previous) {
        if (previous == null) return new Parameters(0.0D, BASE_RANGE, 1.0D);
        return new Parameters(
                previous.damage() * DAMAGE_DECAY,
                Math.min(previous.range() * RANGE_GROWTH, MAX_CHAIN_RANGE),
                previous.pitch() * PITCH_DECAY
        );
    }

    public static boolean shouldContinue(double damage) {
        return Double.isFinite(damage) && damage >= 1.0D;
    }

    public static boolean isWithinRange(double distanceSquared, double maximumRange) {
        if (!Double.isFinite(distanceSquared) || !Double.isFinite(maximumRange) || maximumRange < 1.0D) {
            return false;
        }
        return distanceSquared >= 1.0D && distanceSquared <= maximumRange * maximumRange;
    }

    public record Parameters(double damage, double range, double pitch) {}
}
