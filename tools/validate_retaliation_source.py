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
        r"\s*spikesMultiplier\s*\+=\s*0\.1\s*\}",
        "Voodoo Doll must heal 10% and reflect 10% of incoming damage",
    )
    require_pattern(
        source,
        r"if\s*\(\s*tags\.has\(\s*['\"]arena:archaic_sacret_heart_archaiccharm['\"]\s*\)\s*\)\s*"
        r"\{\s*healthComp\.setCurrentValue\(\s*health\s*\+\s*damage\s*\*\s*0\.25\s*\)\s*;"
        r"\s*spikesMultiplier\s*\+=\s*0\.5\s*\}",
        "Sacred Heart must heal 25% and reflect 50% of incoming damage",
    )
    require_pattern(
        source,
        r"\(\s*damageSource\.cause\s*==\s*['\"]entityAttack['\"]\s*\|\|\s*"
        r"damageSource\.cause\s*==\s*['\"]projectile['\"]\s*\)\s*&&\s*"
        r"\(\s*spikesMultiplier\s*>\s*0\s*\|\|\s*spikesFlat\s*>\s*0\s*\)",
        "reflected damage must remain limited to entity attacks and projectiles",
    )

    require_pattern(
        source,
        r"if\s*\(\s*tags\.has\(\s*['\"]new:ambar_totem_charm['\"]\s*\)\s*\)\s*"
        r"\{\s*hurtEntity\.addEffect\(\s*['\"]health_boost['\"]\s*,\s*330\s*,\s*"
        r"\{\s*amplifier:\s*1\s*,\s*showParticles:\s*false\s*\}\s*\)\s*\}",
        "Ambar Totem must grant hidden Health Boost II for 330 ticks on victim damage",
    )

    require_pattern(
        source,
        r"const\s+EvasionChanceMap\s*=\s*\{\s*"
        r"['\"]arena:black_belt_body['\"]\s*:\s*10\s*,\s*"
        r"['\"]arena:deformed_cross_talisman['\"]\s*:\s*15\s*,\s*"
        r"['\"]twm:strong_ender_ring_witherring['\"]\s*:\s*10\s*,\s*"
        r"['\"]twm:strong_ender_ring_witherringdown['\"]\s*:\s*10\s*,\s*"
        r"['\"]arena:rune_of_clarity_rune['\"]\s*:\s*4\s*,\s*"
        r"['\"]arena:rune_of_clarity_runedown['\"]\s*:\s*4\s*,?\s*\}",
        "source evasion accessory percentages must remain 10, 15, 10, 10, 4 and 4",
    )
    require_pattern(
        source,
        r"if\s*\(\s*piece\.startsWith\(\s*['\"]arena:fallen_marble_['\"]\s*\)\s*\)\s*\{\s*evasionChance\s*-=\s*3\s*\}",
        "each Fallen Marble armor piece must subtract three evasion points",
    )
    require_pattern(
        source,
        r"if\s*\(\s*evasionChance\s*>\s*0\s*&&\s*Math\.ceil\(\s*Math\.random\(\)\s*\*\s*100\s*\)\s*<=\s*evasionChance\s*\)\s*\{\s*"
        r"evasion\(\s*hurtEntity\s*\)\s*;\s*healthComp\.setCurrentValue\(\s*health\s*\+\s*damage\s*\)\s*;\s*\}",
        "successful percentage evasion must teleport and restore the full incoming damage",
    )
    require_pattern(
        source,
        r"if\s*\(\s*\(\s*tags\.has\(\s*['\"]arena:chorus_totem_talisman['\"]\s*\)\s*\|\|\s*"
        r"tags\.has\(\s*['\"]arena:ethereal_sight_mask_face['\"]\s*\)\s*\|\|\s*"
        r"tags\.has\(\s*['\"]arena:feared_end_hat_face['\"]\s*\)\s*\)\s*&&\s*"
        r"!\s*damagecauses\.includes\(\s*damageSource\.cause\s*\)\s*\)\s*\{\s*evasion\(\s*hurtEntity\s*\)\s*;\s*\}",
        "Chorus/Ethereal/Feared generic evasion must exclude fire, lava, fireTick and fall",
    )
    require_pattern(
        source,
        r"if\s*\(\s*tags\.has\(\s*['\"]eu:ender_ring_ring['\"]\s*\)\s*&&\s*damage\s*<=\s*15\s*\)\s*\{\s*evasion\(\s*hurtEntity\s*\)\s*\}",
        "Ender Ring must independently evade damage at or below 15",
    )
    require_pattern(
        source,
        r"function\s+evasiveFire\(\s*entity\s*,\s*damageSource\s*\)\s*\{\s*"
        r"if\s*\(\s*!\s*entity\?\.isValid\(\s*\)\s*\)\s*return\s*;\s*"
        r"if\s*\(\s*!\s*\[\s*['\"]fire['\"]\s*,\s*['\"]lava['\"]\s*,\s*['\"]fireTick['\"]\s*\]\.includes\(\s*damageSource\?\.cause\s*\)\s*\)\s*return",
        "Ethereal/Feared fire escape must be restricted to fire, lava and fireTick",
    )
    require_pattern(
        source,
        r"if\s*\(\s*tags\.has\(\s*['\"]arena:wither_mask_face['\"]\s*\)\s*&&\s*"
        r"damagecauseprojectile\.includes\(\s*damageSource\.cause\s*\)\s*&&\s*"
        r"hurtEntity\.getComponent\(\s*['\"]minecraft:health['\"]\s*\)\.currentValue\s*<=\s*10\s*"
        r"\?\s*-1\s*:\s*0\s*\)\s*\{\s*healthComp\.setCurrentValue\(\s*health\s*\+\s*damage\s*\)\s*;\s*\}",
        "Wither Mask must refund projectile damage only when post-hit health is ten or lower",
    )

    require_pattern(
        source,
        r"if\s*\(\s*tags\.has\(\s*['\"]arena:ethereal_sight_mask_face['\"]\s*\)\s*&&\s*"
        r"damagecauseprojectile\.includes\(\s*damageSource\.cause\s*\)\s*\)\s*\{\s*"
        r"healthComp\.setCurrentValue\(\s*health\s*\+\s*damage\s*\)\s*;\s*\}",
        "Ethereal Sight must restore projectile damage",
    )

    # Source-specific attacker-family handlers: undead receive Marble, players receive Fallen.
    require_pattern(
        source,
        r"if\s*\(\s*attacker\s*&&\s*attacker\?\.matches\(\{\s*families:\s*\[\s*['\"]undead['\"]\s*\]\s*\}\)\s*\)\s*\{\s*"
        r"if\s*\(\s*tags\.has\(\s*['\"]arena:sighthood_body['\"]\s*\)\s*\)\s*\{\s*attacker\?\.setOnFire\(\s*4\s*\)\s*\}\s*"
        r"if\s*\(\s*tags\.has\(\s*['\"]arena:marble_handshield_gauntlet['\"]\s*\)\s*\)\s*\{\s*attacker\?\.setOnFire\(\s*2\s*\)\s*;\s*spikesFlat\s*\+=\s*3\s*\}",
        "undead attackers must receive source Sighthood and Marble Handshield effects",
    )
    require_pattern(
        source,
        r"if\s*\(\s*attacker\s*&&\s*attacker\?\.matches\(\{\s*families:\s*\[\s*['\"]player['\"]\s*\]\s*\}\)\s*\)[\s\S]*?"
        r"if\s*\(\s*tags\.has\(\s*['\"]arena:sighthood_body['\"]\s*\)\s*\)\s*\{\s*attacker\?\.setOnFire\(\s*4\s*\)\s*\}[\s\S]*?"
        r"if\s*\(\s*tags\.has\(\s*['\"]arena:fallen_handshield_gauntlet['\"]\s*\)\s*\)\s*\{\s*attacker\?\.setOnFire\(\s*2\s*\)\s*;\s*spikesFlat\s*\+=\s*3\s*\}",
        "player attackers must receive source Sighthood and Fallen Handshield effects",
    )

    # Source-ordered random shield/amulet procs, including the player-only cursed shield.
    normalized = re.sub(r"\s+", " ", source)
    random_fragments = (
        ("if (tags.has('arena:archaic_blessed_shield_archaiccharm') && Math.ceil(Math.random() * 100) <= 15 && offHandItem?.typeId == 'minecraft:shield') { spikesFlat += 10 }",
         "Blessed Shield requires a successful 15% roll and an offhand shield"),
        ("if (tags.has('arena:archaic_hemlock_shield_archaiccharm') && Math.ceil(Math.random() * 100) <= 15 && offHandItem?.typeId == 'minecraft:shield') { spikesFlat += 12 }",
         "Hemlock Shield requires a successful 15% roll and an offhand shield"),
        ("if (tags.has('g:bedrock_amulet_amulet') && Math.ceil(Math.random() * 100) <= 20) { spikesMultiplier += 0.8 }",
         "Bedrock Amulet adds 0.8 multiplier on a successful 20% roll"),
    )
    for fragment, description in random_fragments:
        if fragment not in normalized:
            raise AssertionError(f"Bedrock source changed: {description}")

    player_branch = normalized.find('if (attacker && attacker?.matches({ families: [ "player" ]}))')
    cursed_fragment = "if (tags.has('arena:cursed_shield_archaiccharm') && Math.ceil(Math.random() * 100) <= 15 && offHandItem?.typeId == 'minecraft:shield') { spikesFlat += 15 attacker?.addEffect('slowness', 100, { amplifier: 1, showParticles: true }); }"
    if player_branch < 0 or cursed_fragment not in normalized[player_branch:]:
        raise AssertionError("Cursed Shield must remain a player-only 15% offhand-shield proc with 100-tick visible Slowness II")

    require_pattern(
        source,
        r"if\s*\(\s*attacker\s*&&\s*tags\.has\(\s*['\"]arena:shrink_impressions_bracelet_charm['\"]\s*\)\s*\)\s*"
        r"\{\s*let\s+shrinkHits2\s*=\s*hurtEntity\.getDynamicProperty\(\s*['\"]arena:shrinkHits['\"]\s*\)\s*\?\?\s*0\s*;\s*"
        r"shrinkHits2\+\+\s*;\s*"
        r"hurtEntity\.setDynamicProperty\(\s*['\"]arena:shrinkHits['\"]\s*,\s*shrinkHits2\s*\)\s*;\s*"
        r"if\s*\(\s*hurtEntity\.getDynamicProperty\(\s*['\"]arena:shrinkHits['\"]\s*\)\s*>=\s*6\s*\)\s*"
        r"\{\s*hurtEntity\.addEffect\(\s*['\"]resistance['\"]\s*,\s*80\s*,\s*"
        r"\{\s*amplifier:\s*1\s*,\s*showParticles:\s*false\s*\}\s*\)\s*;\s*"
        r"hurtEntity\.setDynamicProperty\(\s*['\"]arena:shrinkHits['\"]\s*,\s*0\s*\)\s*;\s*\}",
        "Shrink Impressions must grant hidden Resistance II for 80 ticks every six living-attacker hits",
    )
    print("Voodoo Doll, Sacred Heart, armor, random shield, and Shrink Impressions source semantics validated.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (AssertionError, OSError, UnicodeError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
