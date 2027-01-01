#!/usr/bin/env python3
"""Merge all supplied Archaism MCADDON registries and generate Java mod data."""
from __future__ import annotations
import hashlib, json, re, shutil, sys, zipfile
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))
import generate_accessory_catalog as base
import passive_effect_parser as passive_parser

ARCHIVES = [
    "ArchaismTrinketsV1.4.2-AddOn.mcaddon",
    "Expansions(V1.4 Update).mcaddon",
    "HotFix-Hydra-expansionV1.2-AddOn.mcaddon",
    "The-TragedyV1.3.1-AddOn.mcaddon",
]
RES = ROOT / "common/src/main/resources"
JAVA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/generated/GeneratedAccessoryIds.java"
PASSIVE_JAVA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/generated/GeneratedPassiveEffectCatalog.java"
ACTIVE_JAVA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/generated/GeneratedActiveEffectCatalog.java"
RETALIATORY_JAVA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/generated/GeneratedRetaliatoryEffectCatalog.java"
IMMUNITY_JAVA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/generated/GeneratedPassiveImmunityCatalog.java"
CATALOG_JAVA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/generated/GeneratedAccessoryCatalog.java"
ITEM_PROFILES_JAVA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/generated/GeneratedItemProfiles.java"
SOURCE_ITEM_MAP_JAVA = ROOT / "common/src/main/java/dev/apotheotic/archaism/common/generated/GeneratedSourceItemMap.java"
ICONS = {
    "head":"empty_head.png","body":"empty_body.png","feet":"empty_feet.png",
    "necklace":"empty_necklace.png","ring":"empty_ring.png","charm":"empty_charm.png",
    "gauntlet":"empty_gauntlet.png","talisman":"empty_talisman.png",
    "heartycharm":"empty_hearty_charm.png","doll":"empty_doll.png",
    "witherring":"empty_main_ring.png","archaiccharm":"empty_main_charm.png",
    "book":"empty_book.png","amulet":"empty_amulet.png","earring":"empty_earring.png",
    "gauntletleft":"empty_gauntlet_2.png","witherringdown":"empty_main_ring.png",
    "earringdown":"empty_earring.png","face":"empty_mask.png",
    "rune":"empty_rune.png","runedown":"empty_rune.png",
}

def strip_comments(text: str) -> str:
    return re.sub(r"(?m)^\s*//.*$", "", text)

