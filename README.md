# Apotheotic Archaism Trinkets

A Java Edition port of the Archaism Trinkets Bedrock add-on.

## Initial target matrix

| Minecraft | Loader | Accessory API | Java |
|---|---|---|---|
| 1.20.1 | Forge | Curios | 17 |
| 1.20.1 | Fabric | Trinkets | 17 |
| 1.21.1 | NeoForge | Curios | 21 |
| 1.21.1 | Fabric | Trinkets | 21 |

The implementation is split into one loader-independent gameplay core and four isolated platform builds. Curios and Trinkets are native, loader-appropriate integrations; they are not expected to be installed together.

## Current source coverage

The four supplied Bedrock packs contain **857 unique accessory IDs** in 1,766 registry entries across **21 logical slots**. The archive scan found local Bedrock item definitions and texture assets for **621 items**. The remaining **236 IDs** are retained as optional references because their item definitions are not present in the supplied packs; they are not fabricated into local Java items.

The current branch establishes generated item registration, source icon/model conversion, Curios and Trinkets slot data, and the shared static-stat model. Active abilities, conditional effects, item recipes, loot, and supporting content are still being ported.

## Build

Each target has a separate Gradle build under `platforms/`. Run a build from its directory with JDK 21 installed (the 1.20.1 jars target Java 17 bytecode). Python 3.10+ is required to generate Java resources from the four source archives.

For the dependency-free common core:

```sh
python3 tools/generate_full_catalog.py
javac --release 17 -d build/classes $(find common/src/main/java common/src/test/java -name '*.java')
java -cp build/classes dev.apotheotic.archaism.common.CoreSmokeTest
```

See [source analysis](docs/SOURCE_ANALYSIS.md) and [development plan](docs/DEVELOPMENT_PLAN.md) for scope and known gaps.
