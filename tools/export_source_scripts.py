#!/usr/bin/env python3
"""Export original Bedrock JavaScript sources from bundled MCADDON archives for audit.

This is a CI-only source-inspection aid. It does not rewrite or translate scripts.
"""
from __future__ import annotations

import argparse
import hashlib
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


def normalize_member(name: str) -> str:
    return name.replace("\\", "/").lstrip("/")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", default="build/bedrock-source-script-audit")
    args = parser.parse_args()
    output = (ROOT / args.output).resolve()
    output.mkdir(parents=True, exist_ok=True)

    missing = [name for name in ARCHIVES if not (ROOT / name).is_file()]
    if missing:
        raise SystemExit("Missing source archives: " + ", ".join(missing))

    manifest = []
    total_bytes = 0
    for archive_name in ARCHIVES:
        archive_path = ROOT / archive_name
        with zipfile.ZipFile(archive_path) as archive:
            for member in archive.namelist():
                normalized = normalize_member(member)
                parts = PurePosixPath(normalized).parts
                if "scripts" not in parts or not normalized.endswith(".js"):
                    continue
                scripts_index = parts.index("scripts")
                relative = PurePosixPath(*parts[scripts_index:]).as_posix()
                payload = archive.read(member)
                destination = output / archive_name / relative
                destination.parent.mkdir(parents=True, exist_ok=True)
                destination.write_bytes(payload)
                manifest.append({
                    "archive": archive_name,
                    "source_path": normalized,
                    "export_path": destination.relative_to(output).as_posix(),
                    "bytes": len(payload),
                    "sha256": hashlib.sha256(payload).hexdigest(),
                })
                total_bytes += len(payload)

    manifest.sort(key=lambda row: (row["archive"], row["source_path"]))
    (output / "manifest.json").write_text(
        json.dumps({
            "schema_version": 1,
            "purpose": "Read-only source audit for porting all trinket/talisman active and passive abilities.",
            "script_count": len(manifest),
            "total_source_bytes": total_bytes,
            "scripts": manifest,
        }, indent=2) + chr(10),
        encoding="utf-8",
    )
    print(f"Exported {len(manifest)} Bedrock JavaScript files ({total_bytes} bytes) to {output}")
    for row in manifest:
        if any(token in row["source_path"].lower()
               for token in ("trinket", "ability", "passive", "active", "combat", "spell", "talisman")):
            print(f"{row['archive']}::{row['source_path']}  sha256={row['sha256']}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
