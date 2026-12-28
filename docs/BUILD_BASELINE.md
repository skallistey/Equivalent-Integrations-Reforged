# Build baseline

This repository contains the Forge 1.18.2 port scaffold and the first playable machine foundations.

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

## Implemented foundations

- Forge mod entry point, deferred registries and a dedicated creative tab.
- Registered Chamber, Disassembler and Generator blocks with block entities, persistent inventories, talisman-based ownership, item models and loot tables.
- Chamber and Generator menus/screens, server-side access/distance validation, and shift-click inventory transfer.
- Chamber NBT/damage restrictions with validated server packets.
- Generator FE capability, EMC fuel withdrawal, catalyst efficiency tiers, adjacent FE output, persisted generation batches and unused-EMC refunds.
- Soulbound Talisman binding, Alchemical Algorithms and Efficiency Catalyst items.
- Conjuration Assembler owner/filter/color data helpers.
- Original shaped crafting recipes and all 16 ProjectE alchemical bag colors accepted through a Forge item tag.
- ProjectE item valuation adapter, online EMC balance access, persistent offline EMC shadow, and login/logout reconciliation.
- GitHub Actions build workflow.

## Not yet a playable feature-complete release

- Virtual EMC inventory, knowledge learning, item insertion/extraction and slotless automation.
- Chamber/Disassembler EMC transaction behavior and complete original GUI parity.
- Full Conjuration Assembler filter GUI, transactional block-use conversion and pickup capture.
- Original custom textures, models/animation states, tooltips and complete localization.
- Configuration, commands, optional integrations, and client/dedicated-server gameplay tests.

CI compilation is necessary but does not prove runtime behavior or feature parity. The release remains blocked until the missing systems and gameplay tests are complete.
