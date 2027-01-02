#!/usr/bin/env python3
"""Validate the Bedrock summon entity profiles used by the Java port."""
from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE_ROOT = ROOT / "build/bedrock-entity-definition-audit/ArchaismTrinketsV1.4.2-AddOn.mcaddon"

SOURCE_FILES = {
    "arena:skeleton": "skeleton.json",
    "arena:parched": "pached.json",
    "arena:stray": "stray.json",
    "arena:skeleton_piglin": "skeleton_piglin.json",
    "arena:bogged": "bogged.json",
    "arena:skeleton_illager": "skeleton_illager.json",
    "arena:wither_skeleton": "wither_skeleton.json",
    "arena:vex": "vex.json",
    "arena:arcane_vex": "arcane_vex.json",
    "arena:angelic_vex": "angelic_vex.json",
    "arena:calamity_wither_skeleton": "calamity_wither_skeleton.json",
    "hydra:fire_ball": "fie_ball.json",
}

EXPECTED = {
    "arena:skeleton": {"health": 24, "attack": None},
    "arena:parched": {"health": 20, "attack": None},
    "arena:stray": {"health": 24, "attack": None},
    "arena:skeleton_piglin": {"health": 26, "attack": None},
    "arena:bogged": {"health": 20, "attack": None},
    "arena:skeleton_illager": {"health": 24, "attack": None},
    "arena:wither_skeleton": {
        "health": 24,
        "attack": {"damage": 1, "effect_name": "wither", "effect_duration": 12},
    },
    "arena:vex": {"health": 14, "attack": {"damage": 3}},
    "arena:arcane_vex": {"health": 14, "attack": {"damage": 2}},
    "arena:angelic_vex": {"health": 12, "attack": {"damage": 5}},
    "arena:calamity_wither_skeleton": {
        "health": 24,
        "attack": {"damage": 1, "effect_name": "wither", "effect_duration": 14},
    },
}


def load_entity_definitions() -> dict[str, dict]:
    if not SOURCE_ROOT.is_dir():
        raise AssertionError(
            "Missing exported Bedrock entity definitions: "
            "run tools/export_source_entity_definitions.py before this validator"
        )

    found: dict[str, dict] = {}
    expected_files = set(SOURCE_FILES.values())
    candidates = [
        path for path in SOURCE_ROOT.rglob("*.json")
        if path.name in expected_files and "/entities/" in path.as_posix()
    ]
    for path in candidates:
        payload = json.loads(path.read_text(encoding="utf-8-sig"))
        entity = payload.get("minecraft:entity")
        if not isinstance(entity, dict):
            raise AssertionError(f"Expected an entity document in {path}")
        identifier = entity.get("description", {}).get("identifier")
        if identifier not in SOURCE_FILES:
            continue
        if path.name != SOURCE_FILES[identifier]:
            continue
        if identifier in found:
            raise AssertionError(f"Duplicate source definition for {identifier}")
        found[identifier] = entity

    missing = sorted(set(EXPECTED) - set(found))
    if missing:
        raise AssertionError("Missing source summon definitions: " + ", ".join(missing))
    return found

