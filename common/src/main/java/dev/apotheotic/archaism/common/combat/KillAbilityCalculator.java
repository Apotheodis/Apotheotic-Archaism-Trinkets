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

        return new Outcome(
                List.copyOf(effects),
                owners.contains("twm:bloodbound_emblem_body"),
                owners.contains("arena:blossom_crown_head"),
                owners.contains("arena:marble_skull_charm"),
                owners.contains("arena:archaic_sacret_skull_archaiccharm"));
    }

    public record EffectGrant(String effectId, int durationTicks, int amplifier) {
        public EffectGrant {
            if (effectId == null || effectId.isBlank()) throw new IllegalArgumentException("effectId must be non-blank");
            if (durationTicks < 1 || amplifier < 0) throw new IllegalArgumentException("Invalid effect grant");
        }
    }

    public record Outcome(List<EffectGrant> effects, boolean activateBloodEmblem,
                          boolean regenerateNearbyNonMonsters, boolean buryNearbyMonsters,
                          boolean activateSkullKill) {
        public Outcome {
            effects = List.copyOf(effects);
        }
    }
}
