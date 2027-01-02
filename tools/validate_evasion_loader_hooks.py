#!/usr/bin/env python3
"""Guard source-driven evasion wiring and safe teleport behavior in all four loaders."""
from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

FILES = {
    "fabric-1.20.1": ROOT / "platforms/fabric-1.20.1/src/main/java/dev/apotheotic/archaism/fabric/FabricPassiveEffects.java",
    "fabric-1.21.1": ROOT / "platforms/fabric-1.21.1/src/main/java/dev/apotheotic/archaism/fabric/FabricPassiveEffects.java",
    "forge-1.20.1": ROOT / "platforms/forge-1.20.1/src/main/java/dev/apotheotic/archaism/forge/ForgePassiveEffects.java",
    "neoforge-1.21.1": ROOT / "platforms/neoforge-1.21.1/src/main/java/dev/apotheotic/archaism/neoforge/NeoForgePassiveEffects.java",
}

REQUIRED = {
    "fabric-1.20.1": (
        "ServerLivingEntityEvents.ALLOW_DAMAGE.register",
        "private static boolean applyPlayerEvasion(",
        "applyPlayerEvasion(evasionVictim, amount, source.getName()",
        "return false;",
    ),
    "fabric-1.21.1": (
        "ServerLivingEntityEvents.ALLOW_DAMAGE.register",
        "ServerLivingEntityEvents.ALLOW_DEATH.register",
        "ServerLivingEntityEvents.AFTER_DAMAGE.register",
        "PENDING_EVASION_HEALTH",
        "applyPlayerEvasion(evasionVictim, baseDamage, source.getName()",
    ),
    "forge-1.20.1": (
        "@SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)",
        "public static void onLivingDamage(LivingDamageEvent event)",
        "private static boolean applyPlayerEvasion(",
        "applyPlayerEvasion(evasionVictim, event.getAmount(), event.getSource().getMsgId()",
        "event.setCanceled(true);",
    ),
    "neoforge-1.21.1": (
        "static void onLivingDamage(LivingDamageEvent.Post event)",
        "private static boolean applyPlayerEvasion(",
        "applyPlayerEvasion(",
        "boolean wasFatal = evasionHealthAfter <= 0.0D;",
    ),
}

COMMON = {
    "evasion_calculator": ROOT / "common/src/main/java/dev/apotheotic/archaism/common/combat/EvasionCalculator.java",
    "teleport_calculator": ROOT / "common/src/main/java/dev/apotheotic/archaism/common/combat/EvasionTeleportCalculator.java",
}

def require_all(text: str, fragments: tuple[str, ...], label: str) -> list[str]:
    return [fragment for fragment in fragments if fragment not in text]

def main() -> int:
    failures: list[str] = []
    common_text: dict[str, str] = {}
    for name, path in COMMON.items():
        if not path.is_file():
            failures.append(f"missing common evasion file: {path.relative_to(ROOT)}")
            continue
        common_text[name] = path.read_text(encoding="utf-8")
    if "evasion_calculator" in common_text:
        missing = require_all(
            common_text["evasion_calculator"],
            (
                "evasionChancePercent(",
                "mapDamageCause(",
                "DamageCause.PROJECTILE",
                "witherMaskProjectileRefund",
                "normalTeleportCount()",
            ),
            "common evasion rule calculator",
        )
        failures.extend(f"common evasion rule calculator is missing {item!r}" for item in missing)
    if "teleport_calculator" in common_text:
        missing = require_all(
            common_text["teleport_calculator"],
            (
                "EVASION_ATTEMPTS = 8",
                "FIRE_ATTEMPTS = 4",
                "evasionCandidate(",
                "fireEscapeCandidates(",
            ),
            "common evasion coordinate calculator",
        )
        failures.extend(f"common evasion coordinate calculator is missing {item!r}" for item in missing)

    for platform, path in FILES.items():
        if not path.is_file():
            failures.append(f"{platform}: missing {path.relative_to(ROOT)}")
            continue
        source = path.read_text(encoding="utf-8")
        missing = require_all(source, REQUIRED[platform], platform)
        failures.extend(f"{platform}: missing evasion hook {item!r}" for item in missing)

        teleport_missing = require_all(
            source,
            (
                "private static void teleportPlayerEvasion(",
                "private static void teleportPlayerFromFire(",
                "EvasionTeleportCalculator.evasionCandidate(",
                "EvasionTeleportCalculator.fireEscapeCandidates(",
            ),
            f"{platform} native teleport integration",
        )
        failures.extend(f"{platform}: missing teleport integration {item!r}" for item in teleport_missing)

        chunk_guard = "isChunkLoaded(" if platform.startswith("fabric") else "hasChunkAt("
        air_guard = "Blocks.AIR"
        water_guard = "Blocks.WATER"
        for fragment in (chunk_guard, air_guard, water_guard):
            if fragment not in source:
                failures.append(f"{platform}: missing safe-search condition {fragment!r}")

    if failures:
        print("Evasion integration validation failed:", file=sys.stderr)
        for failure in failures:
            print(f"- {failure}", file=sys.stderr)
        return 1
    print("Evasion integration validated: common rules, eight/four-attempt search, and four loader hooks.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
