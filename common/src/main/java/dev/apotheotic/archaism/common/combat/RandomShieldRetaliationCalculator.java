package dev.apotheotic.archaism.common.combat;

import java.util.Set;

/**
 * Deterministic evaluation of source shield/amulet proc rules.
 * Platform code supplies one-based 1..100 rolls in original script evaluation order.
 */
public final class RandomShieldRetaliationCalculator {
    private static final String BLESSED_SHIELD = "arena:archaic_blessed_shield_archaiccharm";
    private static final String HEMLOCK_SHIELD = "arena:archaic_hemlock_shield_archaiccharm";
    private static final String BEDROCK_AMULET = "g:bedrock_amulet_amulet";
    private static final String CURSED_SHIELD = "arena:cursed_shield_archaiccharm";

    private RandomShieldRetaliationCalculator() {}

    public static Outcome calculate(
            Set<String> activeOwnerKeys,
            boolean offhandIsShield,
            boolean attackerIsPlayer,
            int blessedShieldRoll,
            int hemlockShieldRoll,
            int bedrockAmuletRoll,
            int cursedShieldRoll
    ) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        double multiplier = 0.0D;
        double flatDamage = 0.0D;
        int slownessTicks = 0;
        int slownessAmplifier = 0;
        boolean slownessVisible = false;

        if (owners.contains(BLESSED_SHIELD) && isSuccessfulRoll(blessedShieldRoll, 15) && offhandIsShield) {
            flatDamage += 10.0D;
        }
        if (owners.contains(HEMLOCK_SHIELD) && isSuccessfulRoll(hemlockShieldRoll, 15) && offhandIsShield) {
            flatDamage += 12.0D;
        }
        if (owners.contains(BEDROCK_AMULET) && isSuccessfulRoll(bedrockAmuletRoll, 20)) {
            multiplier += 0.8D;
        }
        if (attackerIsPlayer && owners.contains(CURSED_SHIELD)
                && isSuccessfulRoll(cursedShieldRoll, 15) && offhandIsShield) {
            flatDamage += 15.0D;
            slownessTicks = 100;
            slownessAmplifier = 1;
            slownessVisible = true;
        }

        if (multiplier == 0.0D && flatDamage == 0.0D && slownessTicks == 0) return Outcome.NONE;
        return new Outcome(multiplier, flatDamage, slownessTicks, slownessAmplifier, slownessVisible);
    }

    private static boolean isSuccessfulRoll(int oneBasedRoll, int chancePercent) {
        return oneBasedRoll >= 1 && oneBasedRoll <= chancePercent;
    }

    public record Outcome(
            double damageMultiplier,
            double flatDamage,
            int attackerSlownessTicks,
            int attackerSlownessAmplifier,
            boolean attackerSlownessVisible
    ) {
        public static final Outcome NONE = new Outcome(0.0D, 0.0D, 0, 0, false);
    }
}
