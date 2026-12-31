# Apotheotic Archaism Trinkets

A Java Edition port of the Apotheotic Archaism / Archaism Trinkets Bedrock add-on, targeting four loader builds:

| Minecraft | Loader | Accessory API |
|---|---|---|
| 1.20.1 | Forge | Curios |
| 1.20.1 | Fabric | Trinkets |
| 1.21.1 | NeoForge | Curios |
| 1.21.1 | Fabric | Trinkets |

The project uses a shared gameplay core and thin loader-specific adapters. The original Bedrock item identifiers, slot assignments, numerical modifiers, and behavior scripts are the source of truth.

## Current development state

- Source archives: four uploaded MCADDON archives, already present in the repository.
- Accessory registry: 794 unique IDs extracted from 801 source registry entries.
- Slot model: 21 dedicated accessory slots represented in the shared Java core.
- Curios/Trinkets data generation: implemented by `tools/generate_accessory_catalog.py`.
- Shared Java core: slot model, immutable item definition, duplicate-safe registry, and static-stat calculator.
- Loader entrypoints and actual item/gameplay implementations: not yet complete.

## Build

Requirements: Python 3.10+ and Gradle 8.10.2+; JDK 17 is used as the common bytecode target. The Minecraft 1.21.1 platform projects will use Java 21 toolchains.

Run:

```sh
gradle build smokeTest
```

The build extracts the accessory registry from `ArchaismTrinketsV1.4.2-AddOn.mcaddon` and generates Curios and Trinkets slot definitions into the shared resources directory.

## Source and behavior

See [docs/SOURCE_ANALYSIS.md](docs/SOURCE_ANALYSIS.md) and [docs/DEVELOPMENT_PLAN.md](docs/DEVELOPMENT_PLAN.md). The Bedrock scripts contain conditional effects and event-driven abilities; those are intentionally not approximated as static item modifiers.
