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
        if path.parts[1].startswith("fabric-"):
            event_required = (
                "public void ambarTotemDamageEvent(TestContext context)",
                "context.createMockCreativeServerPlayerInWorld()",
                'player.addCommandTag("new:ambar_totem_charm")',
                "player.damage(player.getDamageSources().magic(), 1.0F)",
                "player.getStatusEffect(StatusEffects.HEALTH_BOOST)",
                "Health Boost II through the damage event",
            )
        elif "forge-1.20.1" in str(path):
            event_required = (
                "public static void ambarTotemDamageEvent(GameTestHelper helper)",
                "helper.makeMockServerPlayer(false)",
                'player.addTag("new:ambar_totem_charm")',
                "player.hurt(player.damageSources().magic(), 1.0F)",
                "player.getEffect(MobEffects.HEALTH_BOOST)",
                "Health Boost II through the damage event",
            )
        else:
            event_required = (
                "public static void ambarTotemDamageEvent(GameTestHelper helper)",
                "helper.makeMockServerPlayerInLevel()",
                "GameType.SURVIVAL",
                'player.addTag("new:ambar_totem_charm")',
                "player.hurt(player.damageSources().magic(), 1.0F)",
                "player.getEffect(MobEffects.HEALTH_BOOST)",
                "Health Boost II through the damage event",
            )
        missing_event = [fragment for fragment in event_required if fragment not in source]
        if missing_event:
            failures.extend(
                f"{path.relative_to(ROOT)}: missing event-level assertion {fragment!r}"
                for fragment in missing_event
            )
        if path.parts[1].startswith("fabric-"):
            hydra_required = (
                "public void hydraFireballReflectsWhenDamaged(TestContext context)",
                "context.getWorld().spawnEntity(fireball)",
                "attacker.getDamageSources().playerAttack(attacker)",
                "fireball.getOwner() == attacker",
                "fireball.getVelocity().subtract(initialVelocity).lengthSquared()",
            )
        elif "forge-1.20.1" in str(path):
            hydra_required = (
                "public static void hydraFireballReflectsWhenDamaged(GameTestHelper helper)",
                "import net.minecraft.world.phys.Vec3;",
                "new Vec3(0.0D, 1.0D, 0.0D)",
                "Vec3 initialVelocity = fireball.getDeltaMovement();",
                "helper.makeMockServerPlayer(false)",
                "level.addFreshEntity(fireball)",
                "level.damageSources().playerAttack(attacker)",
                "fireball.getOwner() == attacker",
                "fireball.getDeltaMovement().subtract(initialVelocity).lengthSqr()",
            )
        else:
            hydra_required = (
                "public static void hydraFireballReflectsWhenDamaged(GameTestHelper helper)",
                "import net.minecraft.world.phys.Vec3;",
                "new Vec3(0.0D, 1.0D, 0.0D)",
                "Vec3 initialVelocity = fireball.getDeltaMovement();",
                "helper.makeMockServerPlayerInLevel()",
                "level.addFreshEntity(fireball)",
                "level.damageSources().playerAttack(attacker)",
                "fireball.getOwner() == attacker",
                "fireball.getDeltaMovement().subtract(initialVelocity).lengthSqr()",
            )
        missing_hydra = [fragment for fragment in hydra_required if fragment not in source]
        if missing_hydra:
            failures.extend(
                f"{path.relative_to(ROOT)}: missing Hydra Fireball reflection assertion {fragment!r}"
                for fragment in missing_hydra
            )
        if reference is None:
            reference = assertions
        elif assertions != reference:
            failures.append(f"{path.relative_to(ROOT)}: GameTest assertions differ from the other loaders")

    if failures:
        print("GameTest assertion validation failed:", file=sys.stderr)
        for failure in failures:
            print(f"- {failure}", file=sys.stderr)
        return 1
    print("Four-loader GameTest assertions match, including Ambar Totem live damage-event coverage.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
