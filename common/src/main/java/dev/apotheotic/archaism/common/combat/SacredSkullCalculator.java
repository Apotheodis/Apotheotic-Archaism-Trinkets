package dev.apotheotic.archaism.common.combat;

/** Deterministic rules for the Sacred Skull's stored offensive and defensive procs. */
public final class SacredSkullCalculator {
    private SacredSkullCalculator() {}

    /**
     * Bedrock's offensive handler rolls a 1..100 value and succeeds at 20 or less.
     * The stored charge is consumed only on success.
     */
    public static OffensiveOutcome offensive(boolean storedCharge, int roll1To100) {
        validateRoll(roll1To100);
        boolean triggered = storedCharge && roll1To100 <= 20;
        return new OffensiveOutcome(triggered ? 1.0D : 0.0D, triggered);
    }

    /**
     * Bedrock's defensive after-hurt handler has a 30% chance to heal the wearer
     * for the incoming damage and reflect the same amount to a direct attacker.
     * It does not consume the stored offensive charge.
     */
    public static boolean defensive(boolean storedCharge, boolean directEntityAttacker, int roll1To100) {
        validateRoll(roll1To100);
        return storedCharge && directEntityAttacker && roll1To100 <= 30;
    }

    private static void validateRoll(int roll) {
        if (roll < 1 || roll > 100) throw new IllegalArgumentException("roll must be between 1 and 100");
    }

    public record OffensiveOutcome(double criticalMultiplierBonus, boolean consumeStoredCharge) {}
}
