# Bedrock source analysis

## Provenance

Analysis is based on all four MCADDON archives stored in the repository. Main registry scripts are under each pack's scripts/trinkets/*.js. In the base pack, the most relevant sources are scripts/main.js, scripts/trinkets/trinkets.js, scripts/trinkets/trinketsInv.js, scripts/trinkets/passiveEffects.js, scripts/lib/tagImmunities.js, and scripts/trinkets/ornate_stats.js.

## Combined accessory registry

| Metric | Count |
|---|---:|
| Raw registry entries across packs | 1,766 |
| Unique accessory identifiers | 857 |
| Base pack unique identifiers | 794 |
| Additional V1.4 expansion identifiers | 63 |
| Local item definitions found | 621 |
| IDs without a local item definition in supplied archives | 236 |
| Logical accessory slots | 21 |

The Hydra package repeats the base registry. The Tragedy package contains no separate trinket registry. The 236 unresolved references may be companion content, omitted subpack data, or stale records; the source scan cannot distinguish those causes conclusively.

### Namespace counts

| Namespace | IDs |
|---|---:|
| arena | 590 |
| eu | 72 |
| magnumopus | 43 |
| g | 40 |
| rrs | 38 |
| mnra_cata | 26 |
| amarite | 20 |
| twm | 16 |
| ip | 11 |
| item | 1 |

### Slot assignments

Multi-slot items are counted once in each applicable slot.

| Slot | Assignments | Slot | Assignments |
|---|---:|---|---:|
| ring | 112 | amulet | 93 |
| earring | 85 | earringdown | 85 |
| necklace | 85 | talisman | 72 |
| charm | 66 | head | 60 |
| rune | 49 | runedown | 49 |
| witherring | 42 | witherringdown | 42 |
| gauntlet | 41 | gauntletleft | 38 |
| feet | 36 | archaiccharm | 33 |
| doll | 29 | face | 26 |
| body | 21 | heartycharm | 13 |
| book | 12 | | |

## Equipment semantics

The source manager declares 21 custom accessory slots and uses a dedicated manager entity twm:trinket_manager plus player tags. Java replaces this emulation with native Curios/Trinkets inventory slots. The slots named head, body and feet are independent accessory slots and must not be silently mapped to vanilla armor.

The generated Curios data defines 21 slot types, player entity assignment data and curios:<slot-id> item tags. Trinkets data defines a shared archaism slot group, 21 slot types, player assignment data and the corresponding group/slot item tags. Both APIs use the same source slot IDs.

## Static stats

The Bedrock getPlayerStats() calculation starts from base values, adds numeric modifiers for equipped accessories and ornate items, rounds each running sum to three decimal places, and applies minimum clamps. Base movement speed is 0.1, or 0.2 while the rush_of_fear_on player tag exists.

The common Java AccessoryStats implements the observed static aggregation contract. Applying those values as Minecraft attributes and damage/resistance hooks is a separate platform task.

## Passive effects and immunity

The Bedrock passive-effect map contains **449 rules across 284 owner keys**. The base pack and Hydra hotfix copies of passiveEffects.js have identical SHA-256 hashes (base file: fac9dc0a3dec1bd8172a32f90e7a08e5072924b3fc563ca2fd504681b18fbc73).

The immunity map contains **137 owner keys and 292 individual immunity assignments**. The base pack and Hydra hotfix tagImmunities.js copies are compared during generation and must match before either is accepted.

The passive generator retains each rule's owner key, effect ID, source level (1-based), duration in ticks, original condition expression and source script. The common Java calculator implements the source's stacking, minimum-duration, immunity, opposing-pair subtraction and resistance/regeneration caps.

The owner keys consist of fixed item/slot keys plus four runtime-only source tags: arena:conscious_charge, arena:mask_charged, archaic_scroll and bloodemblem_active. The common runtime catalog classifies these separately so platform adapters can add them from player state.

## Condition translation boundary

The Java condition evaluator intentionally implements only the small expression subset found in the source map: string/number/boolean/null literals, property paths, optional chaining, string/collection includes, equality/ordering comparisons, !, &&, || and parentheses. It does not execute Bedrock JavaScript.

The current platform snapshots provide values for dimension, block IDs at feet/head/below, health, equipped armor and hand items, sneaking, sleeping, falling, experience level, velocity, time-of-day and player command tags. Missing dynamic properties compare as false for numeric conditions, matching JavaScript's relational behavior for an undefined value. Their persistent storage and the active ability events that update them still need to be ported.

## Asset coverage and scope

The generator maps the 621 local item definitions to original icon textures, English display names where present, and generated flat item models. The 21 slot glyphs are copied from the original resource packs where present; the source-reused glyphs remain reused.

The archives also contain armor, weapons, blocks, entities, recipes, loot and unrelated scripts. They are not automatically included in the accessory registry solely because they are wearable. Supporting content required by trinket behavior will be inventoried and ported as separate tasks.
