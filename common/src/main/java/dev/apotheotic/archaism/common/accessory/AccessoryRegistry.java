package dev.apotheotic.archaism.common.accessory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Immutable registry indexed by source ID, Java item ID, and native slot. */
public final class AccessoryRegistry {
    private final Map<String, AccessoryDefinition> bySourceIdentifier;
    private final Map<String, AccessoryDefinition> byJavaIdentifier;
    private final Map<AccessorySlot, List<AccessoryDefinition>> bySlot;

    private AccessoryRegistry(Map<String, AccessoryDefinition> definitions) {
        this.bySourceIdentifier = Collections.unmodifiableMap(new LinkedHashMap<>(definitions));
        Map<String, AccessoryDefinition> javaIndex = new LinkedHashMap<>();
        EnumMap<AccessorySlot, List<AccessoryDefinition>> slotIndex = new EnumMap<>(AccessorySlot.class);
        for (AccessorySlot slot : AccessorySlot.values()) slotIndex.put(slot, new ArrayList<>());
        for (AccessoryDefinition definition : definitions.values()) {
            if (definition.javaIdentifier() != null) javaIndex.put(definition.javaIdentifier(), definition);
            for (AccessorySlot slot : definition.slots()) slotIndex.get(slot).add(definition);
        }
        this.byJavaIdentifier = Collections.unmodifiableMap(javaIndex);
        slotIndex.replaceAll((slot, values) -> List.copyOf(values));
        this.bySlot = Collections.unmodifiableMap(slotIndex);
    }

    public static Builder builder() { return new Builder(); }
    public Optional<AccessoryDefinition> find(String sourceIdentifier) { return Optional.ofNullable(bySourceIdentifier.get(sourceIdentifier)); }
    public Optional<AccessoryDefinition> findByJavaIdentifier(String javaIdentifier) { return Optional.ofNullable(byJavaIdentifier.get(javaIdentifier)); }
    public Collection<AccessoryDefinition> all() { return bySourceIdentifier.values(); }
    public List<AccessoryDefinition> inSlot(AccessorySlot slot) { return bySlot.getOrDefault(slot, List.of()); }
    public int size() { return bySourceIdentifier.size(); }
    public int mappedJavaItemCount() { return byJavaIdentifier.size(); }

    public static final class Builder {
        private final Map<String, AccessoryDefinition> definitions = new LinkedHashMap<>();
        private final Map<String, String> javaIds = new LinkedHashMap<>();

        public Builder register(AccessoryDefinition definition) {
            if (definitions.containsKey(definition.sourceIdentifier())) {
                throw new IllegalStateException("Duplicate source accessory identifier: " + definition.sourceIdentifier());
            }
            if (definition.javaIdentifier() != null) {
                String existing = javaIds.putIfAbsent(definition.javaIdentifier(), definition.sourceIdentifier());
                if (existing != null) {
                    throw new IllegalStateException("Java item ID collision: " + definition.javaIdentifier()
                            + " maps both " + existing + " and " + definition.sourceIdentifier());
                }
            }
            definitions.put(definition.sourceIdentifier(), definition);
            return this;
        }

        public Builder registerAll(Collection<AccessoryDefinition> values) {
            values.forEach(this::register);
            return this;
        }
        public AccessoryRegistry build() { return new AccessoryRegistry(definitions); }
    }
}
