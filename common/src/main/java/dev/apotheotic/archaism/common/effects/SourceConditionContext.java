package dev.apotheotic.archaism.common.effects;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Immutable snapshot of the Bedrock player/world values consumed by passive conditions. */
public final class SourceConditionContext implements SourceValueResolver {
    private final Map<String, Object> values;

    private SourceConditionContext(Map<String, Object> values) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    @Override
    public Object resolve(String sourcePath) {
        return values.get(sourcePath);
    }

    public Map<String, Object> values() {
        return values;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final Map<String, Object> values = new LinkedHashMap<>();

        public Builder put(String sourcePath, Object value) {
            if (sourcePath == null || sourcePath.isBlank()) {
                throw new IllegalArgumentException("sourcePath must be non-blank");
            }
            values.put(sourcePath, value);
            return this;
        }

        public Builder putAll(Map<String, ?> values) {
            values.forEach(this::put);
            return this;
        }

        public SourceConditionContext build() {
            return new SourceConditionContext(values);
        }
    }
}
