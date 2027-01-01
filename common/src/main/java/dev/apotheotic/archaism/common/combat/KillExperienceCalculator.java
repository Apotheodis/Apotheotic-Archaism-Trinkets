package dev.apotheotic.archaism.common.combat;

import java.util.Map;
import java.util.Set;

/** Source-exact XP bonuses awarded when an equipped XP accessory owner is active. */
public final class KillExperienceCalculator {
    private static final Map<String, Double> XP_BONUSES = Map.ofEntries(
            Map.entry("arena:archaic_arnold_archaiccharm", 2.0D),
            Map.entry("arena:golden_hook_gauntlet", 1.0D),
            Map.entry("arena:golden_hook_gauntletleft", 1.0D),
            Map.entry("g:experience_amulet_amulet", 1.0D),
            Map.entry("arena:agustin_doll_doll", 1.0D),
            Map.entry("arena:iron_emerald_earring_earring", 0.2D),
            Map.entry("arena:golden_emerald_earring_earring", 0.4D),
            Map.entry("arena:prismarine_emerald_earring_earring", 0.6D),
            Map.entry("arena:netherite_emerald_earring_earring", 0.8D),
            Map.entry("arena:fallen_emerald_earring_earring", 1.0D),
            Map.entry("arena:iron_emerald_earring_earringdown", 0.2D),
            Map.entry("arena:golden_emerald_earring_earringdown", 0.4D),
            Map.entry("arena:prismarine_emerald_earring_earringdown", 0.6D),
            Map.entry("arena:netherite_emerald_earring_earringdown", 0.8D),
            Map.entry("arena:fallen_emerald_earring_earringdown", 1.0D),
            Map.entry("arena:rune_of_extraction_rune", 0.2D),
            Map.entry("arena:rune_of_extraction_runedown", 0.2D),
            Map.entry("arena:pure_marble_emerald_earring_earring", 1.2D),
            Map.entry("arena:pure_marble_emerald_earring_earringdown", 1.2D)
    );

    private static final Set<String> SPECIAL_ENTITY_TYPES = Set.of(
            "minecraft:elder_guardian", "minecraft:evoker", "minecraft:guardian", "minecraft:enderman");
    private static final Set<String> BRUTE_ENTITY_TYPES = Set.of(
            "minecraft:piglin_brute", "minecraft:ravager");
    private static final Set<String> BOSS_ENTITY_TYPES = Set.of(
            "minecraft:wither", "minecraft:ender_dragon", "minecraft:warden");

    public static boolean isSpecialEntityType(String entityTypeId) {
        return SPECIAL_ENTITY_TYPES.contains(entityTypeId);
    }

    public static boolean isBruteEntityType(String entityTypeId) {
        return BRUTE_ENTITY_TYPES.contains(entityTypeId);
    }

    public static boolean isBossEntityType(String entityTypeId) {
        return BOSS_ENTITY_TYPES.contains(entityTypeId);
    }

    private KillExperienceCalculator() {}

    /**
     * Returns the bonus XP amount from the Bedrock masks.js kill handler.
     * Special, brute and boss classifications override the ordinary mob/passive tier.
     */
    public static double calculateBonus(Set<String> activeOwnerKeys, boolean passive,
                                        boolean baby, boolean undead, boolean normalMob,
                                        boolean special, boolean brute, boolean boss) {
        if (activeOwnerKeys == null || activeOwnerKeys.isEmpty()) return 0.0D;
        int baseXp = 0;
        if (!undead && !special && !boss && !brute && (passive || baby)) baseXp = 2;
        if ((baby && undead) || normalMob) baseXp = 5;
        if (special) baseXp = 15;
        if (brute) baseXp = 100;
        if (boss) baseXp = 250;

        double multiplier = 0.0D;
        for (String owner : activeOwnerKeys) {
            multiplier += XP_BONUSES.getOrDefault(owner, 0.0D);
        }
        return baseXp * multiplier;
    }

    public static Map<String, Double> sourceBonuses() {
        return XP_BONUSES;
    }
}
