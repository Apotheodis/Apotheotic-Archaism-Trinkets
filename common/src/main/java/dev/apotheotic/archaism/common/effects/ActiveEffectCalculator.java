package dev.apotheotic.archaism.common.effects;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mirrors Bedrock giveEffect(): sum levels per effect, keep the shortest
 * duration, resolve all seven source opposition pairs, then cap Resistance
 * and Regeneration at four levels.
 */
public final class ActiveEffectCalculator {
    private static final List<Conflict> CONFLICTS = List.of(
            new Conflict("poison", "regeneration"),
            new Conflict("weakness", "strength"),
            new Conflict("mining_fatigue", "haste"),
            new Conflict("slowness", "speed"),
            new Conflict("freezing", "fire_resistance"),
            new Conflict("hunger", "resistance"),
            new Conflict("blindness", "night_vision")
    );

    private ActiveEffectCalculator() {}

    public static Map<String, ActiveEffect> calculate(
            Collection<ActiveEffectRule> rules,
            Set<String> activeOwnerKeys,
            SourceValueResolver resolver
    ) {
        Map<String, MutableEffect> combined = new LinkedHashMap<>();
        for (ActiveEffectRule rule : rules) {
            if (!activeOwnerKeys.contains(rule.ownerKey())) continue;
            if (!PassiveEffectConditionEvaluator.evaluate(rule.conditionExpression(), resolver)) continue;
            MutableEffect existing = combined.get(rule.effectId());
            if (existing == null) {
                combined.put(rule.effectId(), new MutableEffect(rule.amplifierLevel(), rule.durationTicks()));
            } else {
                existing.level += rule.amplifierLevel();
                existing.duration = Math.min(existing.duration, rule.durationTicks());
            }
        }

        for (Conflict conflict : CONFLICTS) {
            MutableEffect first = combined.get(conflict.first());
            MutableEffect second = combined.get(conflict.second());
            if (first == null || second == null) continue;
            if (first.level == second.level) {
                combined.remove(conflict.first());
                combined.remove(conflict.second());
            } else if (first.level > second.level) {
                first.level -= second.level;
                combined.remove(conflict.second());
            } else {
                second.level -= first.level;
                combined.remove(conflict.first());
            }
        }

        cap(combined, "resistance", 4);
        cap(combined, "regeneration", 4);

        Map<String, ActiveEffect> result = new LinkedHashMap<>();
        combined.forEach((id, value) -> result.put(id, new ActiveEffect(id, value.level, value.duration)));
        return Map.copyOf(result);
    }

    private static void cap(Map<String, MutableEffect> effects, String id, int maximumLevel) {
        MutableEffect effect = effects.get(id);
        if (effect != null) effect.level = Math.min(effect.level, maximumLevel);
    }

    private static final class MutableEffect {
        private int level;
        private int duration;
        private MutableEffect(int level, int duration) {
            this.level = level;
            this.duration = duration;
        }
    }

    private record Conflict(String first, String second) {}

    /** Effect level is one-based in the Bedrock source; adapters subtract one. */
    public record ActiveEffect(String effectId, int amplifierLevel, int durationTicks) {}
}
