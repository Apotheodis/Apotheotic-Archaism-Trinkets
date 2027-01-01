#!/usr/bin/env python3
"""Validate the Bedrock summon entity profiles used by the Java port."""
from __future__ import annotations

import json
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE_ARCHIVE = ROOT / "ArchaismTrinketsV1.4.2-AddOn.mcaddon"

SOURCE_FILES = {
    "arena:skeleton": "skeleton.json",
    "arena:parched": "pached.json",
    "arena:stray": "stray.json",
    "arena:skeleton_piglin": "skeleton_piglin.json",
    "arena:vex": "vex.json",
    "arena:arcane_vex": "arcane_vex.json",
    "arena:angelic_vex": "angelic_vex.json",
    "arena:calamity_wither_skeleton": "calamity_wither_skeleton.json",
}

EXPECTED = {
    "arena:skeleton": {"health": 24, "attack": None},
    "arena:parched": {"health": 20, "attack": None},
    "arena:stray": {"health": 24, "attack": None},
    "arena:skeleton_piglin": {"health": 26, "attack": None},
    "arena:vex": {"health": 14, "attack": {"damage": 3}},
    "arena:arcane_vex": {"health": 14, "attack": {"damage": 2}},
    "arena:angelic_vex": {"health": 12, "attack": {"damage": 5}},
    "arena:calamity_wither_skeleton": {
        "health": 24,
        "attack": {"damage": 1, "effect_name": "wither", "effect_duration": 14},
    },
}


def load_entity_definitions() -> dict[str, dict]:
    if not SOURCE_ARCHIVE.is_file():
        raise AssertionError(f"Missing bundled source archive: {SOURCE_ARCHIVE.name}")

    found: dict[str, dict] = {}
    expected_files = set(SOURCE_FILES.values())
    with zipfile.ZipFile(SOURCE_ARCHIVE) as archive:
        candidates = [
            name for name in archive.namelist()
            if "/entities/" in name and Path(name).name in expected_files
        ]
        for name in candidates:
            payload = json.loads(archive.read(name))
            entity = payload.get("minecraft:entity")
            if not isinstance(entity, dict):
                raise AssertionError(f"Expected an entity document in {name}")
            identifier = entity.get("description", {}).get("identifier")
            if identifier not in SOURCE_FILES:
                continue
            if Path(name).name != SOURCE_FILES[identifier]:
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

    calamity_attack = entities["arena:calamity_wither_skeleton"]["components"]["minecraft:attack"]
    if (calamity_attack.get("effect_name"), calamity_attack.get("effect_duration")) != ("wither", 14):
        raise AssertionError("Calamity Knight must apply 14 seconds of Wither on melee attack")

    print(
        "Summon source-profile validation passed: "
        f"{len(EXPECTED)} entities, base health/attack, health+2/+40, "
        "owner AI, distance despawn, and Calamity Wither effect."
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, KeyError, TypeError, ValueError, zipfile.BadZipFile) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
