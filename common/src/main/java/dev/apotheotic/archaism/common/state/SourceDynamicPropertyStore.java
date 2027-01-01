package dev.apotheotic.archaism.common.state;

/**
 * Numeric Bedrock dynamic-property storage for player counters.
 * Implementations must persist values across logout/restart and make writes visible
 * immediately to subsequent reads in the same tick.
 */
public interface SourceDynamicPropertyStore {
    double getNumber(String key, double defaultValue);
    Double getNumberOrNull(String key);
    void setNumber(String key, double value);
    void remove(String key);

    default int getInt(String key, int defaultValue) {
        double value = getNumber(key, defaultValue);
        if (!Double.isFinite(value)) return defaultValue;
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Math.round(value)));
    }

    default void setInt(String key, int value) {
        setNumber(key, value);
    }

    default int increment(String key) {
        int next = getInt(key, 0) + 1;
        setInt(key, next);
        return next;
    }
}
