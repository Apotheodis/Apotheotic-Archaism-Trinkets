#!/usr/bin/env python3
"""Validate source-backed healing and retaliation ratios for two defensive accessories."""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = (
    ROOT
    / "build/bedrock-source-script-audit"
    / "ArchaismTrinketsV1.4.2-AddOn.mcaddon"
    / "scripts/lib/handlePlayerAsVictim.js"
)


def require_pattern(source: str, pattern: str, description: str) -> None:
    if re.search(pattern, source, flags=re.DOTALL) is None:
        raise AssertionError(f"Bedrock source changed: {description}")


def main() -> int:
    if not SOURCE.is_file():
        raise AssertionError(
            "Missing exported handlePlayerAsVictim.js; run "
            "tools/export_source_scripts.py first"
        )
    source = SOURCE.read_text(encoding="utf-8-sig")

    require_pattern(
        source,
        r"if\s*\(\s*tags\.has\(\s*['\"]twm:voodoo_doll['\"]\s*\)\s*\)\s*"
        r"\{\s*healthComp\.setCurrentValue\(\s*health\s*\+\s*damage\s*\*\s*0\.1\s*\)\s*;"
        r"\s*spikesMultiplier\s*\+=\s*0\.1\s*;\s*\}",
        "Voodoo Doll must heal 10% and reflect 10% of incoming damage",
    )
    require_pattern(
        source,
        r"if\s*\(\s*tags\.has\(\s*['\"]arena:archaic_sacret_heart_archaiccharm['\"]\s*\)\s*\)\s*"
        r"\{\s*healthComp\.setCurrentValue\(\s*health\s*\+\s*damage\s*\*\s*0\.25\s*\)\s*;"
        r"\s*spikesMultiplier\s*\+=\s*0\.5\s*;\s*\}",
        "Sacred Heart must heal 25% and reflect 50% of incoming damage",
    )
    require_pattern(
        source,
        r"\(\s*damageSource\.cause\s*==\s*['\"]entityAttack['\"]\s*\|\|\s*"
        r"damageSource\.cause\s*==\s*['\"]projectile['\"]\s*\)\s*&&\s*"
        r"\(\s*spikesMultiplier\s*>\s*0\s*\|\|\s*spikesFlat\s*>\s*0\s*\)",
        "reflected damage must remain limited to entity attacks and projectiles",
    )

    print("Voodoo Doll and Sacred Heart source semantics validated.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, OSError, UnicodeError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
