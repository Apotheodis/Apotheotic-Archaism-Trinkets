# Apotheotic Archaism Trinkets

A Java Edition port of the Archaism Trinkets Bedrock add-on.

## Target matrix

| Minecraft | Loader | Accessory API | Java bytecode |
|---|---|---|---|
| 1.20.1 | Forge | Curios | 17 |
| 1.20.1 | Fabric | Trinkets | 17 |
| 1.21.1 | NeoForge | Curios | 21 |
| 1.21.1 | Fabric | Trinkets | 21 |

One loader-independent gameplay core backs four isolated platform builds. Curios and Trinkets are native loader-specific integrations and are not expected to be installed together.

## Source-derived coverage

The four supplied Bedrock archives contain **857 unique accessory identifiers** in 1,766 registry entries across **21 logical slots**. The source scan found local item definitions for **621 items**. Another **236 identifiers** have no local item definition in the supplied archives.

All 857 IDs remain in the common runtime registry. The 621 local definitions are registered as Java items; the 236 unresolved IDs retain their original namespaced IDs and use standard optional item-tag entries. If an installed companion mod provides one of those original IDs, the native Curios/Trinkets reader recognizes it without adding a hard dependency or fabricating a replacement item.

The passive-effects map contains **449 rules across 284 owner keys**, including four runtime-state tags that are not fixed item/slot pairs. The passive immunity map contains **137 owner keys and 292 effect-immunity assignments**. Base and Hydra hotfix script copies are compared during generation.

## Implemented

- Generated common registry for all 857 source accessory records, with 621 local item IDs and 236 optional external IDs.
- 21 Curios slot definitions, player assignment data and standard item tags.
- 21 Trinkets slot definitions, a dedicated group ID, player assignment data and standard item tags.
- Original item textures, English names, flat item models and source empty-slot glyphs.
- Common source-compatible static-stat aggregation.
- Common passive-effect and immunity catalogs.
- Common stacking, duration, opposing-effect, immunity and amplifier-cap rules.
- A restricted source-condition evaluator for literals, item/block/world/player paths, includes, comparisons, boolean operators and parentheses.
- Fabric adapters that read native Trinkets inventories and run passive effects server-side.
- Forge and NeoForge adapters that read native Curios inventories and run the same common effect service server-side.
- Persistent source counters for hit, kill, mining, momentum and nights-without-sleep state.
- Server-side damage, kill, block-break and player-death event hooks for counter updates.
- CI validation for generated API resources and independent builds for all four loaders; successful builds upload JAR artifacts.

## Current limitations

The registered local item objects are generic one-stack placeholders. Passive conditions for blocks, dimension, health, armor/equipment, player tags, sneaking/sleeping/falling, velocity, XP level and time-of-day are mapped from Java player/world snapshots. Dynamic counters persist in entity tags, but not every item-specific active ability, timer, effect payload, visual or particle action has been ported.

Some source items depend on other add-ons or companion mods not included in the supplied archives. Their IDs are optional; their missing behavior is not fabricated. Static attribute/damage integration, complete recipes/loot/supporting blocks/entities, slot UI runtime validation and in-game client/server regression tests remain in progress. CI build success proves compile/package compatibility only, not full gameplay parity.

## Build

CI uses Python 3.10+ and JDK 21; the 1.20.1 artifacts target Java 17 bytecode. Each target has a separate Gradle build under `platforms/`. Catalogs and assets are generated from the four bundled MCADDON archives.

See the source analysis and development plan in `docs/`.
