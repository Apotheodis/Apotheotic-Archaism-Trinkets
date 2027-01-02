#!/usr/bin/env python3
"""Validate source masks.js XP reward table and classification precedence."""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = (
    ROOT
    / "build/bedrock-source-script-audit"
    / "ArchaismTrinketsV1.4.2-AddOn.mcaddon"
    / "scripts/masks.js"
)

EXPECTED_BONUSES = {
    "arena:archaic_arnold_archaiccharm": 2,
    "arena:golden_hook_gauntlet": 1,
    "arena:golden_hook_gauntletleft": 1,
    "g:experience_amulet_amulet": 1,
    "arena:agustin_doll_doll": 1,
    "arena:iron_emerald_earring_earring": 0.2,
    "arena:golden_emerald_earring_earring": 0.4,
    "arena:prismarine_emerald_earring_earring": 0.6,
    "arena:netherite_emerald_earring_earring": 0.8,
    "arena:fallen_emerald_earring_earring": 1,
    "arena:iron_emerald_earring_earringdown": 0.2,
    "arena:golden_emerald_earring_earringdown": 0.4,
    "arena:prismarine_emerald_earring_earringdown": 0.6,
    "arena:netherite_emerald_earring_earringdown": 0.8,
    "arena:fallen_emerald_earring_earringdown": 1,
    "arena:rune_of_extraction_rune": 0.2,
    "arena:rune_of_extraction_runedown": 0.2,
    "arena:pure_marble_emerald_earring_earring": 1.2,
    "arena:pure_marble_emerald_earring_earringdown": 1.2,
}


def parse_bonus_table(source: str) -> dict[str, float]:
    match = re.search(r"const\s+XPBonus\s*=\s*\{([\s\S]*?)\n\}", source)
    if match is None:
        raise AssertionError("XPBonus source table not found")
    pairs = re.findall(
        r"""['"]([^'"]+)['"]\s*:\s*(-?\d+(?:\.\d+)?)""",
        match.group(1),
    )
    actual = {key: float(value) for key, value in pairs}
    expected = {key: float(value) for key, value in EXPECTED_BONUSES.items()}
    if actual != expected:
        missing = sorted(set(expected) - set(actual))
        extra = sorted(set(actual) - set(expected))
        mismatched = {
            key: (actual[key], expected[key])
            for key in set(actual).intersection(expected)
            if actual[key] != expected[key]
        }
        raise AssertionError(
            f"XPBonus source table changed; missing={missing}, extra={extra}, "
            f"mismatched={mismatched}"
        )
    return actual


def main() -> int:
    if not SOURCE.is_file():
        raise AssertionError(
            "Missing exported masks.js; run tools/export_source_scripts.py first"
        )
    source = SOURCE.read_text(encoding="utf-8-sig")
    bonuses = parse_bonus_table(source)

    required_conditions = [
        r'undead\s*:\s*\{\s*family\s*:\s*\[\s*["\']undead["\']\s*\]\s*\}',
        r'passive\s*:\s*\{\s*family\s*:\s*\[\s*["\']mob["\']\s*\]\s*\}',
        r'normalMob\s*:\s*\{\s*family\s*:\s*\[\s*["\']monster["\']\s*\]\s*\}',
        r"const\s+undead\s*=\s*is\(deadEntity,\s*[\"']undead[\"']\)",
        r"const\s+baby\s*=\s*deadEntity\.hasComponent\([\"']minecraft:is_baby[\"']\)",
        r"if\s*\(!undead\s*&&\s*!special\s*&&\s*!boss\s*&&\s*!brute\s*&&\s*\(passive\s*\|\|\s*baby\)\)\s*\{\s*baseXP\s*=\s*2",
        r"if\s*\(\(baby\s*&&\s*undead\)\s*\|\|\s*normal\)\s*\{\s*baseXP\s*=\s*5",
        r"if\s*\(special\)\s*\{\s*baseXP\s*=\s*15",
        r"if\s*\(brute\)\s*\{\s*baseXP\s*=\s*100",
        r"if\s*\(boss\)\s*\{\s*baseXP\s*=\s*250",
        r"awardXP\(baseXP\s*\*\s*multiplier\)",
    ]
    for pattern in required_conditions:
        if re.search(pattern, source) is None:
            raise AssertionError(f"Kill XP source rule missing or changed: {pattern}")

    print(
        "Kill XP source validation passed: "
        f"{len(bonuses)} XP-bonus owners, passive/baby/undead classification, "
        "and special/brute/boss precedence."
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, OSError, UnicodeError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
