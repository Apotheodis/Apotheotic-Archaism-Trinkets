package dev.apotheotic.archaism.common.movement;

import java.util.Set;

/**
 * Resolves the source-scaled dash impulse from the player's current horizontal
 * velocity. A zero horizontal velocity produces no horizontal impulse but still
 * preserves the configured vertical impulse and consumes the valid dash use.
 */
public final class DashImpulseCalculator {
    private DashImpulseCalculator() {}

    public static Result resolve(Set<String> activeOwnerKeys, int usedDashes,
                                 boolean falling, boolean cursedActive,
                                 double velocityX, double velocityZ) {
        if (!Double.isFinite(velocityX) || !Double.isFinite(velocityZ)) {
            throw new IllegalArgumentException("velocity must be finite");
        }
        ExtraJumpCalculator.Attempt attempt = ExtraJumpCalculator.resolveDash(
                activeOwnerKeys, usedDashes, falling, cursedActive, velocityX, velocityZ);
        if (!attempt.allowed()) return Result.denied(attempt.denial());

        double speed = Math.hypot(velocityX, velocityZ);
        double scale = attempt.use().horizontalScale();
        return new Result(true, ExtraJumpCalculator.Denial.NONE,
                velocityX * scale,
                attempt.verticalKnockback(),
                velocityZ * scale,
                attempt.nextUsedCount(),
                attempt.use().ownerKey());
    }

    public record Result(boolean allowed, ExtraJumpCalculator.Denial denial,
                         double impulseX, double impulseY, double impulseZ,
                         int nextUsedCount, String ownerKey) {
        private static Result denied(ExtraJumpCalculator.Denial reason) {
            return new Result(false, reason, 0.0D, 0.0D, 0.0D, -1, null);
        }
    }
}
