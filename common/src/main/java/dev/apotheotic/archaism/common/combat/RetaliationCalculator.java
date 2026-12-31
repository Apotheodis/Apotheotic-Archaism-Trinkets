package dev.apotheotic.archaism.common.combat;

import java.util.Map;
import java.util.Set;

/**
 * Source-accurate deterministic thorns calculation from Archaism Trinkets
 * V1.4.2 handlePlayerAsVictim.js. Random shield procs and armor-set bonuses
 * are deliberately handled by the platform layer because they require
 * equipment and attacker-family observations.
 */
public final class RetaliationCalculator {
    private static final Map<String, Double> SPIKES_MULTIPLIERS = Map.ofEntries(
            Map.entry("arena:iron_spikes_earring_earring", 0.05),
            Map.entry("arena:golden_spikes_earring_earring", 0.10),
            Map.entry("arena:prismarine_spikes_earring_earring", 0.15),
            Map.entry("arena:netherite_spikes_earring_earring", 0.20),
            Map.entry("arena:fallen_spikes_earring_earring", 0.25),
            Map.entry("arena:pure_marble_spikes_earring_earring", 0.30),
            Map.entry("arena:iron_spikes_earring_earringdown", 0.05),
            Map.entry("arena:golden_spikes_earring_earringdown", 0.10),
            Map.entry("arena:prismarine_spikes_earring_earringdown", 0.15),
            Map.entry("arena:netherite_spikes_earring_earringdown", 0.20),
            Map.entry("arena:fallen_spikes_earring_earringdown", 0.25),
            Map.entry("arena:pure_marble_spikes_earring_earringdown", 0.30),
            Map.entry("arena:thorn_pendant_necklace", 0.25),
            Map.entry("arena:extracted_heart_talisman", 0.25)
    );
    private static final Map<String, Double> FLAT_BONUSES = Map.of(
            "arena:hemlock_handshield_gauntlet", 3.0,
            "arena:hemlock_handshield_gauntletleft", 3.0,
            "arena:sacronkaiden_doll_doll", 3.0,
            "arena:rune_of_thorns_rune", 2.0,
            "arena:rune_of_thorns_runedown", 2.0
    );

    private RetaliationCalculator() {}

    /**
     * Calculate reflected damage for a direct entity attack or projectile.
     * Damage uses the damage value supplied by the platform damage event.
     */
    public static DamageOutcome calculate(
            double incomingDamage,
            Set<String> activeOwnerKeys,
            String mainHandItemId,
            String feetItemId,
            boolean sneaking,
            boolean entityAttackOrProjectile
    ) {
        if (!entityAttackOrProjectile || !Double.isFinite(incomingDamage) || incomingDamage <= 0) {
            return DamageOutcome.NONE;
        }
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        double multiplier = 0.0;
        double flat = 0.0;
        for (Map.Entry<String, Double> entry : SPIKES_MULTIPLIERS.entrySet()) {
            if (owners.contains(entry.getKey())) multiplier += entry.getValue();
        }
        for (Map.Entry<String, Double> entry : FLAT_BONUSES.entrySet()) {
            if (owners.contains(entry.getKey())) flat += entry.getValue();
        }
        if ("arena:hemlock_gauntlets".equals(mainHandItemId)) {
            flat += 3.0;
            if (sneaking) flat += 2.0;
        }
        if ("arena:ornament_boots".equals(feetItemId)) flat += 2.0;
        if (multiplier <= 0.0 && flat <= 0.0) return DamageOutcome.NONE;
        return new DamageOutcome(multiplier, flat, incomingDamage * multiplier + flat);
    }

    public record DamageOutcome(double multiplier, double flatDamage, double totalDamage) {
        public static final DamageOutcome NONE = new DamageOutcome(0.0, 0.0, 0.0);
    }
}
