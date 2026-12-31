package dev.apotheotic.archaism.common.accessory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** Loader-independent metadata for one accessory from the Bedrock registry. */
public record AccessoryDefinition(
        String sourceIdentifier,
        List<AccessorySlot> slots,
        Map<String, Double> statModifiers,
        Set<String> sourceScripts
) {
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");

    public AccessoryDefinition {
        Objects.requireNonNull(sourceIdentifier, "sourceIdentifier");
        if (!NAMESPACED_ID.matcher(sourceIdentifier).matches()) {
            throw new IllegalArgumentException("Invalid namespaced source item id: " + sourceIdentifier);
        }
        slots = List.copyOf(Objects.requireNonNull(slots, "slots"));
        if (slots.isEmpty()) {
            throw new IllegalArgumentException("An accessory must declare at least one slot: " + sourceIdentifier);
        }
        if (slots.stream().distinct().count() != slots.size()) {
            throw new IllegalArgumentException("Duplicate slot assignment for " + sourceIdentifier);
        }
        statModifiers = Map.copyOf(Objects.requireNonNull(statModifiers, "statModifiers"));
        sourceScripts = Set.copyOf(Objects.requireNonNull(sourceScripts, "sourceScripts"));
    }
}
