package dev.apotheotic.archaism.common.accessory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Immutable, duplicate-safe registry shared by all loader adapters. */
public final class AccessoryRegistry {
    private final Map<String, AccessoryDefinition> byIdentifier;
    private final Map<AccessorySlot, List<AccessoryDefinition>> bySlot;

    private AccessoryRegistry(Map<String, AccessoryDefinition> definitions) {
        this.byIdentifier = Collections.unmodifiableMap(new LinkedHashMap<>(definitions));
        EnumMap<AccessorySlot, List<AccessoryDefinition>> slotIndex = new EnumMap<>(AccessorySlot.class);
        for (AccessorySlot slot : AccessorySlot.values()) slotIndex.put(slot, new ArrayList<>());
        for (AccessoryDefinition definition : definitions.values()) {
            for (AccessorySlot slot : definition.slots()) slotIndex.get(slot).add(definition);
        }
        slotIndex.replaceAll((slot, values) -> List.copyOf(values));
        this.bySlot = Collections.unmodifiableMap(slotIndex);
    }

    public static Builder builder() {
        return new Builder();
    }

    public Optional<AccessoryDefinition> find(String sourceIdentifier) {
        return Optional.ofNullable(byIdentifier.get(sourceIdentifier));
    }

    public Collection<AccessoryDefinition> all() {
        return byIdentifier.values();
    }

    public List<AccessoryDefinition> inSlot(AccessorySlot slot) {
        return bySlot.getOrDefault(slot, List.of());
    }

    public int size() {
        return byIdentifier.size();
    }

    public static final class Builder {
        private final Map<String, AccessoryDefinition> definitions = new LinkedHashMap<>();

        public Builder register(AccessoryDefinition definition) {
            if (definitions.putIfAbsent(definition.sourceIdentifier(), definition) != null) {
                throw new IllegalStateException("Duplicate accessory identifier: " + definition.sourceIdentifier());
            }
            return this;
        }

        public Builder registerAll(Collection<AccessoryDefinition> values) {
            values.forEach(this::register);
            return this;
        }

        public AccessoryRegistry build() {
            return new AccessoryRegistry(definitions);
        }
    }
}
