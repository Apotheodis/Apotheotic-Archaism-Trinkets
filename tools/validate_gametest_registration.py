#!/usr/bin/env python3
"""Guard loader-specific GameTest registration and runtime activation."""
from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

FABRIC_TARGETS = {
    "fabric-1.20.1": (
        ROOT / "platforms/fabric-1.20.1/src/main/resources/fabric.mod.json",
        ROOT / "platforms/fabric-1.20.1/src/main/java/dev/apotheotic/archaism/fabric/ArchaismFabricGameTests.java",
    ),
    "fabric-1.21.1": (
        ROOT / "platforms/fabric-1.21.1/src/main/resources/fabric.mod.json",
        ROOT / "platforms/fabric-1.21.1/src/main/java/dev/apotheotic/archaism/fabric/ArchaismFabricGameTests.java",
    ),
}


def read(path: Path) -> str:
    if not path.is_file():
        raise AssertionError(f"Missing GameTest input: {path.relative_to(ROOT)}")
    return path.read_text(encoding="utf-8")


def main() -> int:
    failures: list[str] = []
    for target, (metadata_path, test_path) in FABRIC_TARGETS.items():
        try:
            metadata = json.loads(read(metadata_path))
            source = read(test_path)
        except (AssertionError, OSError, UnicodeError, json.JSONDecodeError) as error:
            failures.append(f"{target}: {error}")
            continue
        entrypoints = metadata.get("entrypoints", {}).get("fabric-gametest", [])
        if "dev.apotheotic.archaism.fabric.ArchaismFabricGameTests" not in entrypoints:
            failures.append(f"{target}: missing fabric-gametest entrypoint")
        for required in ("implements FabricGameTest", "import net.minecraft.test.GameTest;",
                         "import net.minecraft.test.TestContext;", "@GameTest(",
                         "TestContext context", "context.complete();", "sourceGameplayRules"):
            if required not in source:
                failures.append(f"{target}: missing {required!r}")

    forge_path = ROOT / "platforms/forge-1.20.1/src/main/java/dev/apotheotic/archaism/forge/ArchaismForgeGameTests.java"
    try:
        forge = read(forge_path)
        for required in (
            '@GameTestHolder("archaism_trinkets")',
            "import net.minecraftforge.gametest.PrefixGameTestTemplate;",
            "@PrefixGameTestTemplate(false)",
            '@GameTest(template = "empty3x3x3", templateNamespace = "forge")',
            "GameTestHelper helper",
            "helper.succeed();",
        ):
            if required not in forge:
                failures.append(f"forge-1.20.1: missing {required!r}")
    except (AssertionError, OSError, UnicodeError) as error:
        failures.append(f"forge-1.20.1: {error}")

    neo_path = ROOT / "platforms/neoforge-1.21.1/src/main/java/dev/apotheotic/archaism/neoforge/ArchaismNeoForgeGameTests.java"
    neo_main_path = ROOT / "platforms/neoforge-1.21.1/src/main/java/dev/apotheotic/archaism/neoforge/ArchaismTrinketsNeoForge.java"
    neo_template_path = ROOT / "platforms/neoforge-1.21.1/src/main/resources/data/archaism_trinkets/structure/empty.nbt"
    try:
        neo = read(neo_path)
        neo_main = read(neo_main_path)
        template_bytes = neo_template_path.read_bytes()
        import gzip
        decoded_template = gzip.decompress(template_bytes)
        if not all(marker in decoded_template for marker in (b"DataVersion", b"minecraft:air", b"palette", b"blocks", b"entities")):
            failures.append("neoforge-1.21.1: empty GameTest structure NBT is missing required template tags")
        if b"\x00\x00\x0f\x73" not in decoded_template:
            failures.append("neoforge-1.21.1: empty GameTest structure is not marked with Minecraft 1.21.1 DataVersion 3955")
        for required in (
            "package dev.apotheotic.archaism.neoforge;",
            '@GameTestHolder("archaism_trinkets")',
            "import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;",
            "@PrefixGameTestTemplate(false)",
            '@GameTest(template = "empty", templateNamespace = "archaism_trinkets")',
            "helper.succeed();",
        ):
            if required not in neo:
                failures.append(f"neoforge-1.21.1 GameTest: missing {required!r}")
        if "RegisterGameTestsEvent" in neo or "registerTests(" in neo:
            failures.append("neoforge-1.21.1: stale event-based GameTest registration remains")
        if "modEventBus.addListener(ArchaismNeoForgeGameTests::registerTests);" in neo_main:
            failures.append("neoforge-1.21.1: stale event registration listener remains")
    except (AssertionError, OSError, UnicodeError) as error:
        failures.append(f"neoforge-1.21.1: {error}")

    workflow = ROOT / ".github/workflows/ci.yml"
    try:
        ci = read(workflow)
        for required in (
            "-DMcRuntimeGameTest=true",
            "-DMcRuntimeGameTestMinExpectedGameTests=1",
            "-Dfabric-api.gametest",
            "-Dforge.enableGameTest=true",
            "-Dneoforge.enableGameTest=true",
            "Stage Fabric GameTest API",
            "gametest-api-version: '1.2.16+1802ada577'",
            "gametest-api-version: '2.0.5+6fc22b9919'",
            "fabric-gametest-api-v1/${api_version}",
        ):
            if required not in ci:
                failures.append(f"runtime command missing {required!r}")
    except (AssertionError, OSError, UnicodeError) as error:
        failures.append(f"runtime workflow: {error}")

    if failures:
        print("In-game GameTest registration validation failed:", file=sys.stderr)
        for failure in failures:
            print(f"- {failure}", file=sys.stderr)
        return 1
    print("In-game GameTest registration passed: Fabric 1.20.1/1.21.1, Forge 1.20.1, NeoForge 1.21.1.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
