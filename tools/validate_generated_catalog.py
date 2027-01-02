#!/usr/bin/env python3
"""Validate generated accessory tags and Curios/Trinkets resource layouts."""
from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "common/src/main/resources"
CATALOG = RES / "data/archaism_trinkets/bedrock_registry.json"


def read_json(path: Path):
    if not path.is_file():
        raise AssertionError(f"Missing generated resource: {path.relative_to(ROOT)}")
    return json.loads(path.read_text(encoding="utf-8"))


def expected_values(items: list[dict], slot: str) -> list[object]:
    values: dict[str, object] = {}
    for item in items:
        if slot not in item["slots"]:
            continue
        if item["definition_status"] == "local_item_definition":
            value: object = item["java_identifier"]
            key = item["java_identifier"]
        else:
            key = item["source_identifier"]
            value = {"id": key, "required": False}
        values[key] = value
    return [values[key] for key in sorted(values)]


def main() -> int:
    catalog = read_json(CATALOG)
    items = catalog["trinkets"]
    slots = catalog["slot_identifiers"]
    if len(items) != catalog["unique_identifier_count"] or len(slots) != 21:
        raise AssertionError("Accessory registry totals do not match the generated metadata")

    local_count = sum(item["definition_status"] == "local_item_definition" for item in items)
    optional_count = len(items) - local_count
    if local_count != 621 or optional_count != 236:
        raise AssertionError(f"Unexpected local/optional split: {local_count}/{optional_count}")

    curios_player = read_json(RES / "data/archaism_trinkets/curios/entities/player.json")
    if "minecraft:player" not in curios_player["entities"]:
        raise AssertionError("Curios player assignment is missing minecraft:player")
    if set(curios_player["slots"]) != {"archaism_" + slot for slot in slots}:
        raise AssertionError("Curios player entity does not receive every generated slot")

    trinkets_player = read_json(RES / "data/trinkets/entities/archaism_trinkets.json")
    if "player" not in trinkets_player["entities"]:
        raise AssertionError("Trinkets player assignment is missing player")
    if set(trinkets_player["slots"]) != {"archaism/" + slot for slot in slots}:
        raise AssertionError("Trinkets player entity does not receive every generated slot")

    group = read_json(RES / "data/trinkets/slots/archaism/group.json")
    if group.get("slot_id") != 100:
        raise AssertionError("Trinkets archaism slot group must retain its dedicated slot_id")

    for slot in slots:
        expected = expected_values(items, slot)
        curios_slot = read_json(RES / f"data/archaism_trinkets/curios/slots/archaism_{slot}.json")
        if curios_slot.get("validators") != ["curios:tag"]:
            raise AssertionError(f"Curios slot validator missing for {slot}")
        curios_tag = read_json(RES / f"data/curios/tags/items/archaism_{slot}.json")
        trinkets_slot = read_json(RES / f"data/trinkets/slots/archaism/{slot}.json")
        trinkets_tag = read_json(RES / f"data/trinkets/tags/item/archaism/{slot}.json")
        if curios_tag.get("values") != expected:
            raise AssertionError(f"Curios item tag values mismatch for {slot}")
        if trinkets_tag.get("values") != expected:
            raise AssertionError(f"Trinkets item tag values mismatch for {slot}")
        if trinkets_slot.get("validator_predicates") != ["trinkets:tag"]:
            raise AssertionError(f"Trinkets slot validator missing for {slot}")
        if any(isinstance(value, str) and value.startswith("?") for value in expected):
            raise AssertionError(f"Invalid legacy optional-tag syntax remains in {slot}")

    # Optional companion items must remain optional; local IDs must remain ordinary tag values.
    all_values = [
        value
        for slot in slots
        for value in read_json(RES / f"data/trinkets/tags/item/archaism/{slot}.json")["values"]
    ]
    optional_values = [value for value in all_values if isinstance(value, dict)]
    if not optional_values or any(value.get("required") is not False for value in optional_values):
        raise AssertionError("Unresolved source items are not represented as required:false entries")
    if any(not isinstance(value, str) for value in all_values if not isinstance(value, dict)):
        raise AssertionError("Local item tag entries must be plain item identifier strings")

    print(
        "Resource validation passed: "
        f"{len(items)} source IDs, {local_count} local items, "
        f"{optional_count} optional references, {len(slots)} Curios and Trinkets slots."
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, KeyError, TypeError, ValueError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