def json_write(path: Path, value: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

def texture_map(zf: zipfile.ZipFile) -> dict[str, str]:
    result = {}
    for name in zf.namelist():
        if not name.replace("\\", "/").endswith("textures/item_texture.json"):
            continue
        try:
            data = json.loads(strip_comments(zf.read(name).decode("utf-8-sig")))
        except Exception:
            continue
        for key, meta in data.get("texture_data", {}).items():
            if not isinstance(meta, dict): continue
            value = meta.get("textures")
            if isinstance(value, list): value = value[0] if value else None
            if isinstance(value, dict): value = value.get("path") or value.get("textures")
            if isinstance(value, str): result[key] = value.removesuffix(".png")
    return result

def collect_definitions(archives):
    definitions, textures, language = {}, {}, {}
    for archive_name, zf in archives:
        tmap = texture_map(zf)
        names = [n.replace("\\", "/") for n in zf.namelist()]
        for name in names:
            if "/items/" in name and name.endswith(".json"):
                try:
                    root = json.loads(zf.read(name).decode("utf-8-sig"))
                    item = root.get("minecraft:item", {})
                    identifier = item.get("description", {}).get("identifier")
                    if not identifier: continue
                    components = item.get("components", {})
                    icon = components.get("minecraft:icon")
                    if isinstance(icon, dict): icon = icon.get("texture")
                    if isinstance(icon, list): icon = icon[0] if icon else None
                    texture_file = None
                    if icon in tmap:
                        target = tmap[icon].removesuffix(".png") + ".png"
                        texture_file = next((n for n in names if n == target or n.endswith("/" + target)), None)
                    definitions.setdefault(identifier, {"source_archive":archive_name,"source_item_json":name,"icon_key":icon,"texture_file":texture_file,"components":components})
                    if texture_file: textures.setdefault(identifier, (zf, texture_file))
                except Exception: continue
            if name.endswith("texts/en_US.lang"):
                try:
                    for line in zf.read(name).decode("utf-8-sig").splitlines():
                        if not line.startswith("item.") or "=" not in line: continue
                        key, value = line.split("=",1)
                        label = value.replace("\\n","\n").split("\n",1)[0]
                        label = re.sub(r"§.","",label).strip()
                        label = "".join(c for c in label if c.isprintable() and not (0xE000 <= ord(c) <= 0xF8FF))
                        if label: language.setdefault(key[5:],label)
                except Exception: pass
    return definitions, textures, language

def java_id(source_id: str) -> str:
    namespace, path = source_id.split(":",1)
    path = path.replace("/","_")
    return "archaism_trinkets:" + (path if namespace == "arena" else namespace + "_" + path)

def main() -> int:
    missing = [name for name in ARCHIVES if not (ROOT/name).is_file()]
    if missing:
        print("Missing source archive(s): " + ", ".join(missing), file=sys.stderr)
        return 2
    archives = [(name,zipfile.ZipFile(ROOT/name)) for name in ARCHIVES]
    try:
        scripts = []
        for pack_name,zf in archives:
            for name in zf.namelist():
                normalized = name.replace("\\","/")
                if "/scripts/trinkets/" not in normalized or not normalized.endswith(".js"): continue
                if normalized.rsplit("/",1)[-1] in {"main.js","trinketsInv.js","Vector3.js"}: continue
                scripts.append((pack_name+"::"+normalized,zf.read(name).decode("utf-8-sig")))
        items, raw_count = base.parse_registry(scripts)
        if len(items) < 800: raise RuntimeError(f"Accessory registry unexpectedly small: {len(items)}")
        passive_variants = []
        canonical_passive_rules = None
        canonical_signature = None
        for pack_name, zf in archives:
            for name in zf.namelist():
                normalized = name.replace("\\", "/")
                if not normalized.endswith("/scripts/trinkets/passiveEffects.js"):
                    continue
                source_bytes = zf.read(name)
                source_text = source_bytes.decode("utf-8-sig")
                script_id = pack_name + "::" + normalized
                extracted = passive_parser.extract_passive_effects(source_text, script_id)
                signature = [
                    (rule["owner_key"], rule["effect_id"], rule["amplifier_level"],
                     rule["duration_ticks"], rule["condition_expression"])
                    for rule in extracted
                ]
                if canonical_signature is None:
                    canonical_signature = signature
                    canonical_passive_rules = extracted
                elif signature != canonical_signature:
                    raise RuntimeError("Passive-effect scripts differ between supplied packs; refusing to merge variants silently")
                passive_variants.append({
                    "source_archive": pack_name,
                    "source_script": normalized,
                    "sha256": hashlib.sha256(source_bytes).hexdigest(),
                })
        if not canonical_passive_rules:
            raise RuntimeError("No passiveEffects.js script was found in the supplied add-ons")
        passive_catalog = {
            "schema_version": 1,
            "rule_count": len(canonical_passive_rules),
            "owner_key_count": len({rule["owner_key"] for rule in canonical_passive_rules}),
            "source_variants": passive_variants,
            "rules": canonical_passive_rules,
        }
        json_write(RES / "data/archaism_trinkets/passive_effects.json", passive_catalog)

        active_effect_variants = []
        canonical_active_rules = None
        canonical_active_signature = None
        for pack_name, zf in archives:
            for name in zf.namelist():
                normalized = name.replace("\\\\", "/")
                if not normalized.endswith("/scripts/lib/handlePlayerAsAttacker.js"):
                    continue
                source_bytes = zf.read(name)
                source_text = source_bytes.decode("utf-8-sig")
                script_id = pack_name + "::" + normalized
                extracted = passive_parser.extract_active_effects(source_text, script_id)
                signature = [
                    (rule["owner_key"], rule["effect_id"], rule["amplifier_level"],
                     rule["duration_ticks"], rule["condition_expression"])
                    for rule in extracted
                ]
                if canonical_active_signature is None:
                    canonical_active_signature = signature
                    canonical_active_rules = extracted
                elif signature != canonical_active_signature:
                    raise RuntimeError("handlePlayerAsAttacker activeEffects scripts differ across supplied packs; refusing to merge silently")
                active_effect_variants.append({
                    "source_archive": pack_name,
                    "source_script": normalized,
                    "sha256": hashlib.sha256(source_bytes).hexdigest(),
                })
        if not canonical_active_rules:
            raise RuntimeError("No handlePlayerAsAttacker.js activeEffects source was found")
        if len(canonical_active_rules) != 96:
            raise RuntimeError(
                f"Expected 96 effective active-effect rules after JavaScript duplicate-key semantics; "
                f"found {len(canonical_active_rules)}"
            )
        active_catalog = {
            "schema_version": 1,
            "rule_count": len(canonical_active_rules),
            "owner_key_count": len({rule["owner_key"] for rule in canonical_active_rules}),
            "source_variants": active_effect_variants,
            "rules": canonical_active_rules,
        }
        json_write(RES / "data/archaism_trinkets/active_effects.json", active_catalog)


        retaliatory_effect_variants = []
        canonical_retaliatory_rules = None
        canonical_retaliatory_signature = None
        for pack_name, zf in archives:
            for name in zf.namelist():
                normalized = name.replace("\\", "/")
                if not normalized.endswith("/scripts/lib/handlePlayerAsVictim.js"):
                    continue
                source_bytes = zf.read(name)
                source_text = source_bytes.decode("utf-8-sig")
                script_id = pack_name + "::" + normalized
                extracted = passive_parser.extract_active_effects(source_text, script_id)
                signature = [
                    (rule["owner_key"], rule["effect_id"], rule["amplifier_level"],
                     rule["duration_ticks"], rule["condition_expression"])
                    for rule in extracted
                ]
                if canonical_retaliatory_signature is None:
                    canonical_retaliatory_signature = signature
                    canonical_retaliatory_rules = extracted
                elif signature != canonical_retaliatory_signature:
                    raise RuntimeError("handlePlayerAsVictim activeEffects scripts differ across supplied packs; refusing to merge silently")
                retaliatory_effect_variants.append({
                    "source_archive": pack_name,
                    "source_script": normalized,
                    "sha256": hashlib.sha256(source_bytes).hexdigest(),
                })
        if not canonical_retaliatory_rules:
            raise RuntimeError("No handlePlayerAsVictim.js activeEffects source was found")
        if len(canonical_retaliatory_rules) != 7:
            raise RuntimeError(f"Expected 7 effective retaliatory-effect rules, found {len(canonical_retaliatory_rules)}")
        retaliatory_catalog = {
            "schema_version": 1,
            "rule_count": len(canonical_retaliatory_rules),
            "owner_key_count": len({rule["owner_key"] for rule in canonical_retaliatory_rules}),
            "source_variants": retaliatory_effect_variants,
            "rules": canonical_retaliatory_rules,
        }
        json_write(RES / "data/archaism_trinkets/retaliatory_effects.json", retaliatory_catalog)

        immunity_variants = []
        canonical_immunities = None
        canonical_immunity_signature = None
        for pack_name, zf in archives:
            for name in zf.namelist():
                normalized = name.replace("\\", "/")
                if not normalized.endswith("/scripts/lib/tagImmunities.js"):
                    continue
                source_bytes = zf.read(name)
                source_text = source_bytes.decode("utf-8-sig")
                script_id = pack_name + "::" + normalized
                extracted = passive_parser.extract_tag_immunities(source_text, script_id)
                signature = tuple((key, tuple(values)) for key, values in sorted(extracted.items()))
                if canonical_immunity_signature is None:
                    canonical_immunity_signature = signature
                    canonical_immunities = extracted
                elif signature != canonical_immunity_signature:
                    raise RuntimeError("tagImmunities.js scripts differ across supplied packs; refusing to merge silently")
                immunity_variants.append({
                    "source_archive": pack_name,
                    "source_script": normalized,
                    "sha256": hashlib.sha256(source_bytes).hexdigest(),
                })
        if not canonical_immunities:
            raise RuntimeError("No tagImmunities.js source was found in supplied archives")
        immunity_catalog = {
            "schema_version": 1,
            "owner_key_count": len(canonical_immunities),
            "immunity_assignment_count": sum(len(values) for values in canonical_immunities.values()),
            "source_variants": immunity_variants,
            "immunities": canonical_immunities,
        }
        json_write(RES / "data/archaism_trinkets/passive_immunities.json", immunity_catalog)

        definitions, texture_sources, language = collect_definitions(archives)
        for item in items:
            source_id = item["source_identifier"]
            definition = definitions.get(source_id)
            if definition:
                item["java_identifier"] = java_id(source_id)
                item["definition_status"] = "local_item_definition"
                item["item_definition"] = definition
                item["display_name"] = language.get(source_id) or source_id.split(":",1)[1].replace("_"," ").title()
            else:
                item["java_identifier"] = source_id
                item["definition_status"] = "optional_or_unresolved_source_reference"
        slots = sorted({s for item in items for s in item["slots"]})
        slot_counts = Counter(s for item in items for s in item["slots"])
        local_paths = sorted({item["java_identifier"].split(":",1)[1] for item in items if item["definition_status"]=="local_item_definition"})
        catalog = {
            "schema_version":2,"source_archives":ARCHIVES,"raw_registry_entry_count":raw_count,
            "unique_identifier_count":len(items),"local_item_definition_count":len(local_paths),
            "optional_or_unresolved_count":len(items)-len(local_paths),"slot_identifiers":slots,
            "slot_assignment_counts":dict(sorted(slot_counts.items())),"trinkets":items,
        }
        json_write(RES/"data/archaism_trinkets/bedrock_registry.json",catalog)
        JAVA.parent.mkdir(parents=True,exist_ok=True)
        lines=["package dev.apotheotic.archaism.common.generated;","","import java.util.List;","","/** Generated from the provided Bedrock archives. */","public final class GeneratedAccessoryIds {","    private GeneratedAccessoryIds() {}","    public static final List<String> LOCAL_ITEM_PATHS = List.of("]
        for index,path in enumerate(local_paths):
            lines.append('        "'+path.replace("\\","\\\\").replace('"','\\"')+'"'+("," if index<len(local_paths)-1 else ""))
        lines += ["    );","}",""]
        JAVA.write_text("\n".join(lines),encoding="utf-8")

        # Emit all source registry records as a compile-time Java catalog.
        catalog_lines = [
            "package dev.apotheotic.archaism.common.generated;", "",
            "import dev.apotheotic.archaism.common.accessory.AccessoryDefinition;",
            "import dev.apotheotic.archaism.common.accessory.AccessoryRegistry;",
            "import dev.apotheotic.archaism.common.accessory.AccessorySlot;",
            "import java.util.List;", "import java.util.Map;", "import java.util.Set;", "",
            "/** Generated from the four original Bedrock accessory registries. */",
            "public final class GeneratedAccessoryCatalog {",
            "    private GeneratedAccessoryCatalog() {}",
            "    public static AccessoryRegistry createRegistry() {",
            "        AccessoryRegistry.Builder builder = AccessoryRegistry.builder();"
        ]
        for item in items:
            source_id = item["source_identifier"]
            # Unresolved Bedrock IDs stay mapped to their original namespaced ID so a companion mod can provide them optionally.
            java_identifier = item["java_identifier"]
            java_literal = json.dumps(java_identifier)
            slot_values = ", ".join(
                "AccessorySlot.fromSourceId(" + json.dumps(slot) + ").orElseThrow()"
                for slot in item["slots"]
            )
            stats = item.get("static_stats", {})
            if stats:
                stat_values = ", ".join(
                    "Map.entry(" + json.dumps(key) + ", " + repr(float(value)) + "d)"
                    for key, value in sorted(stats.items())
                )
                stat_map = "Map.ofEntries(" + stat_values + ")"
            else:
                stat_map = "Map.of()"
            script_values = ", ".join(json.dumps(script) for script in item.get("source_scripts", []))
            catalog_lines.extend([
                "        builder.register(new AccessoryDefinition(",
                "                " + json.dumps(source_id) + ", " + java_literal + ",",
                "                List.of(" + slot_values + "), " + stat_map + ", Set.of(" + script_values + ")));"
            ])
        catalog_lines.extend(["        return builder.build();", "    }", "}", ""])
        CATALOG_JAVA.parent.mkdir(parents=True, exist_ok=True)
        CATALOG_JAVA.write_text("\n".join(catalog_lines), encoding="utf-8")

        # Preserve the portable Java-facing subset of each Bedrock item component set.
        def unwrap_component(value, default=None):
            if isinstance(value, dict) and "value" in value:
                return value["value"]
            return value if value is not None else default

        profile_lines = [
            "package dev.apotheotic.archaism.common.generated;", "",
            "import dev.apotheotic.archaism.common.accessory.ItemProfile;",
            "import java.util.List;", "",
            "/** Generated from local Bedrock item component definitions. */",
            "public final class GeneratedItemProfiles {",
            "    private GeneratedItemProfiles() {}",
            "    public static final List<ItemProfile> PROFILES = List.of("
        ]
        # Register every source-defined item, not only items that appear in the
        # accessory slot registry. Active abilities also produce/use ordinary
        # items (for example Soul Taker drops and staff items).
        registered_item_paths = {}
        for source_id in sorted(definitions):
            java_path = java_id(source_id).split(":", 1)[1]
            previous = registered_item_paths.setdefault(java_path, source_id)
            if previous != source_id:
                raise RuntimeError(
                    f"Java item path collision: {java_path} maps both {previous} and {source_id}"
                )
        all_item_paths = sorted(registered_item_paths)
        profile_strings = []
        for java_path in all_item_paths:
            source_id = registered_item_paths[java_path]
            components = definitions[source_id].get("components", {})
            stack_size = int(unwrap_component(components.get("minecraft:max_stack_size"), 64))
            durability = components.get("minecraft:durability", {})
            max_damage = int(durability.get("max_durability", 0)) if isinstance(durability, dict) else 0
            damage = int(unwrap_component(components.get("minecraft:damage"), 0))
            fire_resistant = bool(unwrap_component(components.get("minecraft:fire_resistant"), False))
            rarity = components.get("minecraft:rarity", "common")
            if rarity not in {"common", "uncommon", "rare", "epic"}:
                rarity = "common"
            glint = bool(unwrap_component(components.get("minecraft:glint"), False))
            hand_equipped = bool(unwrap_component(components.get("minecraft:hand_equipped"), False))
            allow_off_hand = bool(unwrap_component(components.get("minecraft:allow_off_hand"), True))
            wearable = components.get("minecraft:wearable", {})
            wearable_slot = wearable.get("slot") if isinstance(wearable, dict) else None
            wearable_protection = int(wearable.get("protection", 0)) if isinstance(wearable, dict) else 0
            if max_damage > 0:
                stack_size = 1
            path = java_path
            profile_strings.append(
                "        new ItemProfile(" + ", ".join([
                    json.dumps(path),
                    str(max(1, min(99, stack_size))),
                    str(max(0, max_damage)),
                    str(max(0, damage)),
                    str(fire_resistant).lower(),
                    json.dumps(rarity),
                    str(glint).lower(),
                    str(hand_equipped).lower(),
                    str(allow_off_hand).lower(),
                    "null" if wearable_slot is None else json.dumps(wearable_slot),
                    str(max(0, wearable_protection))
                ]) + ")"
            )
        for index, profile in enumerate(profile_strings):
            profile_lines.append(profile + ("," if index < len(profile_strings) - 1 else ""))
        profile_lines.extend(["    );", "}", ""])
        ITEM_PROFILES_JAVA.parent.mkdir(parents=True, exist_ok=True)
        ITEM_PROFILES_JAVA.write_text("\n".join(profile_lines), encoding="utf-8")

        # Keep the complete source-ID mapping separate from the accessory-only
        # registry so active-use scripts can resolve ordinary held/dropped items.
        source_map_lines = [
            "package dev.apotheotic.archaism.common.generated;", "",
            "import java.util.Map;", "",
            "/** Generated source-ID mapping for every locally defined Bedrock item. */",
            "public final class GeneratedSourceItemMap {",
            "    private GeneratedSourceItemMap() {}",
            "    public static final Map<String, String> SOURCE_BY_JAVA_ID = Map.ofEntries("
        ]
        for index, java_path in enumerate(all_item_paths):
            source_id = registered_item_paths[java_path]
            java_item_id = "archaism_trinkets:" + java_path
            source_map_lines.append(
                "        Map.entry(" + json.dumps(java_item_id) + ", " + json.dumps(source_id) + ")"
                + ("," if index < len(all_item_paths) - 1 else "")
            )
        source_map_lines.extend(["    );", "}", ""])
        SOURCE_ITEM_MAP_JAVA.parent.mkdir(parents=True, exist_ok=True)
        SOURCE_ITEM_MAP_JAVA.write_text("\n".join(source_map_lines), encoding="utf-8")

        passive_lines = [
            "package dev.apotheotic.archaism.common.generated;", "",
            "import dev.apotheotic.archaism.common.effects.PassiveEffectRule;",
            "import java.util.List;", "",
            "/** Generated from the Bedrock passiveEffects.js source. */",
            "public final class GeneratedPassiveEffectCatalog {",
            "    private GeneratedPassiveEffectCatalog() {}",
            "    public static final List<PassiveEffectRule> RULES = List.of("
        ]
        for index, rule in enumerate(canonical_passive_rules):
            values = [
                json.dumps(rule["owner_key"]),
                json.dumps(rule["effect_id"]),
                str(rule["amplifier_level"]),
                str(rule["duration_ticks"]),
                json.dumps(rule["condition_expression"]),
                json.dumps(rule["source_script"]),
            ]
            passive_lines.append("        new PassiveEffectRule(" + ", ".join(values) + ")" + ("," if index < len(canonical_passive_rules) - 1 else ""))
        passive_lines.extend(["    );", "}", ""])
        PASSIVE_JAVA.parent.mkdir(parents=True, exist_ok=True)
        PASSIVE_JAVA.write_text("\n".join(passive_lines), encoding="utf-8")

        active_lines = [
            "package dev.apotheotic.archaism.common.generated;", "",
            "import dev.apotheotic.archaism.common.effects.ActiveEffectRule;",
            "import java.util.List;", "",
            "/** Generated from activeEffects in the original Bedrock attacker script. */",
            "public final class GeneratedActiveEffectCatalog {",
            "    private GeneratedActiveEffectCatalog() {}",
            "    public static final List<ActiveEffectRule> RULES = List.of("
        ]
        for index, rule in enumerate(canonical_active_rules):
            values = [
                json.dumps(rule["owner_key"]),
                json.dumps(rule["effect_id"]),
                str(rule["amplifier_level"]),
                str(rule["duration_ticks"]),
                json.dumps(rule["condition_expression"]),
                json.dumps(rule["source_script"]),
            ]
            active_lines.append(
                "        new ActiveEffectRule(" + ", ".join(values) + ")"
                + ("," if index < len(canonical_active_rules) - 1 else "")
            )
        active_lines.extend(["    );", "}", ""])
        ACTIVE_JAVA.parent.mkdir(parents=True, exist_ok=True)
        ACTIVE_JAVA.write_text("\n".join(active_lines), encoding="utf-8")


        retaliatory_lines = [
            "package dev.apotheotic.archaism.common.generated;", "",
            "import dev.apotheotic.archaism.common.effects.ActiveEffectRule;",
            "import java.util.List;", "",
            "/** Generated from activeEffects in the original Bedrock victim script. */",
            "public final class GeneratedRetaliatoryEffectCatalog {",
            "    private GeneratedRetaliatoryEffectCatalog() {}",
            "    public static final List<ActiveEffectRule> RULES = List.of("
        ]
        for index, rule in enumerate(canonical_retaliatory_rules):
            values = [
                json.dumps(rule["owner_key"]),
                json.dumps(rule["effect_id"]),
                str(rule["amplifier_level"]),
                str(rule["duration_ticks"]),
                json.dumps(rule["condition_expression"]),
                json.dumps(rule["source_script"]),
            ]
            retaliatory_lines.append(
                "        new ActiveEffectRule(" + ", ".join(values) + ")"
                + ("," if index < len(canonical_retaliatory_rules) - 1 else "")
            )
        retaliatory_lines.extend(["    );", "}", ""])
        RETALIATORY_JAVA.parent.mkdir(parents=True, exist_ok=True)
        RETALIATORY_JAVA.write_text("\n".join(retaliatory_lines), encoding="utf-8")

        immunity_lines = [
            "package dev.apotheotic.archaism.common.generated;", "",
            "import java.util.Map;", "import java.util.Set;", "",
            "/** Generated from the Bedrock tagImmunities.js source. */",
            "public final class GeneratedPassiveImmunityCatalog {",
            "    private GeneratedPassiveImmunityCatalog() {}",
            "    public static final Map<String, Set<String>> IMMUNITIES = Map.ofEntries("
        ]
        immunity_entries = sorted(canonical_immunities.items())
        for index, (owner_key, effects) in enumerate(immunity_entries):
            effect_values = ", ".join(json.dumps(effect) for effect in effects)
            immunity_lines.append(
                "        Map.entry(" + json.dumps(owner_key) + ", Set.of(" + effect_values + "))"
                + ("," if index < len(immunity_entries) - 1 else "")
            )
        immunity_lines.extend(["    );", "}", ""])
        IMMUNITY_JAVA.parent.mkdir(parents=True, exist_ok=True)
        IMMUNITY_JAVA.write_text("\n".join(immunity_lines), encoding="utf-8")

        json_write(RES / "data/archaism_trinkets/curios/entities/player.json", {
            "entities": ["minecraft:player"],
            "slots": ["archaism_" + slot for slot in slots],
        })
        json_write(RES / "data/trinkets/entities/archaism_trinkets.json", {
            "entities": ["player"],
            "slots": ["archaism/" + slot for slot in slots],
        })

        stale_curios_tags = RES / "data/curios/tags/items"
        if stale_curios_tags.exists():
            shutil.rmtree(stale_curios_tags)
        stale_trinkets_tags = RES / "data/trinkets/tags/item/archaism"
        if stale_trinkets_tags.exists():
            shutil.rmtree(stale_trinkets_tags)
        stale_legacy_trinkets_tags = RES / "data/trinkets/tags/items/archaism"
        if stale_legacy_trinkets_tags.exists():
            shutil.rmtree(stale_legacy_trinkets_tags)
        json_write(RES / "data/trinkets/slots/archaism/group.json", {"slot_id": 100, "order": 100})
        for slot_index,slot in enumerate(slots):
            tag_values = {}
            for item in items:
                if slot not in item["slots"]:
                    continue
                if item["definition_status"] == "local_item_definition":
                    item_id = item["java_identifier"]
                    tag_values[item_id] = item_id
                else:
                    source_id = item["source_identifier"]
                    tag_values[source_id] = {"id": source_id, "required": False}
            values = [tag_values[key] for key in sorted(tag_values)]
            json_write(RES/f"data/archaism_trinkets/curios/slots/archaism_{slot}.json",{"size":1,"order":100+slot_index,"icon":f"archaism_trinkets:gui/slots/archaism/{slot}","use_native_gui":True,"validators":["curios:tag"]})
            json_write(RES/f"data/curios/tags/items/archaism_{slot}.json",{"replace":False,"values":values})
            json_write(RES/f"data/trinkets/slots/archaism/{slot}.json",{"order":slot_index,"icon":f"archaism_trinkets:gui/slots/archaism/{slot}","validator_predicates":["trinkets:tag"]})
            json_write(RES/f"data/trinkets/tags/item/archaism/{slot}.json",{"replace":False,"values":values})
        for slot,icon_name in ICONS.items():
            found=None
            for _,zf in archives:
                for name in zf.namelist():
                    if name.replace("\\","/").endswith("/textures/ui/"+icon_name):
                        found=(zf,name); break
                if found: break
            if found:
                zf,name=found
                out=RES/f"assets/archaism_trinkets/textures/gui/slots/archaism/{slot}.png"
                out.parent.mkdir(parents=True,exist_ok=True); out.write_bytes(zf.read(name))
        assets=RES/"assets/archaism_trinkets"
        model_dir=assets/"models/item"; texture_dir=assets/"textures/item"
        lang={
            "key.archaism_trinkets.dash": "Dash",
            "key.categories.archaism_trinkets": "Apotheotic Archaism Trinkets",
        }; copied=0
        for source_id in sorted(definitions):
            path = java_id(source_id).split(":", 1)[1]
            lang[f"item.archaism_trinkets.{path}"] = (
                language.get(source_id) or source_id.split(":", 1)[1].replace("_", " ").title()
            )
            if source_id in texture_sources:
                zf, source_path = texture_sources[source_id]
                target = texture_dir / f"{path}.png"
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(zf.read(source_path))
                copied += 1
            components = definitions[source_id].get("components", {})
            hand_equipped = bool(unwrap_component(components.get("minecraft:hand_equipped"), False))
            parent = "minecraft:item/handheld" if hand_equipped else "minecraft:item/generated"
            json_write(model_dir / f"{path}.json", {
                "parent": parent,
                "textures": {"layer0": f"archaism_trinkets:item/{path}"}
            })
        for slot in slots:
            display=slot.replace("_"," ").replace("down"," down").title()
            lang[f"curios.identifier.archaism_{slot}"]=f"Archaism {display}"
            lang[f"trinkets.slot.archaism.{slot}"]=f"Archaism {display}"
        json_write(assets/"lang/en_us.json",lang)
        print(f"Registry: {len(items)} unique accessories / {raw_count} raw entries from four packages.")
        print(f"Registered accessory definitions: {len(local_paths)}; optional/unresolved references: {len(items)-len(local_paths)}.")
        print(f"Registered all source-defined items: {len(all_item_paths)}; original item textures copied: {copied}.")
        return 0
    finally:
        for _,zf in archives: zf.close()

if __name__=="__main__":
    raise SystemExit(main())
