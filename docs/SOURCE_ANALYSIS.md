# Bedrock source analysis

## Provenance

Analysis performed from the four MCADDON archives stored in this repository and the user-provided ZIP archive, 2026-12-31. The primary accessory registry is in the base pack at:

- `ArchaismTrinkets(BP)(normal)/scripts/trinkets/*.js`
- Main entrypoint: `ArchaismTrinkets(BP)(normal)/scripts/main.js`
- Accessory manager: `scripts/trinkets/trinketsInv.js`
- Static registry composition: `scripts/trinkets/trinkets.js`
- Static numeric stat aggregation: `getPlayerStats` in `scripts/trinkets/trinkets.js`
- Conditional potion effects: `scripts/trinkets/passiveEffects.js`

The generated registry is reproducible using `tools/generate_accessory_catalog.py`.

## Registry inventory

| Measure | Observed |
|---|---:|
| Raw registry entries with a slot | 801 |
| Unique accessory identifiers | 794 |
| Duplicate registry IDs | 7 |
| Logical accessory slots | 21 |
| IDs with a matching item JSON in the archive scan | 621 |
| IDs with no matching item JSON in the scan | 173 |

The 173 unresolved IDs are retained in the catalog. Several belong to separate companion content namespaces; the scan result does not prove they are unused or absent from every source mechanism.

### Namespace counts

| Namespace | IDs |
|---|---:|
| arena | 565 |
| eu | 72 |
| magnumopus | 43 |
| g | 40 |
| mnra_cata | 26 |
| amarite | 20 |
| twm | 16 |
| ip | 11 |
| item | 1 |

### Slot assignment counts

| Source slot | Assignments |
|---|---:|
| ring | 97 |
| earring | 85 |
| earringdown | 85 |
| necklace | 83 |
| amulet | 82 |
| talisman | 57 |
| charm | 55 |
| rune | 49 |
| runedown | 49 |
| head | 43 |
| witherring | 42 |
| witherringdown | 42 |
| gauntlet | 38 |
| gauntletleft | 38 |
| archaiccharm | 33 |
| feet | 32 |
| doll | 28 |
| face | 26 |
| body | 19 |
| heartycharm | 13 |
| book | 12 |

Multi-slot entries are counted once for every slot they can occupy.

## Important architectural finding

The Bedrock pack does not equip accessories through ordinary armor slots. The custom manager declares 21 logical slots and mirrors equipped items through player tags and a dedicated inventory entity. The Java port should replace that emulation with native Curios or Trinkets inventories, while preserving slot identity and equip/unequip behavior.

Do not map source slots named `head`, `body`, or `feet` to vanilla armor equipment. They are separate accessory slots in the Bedrock accessory manager.

## Scope boundaries

The packs also contain armor, weapons, blocks, entities, recipes, loot, and unrelated scripts. They are not automatically accessories merely because they are wearable or appear in an expansion archive. The trinket registry is the first authoritative inclusion list.

The accessory registry composes Archaism, Dorio, vanilla amulets, Euforia, Cataclysmical, crystalline, and optional companion items. Keep optional companion IDs distinguishable so the Java mod does not hard-depend on unrelated mods.

## Source behavior that must be preserved

- Static numeric modifiers are added across equipped accessories, rounded to three decimal places, then clamped to source minimum values.
- Conditional passive effects depend on world state, dimension, player state, blocks, health, or other equipment.
- Many abilities are event-driven (damage, death, use, kill, movement, sleep, inventory changes) and cannot be faithfully represented as flat attribute modifiers.
- Some pieces use player dynamic properties/counters and paired-slot state.
- The source includes subpack variants that change armor/death-loss behavior; those options need an explicit Java configuration equivalent rather than silent omission.

The initial Java core implements only the static numeric aggregation contract. Dynamic effects and event abilities remain porting work.
