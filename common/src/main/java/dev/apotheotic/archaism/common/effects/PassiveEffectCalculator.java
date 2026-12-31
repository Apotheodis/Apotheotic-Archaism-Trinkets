package dev.apotheotic.archaism.common.effects;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Reproduces source passive-effect stacking, immunity, conflict, duration,
 * and amplifier caps. Evaluating source conditions remains a platform task;
 * arbitrary Bedrock JavaScript is never evaluated here.
 */
public final class PassiveEffectCalculator {
    private static final List<Conflict> CONFLICTS = List.of(
            new Conflict("poison", "regeneration"),
            new Conflict("weakness", "strength"),
            new Conflict("mining_fatigue", "haste"),
            new Conflict("slowness", "speed"),
            new Conflict("freezing", "fire_resistance"),
            new Conflict("hunger", "resistance"),
            new Conflict("blindness", "night_vision")
    );

    private PassiveEffectCalculator() {}

    public static Map<String, ActiveEffect> calculate(
            Collection<PassiveEffectRule> rules,
            Set<String> activeOwnerKeys,
            Set<String> immuneEffectIds,
            Predicate<String> conditionEvaluator
    ) {
        Map<String, MutableEffect> combined = new LinkedHashMap<>();
        for (PassiveEffectRule rule : rules) {
            if (!activeOwnerKeys.contains(rule.ownerKey())) continue;
            if (!conditionEvaluator.test(rule.conditionExpression())) continue;
            if (immuneEffectIds.contains(rule.effectId())) continue;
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

    /** Evaluates preserved source expressions against a loader-provided world/player snapshot. */
    public static Map<String, ActiveEffect> calculateWithContext(
            Collection<PassiveEffectRule> rules,
            Set<String> activeOwnerKeys,
            Set<String> immuneEffectIds,
            SourceValueResolver resolver
    ) {
        return calculate(rules, activeOwnerKeys, immuneEffectIds,
                expression -> PassiveEffectConditionEvaluator.evaluate(expression, resolver));
    }

    private static void cap(Map<String, MutableEffect> effects, String id, int maximumLevel) {
        MutableEffect effect = effects.get(id);
        if (effect != null) effect.level = Math.min(effect.level, maximumLevel);
    }

    private static final class MutableEffect {
        private int level;
        private int duration;
        private MutableEffect(int level, int duration) { this.level = level; this.duration = duration; }
    }

    private record Conflict(String first, String second) {}

    /** Level is 1-based in source terms; adapters subtract one for Minecraft APIs. */
    public record ActiveEffect(String effectId, int amplifierLevel, int durationTicks) {}
}
