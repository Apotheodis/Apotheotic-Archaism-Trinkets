# Bedrock source analysis

## Provenance

Analysis is based on all four user-provided MCADDON archives committed to the repository. Main registry scripts are under each pack's `scripts/trinkets/*.js`. In the base pack, the most relevant sources are `scripts/main.js`, `scripts/trinkets/trinkets.js`, `scripts/trinkets/trinketsInv.js`, `scripts/trinkets/passiveEffects.js`, and `scripts/trinkets/ornate_stats.js`.

## Combined registry inventory

| Metric | Count |
|---|---:|
| Raw registry entries across packs | 1,766 |
| Unique accessory identifiers | 857 |
| Base pack unique identifiers | 794 |
| Additional V1.4 expansion identifiers | 63 |
| Local item definitions found | 621 |
| IDs without local item definition in supplied archives | 236 |
| Logical accessory slots | 21 |

The Hydra package repeats a subset of the base registry. The Tragedy package contains no separate trinket registry. The 236 unresolved references may be companion content, omitted subpack data, or stale records; the source scan cannot distinguish those causes conclusively.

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
| gauntlet | 41 | feet | 36 |
| archaiccharm | 33 | doll | 29 |
| face | 26 | body | 21 |
| gauntletleft | 38 | heartycharm | 13 |
| book | 12 | | |

## Equipment semantics

The source manager declares 21 custom accessory slots and uses a dedicated manager entity `twm:trinket_manager` plus player tags. These are independent accessory slots: in particular `head`, `body`, and `feet` must not be silently mapped to vanilla armor slots.

The merged registry composes Archaism, Dorio, vanilla amulets, Euforia, Cataclysmical, crystalline, and companion-content references. All source IDs and assignments are preserved in the generated catalog. Where no local item JSON exists, a soft optional tag reference is generated instead of creating a fake Java item.

## Static stats and contextual behavior

The Bedrock `getPlayerStats()` calculation starts from base values, adds numeric modifiers for equipped accessories and ornate items, rounds each running sum to three decimal places, and applies minimum clamps. Base movement speed is 0.1, or 0.2 while the `rush_of_fear_on` player tag exists.

The same packs include conditional effects and event-triggered abilities tied to dimension, blocks, movement, health, kills, damage, item use, sleep, and dynamic properties. Those behaviors are not accurately expressible as a fixed attribute modifier; they need server-side handlers and state synchronization.

## Asset coverage

The generator maps the 621 local item definitions to their original icon textures, names, and flat item models. The 21 Java accessory slots also use source empty-slot UI textures where available. Some slot icons are reused where the Bedrock resource pack reuses a glyph.

The archives also include armor, weapons, blocks, entities, recipes, loot, and unrelated scripts. These are not automatically classified as accessories solely because they are wearable. The source registry remains the authoritative inclusion list for this first accessory-focused port.
