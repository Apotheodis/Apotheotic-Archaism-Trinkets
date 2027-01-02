#!/usr/bin/env python3
"""Extract the accessory registry from the bundled Bedrock add-on archives.

The Bedrock registry is JavaScript (not JSON). This generator extracts only
object literals that declare an identifier and one or more accessory slots.
It does not translate conditional scripts into guessed static effects.
"""
from __future__ import annotations

import json
import re
import sys
import zipfile
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE_ARCHIVE = ROOT / "ArchaismTrinketsV1.4.2-AddOn.mcaddon"
RESOURCE_ROOT = ROOT / "common/src/main/resources"
CATALOG_PATH = RESOURCE_ROOT / "data/archaism_trinkets/bedrock_registry.json"
VALID_STATIC_STATS = {
    "health", "attack", "speed", "waterSpeed", "lavaSpeed", "knockback",
    "explosionD", "fallingD", "fireD", "magicD", "lightningD",
    "meleeD", "projectileD", "defense",
}
EXTERNAL_NAMESPACES = {"ip", "item"}


def extract_object(text: str, start: int) -> str | None:
    depth = 0
    quote = None
    escaped = False
    line_comment = False
    block_comment = False
    i = start
    while i < len(text):
        ch = text[i]
        nxt = text[i + 1] if i + 1 < len(text) else ""
        if line_comment:
            if ch == "\n":
                line_comment = False
            i += 1
            continue
        if block_comment:
            if ch == "*" and nxt == "/":
                block_comment = False
                i += 2
            else:
                i += 1
            continue
        if quote:
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == quote:
                quote = None
            i += 1
            continue
        if ch == "/" and nxt == "/":
            line_comment = True
            i += 2
            continue
        if ch == "/" and nxt == "*":
            block_comment = True
            i += 2
            continue
        if ch == "'" or ch == '"' or ch == chr(96):
            quote = ch
        elif ch == "{":
            depth += 1
        elif ch == "}":
            depth -= 1
            if depth == 0:
                return text[start:i + 1]
        i += 1
    return None


def source_item_id(identifier: str) -> str:
    namespace, separator, path = identifier.partition(":")
    if not separator:
        raise ValueError(f"Expected namespaced Bedrock item identifier: {identifier}")
    if namespace in EXTERNAL_NAMESPACES:
        return identifier
    path = path.replace("/", "_")
    return f"archaism_trinkets:{path if namespace == 'arena' else namespace + '_' + path}"


def parse_registry(js_files: list[tuple[str, str]]) -> tuple[list[dict], int]:
    raw: list[dict] = []
    for filename, text in js_files:
        for match in re.finditer(r"\{\s*identifier\s*:\s*(['\"])(.*?)\1", text, re.S):
            block = extract_object(text, match.start())
            if block is None:
                continue
            identifier = match.group(2)
            slots_match = re.search(r"\bslots\s*:\s*\[([^\]]+)\]", block, re.S)
            slot_match = re.search(r"\bslot\s*:\s*(['\"])(.*?)\1", block)
            slots = (re.findall(r"['\"]([^'\"]+)['\"]", slots_match.group(1))
                     if slots_match else ([slot_match.group(2)] if slot_match else []))
            if not slots:
                continue
            stats = {}
            for key, value in re.findall(r"\b([A-Za-z_][\w]*)\s*:\s*(-?\d+(?:\.\d+)?)", block):
                if key in VALID_STATIC_STATS:
                    stats[key] = float(value) if "." in value else int(value)
            raw.append({
                "source_identifier": identifier,
                "java_identifier": source_item_id(identifier),
                "slots": slots,
                "source_scripts": [filename],
                "static_stats": stats,
            })

    merged: dict[str, dict] = {}
    for entry in raw:
        key = entry["source_identifier"]
        if key not in merged:
            merged[key] = entry
            continue
        target = merged[key]
        for slot in entry["slots"]:
            if slot not in target["slots"]:
                target["slots"].append(slot)
        if entry["source_scripts"][0] not in target["source_scripts"]:
            target["source_scripts"].append(entry["source_scripts"][0])
        for stat, value in entry["static_stats"].items():
            target["static_stats"].setdefault(stat, value)
        target["duplicate_registry_entry_count"] = target.get("duplicate_registry_entry_count", 1) + 1
    return sorted(merged.values(), key=lambda value: value["source_identifier"]), len(raw)


