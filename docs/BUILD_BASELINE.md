# Build baseline

This repository contains the Forge 1.18.2 port scaffold and the first substantial gameplay implementation.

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

CI installs Gradle 7.5.1 and runs:

```shell
gradle build --no-daemon
```

The ForgeGradle compile passed in GitHub Actions run 52205067612. A Gradle wrapper has not yet been added; it must be generated from the official Forge 40.3.0 MDK template rather than handcrafting the wrapper JAR.

## Implemented foundations

- Forge mod entry point, deferred registries and dedicated creative tab.
- Chamber, Disassembler and Generator blocks with persistent block entities, inventories, talisman ownership, block drops, initial models and loot tables.
- Chamber and Generator menus/screens, owner/distance validation, and shift-click inventory transfer.
- Chamber NBT/damage restrictions with validated server packets.
- ProjectE-backed virtual EMC inventory: 64 compatibility slots, known-item listing, EMC-priced extraction/insertion, optional learning, catalyst efficiency thresholds, NBT/damage filters, knowledge/remap invalidation and external balance refresh.
- Generator FE capability, EMC batch fuel accounting, catalyst efficiency, adjacent FE output, generation control, persisted buffers and unused-EMC refunds.
- Soulbound Talisman binding, Alchemical Algorithms, Efficiency Catalyst and Conjuration Assembler items.
- Conjuration Assembler owner binding, ghost filter menu, 16-color selector/model overrides, transactional block-use item delegation and matching dropped-item EMC capture.
- Original shaped crafting recipes and a Forge tag accepting all 16 ProjectE alchemical bag colors.
- Configurable generator EMC multiplier and virtual exposed-stack limit, plus original compatibility/debug visibility toggles.
- ProjectE item valuation adapter, online EMC balance service, persistent offline EMC shadow, and login/logout reconciliation.
- Russian, Ukrainian and English localization for introduced content.
- GitHub Actions build workflow with superseded same-ref runs canceled.

## Remaining release blockers

- Verify the exact original Chamber/Disassembler screen behavior and every automation edge case in a running 1.18.2 client and dedicated server.
- Replace temporary vanilla placeholder textures/models with original or newly authored assets and restore the Assembler's active/inactive rendering behavior.
- Port remaining commands, optional integrations and any upstream configuration behavior not yet represented.
- Test EMC learning, extraction, offline owners, generator shutdown/refunds, assembler pickup and block-use transactions under real gameplay.
- Perform clean client/server launch tests and publish a feature-parity report and release artifact.

CI compilation does not prove runtime behavior or full feature parity. Do not treat this repository as a finished release until the remaining gameplay tests and assets are complete.
