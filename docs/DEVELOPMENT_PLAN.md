# Development plan

## Target matrix

| Target | Minecraft | Loader | Accessory API | Java runtime |
|---|---|---|---|---|
| A | 1.20.1 | Forge | Curios | 17 |
| B | 1.20.1 | Fabric | Trinkets | 17 |
| C | 1.21.1 | NeoForge | Curios | 21 |
| D | 1.21.1 | Fabric | Trinkets | 21 |

The four builds must share item IDs, item behavior, recipes, tags, slot assignments, and gameplay calculations. Loader adapters must not fork gameplay rules.

## Initial implementation order

1. Preserve and parse the source registry; validate all IDs and slot assignments.
2. Register the 21 custom slots through Curios or Trinkets, and attach them to players.
3. Register item definitions and port icons, models, textures, names, recipes, and loot.
4. Port static stats and passive effects with server-authoritative evaluation.
5. Port active abilities, cooldowns, counters, event hooks, and conditional behavior.
6. Port supporting content required by accessory behavior (entities, blocks, projectiles, items, and recipes).
7. Add optional integrations for companion namespaces and popular mod ecosystems.
8. Build and test all four targets, then add multiplayer save/reload, death, drop, inventory-transfer, and compatibility regression tests.

## Compatibility rules

- Use native Curios on Forge/NeoForge and native Trinkets on Fabric.
- Do not require both accessory APIs in one instance.
- Keep optional integrations optional; if a companion mod is absent, no classloading failure or hard dependency should occur.
- Prefer loader-native events and APIs over mixins. Use mixins only when no stable API can express the behavior.
- Keep gameplay calculations in the common module. Platform code should adapt inventory access and events.
- Do not duplicate stat or passive-effect application when an item is transferred, moved, or equipped through shift-click.
- Preserve server authority and synchronize only the state required by clients.

## API versions selected for the first implementation pass

These are version-compatible baselines verified during initial research on 2026-12-31. Pin the actual dependency coordinates in each loader build when those modules are added.

| Target | API baseline |
|---|---|
| Forge 1.20.1 | Curios 5.14.1+1.20.1 |
| Fabric 1.20.1 | Trinkets 3.7.2 |
| NeoForge 1.21.1 | Curios 9.6.1+1.21.1 |
| Fabric 1.21.1 | Trinkets 3.10.0 |

## Current slice

The first branch contains the common model, registry generator, generated Curios/Trinkets data definitions, build workflow, and smoke tests. It does not yet contain registered Minecraft items, loader entrypoints, client rendering, recipes, or a playable JAR.
