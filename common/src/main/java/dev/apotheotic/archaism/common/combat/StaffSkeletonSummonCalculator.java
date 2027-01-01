package dev.apotheotic.archaism.common.combat;

/** Source-derived mode7 summon timing and dimension/time variant selection. */
public final class StaffSkeletonSummonCalculator {
    public static final int BASE_COUNT = 4;
    public static final int BASE_COOLDOWN_TICKS = 1200;
    public static final int CAST_DELAY_TICKS = 15;
    public static final int INITIAL_SLOWNESS_TICKS = 30;
    public static final int INITIAL_SLOWNESS_AMPLIFIER = 10;
    public static final double PARCHED_MOVEMENT_SPEED = 0.26D;

    private StaffSkeletonSummonCalculator() {}

    public static SourceVariant resolveVariant(String dimensionId, long timeOfDay) {
        if ("minecraft:the_nether".equals(dimensionId)) return SourceVariant.SKELETON_PIGLIN;
        if ("minecraft:the_end".equals(dimensionId)) return SourceVariant.STRAY;
        if ("minecraft:overworld".equals(dimensionId)) {
            return Math.floorMod(timeOfDay, 24000L) >= 12000L
                    ? SourceVariant.SKELETON : SourceVariant.PARCHED;
        }
        return SourceVariant.SKELETON;
    }

    /**
     * Source ranged intervals are expressed in seconds. Skeleton and Stray
     * have distinct base maximum intervals. Minecraft's native bow goal accepts
     * one fixed tick interval, so use the midpoint as a deterministic approximation.
     */
    public static int rangedAttackIntervalTicks(SourceVariant variant, int rangedBonus) {
        int level = Math.max(0, Math.min(10, rangedBonus));
        double seconds;
        if (variant == SourceVariant.PARCHED) {
            double[] intervals = {2.6D, 2.5D, 2.4D, 2.3D, 2.2D, 2.1D, 2.0D, 1.9D, 1.8D, 1.7D, 1.6D};
            seconds = intervals[level];
        } else {
            double[] minimum = {0.8D, 0.8D, 0.75D, 0.70D, 0.65D, 0.60D, 0.55D, 0.50D, 0.45D, 0.40D, 0.40D};
            double[] maximum = {2.4D, 2.5D, 2.4D, 2.3D, 2.2D, 2.1D, 2.0D, 1.9D, 1.8D, 1.9D, 1.8D};
            if (variant == SourceVariant.STRAY && level == 0) {
                maximum[0] = 2.6D;
            }
            seconds = (minimum[level] + maximum[level]) / 2.0D;
        }
        return Math.max(1, (int) Math.round(seconds * 20.0D));
    }

    public static int rangedAttackRadius(SourceVariant variant, int rangedBonus) {
        int level = Math.max(0, Math.min(10, rangedBonus));
        return level >= 10 ? 18 : level >= 6 ? 17 : 16;
    }

    /** Native fallbacks are explicit approximations because the four custom source entity definitions are absent. */
    public static String javaFallbackEntityId(SourceVariant variant) {
        return switch (variant) {
            case SKELETON, PARCHED -> "minecraft:skeleton";
            case STRAY -> "minecraft:stray";
            case SKELETON_PIGLIN -> "minecraft:wither_skeleton";
        };
    }

    /** Exact Bedrock entity identifier selected by the dimension/time resolver. */
    public static String sourceEntityId(SourceVariant variant) {
        return switch (variant) {
            case SKELETON -> "arena:skeleton";
            case PARCHED -> "arena:parched";
            case STRAY -> "arena:stray";
            case SKELETON_PIGLIN -> "arena:skeleton_piglin";
        };
    }

    public enum SourceVariant {
        SKELETON,
        PARCHED,
        STRAY,
        SKELETON_PIGLIN
    }
}
