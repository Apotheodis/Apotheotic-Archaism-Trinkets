package dev.apotheotic.archaism.common.movement;

import java.util.Set;

/**
 * Resolves the horizontal impulse for the dedicated dash input.
 *
 * <p>The server supplies the player's current horizontal velocity and view
 * direction. Existing momentum determines the dash direction when present;
 * otherwise the horizontal view direction is used. The source-configured
 * horizontal scale is preserved and no client-supplied force is trusted.
 */
public final class DashImpulseCalculator {
    private static final double DIRECTION_EPSILON_SQUARED = 1.0E-8D;

    private DashImpulseCalculator() {}

    public static Result resolve(Set<String> activeOwnerKeys, int usedDashes,
                                 boolean falling, boolean cursedActive,
                                 double velocityX, double velocityZ,
                                 double lookX, double lookZ) {
        requireFinite(velocityX, "velocityX");
        requireFinite(velocityZ, "velocityZ");
        requireFinite(lookX, "lookX");
        requireFinite(lookZ, "lookZ");

        ExtraJumpCalculator.Attempt attempt = ExtraJumpCalculator.resolveDash(
                activeOwnerKeys, usedDashes, falling, cursedActive, velocityX, velocityZ);
        if (!attempt.allowed()) return Result.denied(attempt.denial());

        double directionX = velocityX;
        double directionZ = velocityZ;
        double directionLengthSquared = directionX * directionX + directionZ * directionZ;
        if (directionLengthSquared <= DIRECTION_EPSILON_SQUARED) {
            directionX = lookX;
            directionZ = lookZ;
            directionLengthSquared = directionX * directionX + directionZ * directionZ;
        }
        if (directionLengthSquared <= DIRECTION_EPSILON_SQUARED) {
            return Result.denied(ExtraJumpCalculator.Denial.NO_DIRECTION);
        }

        double inverseLength = 1.0D / Math.sqrt(directionLengthSquared);
        double magnitude = attempt.horizontalKnockback();
        return new Result(true, ExtraJumpCalculator.Denial.NONE,
                directionX * inverseLength * magnitude,
                attempt.verticalKnockback(),
                directionZ * inverseLength * magnitude,
                attempt.nextUsedCount(),
                attempt.use().ownerKey());
    }

    private static void requireFinite(double value, String name) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException(name + " must be finite");
    }

    public record Result(boolean allowed, ExtraJumpCalculator.Denial denial,
                         double impulseX, double impulseY, double impulseZ,
                         int nextUsedCount, String ownerKey) {
        private static Result denied(ExtraJumpCalculator.Denial reason) {
            return new Result(false, reason, 0.0D, 0.0D, 0.0D, -1, null);
        }
    }
}
