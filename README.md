# Apotheotic Archaism Trinkets

A Java Edition port of the Archaism Trinkets Bedrock add-on.

## Initial target matrix

| Minecraft | Loader | Accessory API | Java bytecode |
|---|---|---|---|
| 1.20.1 | Forge | Curios | 17 |
| 1.20.1 | Fabric | Trinkets | 17 |
| 1.21.1 | NeoForge | Curios | 21 |
| 1.21.1 | Fabric | Trinkets | 21 |

One loader-independent gameplay core backs four isolated platform builds. Curios and Trinkets are native loader-specific integrations and are not expected to be installed together.

## Source-derived coverage

The four supplied Bedrock archives contain **857 unique accessory identifiers** in 1,766 registry entries across **21 logical slots**. The source scan found local item definitions and original icon textures for **621 items**. Another **236 identifiers** are retained as optional references because no local item definition was present in the supplied archives; those entries are not fabricated into Java items.

The source passive-effects script contains **449 rules across 284 owner keys**. The base and Hydra hotfix copies have identical SHA-256 hashes; the generator verifies that they remain semantically identical before creating the common catalog. Original Bedrock condition expressions are preserved verbatim and are not evaluated as JavaScript.

## Implemented foundation

- Generated common registry for all 857 source accessory records and 621 local Java item mappings.
- 21 native Curios slots and 21 native Trinkets slots, assigned to player entities.
- Original item textures, English names, flat item models, and source empty-slot glyphs.
- Common source-compatible static-stat aggregation.
- Common passive-effect rule catalog and effect stacking/conflict/immunity calculator.
- Four Gradle platform projects and a CI matrix that builds each loader independently.

Items are currently generic one-stack placeholders. Conditional-expression evaluation, Minecraft attribute/damage application, active abilities, recipes, loot, supporting blocks/entities, and in-game runtime verification are still in progress.

## Build

Python 3.10+ and JDK 21 are used by CI. The 1.20.1 artifacts target Java 17 bytecode. Each target has a separate Gradle build under `platforms/`; generated resources come from the four bundled MCADDON archives.

See [source analysis](docs/SOURCE_ANALYSIS.md) and [development plan](docs/DEVELOPMENT_PLAN.md).
