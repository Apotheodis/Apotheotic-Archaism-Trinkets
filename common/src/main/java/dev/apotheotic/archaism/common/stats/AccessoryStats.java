package dev.apotheotic.archaism.common.stats;

import dev.apotheotic.archaism.common.accessory.AccessoryDefinition;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Source-compatible aggregation for numeric Bedrock modifiers. Conditional
 * and event-driven effects are deliberately handled by separate services.
 */
public final class AccessoryStats {
    private static final Map<String, Double> BASE = Map.ofEntries(
            Map.entry("health", 20.0), Map.entry("attack", 1.0),
            Map.entry("speed", 0.1), Map.entry("waterSpeed", 0.02),
            Map.entry("lavaSpeed", 0.01), Map.entry("knockback", 0.0),
            Map.entry("explosionD", 1.0), Map.entry("fallingD", 1.0),
            Map.entry("fireD", 1.0), Map.entry("magicD", 1.0),
            Map.entry("lightningD", 1.0), Map.entry("meleeD", 1.0),
            Map.entry("projectileD", 1.0), Map.entry("defense", 1.0)
    );
    private static final Map<String, Double> MINIMUM = Map.ofEntries(
            Map.entry("health", 2.0), Map.entry("attack", -10.0),
            Map.entry("speed", 0.05), Map.entry("waterSpeed", 0.002),
            Map.entry("lavaSpeed", 0.002), Map.entry("knockback", 0.0),
            Map.entry("explosionD", 0.0), Map.entry("fallingD", 0.0),
            Map.entry("fireD", 0.0), Map.entry("magicD", 0.0),
            Map.entry("lightningD", 0.0), Map.entry("meleeD", 0.5),
            Map.entry("projectileD", 0.5), Map.entry("defense", 0.5)
    );

    private AccessoryStats() {}

    public static Map<String, Double> calculate(Collection<AccessoryDefinition> equipped) {
        return calculate(equipped, false);
    }

    /** The source's rush_of_fear_on player tag adds +0.1 base movement speed. */
    public static Map<String, Double> calculate(Collection<AccessoryDefinition> equipped, boolean rushOfFearEnabled) {
        Map<String, Double> result = new LinkedHashMap<>(BASE);
        if (rushOfFearEnabled) result.put("speed", 0.2);
        for (AccessoryDefinition definition : equipped) {
            definition.statModifiers().forEach((key, value) -> {
                if (result.containsKey(key)) result.put(key, round3(result.get(key) + value));
            });
        }
        result.replaceAll((key, value) -> Math.max(value, MINIMUM.get(key)));
        return Map.copyOf(result);
    }

    public static Map<String, Double> baseValues() { return BASE; }

    private static double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }
}
