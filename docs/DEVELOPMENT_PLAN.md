# Development plan

## Target matrix

| Minecraft | Loader | Accessory API | Java bytecode |
|---|---|---|---|
| 1.20.1 | Forge | Curios | 17 |
| 1.20.1 | Fabric | Trinkets | 17 |
| 1.21.1 | NeoForge | Curios | 21 |
| 1.21.1 | Fabric | Trinkets | 21 |

Each target is an isolated Gradle build under `platforms/`, sharing the `common` code and generated resources.

## Implemented foundation

- Combined source catalog: 857 unique IDs from 1,766 registry entries across the four packs.
- 621 local Bedrock item definitions registered as Java items by all four entrypoints.
- 236 unresolved IDs retained as optional references, not represented by fabricated items.
- 21 logical accessory slots, with Curios and Trinkets definitions, item tags, and player-entity assignments.
- Original item textures, English names, flat item models, and source slot glyphs.
- Common Java source-ID/Java-ID/slot registry.
- Static-stat aggregation with source rounding, minimum clamps, and `rush_of_fear_on` base speed condition.
- 449 passive-effect rules extracted into the common registry, preserving raw source conditions.
- Common passive-effect calculator with source stacking, immunity, conflict subtraction, shortest-duration selection, and level caps.
- CI matrix for the common core and four independent loader builds.

## Remaining development sequence

1. Complete CI validation of the latest commit and publish build artifacts for all four targets.
2. Translate passive-effect conditions into safe, testable context predicates on each loader; do not evaluate raw JavaScript.
3. Replace generic placeholder item instances with source-appropriate item classes and complete metadata.
4. Port static stats into Minecraft attributes and damage/resistance hooks without duplicate application.
5. Port active abilities, cooldowns, counters, dynamic properties, and event-driven behavior.
6. Port recipes, loot, crafting stations, and supporting blocks/entities required by accessories.
7. Add optional companion-mod mappings and broader content/client/server ecosystem compatibility.
8. Test single-player, dedicated server, multiplayer sync, death/drop rules, inventory transfer, shift-click, save/reload, and cross-loader data parity.

## Compatibility rules

- Curios for Forge/NeoForge; Trinkets for Fabric. Do not require both APIs in one instance.
- Companion mods remain optional; absent integrations must not cause classloading failures.
- Prefer loader APIs and events over mixins.
- Put gameplay calculations in `common`; platform modules adapt the inventory and event lifecycle.
- Ensure each equipped item contributes once during transfer, shift-click, or API-driven slot changes.
- Keep authoritative state on the logical server and synchronize only what clients need.

## Toolchain notes

CI uses JDK 21 for Fabric Loom 1.11; the 1.20.1 game artifacts are still compiled for Java 17 bytecode. Forge 1.20.1 builds with a Java 17 toolchain. NeoForge and Fabric 1.21.1 use Java 21.
