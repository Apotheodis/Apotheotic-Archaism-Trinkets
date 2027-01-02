package dev.apotheotic.archaism.common.stats;

import java.util.Map;
import java.util.Objects;

/**
 * Projects source static stats onto vanilla attributes with matching
 * semantics. Water/lava movement and damage multipliers remain event-driven.
 */
public record AccessoryAttributeProjection(double maxHealth, double attackDamage, double movementSpeed) {
    public AccessoryAttributeProjection {
        if (!Double.isFinite(maxHealth) || !Double.isFinite(attackDamage) || !Double.isFinite(movementSpeed)) {
            throw new IllegalArgumentException("Attribute deltas must be finite");
        }
    }

    public static AccessoryAttributeProjection from(Map<String, Double> sourceStats) {
        Objects.requireNonNull(sourceStats, "sourceStats");
        Map<String, Double> base = AccessoryStats.baseValues();
        return new AccessoryAttributeProjection(
                required(sourceStats, "health") - base.get("health"),
                required(sourceStats, "attack") - base.get("attack"),
                required(sourceStats, "speed") - base.get("speed"));
    }

    private static double required(Map<String, Double> values, String key) {
        Double value = values.get(key);
        if (value == null || !Double.isFinite(value)) throw new IllegalArgumentException("Missing or invalid source stat: " + key);
        return value;
    }
}
