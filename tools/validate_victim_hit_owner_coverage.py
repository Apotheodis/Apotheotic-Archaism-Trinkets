#!/usr/bin/env python3
"""Ensure every literal Bedrock victim-hit owner tag has a Java runtime mapping."""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = (
    ROOT / "build/bedrock-source-script-audit"
    / "ArchaismTrinketsV1.4.2-AddOn.mcaddon"
    / "scripts/lib/handlePlayerAsVictim.js"
)
REGISTRY = ROOT / "common/src/main/resources/data/archaism_trinkets/bedrock_registry.json"
PASSIVE = ROOT / "common/src/main/resources/data/archaism_trinkets/passive_effects.json"
ACTIVE = ROOT / "common/src/main/resources/data/archaism_trinkets/active_effects.json"
RETALIATORY = ROOT / "common/src/main/resources/data/archaism_trinkets/retaliatory_effects.json"
IMMUNITIES = ROOT / "common/src/main/resources/data/archaism_trinkets/passive_immunities.json"
MANIFEST = ROOT / "tools/external_runtime_owner_keys.json"
RUNTIME_DATA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/effects/AccessoryRuntimeData.java"


def load_json(path: Path):
    if not path.is_file():
        raise AssertionError(f"Missing owner coverage input: {path.relative_to(ROOT)}")
    return json.loads(path.read_text(encoding="utf-8"))


def source_owner_keys(source: str) -> set[str]:
    return set(re.findall(
        r"tags\\.has\\(\\s*['\\\"]([^'\\\"]+)['\\\"]\\s*\\)",
        source,
    ))


def declared_runtime_owner_keys(java_source: str) -> set[str]:
    match = re.search(
        r"EXTERNAL_RUNTIME_OWNER_KEYS\\s*=\\s*Set\\.of\\((.*?)\\);",
        java_source,
        flags=re.DOTALL,
    )
    if match is None:
        raise AssertionError("Could not find EXTERNAL_RUNTIME_OWNER_KEYS declaration")
    return set(re.findall(r'"([^"]+)"', match.group(1)))


def main() -> int:
    if not SOURCE.is_file():
        raise AssertionError(
            "Missing exported handlePlayerAsVictim.js; run tools/export_source_scripts.py first"
        )
    source = SOURCE.read_text(encoding="utf-8-sig")
    source_keys = source_owner_keys(source)

    registry = load_json(REGISTRY)
    known: set[str] = set()
    for item in registry.get("trinkets", []):
        identifier = item.get("source_identifier")
        for slot in item.get("slots", []):
            if identifier and slot:
                known.add(f"{identifier}_{slot}")

    for path in (PASSIVE, ACTIVE, RETALIATORY):
        data = load_json(path)
        known.update(
            rule["owner_key"] for rule in data.get("rules", [])
            if isinstance(rule, dict) and isinstance(rule.get("owner_key"), str)
        )
    immunity_data = load_json(IMMUNITIES)
    known.update(immunity_data.get("immunities", {}).keys())

    manifest = load_json(MANIFEST)
    external_entries = manifest.get("external_runtime_owner_keys", [])
    manifest_keys = {
        entry["owner_key"] for entry in external_entries
        if isinstance(entry, dict) and isinstance(entry.get("owner_key"), str)
    }
    if len(manifest_keys) != len(external_entries):
        raise AssertionError("External runtime owner manifest contains missing or duplicate owner keys")

    external_keys = declared_runtime_owner_keys(RUNTIME_DATA.read_text(encoding="utf-8"))
    if manifest_keys != external_keys:
        raise AssertionError(
            "External owner manifest/Java whitelist mismatch: "
            f"manifest-only={sorted(manifest_keys - external_keys)}, "
            f"java-only={sorted(external_keys - manifest_keys)}"
        )

    bundled_external = manifest_keys & known
    if bundled_external:
        raise AssertionError(
            "Manifest marks already-generated owner keys as external: "
            + ", ".join(sorted(bundled_external))
        )

    unresolved = source_keys - known - manifest_keys
    stale = manifest_keys - source_keys
    if unresolved or stale:
        raise AssertionError(
            "Victim-hit owner coverage mismatch: "
            f"unmapped source keys={sorted(unresolved)}, "
            f"stale external keys={sorted(stale)}"
        )

    print(
        "Victim-hit owner coverage passed: "
        f"{len(source_keys)} literal source tags, {len(source_keys - manifest_keys)} generated "
        f"owner keys, {len(manifest_keys)} explicit optional external keys."
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, KeyError, TypeError, ValueError, OSError, UnicodeError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
