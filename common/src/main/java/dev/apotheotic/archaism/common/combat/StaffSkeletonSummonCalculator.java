package dev.apotheotic.archaism.common.combat;

/** Source-derived mode7 summon timing and dimension/time variant selection. */
public final class StaffSkeletonSummonCalculator {
    public static final int BASE_COUNT = 4;
    public static final int BASE_COOLDOWN_TICKS = 1200;
    public static final int CAST_DELAY_TICKS = 15;
    public static final int INITIAL_SLOWNESS_TICKS = 30;
    public static final int INITIAL_SLOWNESS_AMPLIFIER = 10;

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
