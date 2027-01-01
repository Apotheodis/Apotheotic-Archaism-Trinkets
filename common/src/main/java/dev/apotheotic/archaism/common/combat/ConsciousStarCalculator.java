package dev.apotheotic.archaism.common.combat;

import java.util.Set;

/**
 * Resolves the source-defined active ability of the Conscious Star charm.
 *
 * The original Bedrock action is activated by using an item while sneaking with
 * the charm equipped. It costs ten XP levels, affects entities between one and
 * seven blocks away, and applies a 400-tick recast lock.
 */
public final class ConsciousStarCalculator {
    public static final String OWNER_KEY = "arena:conscious_star_archaiccharm";
    public static final String COOLDOWN_KEY = "archaism:conscious_star_cooldown_until";
    public static final int EXPERIENCE_LEVEL_COST = 10;
    public static final int COOLDOWN_TICKS = 400;
    public static final int DAMAGE = 10;
    public static final double MINIMUM_TARGET_DISTANCE = 1.0D;
    public static final double MAXIMUM_TARGET_DISTANCE = 7.0D;
    public static final double HORIZONTAL_KNOCKBACK = 2.0D;
    public static final double VERTICAL_KNOCKBACK = 0.5D;

    private ConsciousStarCalculator() {}

    public static Result resolve(
            Set<String> activeOwnerKeys,
            boolean sneaking,
            boolean hasMainHandItem,
            int experienceLevels,
            long currentTick,
            double cooldownUntilTick
    ) {
        if (!activeOwnerKeys.contains(OWNER_KEY)) return denied(Denial.NOT_EQUIPPED);
        if (!sneaking) return denied(Denial.NOT_SNEAKING);
        if (!hasMainHandItem) return denied(Denial.EMPTY_MAIN_HAND);
        if (!Double.isFinite(cooldownUntilTick)) cooldownUntilTick = 0.0D;
        if (cooldownUntilTick > currentTick) return denied(Denial.COOLDOWN);
        if (experienceLevels < EXPERIENCE_LEVEL_COST) return denied(Denial.INSUFFICIENT_EXPERIENCE);

        return new Result(
                true,
                Denial.NONE,
                EXPERIENCE_LEVEL_COST,
                COOLDOWN_TICKS,
                currentTick + COOLDOWN_TICKS
        );
    }

    private static Result denied(Denial denial) {
        return new Result(false, denial, 0, 0, -1L);
    }

    public enum Denial {
        NONE,
        NOT_EQUIPPED,
        NOT_SNEAKING,
        EMPTY_MAIN_HAND,
        COOLDOWN,
        INSUFFICIENT_EXPERIENCE
    }

    public record Result(
            boolean allowed,
            Denial denial,
            int experienceLevelCost,
            int cooldownTicks,
            long cooldownUntilTick
    ) {}
}