def write_json(path: Path, value: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def main() -> int:
    if not SOURCE_ARCHIVE.exists():
        print(f"ERROR: required source archive not found: {SOURCE_ARCHIVE}", file=sys.stderr)
        return 2

    js_files: list[tuple[str, str]] = []
    with zipfile.ZipFile(SOURCE_ARCHIVE) as archive:
        for name in archive.namelist():
            normalized = name.replace("\\", "/")
            if "/scripts/trinkets/" not in normalized or not normalized.endswith(".js"):
                continue
            if normalized.rsplit("/", 1)[-1] in {"main.js", "trinketsInv.js", "Vector3.js"}:
                continue
            js_files.append((normalized.rsplit("/", 1)[-1], archive.read(name).decode("utf-8-sig")))

    if not js_files:
        print("ERROR: could not locate scripts/trinkets JavaScript in source archive", file=sys.stderr)
        return 3

    trinkets, raw_count = parse_registry(js_files)
    if len(trinkets) < 700:
        print(f"ERROR: registry unexpectedly small ({len(trinkets)} unique IDs); refusing to overwrite generated data", file=sys.stderr)
        return 4

    slots = sorted({slot for item in trinkets for slot in item["slots"]})
    slot_counts = Counter(slot for item in trinkets for slot in item["slots"])
    catalog = {
        "schema_version": 1,
        "source_archive": SOURCE_ARCHIVE.name,
        "source_scripts": sorted({item["source_scripts"][0] for item in trinkets}),
        "raw_registry_entry_count": raw_count,
        "unique_identifier_count": len(trinkets),
        "slot_identifiers": slots,
        "slot_assignment_counts": dict(sorted(slot_counts.items())),
        "trinkets": trinkets,
    }
    write_json(CATALOG_PATH, catalog)

    # Both API resource sets are packaged. Each loader consumes only its API's data.
    write_json(RESOURCE_ROOT / "data/archaism_trinkets/curios/entities/player.json", {
        "entities": ["player"],
        "slots": ["archaism_" + slot for slot in slots],
    })
    write_json(RESOURCE_ROOT / "data/trinkets/entities/player.json", {
        "entities": ["player"],
        "slots": ["archaism/" + slot for slot in slots],
    })

    for order, slot in enumerate(slots):
        item_ids = sorted({item["java_identifier"] for item in trinkets if slot in item["slots"]})
        curios_slot = {
            "size": 1,
            "order": 100 + order,
            "icon": "curios:slot/empty_curios_slot",
            "use_native_gui": True,
            "validators": ["curios:tag"],
        }
        trinkets_slot = {
            "amount": 1,
            "order": order,
            "icon": "archaism_trinkets:gui/slots/archaism/" + slot,
            "drop_rule": "default",
            "validator_predicates": ["trinkets:tag"],
        }
        write_json(RESOURCE_ROOT / f"data/archaism_trinkets/curios/slots/archaism_{slot}.json", curios_slot)
        write_json(RESOURCE_ROOT / f"data/curios/tags/items/archaism_{slot}.json", {
            "replace": False, "values": item_ids,
        })
        write_json(RESOURCE_ROOT / f"data/trinkets/slots/archaism/{slot}.json", trinkets_slot)
        write_json(RESOURCE_ROOT / f"data/trinkets/tags/items/archaism/{slot}.json", {
            "replace": False, "values": item_ids,
        })

    lang = {}
    for slot in slots:
        display = slot.replace("_", " ").replace("down", " down").title()
        lang[f"curios.identifier.archaism_{slot}"] = f"Archaism {display}"
        lang[f"trinkets.slot.archaism.{slot}"] = f"Archaism {display}"
    write_json(RESOURCE_ROOT / "assets/archaism_trinkets/lang/en_us.json", lang)

    print(f"Generated {len(trinkets)} unique accessory records from {raw_count} source entries.")
    print(f"Generated Curios and Trinkets definitions for {len(slots)} custom slots.")
    print(f"Catalog: {CATALOG_PATH.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