def main() -> int:
    entities = load_entity_definitions()
    for identifier, expected in EXPECTED.items():
        entity = entities[identifier]
        components = entity.get("components", {})
        groups = entity.get("component_groups", {})
        base_health = components.get("minecraft:health", {}).get("value")
        if base_health != expected["health"]:
            raise AssertionError(
                f"{identifier}: base health {base_health!r}, expected {expected['health']}"
            )

        expected_movement = {
            "arena:vex": 1.0,
            "arena:arcane_vex": 0.5,
            "arena:angelic_vex": 1.35,
            "arena:calamity_wither_skeleton": 0.19,
            "arena:bogged": 0.26,
            "arena:skeleton_illager": 0.26,
            "arena:wither_skeleton": 0.25,
        }.get(identifier)
        if expected_movement is not None:
            actual_movement = components.get("minecraft:movement", {}).get("value")
            if actual_movement != expected_movement:
                raise AssertionError(
                    f"{identifier}: movement speed {actual_movement!r}, expected {expected_movement}"
                )

        expected_damage_multiplier = {
            "arena:arcane_vex": 0.7,
            "arena:calamity_wither_skeleton": 0.4,
        }.get(identifier)
        if expected_damage_multiplier is not None:
            triggers = components.get("minecraft:damage_sensor", {}).get("triggers", [])
            actual_multiplier = next(
                (trigger.get("damage_multiplier") for trigger in triggers
                 if trigger.get("cause") == "all"),
                None,
            )
            if actual_multiplier != expected_damage_multiplier:
                raise AssertionError(
                    f"{identifier}: incoming damage multiplier {actual_multiplier!r}, "
                    f"expected {expected_damage_multiplier}"
                )
        attack = components.get("minecraft:attack")
        if attack != expected["attack"]:
            raise AssertionError(
                f"{identifier}: base attack {attack!r}, expected {expected['attack']!r}"
            )

        for level in (2, 40):
            group_name = f"arena:health+{level}"
            group_health = groups.get(group_name, {}).get("minecraft:health", {}).get("value")
            expected_health = expected["health"] + (level * 2)
            if identifier == "arena:angelic_vex":
                expected_health += 2
            if group_health != expected_health:
                raise AssertionError(
                    f"{identifier}: {group_name} health {group_health!r}, "
                    f"expected {expected_health}"
                )

        despawn = components.get("minecraft:despawn", {})
        if "despawn_from_distance" not in despawn:
            raise AssertionError(f"{identifier}: source requires distance-based despawn")

        follow = components.get("minecraft:behavior.follow_owner", {})
        if (follow.get("speed_multiplier"), follow.get("start_distance"), follow.get("stop_distance")) != (1.0, 8, 4):
            raise AssertionError(f"{identifier}: owner-follow parameters changed")

        for behavior in ("minecraft:behavior.owner_hurt_target", "minecraft:behavior.owner_hurt_by_target"):
            if components.get(behavior, {}).get("max_dist") != 64:
                raise AssertionError(f"{identifier}: {behavior} max_dist is not 64")

    angelic_target = entities["arena:angelic_vex"].get("components", {}).get(
        "minecraft:behavior.nearest_attackable_target", {}
    )
    angelic_types = angelic_target.get("entity_types", [])
    angelic_filters = angelic_types[0].get("filters", {}) if angelic_types else {}
    angelic_and = angelic_filters.get("AND", [])
    angelic_or = angelic_and[0].get("OR", []) if angelic_and else []
    angelic_monster_filter = angelic_or[0] if angelic_or else {}
    if (
        angelic_target.get("priority") != 3
        or angelic_target.get("must_see") is not True
        or len(angelic_types) != 1
        or angelic_types[0].get("max_dist") != 70
        or angelic_monster_filter.get("test") != "is_family"
        or angelic_monster_filter.get("subject") != 1
        or angelic_monster_filter.get("value") != "monster"
    ):
        raise AssertionError("Angelic Vex must retain its visible monster-family targeting at 70 blocks")
    for identifier in ("arena:vex", "arena:arcane_vex"):
        if "minecraft:behavior.nearest_attackable_target" in entities[identifier].get("components", {}):
            raise AssertionError(f"{identifier}: only Angelic Vex may use nearest-monster targeting")

    melee_profiles = {
        "arena:skeleton": {"damage": 2},
        "arena:parched": {"damage": 2},
        "arena:stray": {"damage": 3, "effect_name": "slowness", "effect_duration": 10},
    }
    for identifier, expected_melee in melee_profiles.items():
        groups = entities[identifier].get("component_groups", {})
        actual_melee = groups.get("minecraft:melee_attack", {}).get("minecraft:attack")
        if actual_melee != expected_melee:
            raise AssertionError(
                f"{identifier}: melee profile {actual_melee!r}, expected {expected_melee!r}"
            )
        for level in (1, 5, 6, 10):
            actual_bonus = groups.get(f"arena:attack+{level}", {}).get("minecraft:attack")
            expected_bonus = {"damage": expected_melee["damage"] + level}
            if identifier == "arena:stray":
                expected_bonus["effect_name"] = "slowness"
                expected_bonus["effect_duration"] = 11 if level < 6 else 12
            if actual_bonus != expected_bonus:
                raise AssertionError(
                    f"{identifier}: attack+{level} profile {actual_bonus!r}, "
                    f"expected {expected_bonus!r}"
                )

    skeleton_ranged_base = {
        "arena:skeleton": {
            "priority": 0, "attack_interval_min": 0.8,
            "attack_interval_max": 2.4, "attack_radius": 16.0,
        },
        "arena:stray": {
            "priority": 0, "attack_interval_min": 0.8,
            "attack_interval_max": 2.6, "attack_radius": 16.0,
        },
    }
    ranged_minimums = [0.8, 0.8, 0.75, 0.70, 0.65, 0.60, 0.55, 0.50, 0.45, 0.40, 0.40]
    ranged_maximums = [2.4, 2.5, 2.4, 2.3, 2.2, 2.1, 2.0, 1.9, 1.8, 1.9, 1.8]
    parched_intervals = [2.6, 2.5, 2.4, 2.3, 2.2, 2.1, 2.0, 1.9, 1.8, 1.7, 1.6]
    ranged_radii = [16.0, 16.0, 16.0, 16.0, 16.0, 16.0, 17.0, 17.0, 17.0, 17.0, 18.0]

    for identifier, expected_base in skeleton_ranged_base.items():
        components = entities[identifier].get("components", {})
        base_ranged = components.get("minecraft:behavior.ranged_attack")
        if base_ranged != expected_base:
            raise AssertionError(
                f"{identifier}: base ranged behavior {base_ranged!r}, expected {expected_base!r}"
            )

    # Parched stores its default ranged mode as a component group activated by its
    # spawn event, not as a top-level minecraft:behavior.ranged_attack component.
    parched_groups = entities["arena:parched"].get("component_groups", {})
    parched_base = parched_groups.get("minecraft:ranged_attack", {}).get(
        "minecraft:behavior.ranged_attack"
    )
    expected_parched_base = {
        "priority": 1, "attack_interval": 2.6, "attack_radius": 16.0,
    }
    if parched_base != expected_parched_base:
        raise AssertionError(
            f"arena:parched: default ranged mode {parched_base!r}, "
            f"expected {expected_parched_base!r}"
        )

    for identifier in ("arena:skeleton", "arena:stray", "arena:parched"):
        groups = entities[identifier].get("component_groups", {})
        for level in range(1, 11):
            actual = groups.get(f"arena:ranged+{level}", {}).get("minecraft:behavior.ranged_attack")
            if identifier == "arena:parched":
                expected = {
                    "priority": 0,
                    "attack_interval": parched_intervals[level],
                    "attack_radius": ranged_radii[level],
                }
            else:
                expected = {
                    "priority": 0,
                    "attack_interval_min": ranged_minimums[level],
                    "attack_interval_max": ranged_maximums[level],
                    "attack_radius": ranged_radii[level],
                }
            if actual != expected:
                raise AssertionError(
                    f"{identifier}: ranged+{level} behavior {actual!r}, expected {expected!r}"
                )

    parched = entities["arena:parched"]
    parched_description = parched.get("description", {})
    parched_components = parched.get("components", {})
    if parched_description.get("runtime_identifier") != "minecraft:parched":
        raise AssertionError("Parched source runtime identifier changed")
    if parched_components.get("minecraft:movement", {}).get("value") != 0.26:
        raise AssertionError("Parched base movement speed must remain 0.26")
    flee_sun = parched_components.get("minecraft:behavior.flee_sun", {})
    if flee_sun.get("priority") != 3 or flee_sun.get("speed_multiplier") != 1:
        raise AssertionError("Parched must retain its source flee-sun goal")

    piglin = entities["arena:skeleton_piglin"]
    piglin_description = piglin.get("description", {})
    if piglin_description.get("runtime_identifier") != "minecraft:piglin":
        raise AssertionError("Skeleton Piglin must use the native Piglin runtime")
    piglin_groups = piglin.get("component_groups", {})
    ranged_unit = piglin_groups.get("ranged_unit", {})
    ranged_attack = ranged_unit.get("minecraft:behavior.ranged_attack", {})
    if (
        ranged_attack.get("priority") != 8
        or ranged_attack.get("attack_interval_min") != 1
        or ranged_attack.get("attack_interval_max") != 1
        or ranged_attack.get("attack_radius") != 8
        or ranged_attack.get("attack_radius_min") != 4
        or ranged_attack.get("speed_multiplier") != 1.0
        or ranged_attack.get("target_in_sight_time") != 0.1
        or ranged_unit.get("minecraft:shooter", {}).get("def") != "minecraft:arrow"
        or ranged_unit.get("minecraft:equipment", {}).get("table") != "loot_tables/entities/piglin_gear_ranged.json"
    ):
        raise AssertionError("Skeleton Piglin ranged-unit source profile changed")

    piglin_minimum_radii = [4, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8]
    for level in range(1, 11):
        ranged_behavior = piglin_groups.get(
            f"arena:ranged+{level}", {}
        ).get("minecraft:behavior.ranged_attack")
        expected_ranged = {
            "priority": 8,
            "attack_interval_min": 0,
            "attack_interval_max": 1,
            "attack_radius": 8,
            "attack_radius_min": piglin_minimum_radii[level],
            "speed_multiplier": 1.0 + level * 0.05,
            "target_in_sight_time": 0.1,
        }
        if ranged_behavior != expected_ranged:
            raise AssertionError(
                f"Skeleton Piglin ranged+{level} profile {ranged_behavior!r}, "
                f"expected {expected_ranged!r}"
            )
    ranged_charge = ranged_unit.get("minecraft:behavior.charge_held_item", {})
    if ranged_charge.get("priority") != 3 or ranged_charge.get("items") != ["minecraft:arrow"]:
        raise AssertionError("Skeleton Piglin must charge held arrows before firing")

    melee_unit = piglin_groups.get("melee_unit", {})
    if (
        melee_unit.get("minecraft:attack", {}).get("damage") != 5
        or "minecraft:behavior.use_kinetic_weapon" not in melee_unit
        or "minecraft:behavior.melee_box_attack" not in melee_unit
        or melee_unit.get("minecraft:equipment", {}).get("table") != "loot_tables/entities/piglin_gear_melee.json"
    ):
        raise AssertionError("Skeleton Piglin melee-unit source profile changed")

    spawn_variants = piglin.get("events", {}).get("spawn_adult", {}).get("randomize", [])
    spawn_targets = {
        entry.get("trigger"): entry.get("weight")
        for entry in spawn_variants
    }
    if spawn_targets != {"spawn_adult_ranged": 1, "spawn_adult_melee": 1}:
        raise AssertionError("Skeleton Piglin source must choose ranged/melee profiles with equal weight")

    calamity_attack = entities["arena:calamity_wither_skeleton"]["components"]["minecraft:attack"]
    if (calamity_attack.get("effect_name"), calamity_attack.get("effect_duration")) != ("wither", 14):
        raise AssertionError("Calamity Knight must apply 14 seconds of Wither on melee attack")

    hydra_fireball = entities["hydra:fire_ball"]
    fireball_description = hydra_fireball.get("description", {})
    if fireball_description.get("runtime_identifier") != "minecraft:snowball":
        raise AssertionError("Hydra fire ball must retain its Bedrock snowball runtime")
    fireball_components = hydra_fireball.get("components", {})
    projectile = fireball_components.get("minecraft:projectile", {})
    if (
        projectile.get("power") != 2
        or projectile.get("gravity") != 0.005
        or projectile.get("inertia") != 1
        or projectile.get("liquid_inertia") != 1
        or projectile.get("uncertainty_base") != 0
        or projectile.get("uncertainty_multiplier") != 0
        or projectile.get("anchor") != 1
        or projectile.get("offset") != [0, 0, 1]
        or projectile.get("reflect_on_hurt") is not True
        or projectile.get("catch_fire") is not True
    ):
        raise AssertionError("Hydra Fireball projectile motion/deflection source profile changed")
    collision_box = fireball_components.get("minecraft:collision_box", {})
    if collision_box != {"width": 0.31, "height": 0.31}:
        raise AssertionError("Hydra Fireball collision-box profile changed")
    explosion = hydra_fireball.get("component_groups", {}).get(
        "minecraft:exploding", {}
    ).get("minecraft:explode", {})
    if (
        explosion.get("fuse_length") != 0
        or explosion.get("fuse_lit") is not True
        or explosion.get("power") != 3
        or explosion.get("causes_fire") is not True
        or explosion.get("breaks_blocks") is not True
        or explosion.get("fire_affected_by_griefing") is not True
        or explosion.get("destroy_affected_by_griefing") is not True
    ):
        raise AssertionError("Hydra Fireball explosion/griefing source profile changed")
    explode_event = hydra_fireball.get("events", {}).get("minecraft:explode", {})
    if "minecraft:exploding" not in explode_event.get("add", {}).get("component_groups", []):
        raise AssertionError("Hydra Fireball hit event no longer activates its explosion")

    print(
        "Summon source-profile validation passed: "
        f"{len(EXPECTED)} summon profiles and Hydra projectile, "
        "owner AI, distance despawn, and Calamity Wither effect."
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, KeyError, TypeError, ValueError, json.JSONDecodeError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
