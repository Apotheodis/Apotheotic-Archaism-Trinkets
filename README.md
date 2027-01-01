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

## Movement controls

- **Dash:** dedicated `Dash` key mapping, unbound by default on all four loader targets. Assign it under Options → Controls → Key Binds → Apotheotic Archaism Trinkets.
- Dash requests are validated and executed by the logical server. Equipped dash accessories, falling state, curse state, available uses, impulse and per-tick request throttling are server-controlled.
- **Extra jumps:** use the ordinary Jump key while airborne and falling. Each loader sends an empty request; the logical server validates the player, equipped jump accessories, curse state, charge count and per-tick throttle before applying the source-derived impulse. Jump charges reset on landing and remain independent from Dash charges.

## Source-derived coverage

The four supplied Bedrock archives contain **857 unique accessory identifiers** in 1,766 registry entries across **21 logical slots**. The source scan found local item definitions for **621 items**. Another **236 identifiers** have no local item definition in the supplied archives.

All 857 IDs remain in the common runtime registry. The 621 local accessory definitions are registered as Java items; the 236 unresolved accessory IDs retain their original namespaced IDs and use standard optional item-tag entries. In addition, the generator now registers every locally defined item from all four source archives—not only accessories—so ordinary gameplay items referenced by abilities (including soul drops and staffs) receive their source-derived item settings, names, textures and item models. A generated Java-ID-to-Bedrock-ID map covers all of these items, allowing gameplay adapters to resolve non-accessory held and dropped items back to their exact source identifiers.

The passive-effects map contains **449 rules across 284 owner keys**, including runtime-state tags that are not fixed item/slot pairs. The passive immunity map contains **137 owner keys and 292 effect-immunity assignments**.

## Implemented

- Generated common accessory registry and item profiles for all local Bedrock item definitions, plus every other locally defined source item used by gameplay scripts; a generated source-ID map resolves every local Java item ID back to its Bedrock identifier.
- 21 native Curios slots and 21 native Trinkets slots, with player assignments and item tags.
- Original item textures, English names, flat/handheld item models and source empty-slot glyphs.
- Java item stack limits, durability, rarity and fire resistance from the source item components.
- Common source-compatible static-stat aggregation, applied as transient max-health, attack-damage and movement-speed attribute modifiers.
- Optional Apothic Attributes compatibility metadata on Forge 1.20.1 (`attributeslib`) and NeoForge 1.21.1 (`apothic_attributes`); the supplied JARs are not Fabric builds, so Fabric remains vanilla-attribute compatible.
- Common passive-effect and immunity catalogs and a restricted source-condition evaluator.
- Native Curios/Trinkets inventory readers and server-side passive-effect calculation on all four loaders.
- Persistent source counters for hit, kill, mining, momentum and nights-without-sleep state.
- Server-side damage, kill, block-break and player-death event hooks, plus defensive third-hit retaliation.
- Source-derived kill XP bonuses for the experience amulet, hook gauntlets, Agustin Doll, emerald earrings and extraction runes; fractional XP is persisted between kills so sub-point bonuses are not discarded.
- Source kill-triggered effects for Rhetoric Skull, Bravery Ring, Rage Stone, Marble Skull Charm, Archaic Sacred Skull, Blossom Crown and Bloodbound Emblem.
- Soul Taker kill drops: while wearing `arena:soul_taker_head`, zombie/skeleton/spider/cave-spider kills have a 10% chance to drop their matching soul; blaze and magma-cube kills have a 5% chance. Bedrock's `minecraft:magma` entity is mapped to Java's `minecraft:magma_cube`.
- Conscious Star active-use action: sneaking while using an item with the charm equipped consumes 10 XP levels, hits non-item/non-XP entities 1–7 blocks away for 10 magic damage, applies the source 2.0 horizontal / 0.5 vertical knockback, and starts a persistent 400-tick cooldown. The original held-item use is not cancelled; validation and effects run on the server across all four loaders.
- Sacred Skull's stored combat state: 20% offensive critical proc (adds the source +1 critical multiplier and consumes the charge only on success) and 30% direct-hit defensive heal/reflect proc (does not consume the charge), protected from recursive damage callbacks.
- CI validation for generated resources and independent builds for all four loaders; successful builds upload JAR artifacts.

## Current limitations

Source-defined items are still generic Java item instances unless a dedicated behavior adapter exists; their available source names, stacks, durability, rarity, fire resistance, textures and flat/hand-held item models are preserved, but bespoke use actions, several attack attributes, some glint overrides, wearable behavior, and item-specific active abilities remain incomplete. Conscious Star is the first source-backed active-use action; its particles/sounds and in-game targeting behavior still need visual/runtime validation. The remaining 236 IDs are optional references to companion items, not local replacements.

Dynamic counters now persist in entity tags, and several source timer/counter transitions are ported. Some counter-triggered offensive damage/status bonuses remain queued for the next runtime pass. Fabric 1.20.1 exposes a pre-damage allow hook rather than the post-damage callback used by the other targets, so its defensive Sacred Skull heal/reflect is deferred to the server executor after the current damage call; exact timing still needs in-game validation. Recipes, loot, crafting stations, supporting blocks/entities, static attribute/damage integration, complete client UI validation and in-game client/server regression tests are still outstanding. Successful CI builds prove compile/package compatibility only; they do not establish full gameplay parity.

## Build

CI uses Python 3.10+ and JDK 21; the 1.20.1 artifacts target Java 17 bytecode. Each target has a separate Gradle build under `platforms/`. Catalogs and assets are generated from the four bundled MCADDON archives.

See the source analysis and development plan in `docs/`.
