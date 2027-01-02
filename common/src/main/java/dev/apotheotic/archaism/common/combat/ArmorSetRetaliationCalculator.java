package dev.apotheotic.archaism.common.combat;

import java.util.List;
import java.util.Set;

/**
 * Deterministic armor-derived retaliation, fire and damage-XP rules from
 * Archaism Trinkets V1.4.2 handlePlayerAsVictim.js.
 */
public final class ArmorSetRetaliationCalculator {
    private static final String INSCRIPT_PAPER = "arena:archaic_incript_paper_archaiccharm";

    private ArmorSetRetaliationCalculator() {}

    public static Outcome calculate(
            double incomingDamage,
            List<String> armorSourceIds,
            Set<String> activeOwnerKeys,
            boolean attackerIsMonster
    ) {
        if (!Double.isFinite(incomingDamage) || incomingDamage <= 0.0D) return Outcome.NONE;

        double multiplier = 0.0D;
        double flatDamage = 0.0D;
        double experienceMultiplier = 0.0D;
        int attackerFireSeconds = 0;

        if (activeOwnerKeys != null && activeOwnerKeys.contains(INSCRIPT_PAPER)) {
            experienceMultiplier += 0.25D;
        }

        if (armorSourceIds != null) {
            for (String sourceId : armorSourceIds) {
                if (sourceId == null || sourceId.isBlank()) continue;

                if (attackerIsMonster && sourceId.startsWith("arena:marble_")) {
                    multiplier += 0.15D;
                }
                if (sourceId.startsWith("arena:ganma_hemlock_")) {
                    multiplier += 0.15D;
                }
                if (sourceId.startsWith("arena:stigma_hemlock_")) {
                    multiplier += 0.30D;
                    experienceMultiplier += 0.50D;
                    attackerFireSeconds += 1;
                }
                if (sourceId.startsWith("arena:alpha_hemlock_")) {
                    multiplier += 0.50D;
                    experienceMultiplier += 0.75D;
                    attackerFireSeconds += 1;
                }
                if (sourceId.startsWith("arena:apollyon_hemlock_")) {
                    flatDamage += 5.2D;
                    experienceMultiplier += 1.0D;
                    attackerFireSeconds += 1;
                }
                if (sourceId.startsWith("arena:arcane_")) {
                    multiplier += 0.50D;
                }
            }
        }

        double awardedExperience = Math.floor(incomingDamage * experienceMultiplier);
        int experience = awardedExperience >= Integer.MAX_VALUE
                ? Integer.MAX_VALUE
                : (int) Math.max(0.0D, awardedExperience);
        if (multiplier == 0.0D && flatDamage == 0.0D && experience == 0 && attackerFireSeconds == 0) {
            return Outcome.NONE;
        }
        return new Outcome(multiplier, flatDamage, experience, attackerFireSeconds);
    }

    public record Outcome(
            double damageMultiplier,
            double flatDamage,
            int bonusExperience,
            int attackerFireSeconds
    ) {
        public static final Outcome NONE = new Outcome(0.0D, 0.0D, 0, 0);
    }
}
