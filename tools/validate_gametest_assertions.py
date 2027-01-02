#!/usr/bin/env python3
"""Validate the exact shared rule assertions mirrored into each loader's GameTest."""
from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TESTS = (
    ROOT / "platforms/fabric-1.20.1/src/main/java/dev/apotheotic/archaism/fabric/ArchaismFabricGameTests.java",
    ROOT / "platforms/fabric-1.21.1/src/main/java/dev/apotheotic/archaism/fabric/ArchaismFabricGameTests.java",
    ROOT / "platforms/forge-1.20.1/src/main/java/dev/apotheotic/archaism/forge/ArchaismForgeGameTests.java",
    ROOT / "platforms/neoforge-1.21.1/src/main/java/dev/apotheotic/archaism/neoforge/ArchaismNeoForgeGameTests.java",
)

REQUIRED = (
    "evasionChancePercent() == 53",
    "evasion.randomTeleport()",
    "evasion.refundIncomingDamage()",
    "witherMask.witherMaskProjectileRefund()",
    '"new:ambar_totem_charm"',
    "SourceCounterService.onShrinkImpressionsHit(store, shrinkOwner, true)",
    "Shrink Impressions counter did not reset after activation",
)


def main() -> int:
    failures: list[str] = []
    reference: tuple[str, ...] | None = None
    for path in TESTS:
        if not path.is_file():
            failures.append(f"missing {path.relative_to(ROOT)}")
            continue
        source = path.read_text(encoding="utf-8")
        missing = [fragment for fragment in REQUIRED if fragment not in source]
        if missing:
            failures.extend(f"{path.relative_to(ROOT)}: missing {fragment!r}" for fragment in missing)
        assertions = tuple(fragment for fragment in REQUIRED if fragment in source)
        if reference is None:
            reference = assertions
        elif assertions != reference:
            failures.append(f"{path.relative_to(ROOT)}: GameTest assertions differ from the other loaders")

    if failures:
        print("GameTest assertion validation failed:", file=sys.stderr)
        for failure in failures:
            print(f"- {failure}", file=sys.stderr)
        return 1
    print("Four-loader GameTest assertion sets match: evasion, Wither Mask, Ambar Totem and Shrink Impressions.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
