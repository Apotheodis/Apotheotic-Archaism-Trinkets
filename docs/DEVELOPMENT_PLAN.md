# Development plan

## Target matrix

| Minecraft | Loader | Accessory API | Java bytecode |
|---|---|---|---|
| 1.20.1 | Forge | Curios | 17 |
| 1.20.1 | Fabric | Trinkets | 17 |
| 1.21.1 | NeoForge | Curios | 21 |
| 1.21.1 | Fabric | Trinkets | 21 |

Each target is an isolated Gradle build under `platforms/`, sharing common source registries and calculations.

## Implemented foundation and runtime slice

- 857 unique source accessory IDs from 1,766 registry entries across all four Bedrock archives.
- 621 local item definitions registered in Java; 236 unresolved IDs remain optional references and are indexed by their original namespaced IDs for companion-mod recognition.
- 21 native Curios slots and 21 native Trinkets slots with player assignments and matching item tags.
- Correct upstream resource layout: Curios slots under `curios/slots`, Trinkets slot groups/types under `trinkets/slots`, and standard optional tag-entry objects for unresolved companion items.
- Original item textures, language names, generated flat item models and source slot glyphs.
- Common slot/definition registry indexed by Bedrock source ID and Java item ID, including externally supplied IDs.
- Static-stat aggregation with source rounding, minimum clamps and `rush_of_fear_on` base speed condition.
- 449 passive-effect rules and 137 immunity owner keys / 292 effect immunity assignments generated into the common runtime catalog.
- Common passive condition evaluator and effect calculator for source stacking, minimum duration, immunity filtering, opposing-effect subtraction and amplifier caps.
- Native equipment readers in all four platform modules; each maps Curios/Trinkets slot identifiers back to the same source owner keys.
- Persistent source counters for hit/kill/mining/momentum/night state and server-side event hooks on Fabric, Forge and NeoForge.
- CI checks for generated data layout, common invariants and independent loader builds.

## Remaining development sequence

1. Finish CI validation of the latest event-driven runtime changes and publish the four JAR artifacts.
2. Complete source-specific active abilities, including exact counter-triggered damage changes, status effects, cooldowns, temporary tags and dynamic-property timers.
3. Convert generic item registrations into source-appropriate item classes with names, tooltips, rarity, use actions, durability and item behavior.
4. Apply static stats as Minecraft attributes and damage/resistance hooks without duplicate application.
5. Port all remaining event abilities, death/drop rules, kills, movement, sleep and player-use behavior.
6. Port recipes, loot, crafting stations, supporting blocks/entities and projectiles required by accessories.
7. Add optional companion-mod mappings with graceful degradation and a cross-mod compatibility matrix.
8. Test client UI, slot equip/unequip, multiplayer synchronization, dedicated servers, death/drop rules, item transfer/shift-click, save/reload and data parity across all four loader targets.

## Compatibility rules

- Curios for Forge/NeoForge; Trinkets for Fabric. Do not require both APIs in one instance.
- Unresolved source IDs are optional tag entries; do not fabricate substitutes or hard-depend on a companion mod.
- Companion integrations must not cause classloading failures when their mod is absent.
- Prefer loader APIs and events over mixins.
- Keep gameplay calculations in `common`; platform modules adapt inventory access, game state and event lifecycle.
- Ensure each equipped item contributes once during transfer, shift-click or API-driven slot changes.
- Keep authoritative effect calculation on the logical server and let Minecraft synchronize resulting status effects.

## Toolchain notes

Fabric Loom 1.11 runs on JDK 21 even for Fabric 1.20.1; that artifact still targets Java 17 bytecode. Forge 1.20.1 uses Java 17. NeoForge and Fabric 1.21.1 use Java 21.
