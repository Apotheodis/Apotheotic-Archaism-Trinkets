# Apotheotic Archaism Trinkets

A Java Edition port of the Archaism Trinkets Bedrock add-on.

## Target matrix

| Minecraft | Loader | Accessory API | Java bytecode |
|---|---|---|---|
| 1.20.1 | Forge | Curios | 17 |
| 1.20.1 | Fabric | Trinkets | 17 |
| 1.21.1 | NeoForge | Curios | 21 |
| 1.21.1 | Fabric | Trinkets | 21 |

One loader-independent gameplay core backs four isolated platform builds. Curios and Trinkets are native loader-specific integrations; they are not expected to be installed together.

## Source-derived coverage

The four supplied Bedrock archives contain **857 unique accessory identifiers** in 1,766 registry entries across **21 logical slots**. The source scan found local item definitions and original icon textures for **621 items**. Another **236 identifiers** are retained as optional references because no local item definition was present in the supplied archives; those entries are not fabricated into Java items.

The passive-effects map contains **449 rules across 284 owner keys**, including four runtime-state tags that are not fixed item/slot pairs. The passive immunity map contains **137 owner keys and 292 effect-immunity assignments**. The base and Hydra hotfix scripts are checked for identical source content before the common Java catalogs are generated.

## Implemented

- Generated common registry for all 857 source accessory records and 621 local Java item mappings.
- 21 Curios slot definitions, player assignment data and item tags.
- 21 Trinkets slot definitions, player assignment data and item tags.
- Original item textures, English names, flat item models and source empty-slot glyphs.
- Common source-compatible static-stat aggregation.
- Common passive-effect and immunity catalogs.
- Common stacking, duration, opposing-effect, immunity and amplifier-cap rules.
- A restricted source-condition evaluator for literals, item/block/world/player paths, includes, comparisons, boolean operators and parentheses.
- Fabric adapters that read native Trinkets inventories and run passive effects server-side.
- Forge and NeoForge adapters that read native Curios inventories and run the same common effect service server-side.
- Four independent Gradle platform builds and a CI matrix that uploads loader JAR artifacts.

## Current limitations

The registered item objects are still generic one-stack placeholders. Passive conditions for blocks, dimension, health, armor/equipment, player tags, sneaking/sleeping/falling, velocity, XP level and time-of-day are mapped from the Java player/world snapshot. Bedrock dynamic properties are not yet persisted or migrated, so conditions requiring those counters remain inactive until their associated active abilities and state updates are ported.

Recipes, loot, crafting stations, supporting blocks/entities, full item-specific active abilities, static attribute/damage integration, slot UI validation and in-game client/server regression testing remain in progress. Successful CI builds prove compile/package compatibility only; they do not establish full gameplay parity.

## Build

CI uses Python 3.10+ and JDK 21; the 1.20.1 artifacts target Java 17 bytecode. Each target has a separate Gradle build under platforms/. The full accessory and passive-data catalogs are generated from the four bundled MCADDON archives.

See the source analysis and development plan in docs/.
