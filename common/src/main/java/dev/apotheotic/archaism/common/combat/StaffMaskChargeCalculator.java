package dev.apotheotic.archaism.common.combat;

/** Source-backed timing and combat modifiers for staff mode 26 (Gigantism). */
public final class StaffMaskChargeCalculator {
    public static final String OWNER_KEY = "arena:fallen_marble_mask_face";
    public static final String ACTIVE_TAG = "arena:mask_charged";
    public static final String EXPIRY_KEY = "archaism:mask_charge_until";

    public static final int BASE_COOLDOWN_TICKS = 2400;
    public static final int CAST_DELAY_TICKS = 7;
    public static final int ACTIVE_DURATION_TICKS = 1200;
    public static final int STRENGTH_AMPLIFIER_LEVEL = 2;
    public static final int STRENGTH_DURATION_TICKS = 330;
    public static final double OUTGOING_DAMAGE_BONUS = 0.15D;
    public static final double ATTACK_KNOCKBACK_BONUS = 0.18D;

    private StaffMaskChargeCalculator() {}

    public static long expiryTick(long activationTick) {
        if (activationTick > Long.MAX_VALUE - ACTIVE_DURATION_TICKS) return Long.MAX_VALUE;
        return activationTick + ACTIVE_DURATION_TICKS;
    }

    public static boolean isActive(long currentTick, double expiresAtTick) {
        return Double.isFinite(expiresAtTick) && expiresAtTick > currentTick;
    }
}
