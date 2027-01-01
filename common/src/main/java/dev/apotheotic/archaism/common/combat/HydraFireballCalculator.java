package dev.apotheotic.archaism.common.combat;

/** Source-derived parameters for hydra:fire_ball and the staff Fireball cast. */
public final class HydraFireballCalculator {
    public static final String SOURCE_ENTITY_ID = "hydra:fire_ball";
    public static final int STAFF_CAST_DELAY_TICKS = 10;
    public static final double PROJECTILE_SPEED = 2.0D;
    public static final double FORWARD_OFFSET = 1.0D;
    public static final double GRAVITY = 0.005D;
    public static final double INERTIA = 1.0D;
    public static final double LIQUID_INERTIA = 1.0D;
    public static final int EXPLOSION_POWER = 3;
    public static final boolean CAUSES_FIRE = true;
    public static final boolean FIRE_AFFECTED_BY_MOB_GRIEFING = true;
    public static final boolean BLOCK_BREAK_REQUIRES_MOB_GRIEFING = true;
    public static final double COLLISION_WIDTH = 0.31D;
    public static final double COLLISION_HEIGHT = 0.31D;

    private HydraFireballCalculator() {}

    public static double launchComponent(double normalizedViewComponent) {
        return normalizedViewComponent * PROJECTILE_SPEED;
    }

    /** Bedrock projectile spawn offset, applied along the normalized look vector. */
    public static double forwardOffsetComponent(double normalizedViewComponent) {
        return normalizedViewComponent * FORWARD_OFFSET;
    }

    public static boolean shouldCreateFire(boolean mobGriefing) {
        return CAUSES_FIRE && (!FIRE_AFFECTED_BY_MOB_GRIEFING || mobGriefing);
    }

    public static boolean shouldBreakBlocks(boolean mobGriefing) {
        return !BLOCK_BREAK_REQUIRES_MOB_GRIEFING || mobGriefing;
    }
}
