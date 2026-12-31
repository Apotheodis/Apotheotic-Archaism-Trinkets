# Bedrock source analysis

## Provenance

Analysis is based on all four user-provided MCADDON archives committed to the repository. Main registry scripts are under each pack's `scripts/trinkets/*.js`. In the base pack, the most relevant sources are `scripts/main.js`, `scripts/trinkets/trinkets.js`, `scripts/trinkets/trinketsInv.js`, `scripts/trinkets/passiveEffects.js`, and `scripts/trinkets/ornate_stats.js`.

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

The source manager declares 21 custom accessory slots and uses a dedicated manager entity `twm:trinket_manager` plus player tags. Java replaces this emulation with native Curios/Trinkets inventory slots. The slots named `head`, `body`, and `feet` are accessory slots and must not be silently mapped to vanilla armor.

The generated Curios data defines slot types, player entity assignments, and `curios:<slot-id>` item tags. Trinkets data defines slot groups/types, player entity assignments, and the corresponding group/slot item tags. Both APIs use the same 21-slot source mapping.

## Static stats

The Bedrock `getPlayerStats()` calculation starts from base values, adds numeric modifiers for equipped accessories and ornate items, rounds each running sum to three decimal places, and applies minimum clamps. Base movement speed is 0.1, or 0.2 while the `rush_of_fear_on` player tag exists.

The common Java `AccessoryStats` implements the observed static aggregation contract. Loader-specific attribute and damage adaptation remains separate work.

## Passive effects

The Bedrock passive-effect map contains **449 rules across 284 owner keys**. It is present in both the base pack and Hydra hotfix pack; the two `passiveEffects.js` files are byte-identical (SHA-256 `fac9dc0a3dec1bd8172a32f90e7a08e5072924b3fc563ca2fd504681b18fbc73`).

The generator preserves each rule's owner key, effect ID, 1-based level, duration in ticks, original condition expression, and source script. The original `giveEffect()` logic:

- adds levels for multiple active rules that produce the same effect;
- keeps the shortest duration for a combined effect;
- excludes effects blocked by source immunity tags;
- resolves opposing pairs by subtracting the weaker level, cancelling both when equal;
- caps resistance and regeneration at level 4.

The common `PassiveEffectCalculator` implements stacking, immunity filtering, opposing-effect resolution, duration selection, and the two caps. It accepts a condition predicate rather than evaluating Bedrock JavaScript. Expressions involving dimensions, blocks, health, player tags, dynamic properties, velocity, equipment, or time-of-day still require explicit platform-side translations.

## Asset coverage and scope

The generator maps the 621 local item definitions to original icon textures, English display names where present, and generated flat item models. The 21 slot glyphs are copied from the original RP where present; source-reused glyphs remain reused.

The archives also contain armor, weapons, blocks, entities, recipes, loot, and unrelated scripts. They are not automatically included in the accessory registry solely because they are wearable. Supporting content required by trinket behavior will be inventoried as its own porting task.
