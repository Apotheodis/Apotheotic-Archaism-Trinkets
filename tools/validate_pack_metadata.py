#!/usr/bin/env python3
"""Validate source and packaged resource-pack metadata for all loader targets."""
from __future__ import annotations

import argparse
import json
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TARGETS = {
    "fabric-1.20.1": 15,
    "forge-1.20.1": 15,
    "fabric-1.21.1": 34,
    "neoforge-1.21.1": 34,
}
SAMPLE_MODEL = "assets/archaism_trinkets/models/item/a_feral_claws.json"


def read_pack(data: bytes, source: str, expected_format: int) -> list[str]:
    failures: list[str] = []
    try:
        parsed = json.loads(data.decode("utf-8"))
    except (UnicodeError, json.JSONDecodeError) as error:
        return [f"{source}: invalid pack.mcmeta JSON ({error})"]
    pack = parsed.get("pack") if isinstance(parsed, dict) else None
    if not isinstance(pack, dict):
        return [f"{source}: missing object 'pack'"]
    actual_format = pack.get("pack_format")
    if actual_format != expected_format:
        failures.append(
            f"{source}: pack_format is {actual_format!r}; expected {expected_format}"
        )
    if not isinstance(pack.get("description"), (str, list)):
        failures.append(f"{source}: missing pack description")
    return failures


def validate_source_metadata() -> list[str]:
    failures: list[str] = []
    for platform, expected_format in TARGETS.items():
        path = ROOT / "platforms" / platform / "src/main/resources/pack.mcmeta"
        if not path.is_file():
            failures.append(f"{platform}: missing {path.relative_to(ROOT)}")
            continue
        failures.extend(
            read_pack(path.read_bytes(), str(path.relative_to(ROOT)), expected_format)
        )
    return failures


def validate_packaged_metadata(platform: str, jar_directory: Path) -> list[str]:
    failures: list[str] = []
    expected_format = TARGETS[platform]
    jars = sorted(jar_directory.glob("*.jar")) if jar_directory.is_dir() else []
    if not jars:
        return [f"{platform}: no JAR files found in {jar_directory}"]

    mod_jars = 0
    for jar_path in jars:
        try:
            with zipfile.ZipFile(jar_path) as archive:
                names = set(archive.namelist())
                is_mod_jar = (
                    SAMPLE_MODEL in names
                    and (
                        "fabric.mod.json" in names
                        or "META-INF/mods.toml" in names
                        or "META-INF/neoforge.mods.toml" in names
                    )
                )
                if not is_mod_jar:
                    continue
                mod_jars += 1
                if "pack.mcmeta" not in names:
                    failures.append(f"{platform}: {jar_path.name} is missing root pack.mcmeta")
                    continue
                failures.extend(
                    read_pack(
                        archive.read("pack.mcmeta"),
                        f"{platform}:{jar_path.name}",
                        expected_format,
                    )
                )
                if SAMPLE_MODEL not in names:
                    failures.append(f"{platform}: {jar_path.name} is missing a generated item model")
        except (OSError, zipfile.BadZipFile) as error:
            failures.append(f"{platform}: cannot inspect {jar_path.name} ({error})")

    if mod_jars == 0:
        failures.append(
            f"{platform}: no mod JAR containing the expected mod metadata and sample item model was found"
        )
    return failures


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--platform", choices=TARGETS)
    parser.add_argument("--jar-dir", type=Path)
    args = parser.parse_args()

    if (args.platform is None) != (args.jar_dir is None):
        parser.error("--platform and --jar-dir must be supplied together")

    failures = validate_source_metadata()
    if args.platform is not None and args.jar_dir is not None:
        jar_dir = args.jar_dir if args.jar_dir.is_absolute() else ROOT / args.jar_dir
        failures.extend(validate_packaged_metadata(args.platform, jar_dir))

    if failures:
        print("Resource-pack metadata validation failed:", file=sys.stderr)
        for failure in failures:
            print(f"- {failure}", file=sys.stderr)
        return 1
    if args.platform is None:
        print("All four loader resource-pack metadata source files are valid.")
    else:
        print(f"{args.platform}: source and packaged resource-pack metadata are valid.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
