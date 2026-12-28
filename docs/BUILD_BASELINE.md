# Build baseline

This repository now contains the initial Forge project scaffold.

## Pinned target

| Component | Version |
|---|---|
| Minecraft | 1.18.2 |
| Forge | 40.3.0 |
| Java toolchain | 17 |
| ProjectE | 1.18.2-PE1.0.2 |
| ProjectE runtime CurseForge file | 4860857 |
| ProjectE API additional-file classifier | `4860857-api-4860860` (paired with main file 4860857) |
| ForgeGradle | `[5.1,6.0)` |
| Gradle used by CI | 7.5.1 |

ProjectE's official `mc1.18.x` source branch declares Forge 40.1.16 as its minimum Forge version. Forge 40.3.0 is a later recommended 1.18.2 build and satisfies that minimum.

## Build

CI currently installs Gradle 7.5.1 and runs:

```shell
gradle build --no-daemon
```

A Gradle wrapper has not yet been added. The wrapper should be generated from the official Forge 40.3.0 MDK template in the next build-validation pass; do not handcraft the wrapper JAR.

## Scaffold scope

- Forge mod entry point.
- Deferred block/item registries.
- ForgeGradle build configuration.
- Required ProjectE runtime dependency and separate compile-time API artifact.
- Forge metadata and 1.18.2 resource pack metadata.
- GitHub Actions compile workflow.

The EMC service layer is now implemented: ProjectE item valuation adapter, online balance access, persistent offline balance shadow, and login/logout reconciliation. Gameplay blocks, machines, screens, and recipes are not implemented yet.
