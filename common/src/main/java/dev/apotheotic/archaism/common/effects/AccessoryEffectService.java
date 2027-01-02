package dev.apotheotic.archaism.common.effects;

import dev.apotheotic.archaism.common.accessory.AccessoryDefinition;
import dev.apotheotic.archaism.common.accessory.AccessoryRegistry;
import dev.apotheotic.archaism.common.accessory.AccessorySlot;
import dev.apotheotic.archaism.common.generated.GeneratedSourceItemMap;

import java.util.Collection;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Bridges native Curios/Trinkets equipped-slot observations into the common
 * source owner-key model used by passive effects and immunity rules.
 */
public final class AccessoryEffectService {
    private AccessoryEffectService() {}

    /**
     * Builds source owner keys from equipped Java item IDs and native slot IDs.
     * Runtime owner keys are reserved for source event states such as
     * bloodemblem_active; adapters should pass only states they have verified.
     */
    public static Set<String> collectActiveOwnerKeys(
            AccessoryRegistry registry,
            Collection<EquippedAccessory> equipped,
            Collection<String> runtimeOwnerKeys
    ) {
        Set<String> ownerKeys = new LinkedHashSet<>();
        for (EquippedAccessory equippedAccessory : equipped) {
            AccessoryDefinition definition = registry.findByJavaIdentifier(equippedAccessory.javaItemIdentifier())
                    .orElse(null);
            if (definition == null) continue;
            AccessorySlot slot = AccessorySlot.fromNativeSlotId(equippedAccessory.sourceSlotId()).orElse(null);
            if (slot == null || !definition.slots().contains(slot)) continue;
            ownerKeys.add(definition.sourceIdentifier() + "_" + slot.sourceId());
        }
        for (String runtimeKey : runtimeOwnerKeys) {
            if (runtimeKey != null && !runtimeKey.isBlank()) ownerKeys.add(runtimeKey);
        }
        return Set.copyOf(ownerKeys);
    }

    private static final Map<String, String> SOURCE_ONLY_COMBAT_ITEMS = Map.of(
            "archaism_trinkets:hemlock_gauntlets", "arena:hemlock_gauntlets",
            "archaism_trinkets:ornament_boots", "arena:ornament_boots"
    );

    /** Resolves a Java item registry ID to its original Bedrock item ID when mapped. */
    public static String resolveSourceIdentifier(AccessoryRegistry registry, String javaItemIdentifier) {
        if (javaItemIdentifier == null || javaItemIdentifier.isBlank()) return javaItemIdentifier;
        if (registry != null) {
            AccessoryDefinition definition = registry.findByJavaIdentifier(javaItemIdentifier).orElse(null);
            if (definition != null) return definition.sourceIdentifier();
        }
        String generatedSourceId = GeneratedSourceItemMap.SOURCE_BY_JAVA_ID.get(javaItemIdentifier);
        if (generatedSourceId != null) return generatedSourceId;
        return SOURCE_ONLY_COMBAT_ITEMS.getOrDefault(javaItemIdentifier, javaItemIdentifier);
    }

    /** Resolves equipped Java item IDs to source definitions, rejecting invalid slot mappings. */
    public static List<AccessoryDefinition> resolveEquippedDefinitions(
            AccessoryRegistry registry,
            Collection<EquippedAccessory> equipped
    ) {
        List<AccessoryDefinition> definitions = new ArrayList<>();
        for (EquippedAccessory entry : equipped) {
            AccessoryDefinition definition = registry.findByJavaIdentifier(entry.javaItemIdentifier()).orElse(null);
            AccessorySlot slot = AccessorySlot.fromNativeSlotId(entry.sourceSlotId()).orElse(null);
            if (definition != null && slot != null && definition.slots().contains(slot)) definitions.add(definition);
        }
        return List.copyOf(definitions);
    }

    /** Combines immunity effects granted by every active equipped owner key. */
    public static Set<String> collectImmuneEffectIds(
            Set<String> activeOwnerKeys,
            Map<String, Set<String>> immunityByOwnerKey
    ) {
        Set<String> immune = new LinkedHashSet<>();
        for (String ownerKey : activeOwnerKeys) {
            immune.addAll(immunityByOwnerKey.getOrDefault(ownerKey, Set.of()));
        }
        return Set.copyOf(immune);
    }

    /** Calculates source passive effects after collecting native-equipment owner keys and immunities. */
    public static Map<String, PassiveEffectCalculator.ActiveEffect> calculatePassiveEffects(
            AccessoryRegistry registry,
            Collection<EquippedAccessory> equipped,
            Collection<String> runtimeOwnerKeys,
            Collection<PassiveEffectRule> rules,
            Map<String, Set<String>> immunityByOwnerKey,
            SourceValueResolver resolver
    ) {
        Set<String> activeOwnerKeys = collectActiveOwnerKeys(registry, equipped, runtimeOwnerKeys);
        Set<String> immuneEffects = collectImmuneEffectIds(activeOwnerKeys, immunityByOwnerKey);
        return PassiveEffectCalculator.calculateWithContext(rules, activeOwnerKeys, immuneEffects, resolver);
    }

    /** One occupied native accessory slot and the registered Java item in that slot. */
    public record EquippedAccessory(String javaItemIdentifier, String sourceSlotId) {
        public EquippedAccessory {
            if (javaItemIdentifier == null || javaItemIdentifier.isBlank()) {
                throw new IllegalArgumentException("javaItemIdentifier must be non-blank");
            }
            if (sourceSlotId == null || sourceSlotId.isBlank()) {
                throw new IllegalArgumentException("sourceSlotId must be non-blank");
            }
        }
    }
}
