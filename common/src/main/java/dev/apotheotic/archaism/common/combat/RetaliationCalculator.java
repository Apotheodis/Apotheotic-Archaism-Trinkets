package dev.apotheotic.archaism.common.combat;

import java.util.Map;
import java.util.Set;

/**
 * Source-backed accessory and held-item retaliation/healing rules from
 * Archaism Trinkets V1.4.2 handlePlayerAsVictim.js. Armor-piece bonuses are
 * handled by ArmorSetRetaliationCalculator; deterministic attacker-family
 * handshield rules are handled by AttackerFamilyRetaliationCalculator.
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
     * Calculate damage reflection and source healing from the incoming damage.
     * Healing applies to every positive damage cause; reflected damage is limited
     * to direct entity attacks and projectiles, as in handlePlayerAsVictim.js.
     */
    public static DamageOutcome calculate(
            double incomingDamage,
            Set<String> activeOwnerKeys,
            String mainHandItemId,
            String feetItemId,
            boolean sneaking,
            boolean entityAttackOrProjectile
    ) {
        if (!Double.isFinite(incomingDamage) || incomingDamage <= 0) {
            return DamageOutcome.NONE;
        }
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        double healingFraction = (owners.contains("twm:voodoo_doll") ? 0.10D : 0.0D)
                + (owners.contains("arena:archaic_sacret_heart_archaiccharm") ? 0.25D : 0.0D);
        double retaliationFraction = (owners.contains("twm:voodoo_doll") ? 0.10D : 0.0D)
                + (owners.contains("arena:archaic_sacret_heart_archaiccharm") ? 0.50D : 0.0D);
        double healingAmount = incomingDamage * healingFraction;
        if (!entityAttackOrProjectile) {
            return healingAmount > 0.0D
                    ? new DamageOutcome(0.0D, 0.0D, 0.0D, healingAmount)
                    : DamageOutcome.NONE;
        }
        double multiplier = retaliationFraction;
        double flat = 0.0D;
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
        if (multiplier <= 0.0 && flat <= 0.0) {
            return healingAmount > 0.0D
                    ? new DamageOutcome(0.0D, 0.0D, 0.0D, healingAmount)
                    : DamageOutcome.NONE;
        }
        return new DamageOutcome(multiplier, flat, incomingDamage * multiplier + flat, healingAmount);
    }

    public record DamageOutcome(double multiplier, double flatDamage, double totalDamage, double healingAmount) {
        public static final DamageOutcome NONE = new DamageOutcome(0.0D, 0.0D, 0.0D, 0.0D);
    }
}
