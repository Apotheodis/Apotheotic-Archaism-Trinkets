package dev.apotheotic.archaism.common.combat;

/** Pure source-derived distance, damage and radial knockback rules for Supersonic. */
public final class StaffSupersonicCalculator {
    public static final double MINIMUM_TARGET_DISTANCE = 1.0D;
    public static final double MAXIMUM_TARGET_DISTANCE = 5.5D;
    public static final float MAGIC_DAMAGE = 14.0F;
    public static final double VERTICAL_KNOCKBACK = 0.45D;

    private StaffSupersonicCalculator() {}

    /** The Bedrock query uses a spherical minDistance=1/maxDistance=5.5 aura. */
    public static boolean isWithinAura(double distanceSquared) {
        return Double.isFinite(distanceSquared)
                && distanceSquared >= MINIMUM_TARGET_DISTANCE * MINIMUM_TARGET_DISTANCE
                && distanceSquared <= MAXIMUM_TARGET_DISTANCE * MAXIMUM_TARGET_DISTANCE;
    }

    /**
     * Source knockback uses horizontal distance only. A zero horizontal vector has
     * an effective distance of one but retains a zero direction vector.
     */
    public static Knockback calculateKnockback(double deltaX, double deltaZ, int amplifierBonus) {
        if (!Double.isFinite(deltaX) || !Double.isFinite(deltaZ)) {
            return new Knockback(0.0D, 0.0D, 1.0D, VERTICAL_KNOCKBACK);
        }
        double distance = Math.hypot(deltaX, deltaZ);
        if (distance == 0.0D) distance = 1.0D;
        double nx = deltaX / distance;
        double nz = deltaZ / distance;
        double strength = Math.max(1.0D, 4.0D + Math.max(0, amplifierBonus) - distance);
        return new Knockback(nx, nz, strength, VERTICAL_KNOCKBACK);
    }

    public record Knockback(double directionX, double directionZ, double strength, double verticalStrength) {}
}
