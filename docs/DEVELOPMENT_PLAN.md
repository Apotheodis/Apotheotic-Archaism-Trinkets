# Development plan

## Target matrix

| Minecraft | Loader | Accessory API | Java bytecode |
|---|---|---|---|
| 1.20.1 | Forge | Curios | 17 |
| 1.20.1 | Fabric | Trinkets | 17 |
| 1.21.1 | NeoForge | Curios | 21 |
| 1.21.1 | Fabric | Trinkets | 21 |

Each target is an isolated Gradle build under platforms/, sharing common source registries and calculations.

## Implemented foundation and runtime slice

- 857 unique source accessory IDs from 1,766 registry entries across all four Bedrock archives.
- 621 local item definitions registered in Java; 236 unresolved references retained as optional tags, not fabricated items.
- 21 native Curios slots and 21 native Trinkets slots with player assignments and matching item tags.
- Original item textures, language names, generated flat item models and source slot glyphs.
- Common slot/definition registry indexed by Bedrock source ID and Java item ID.
- Static-stat aggregation with source rounding, minimum clamps and rush_of_fear_on base speed condition.
- 449 passive-effect rules and 137 immunity owner keys / 292 effect immunity assignments generated into the common runtime catalog.
- Common passive condition evaluator and effect calculator for source stacking, minimum duration, immunity filtering, opposing-effect subtraction and amplifier caps.
- Native equipment readers in all four platform modules; each maps Curios/Trinkets slot identifiers back to the same source owner keys.
- Server-side passive-effect tick adapters run on the source's 50-tick cadence.
- CI matrix for the common code and all four game-loader builds.

## Remaining development sequence

1. Finish CI validation of the new passive runtime adapters and publish the four JAR artifacts.
2. Port dynamic-property persistence and the active abilities that modify the source counters/tags.
3. Convert all Java placeholder items into source-appropriate item classes, with full names, tooltips, rarity, use actions, durability and item behavior.
4. Apply static stats as Minecraft attributes and damage/resistance hooks without duplicate application.
5. Finish item-specific event abilities, cooldowns, death/drop, kill, damage, movement and sleep behavior.
6. Port recipes, loot, crafting stations, supporting blocks/entities and projectiles required by accessories.
7. Add optional companion-mod mappings with graceful degradation and a cross-mod compatibility matrix.
8. Test client UI, slot equip/unequip, multiplayer synchronization, dedicated servers, death/drop rules, item transfer/shift-click, save/reload and data parity across all four loader targets.

## Compatibility rules

- Curios for Forge/NeoForge; Trinkets for Fabric. Do not require both APIs in one instance.
- Companion mods remain optional; absent integrations must not cause classloading failures.
- Prefer loader APIs and events over mixins.
- Keep gameplay calculations in common; platform modules adapt inventory access, game state and the event lifecycle.
- Ensure each equipped item contributes once during transfer, shift-click or API-driven slot changes.
- Keep authoritative effect calculation on the logical server and let Minecraft synchronize resulting status effects.

## Toolchain notes

Fabric Loom 1.11 runs on JDK 21 even for the Fabric 1.20.1 build; that target still compiles Java 17 bytecode. Forge 1.20.1 uses Java 17. NeoForge and Fabric 1.21.1 use Java 21.
