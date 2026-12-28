# Build baseline

This repository contains the Forge project scaffold and the first EMC service layer.

## Pinned target

| Component | Version |
|---|---|
| Minecraft | 1.18.2 |
| Forge | 40.3.0 |
| Java toolchain | 17 |
| ProjectE | 1.18.2-PE1.0.2 |
| ProjectE runtime/compile CurseForge file | 4860857 |
| ForgeGradle | `[5.1,6.0)` |
| Gradle used by CI | 7.5.1 |

The ProjectE main jar is used as the single dependency because it contains the public API packages. Declaring its API additional file as a second CurseMaven coordinate creates a version conflict: CurseMaven maps both files to the same Gradle module, and Gradle cannot select both strict versions simultaneously.

ProjectE's official `mc1.18.x` source branch declares Forge 40.1.16 as its minimum Forge version. Forge 40.3.0 satisfies that minimum.

## Build

CI currently installs Gradle 7.5.1 and runs:

```shell
gradle build --no-daemon
```

A Gradle wrapper has not yet been added. It must be generated from the official Forge 40.3.0 MDK template rather than handcrafting the wrapper JAR.

## Current implementation

- Forge mod entry point and deferred registries.
- ProjectE runtime dependency and item valuation adapter.
- Online EMC balance access and persistent offline EMC shadow.
- Login/logout reconciliation hooks.
- CI build workflow.

Gameplay blocks, machines, screens, recipes, networking, and client assets remain to be implemented. The repository is not yet a playable release.
