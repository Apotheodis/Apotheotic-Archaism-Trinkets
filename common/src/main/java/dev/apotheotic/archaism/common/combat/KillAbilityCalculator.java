package dev.apotheotic.archaism.common.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Source-backed player kill abilities from handlePlayerAsVictim / masks.js. */
public final class KillAbilityCalculator {
    private KillAbilityCalculator() {}

    public static Outcome calculate(Set<String> activeOwnerKeys, boolean killedMonster) {
        return calculate(activeOwnerKeys, killedMonster, false);
    }

    public static Outcome calculate(Set<String> activeOwnerKeys, boolean killedMonster, boolean killedIllager) {
        return calculate(activeOwnerKeys, killedMonster, killedIllager, null);
    }

    public static Outcome calculate(Set<String> activeOwnerKeys, boolean killedMonster, boolean killedIllager,
                                    String killedEntityTypeId) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        List<EffectGrant> effects = new ArrayList<>();

        if (owners.contains("arena:rhetoric_skull_talisman")) {
            effects.add(new EffectGrant("minecraft:poison", 80, 1));
        }
        if (killedMonster && owners.contains("eu:bravery_ring_ring")) {
            effects.add(new EffectGrant("minecraft:strength", 140, 0));
        }
        if (owners.contains("eu:rage_stone_amulet")) {
            effects.add(new EffectGrant("minecraft:strength", 60, 0));
        }
        if (owners.contains("arena:marble_skull_charm")) {
            effects.add(new EffectGrant("minecraft:levitation", 100, 0));
        }
        if (owners.contains("arena:archaic_sacret_skull_archaiccharm")) {
            effects.add(new EffectGrant("minecraft:darkness", 200, 0));
        }
        if (killedIllager && owners.contains("eu:hero_ring_ring")) {
            effects.add(new EffectGrant("minecraft:hero_of_the_village", 200, 0));
        }

        List<DropGrant> drops = new ArrayList<>();
        if (owners.contains("arena:soul_taker_head") && killedEntityTypeId != null) {
            switch (killedEntityTypeId) {
                case "minecraft:zombie" -> drops.add(new DropGrant("arena:zombie_soul", 0.10D));
                case "minecraft:skeleton" -> drops.add(new DropGrant("arena:skeleton_soul", 0.10D));
                case "minecraft:blaze" -> drops.add(new DropGrant("arena:blaze_soul", 0.05D));
                case "minecraft:spider" -> drops.add(new DropGrant("arena:spider_soul", 0.10D));
                case "minecraft:cave_spider" -> drops.add(new DropGrant("arena:cave_spider_soul", 0.10D));
                case "minecraft:magma_cube" -> drops.add(new DropGrant("arena:magma_soul", 0.05D));
                default -> { }
            }
        }

        return new Outcome(
                List.copyOf(effects),
                List.copyOf(drops),
                owners.contains("twm:bloodbound_emblem_body"),
                owners.contains("arena:blossom_crown_head"),
                owners.contains("arena:marble_skull_charm"),
                owners.contains("arena:archaic_sacret_skull_archaiccharm"));
    }

    public record DropGrant(String itemId, double chance) {
        public DropGrant {
            if (itemId == null || itemId.isBlank()) throw new IllegalArgumentException("itemId must be non-blank");
            if (!Double.isFinite(chance) || chance < 0.0D || chance > 1.0D) throw new IllegalArgumentException("Invalid drop chance");
        }
    }

    public record EffectGrant(String effectId, int durationTicks, int amplifier) {
        public EffectGrant {
            if (effectId == null || effectId.isBlank()) throw new IllegalArgumentException("effectId must be non-blank");
            if (durationTicks < 1 || amplifier < 0) throw new IllegalArgumentException("Invalid effect grant");
        }
    }

    public record Outcome(List<EffectGrant> effects, List<DropGrant> drops, boolean activateBloodEmblem,
                          boolean regenerateNearbyNonMonsters, boolean buryNearbyMonsters,
                          boolean activateSkullKill) {
        public Outcome {
            effects = List.copyOf(effects);
            drops = List.copyOf(drops);
        }
    }
}
