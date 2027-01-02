package dev.apotheotic.archaism.common.effects;

import dev.apotheotic.archaism.common.accessory.AccessoryDefinition;
import dev.apotheotic.archaism.common.accessory.AccessoryRegistry;
import dev.apotheotic.archaism.common.accessory.AccessorySlot;
import dev.apotheotic.archaism.common.generated.GeneratedAccessoryCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedActiveEffectCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedPassiveEffectCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedRetaliatoryEffectCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedPassiveImmunityCatalog;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Shared source data and runtime owner-key classification for all four loaders. */
public final class AccessoryRuntimeData {
    public static final AccessoryRegistry ACCESSORIES = GeneratedAccessoryCatalog.createRegistry();
    public static final List<PassiveEffectRule> PASSIVE_RULES = GeneratedPassiveEffectCatalog.RULES;
    public static final List<ActiveEffectRule> ACTIVE_EFFECT_RULES = GeneratedActiveEffectCatalog.RULES;
    public static final List<ActiveEffectRule> RETALIATORY_EFFECT_RULES = GeneratedRetaliatoryEffectCatalog.RULES;
    public static final Map<String, Set<String>> IMMUNITIES = GeneratedPassiveImmunityCatalog.IMMUNITIES;
    private static final Set<String> ACCESSORY_OWNER_KEYS = buildAccessoryOwnerKeys();
    private static final Set<String> RUNTIME_OWNER_KEYS = buildRuntimeOwnerKeys();
    /** Optional companion item with no bundled Bedrock item definition; activated only by an explicit runtime owner tag. */
    private static final Set<String> EXTERNAL_RUNTIME_OWNER_KEYS = Set.of("new:ambar_totem_charm");

    private AccessoryRuntimeData() {}

    /** Active source tags which do not correspond to a fixed equipped-item/slot pair. */
    public static Set<String> collectRuntimeOwnerKeys(Collection<String> activePlayerTags) {
        Set<String> active = new HashSet<>(activePlayerTags);
        active.retainAll(RUNTIME_OWNER_KEYS);
        return Set.copyOf(active);
    }

    public static Set<String> runtimeOwnerKeys() {
        return RUNTIME_OWNER_KEYS;
    }

    private static Set<String> buildAccessoryOwnerKeys() {
        Set<String> keys = new HashSet<>();
        for (AccessoryDefinition definition : ACCESSORIES.all()) {
            for (AccessorySlot slot : definition.slots()) {
                keys.add(definition.sourceIdentifier() + "_" + slot.sourceId());
            }
        }
        return Set.copyOf(keys);
    }

    private static Set<String> buildRuntimeOwnerKeys() {
        Set<String> keys = new HashSet<>();
        for (PassiveEffectRule rule : PASSIVE_RULES) {
            if (!ACCESSORY_OWNER_KEYS.contains(rule.ownerKey())) keys.add(rule.ownerKey());
        }
        for (ActiveEffectRule rule : ACTIVE_EFFECT_RULES) {
            if (!ACCESSORY_OWNER_KEYS.contains(rule.ownerKey())) keys.add(rule.ownerKey());
        }
        for (ActiveEffectRule rule : RETALIATORY_EFFECT_RULES) {
            if (!ACCESSORY_OWNER_KEYS.contains(rule.ownerKey())) keys.add(rule.ownerKey());
        }
        for (String immunityOwnerKey : IMMUNITIES.keySet()) {
            if (!ACCESSORY_OWNER_KEYS.contains(immunityOwnerKey)) keys.add(immunityOwnerKey);
        }
        // The original Bedrock handler supports this optional companion owner key,
        // but its item definition is not present in our bundled source archives.
        // Native integrations must add the tag only while the external accessory is equipped.
        keys.addAll(EXTERNAL_RUNTIME_OWNER_KEYS);
        return Set.copyOf(keys);
    }
}
