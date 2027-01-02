package dev.apotheotic.archaism.common.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Source-backed attacker-family retaliation for Sighthood Body and handshields.
 * The platform layer supplies loader-native family classification and applies
 * the resulting ignition calls and reflection damage.
 */
public final class AttackerFamilyRetaliationCalculator {
    private static final String SIGHTHOOD_BODY = "arena:sighthood_body";
    private static final String MARBLE_RIGHT = "arena:marble_handshield_gauntlet";
    private static final String MARBLE_LEFT = "arena:marble_handshield_gauntletleft";
    private static final String FALLEN_RIGHT = "arena:fallen_handshield_gauntlet";
    private static final String FALLEN_LEFT = "arena:fallen_handshield_gauntletleft";

    private AttackerFamilyRetaliationCalculator() {}

    public static Outcome calculate(Set<String> activeOwnerKeys, boolean attackerIsUndead, boolean attackerIsPlayer) {
        if (!attackerIsUndead && !attackerIsPlayer) return Outcome.NONE;
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        double flatDamage = 0.0D;
        List<Integer> fireDurations = new ArrayList<>(3);

        if (owners.contains(SIGHTHOOD_BODY)) {
            fireDurations.add(4);
        }
        if (attackerIsUndead) {
            if (owners.contains(MARBLE_RIGHT)) {
                fireDurations.add(2);
                flatDamage += 3.0D;
            }
            if (owners.contains(MARBLE_LEFT)) {
                fireDurations.add(2);
                flatDamage += 3.0D;
            }
        }
        if (attackerIsPlayer) {
            if (owners.contains(FALLEN_RIGHT)) {
                fireDurations.add(2);
                flatDamage += 3.0D;
            }
            if (owners.contains(FALLEN_LEFT)) {
                fireDurations.add(2);
                flatDamage += 3.0D;
            }
        }
        if (flatDamage == 0.0D && fireDurations.isEmpty()) return Outcome.NONE;
        return new Outcome(flatDamage, fireDurations);
    }

    public record Outcome(double flatDamage, List<Integer> fireDurations) {
        public static final Outcome NONE = new Outcome(0.0D, List.of());

        public Outcome {
            fireDurations = List.copyOf(fireDurations);
        }
    }
}
