package dev.apotheotic.archaism.common.combat;

import java.util.Set;

/** Source-specific Resistance duration; unlike most staff spells, this mode has no amplifier bonus. */
public final class StaffSelfResistanceCalculator {
    public static final int BASE_DURATION_TICKS = 200;
    public static final int BASE_AMPLIFIER = 2;
    private static final String DURATION_ENGINE_OWNER = "arena:spell_duration_engine_amulet";

    private StaffSelfResistanceCalculator() {}

    public static int durationTicks(Set<String> activeOwnerKeys) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        double multiplier = owners.contains(DURATION_ENGINE_OWNER) ? 1.2D : 1.0D;
        return (int) Math.floor(BASE_DURATION_TICKS * multiplier);
    }
}
