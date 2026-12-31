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
- 236 unresolved IDs retained as optional tag references, not represented by fabricated items.
- 21 logical accessory slots with Curios and Trinkets data files.
- Original item icon textures, language names, flat item models, and source empty-slot glyphs generated from the add-on archives.
- Common Java slot/definition/registry model and a static stat calculator with source rounding, minimum clamps, and the `rush_of_fear_on` base speed condition.
- CI workflow matrix for common checks and all four independent loader builds.

## Remaining development sequence

1. Confirm all four Gradle platform builds and validate the generated Curios/Trinkets resource formats in actual modded clients.
2. Replace generic placeholder item instances with source-appropriate item classes and complete metadata.
3. Port recipes, loot, crafting stations, and supporting blocks/entities required by accessories.
4. Port static stats into Minecraft attributes and damage/resistance hooks without duplicate application.
5. Port conditional passive effects and event abilities using server-authoritative loader events.
6. Port cooldowns, counters, dynamic properties, subpack variants, and client presentation.
7. Add optional companion-mod mappings and broader ecosystem compatibility.
8. Test single-player, dedicated server, multiplayer sync, death/drop rules, inventory transfer, shift-click, save/reload, and cross-loader data parity.

## Compatibility rules

- Curios for Forge/NeoForge; Trinkets for Fabric. Do not require both APIs in one instance.
- Companion mods remain optional; absent integrations must not cause classloading failures.
- Prefer loader APIs and events over mixins.
- Put gameplay calculations in `common`; platform modules adapt the inventory and event lifecycle.
- Ensure each equipped item contributes once even during transfer, shift-click, or API-driven slot changes.
- Keep authoritative state on the logical server and synchronize only what the client needs.

## Toolchain baselines

- Gradle 8.14.3 / JDK 21 for CI runtime.
- ForgeGradle 6.x; 1.20.1 bytecode release 17.
- Fabric Loom 1.11.8.
- NeoGradle 7.1.38 / NeoForge 21.1.235.
- Python 3.10+ for deterministic catalog and asset generation.

The foundation is not yet a complete playable content port. Actual slot equip behavior, item-specific effects, recipes, loot, abilities, optional integrations, and in-game tests remain outstanding.
