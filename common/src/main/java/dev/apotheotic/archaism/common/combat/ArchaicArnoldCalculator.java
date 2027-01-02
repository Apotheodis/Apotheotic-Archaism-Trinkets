package dev.apotheotic.archaism.common.combat;

import java.util.Set;

/** Source script parameters for the Archaic Arnold Charm death-mark pulse. */
public final class ArchaicArnoldCalculator {
    public static final String OWNER_KEY = "arena:archaic_arnold_archaiccharm";
    public static final int INTERVAL_TICKS = 60;
    public static final double HEALTH_THRESHOLD = 20.0D;
    public static final double HIGH_HEALTH_DAMAGE = 2.0D;
    public static final double LOW_HEALTH_DAMAGE = 1.0D;
    public static final float SOUND_VOLUME = 0.3F;
    public static final float SOUND_PITCH = 0.4F;
    public static final double PARTICLE_Y_OFFSET = 0.1D;

    private ArchaicArnoldCalculator() {}

    public static boolean shouldPulse(Set<String> activeOwnerKeys, long gameTime) {
        return activeOwnerKeys != null
                && activeOwnerKeys.contains(OWNER_KEY)
                && gameTime > 0
                && Math.floorMod(gameTime, INTERVAL_TICKS) == 0;
    }

    public static double damageForCurrentHealth(double currentHealth) {
        return currentHealth >= HEALTH_THRESHOLD ? HIGH_HEALTH_DAMAGE : LOW_HEALTH_DAMAGE;
    }
}
