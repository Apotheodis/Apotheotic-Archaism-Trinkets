package dev.apotheotic.archaism.common.combat;

/** Source-derived ranged/melee spawn profile for the Nether Skeleton (Piglin runtime). */
public final class StaffPiglinSummonCalculator {
    public static final double BASE_MOVEMENT_SPEED = 0.35D;
    public static final int BASE_MELEE_DAMAGE = 5;
    public static final int RANGED_ATTACK_RADIUS = 8;
    public static final int RANGED_ATTACK_MIN_RADIUS = 4;
    public static final int RANGED_INTERVAL_TICKS = 20;
    public static final double RANGED_BASE_SPEED_MULTIPLIER = 1.0D;
    public static final double RANGED_SPEED_PER_BONUS = 0.05D;

    private StaffPiglinSummonCalculator() {}

    /** Bedrock entity_spawned uses two equally weighted spawn_adult variants. */
    public static CombatStyle resolveSpawnStyle(boolean rangedRoll) {
        return rangedRoll ? CombatStyle.RANGED : CombatStyle.MELEE;
    }

    public static int meleeDamage(int meleeBonus) {
        return BASE_MELEE_DAMAGE + clampBonus(meleeBonus);
    }

    /** Persist the source ranged-bonus tier on each spawned Piglin. */
    public static String rangedBonusTag(int rangedBonus) {
        return "archaism:piglin_ranged_bonus_" + clampBonus(rangedBonus);
    }

    /**
     * Source ranged_attack uses both attack_radius_min and attack_radius.
     * The target must be inside the outer radius but beyond the inner radius.
     */
    public static boolean canAcquireRangedTarget(double distanceSquared, int rangedBonus) {
        int minimum = rangedMinimumAttackRadius(rangedBonus);
        return distanceSquared >= minimum * minimum
                && distanceSquared <= RANGED_ATTACK_RADIUS * RANGED_ATTACK_RADIUS;
    }

    public static int rangedBonusFromTagSuffix(String suffix) {
        try {
            return clampBonus(Integer.parseInt(suffix));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    /** Source ranged+1..+10 groups increase the ranged goal's speed multiplier by 0.05 each. */
    public static double rangedSpeedMultiplier(int rangedBonus) {
        return RANGED_BASE_SPEED_MULTIPLIER + clampBonus(rangedBonus) * RANGED_SPEED_PER_BONUS;
    }

    /** Source ranged+N groups step the minimum attack radius from 4 to 8 in four increments. */
    public static int rangedMinimumAttackRadius(int rangedBonus) {
        int bonus = clampBonus(rangedBonus);
        return RANGED_ATTACK_MIN_RADIUS + (bonus == 0 ? 0 : (bonus - 1) / 2);
    }

    private static int clampBonus(int bonus) {
        return Math.max(0, Math.min(10, bonus));
    }

    public enum CombatStyle {
        RANGED,
        MELEE
    }
}
