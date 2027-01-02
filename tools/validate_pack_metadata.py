#!/usr/bin/env python3
"""Validate each loader's resource-pack metadata and target pack format."""
from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TARGETS = {
    "fabric-1.20.1": 15,
    "forge-1.20.1": 15,
    "fabric-1.21.1": 34,
    "neoforge-1.21.1": 34,
}


def main() -> int:
    failures: list[str] = []
    for platform, expected_format in TARGETS.items():
        path = ROOT / "platforms" / platform / "src/main/resources/pack.mcmeta"
        if not path.is_file():
            failures.append(f"{platform}: missing {path.relative_to(ROOT)}")
            continue
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, UnicodeError, json.JSONDecodeError) as error:
            failures.append(f"{platform}: invalid JSON ({error})")
            continue
        pack = data.get("pack")
        if not isinstance(pack, dict):
            failures.append(f"{platform}: missing object 'pack'")
            continue
        actual_format = pack.get("pack_format")
        if actual_format != expected_format:
            failures.append(
                f"{platform}: pack_format is {actual_format!r}; expected {expected_format}"
            )
        if not isinstance(pack.get("description"), (str, list)):
            failures.append(f"{platform}: missing pack description")

    if failures:
        print("Resource-pack metadata validation failed:", file=sys.stderr)
        for failure in failures:
            print(f"- {failure}", file=sys.stderr)
        return 1
    print("All four loader resource-pack metadata files are valid.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
