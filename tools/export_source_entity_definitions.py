#!/usr/bin/env python3
"""Export Bedrock entity/resource JSON from nested MCADDON/MCPACK archives for source audit.

Read-only inspection aid. It does not modify or translate any Bedrock content.
"""
from __future__ import annotations

import argparse
import hashlib
import io
import json
import zipfile
from pathlib import Path, PurePosixPath

ROOT = Path(__file__).resolve().parents[1]
ARCHIVES = [
    "ArchaismTrinketsV1.4.2-AddOn.mcaddon",
    "Expansions(V1.4 Update).mcaddon",
    "HotFix-Hydra-expansionV1.2-AddOn.mcaddon",
    "The-TragedyV1.3.1-AddOn.mcaddon",
]
RELEVANT_DIRECTORIES = {
    "entities",
    "entity",
    "client_entity",
    "client_entities",
    "animations",
    "animation",
    "animation_controllers",
    "render_controllers",
    "attachables",
    "spawn_rules",
    "loot_tables",
    "items",
}
NESTED_ARCHIVE_SUFFIXES = {".mcpack", ".mcaddon", ".zip"}
MAX_NESTING_DEPTH = 5


def normalize_member(name: str) -> str:
    return name.replace("\\", "/").lstrip("/")


def is_relevant_json(parts: tuple[str, ...]) -> bool:
    if not parts or not parts[-1].lower().endswith(".json"):
        return False
    directories = {part.lower() for part in parts[:-1]}
    if directories.intersection(RELEVANT_DIRECTORIES):
        return True
    if "models" in directories and ("entity" in directories or "player" in parts[-1].lower()):
        return True
    return False


def export_zip(
    archive: zipfile.ZipFile,
    archive_name: str,
    container_chain: tuple[str, ...],
    output: Path,
    manifest: list[dict[str, object]],
    counters: dict[str, int],
    depth: int = 0,
) -> None:
    if depth > MAX_NESTING_DEPTH:
        return

    for member in archive.infolist():
        if member.is_dir():
            continue
        normalized = normalize_member(member.filename)
        path = PurePosixPath(normalized)
        if not path.parts or any(part in {".", ".."} for part in path.parts):
            continue

        suffix = path.suffix.lower()
        if suffix in NESTED_ARCHIVE_SUFFIXES:
            payload = archive.read(member)
            try:
                with zipfile.ZipFile(io.BytesIO(payload)) as nested:
                    counters["nested_packs"] += 1
                    export_zip(
                        nested,
                        archive_name,
                        container_chain + (normalized,),
                        output,
                        manifest,
                        counters,
                        depth + 1,
                    )
            except zipfile.BadZipFile:
                continue
            continue

        if not is_relevant_json(path.parts):
            continue

        payload = archive.read(member)
        destination = output / archive_name
        for container in container_chain:
            destination /= PurePosixPath(container)
        for part in path.parts:
            destination /= part
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_bytes(payload)

        manifest.append({
            "archive": archive_name,
            "container_chain": list(container_chain),
            "source_path": normalized,
            "export_path": destination.relative_to(output).as_posix(),
            "bytes": len(payload),
            "sha256": hashlib.sha256(payload).hexdigest(),
        })
        counters["files"] += 1
        counters["bytes"] += len(payload)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", default="build/bedrock-entity-definition-audit")
    args = parser.parse_args()
    output = (ROOT / args.output).resolve()
    output.mkdir(parents=True, exist_ok=True)

    missing = [name for name in ARCHIVES if not (ROOT / name).is_file()]
    if missing:
        raise SystemExit("Missing source archives: " + ", ".join(missing))

    manifest: list[dict[str, object]] = []
    counters = {"files": 0, "bytes": 0, "nested_packs": 0}
    for archive_name in ARCHIVES:
        with zipfile.ZipFile(ROOT / archive_name) as source:
            export_zip(source, archive_name, (), output, manifest, counters)

    manifest.sort(key=lambda row: (
        str(row["archive"]),
        "/".join(row["container_chain"]),
        str(row["source_path"]),
    ))
    (output / "manifest.json").write_text(
        json.dumps({
            "schema_version": 1,
            "purpose": "Read-only audit export of Bedrock entity behavior, player events, animations, render controllers, spawn rules, item definitions and related JSON.",
            "archive_count": len(ARCHIVES),
            "nested_pack_count": counters["nested_packs"],
            "json_file_count": counters["files"],
            "total_source_bytes": counters["bytes"],
            "files": manifest,
        }, indent=2) + chr(10),
        encoding="utf-8",
    )
    print(
        f"Exported {counters['files']} relevant JSON files "
        f"({counters['bytes']} bytes) from {len(ARCHIVES)} MCADDON archives "
        f"and {counters['nested_packs']} nested packs to {output}"
    )
    for row in manifest:
        source_path = str(row["source_path"]).lower()
        if any(token in source_path for token in (
            "skeleton", "parched", "vex", "fire_ball", "player", "evoker", "fang", "mask",
        )):
            print(f"{row['archive']}::{row['source_path']}  sha256={row['sha256']}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
