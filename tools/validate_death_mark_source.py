#!/usr/bin/env python3
"""Validate the bundled Bedrock source script for Archaic Arnold's death mark."""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = (
    ROOT
    / "build/bedrock-source-script-audit"
    / "ArchaismTrinketsV1.4.2-AddOn.mcaddon"
    / "scripts/death_mark.js"
)

CHECKS = {
    "owner key": r'player\.hasTag\(["\']arena:archaic_arnold_archaiccharm["\']\)',
    "health threshold": r"CurrentHealth\s*>=\s*20",
    "high-health void damage": (
        r"CurrentHealth\s*>=\s*20[\s\S]*?"
        r"player\.applyDamage\(\s*2\s*,\s*\{\s*cause\s*:\s*['\"]void['\"]\s*\}\s*\)"
    ),
    "low-health void damage": (
        r"else\s*\{\s*player\.applyDamage\(\s*1\s*,\s*\{\s*cause\s*:\s*['\"]void['\"]\s*\}\s*\)"
    ),
    "wither ambient sound": (
        r'playSound\(["\']mob\.wither\.ambient["\'][\s\S]*?'
        r"volume\s*:\s*0\.3[\s\S]*?pitch\s*:\s*0\.4"
    ),
    "death-mark particle": r'spawnParticle\(["\']arena:death_mark["\']',
    "particle vertical offset": r"player\.location\.y\s*\+\s*0\.1",
    "60-tick interval": r"\}\s*,\s*60\s*\)\s*;\s*$",
}


def main() -> int:
    if not SOURCE.is_file():
        raise AssertionError(
            "Missing exported death_mark.js; run tools/export_source_scripts.py first"
        )
    source = SOURCE.read_text(encoding="utf-8-sig")
    for label, pattern in CHECKS.items():
        if re.search(pattern, source) is None:
            raise AssertionError(f"Archaic Arnold death_mark.js source check failed: {label}")
    print(
        "Archaic Arnold source validation passed: owner key, 60-tick interval, "
        "health-scaled void damage, Wither ambient cue, and death-mark particle."
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, OSError, UnicodeError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
