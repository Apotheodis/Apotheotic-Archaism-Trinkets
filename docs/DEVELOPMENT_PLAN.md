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
- 621 local item definitions registered as Java items; 236 unresolved IDs remain optional references indexed by their original IDs for companion-mod recognition.
- 21 native Curios slots and 21 native Trinkets slots with player assignments and matching item tags.
- Original item textures, language names, generated flat/handheld models and source slot glyphs.
- Item profile extraction for source stack size, durability, base damage, fire resistance, rarity, glint, hand-equipped flag, offhand allowance and wearable metadata.
- Loader registration applies stack size, durability, rarity and fire resistance; hand-equipped items receive handheld models. Item-specific damage, glint, offhand and wearable semantics still need platform implementations.
- Common slot/definition registry indexed by Bedrock source ID and Java item ID, including external optional IDs.
- Static-stat aggregation with source rounding, minimum clamps and `rush_of_fear_on` base speed condition; health, attack and speed are projected onto transient vanilla attribute modifiers and reconciled on equipment changes.
- Optional Apothic Attributes metadata for Forge 1.20.1 and NeoForge 1.21.1; Fabric targets remain vanilla-attribute compatible because the supplied JARs are Forge/NeoForge-only.
- 449 passive-effect rules and 137 immunity owner keys / 292 effect immunity assignments generated into the common runtime catalog.
- Common passive condition evaluator and effect calculator for source stacking, minimum duration, immunity filtering, opposing-effect subtraction and amplifier caps.
- Native Curios/Trinkets inventory readers on all four platforms, mapping native slot IDs to the same source owner keys.
- Persistent player counters for hit/kill/mining/momentum/night state, source timeout handling and defensive third-hit retaliation.
- Source kill-triggered status/area abilities and kill XP bonuses across all four loader adapters; fractional XP bonus remainders persist in player tags.
- Sacred Skull offensive critical proc and defensive heal/reflect proc are integrated into all four damage adapters with common deterministic 20%/30% threshold tests; Fabric 1.20.1 defers the defensive follow-up because its available event is pre-damage.
- CI checks for generated resources, common invariants and independent loader builds.

## Remaining development sequence

1. Finish CI validation of the generated item profile changes and all four loaders; publish the four JAR artifacts.
2. Validate the dedicated unbound-by-default Dash key integration on all four loaders. Fabric 1.20.1/1.21.1 use native client key mappings and C2S requests; Forge 1.20.1 uses RegisterKeyMappingsEvent and a SimpleChannel; NeoForge 1.21.1 uses RegisterKeyMappingsEvent and typed payload networking. All four server adapters validate equipped dash accessories, falling state, curse state and charges, apply the common momentum-aligned impulse, and reset dash charges on landing. Verify builds, client controls and multiplayer behavior. The independent extra-jump input/server adapters are now implemented on all four loaders using ordinary jump input; verify the build matrix and multiplayer behavior, including independent charge resets.
3. Implement source-specific item classes and use actions, attack attributes, glint, offhand and wearable behavior.
4. Apply static accessory stats as Minecraft attributes and damage/resistance hooks without duplicate application.
5. Port remaining event abilities, cooldowns, death/drop, kill, movement, sleep and player-use behavior.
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
