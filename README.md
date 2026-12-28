# Equivalent Integrations Reforged

A community-maintained port of [Equivalent Integrations](https://github.com/pkmnfrk/equivalentintegrations) to **Minecraft 1.18.2 / Minecraft Forge**.

The goal is a faithful, full-featured port: preserve the original gameplay, EMC accounting, automation behavior, filters, ownership, GUIs, configuration, and supported integrations wherever the 1.18.2 APIs allow it.

## Target platform

- Minecraft: 1.18.2
- Mod loader: Minecraft Forge
- Java: 17
- Required gameplay dependency: ProjectE for Minecraft 1.18.2
- Optional integrations: to be confirmed during the source audit

## Project status

**Stage:** Core port is under active implementation; this is not yet a playable release. The repository contains registered Chamber, Disassembler and Generator blocks, persistent machine inventories and owner binding, server menus/screens, generator EMC-to-Forge-Energy production and output capability, chamber NBT/damage controls, the three core upgrade items, the Conjuration Assembler's owner/filter data model, original crafting recipes, initial block/item models and block loot tables. The online/offline EMC service and ProjectE valuation adapter are also in place.

The latest ForgeGradle compile passed in [GitHub Actions run 52205295195](https://github.com/skallistey/Equivalent-Integrations-Reforged/actions/runs/52205295195). Build baseline: Minecraft 1.18.2, Forge 40.3.0, Java 17, ProjectE 1.18.2-PE1.0.2. See [build baseline](docs/BUILD_BASELINE.md) and [feature parity checklist](docs/FEATURE_PARITY.md).

The original artwork is now integrated byte-for-byte from the audited upstream revision for all four player-facing machines: Chamber, Disassembler, Generator, and Conjuration Assembler. This includes their original GUI backgrounds, generator front states, the complete 16-colour animated Assembler frames, its active frame, the original item art, and modern 1.18.2 block/item models. The Generator and Assembler screens now use the original 182×154 composition and slot/control coordinates; the Generator power controls and Assembler colour palette are restored. See [Original GUI specification](docs/ORIGINAL_GUI_SPEC.md). Remaining visual validation is an actual client run at multiple GUI scales; the assets and screen layouts are no longer placeholders.

Major remaining work: runtime visual/gameplay verification, remaining commands and optional integrations, dedicated-server tests, and balance/transaction edge-case tests. See:

- [Porting plan](docs/PORTING_PLAN.md)
- [Original source audit](docs/ORIGINAL_AUDIT.md)

## Upstream

Original project: https://github.com/pkmnfrk/equivalentintegrations

The upstream project is licensed under the Minecraft Mod Public License (MMPL), version 2018-07-16 (derived from MMPL 1.0.1). This port retains the upstream license text in [LICENSE.md](LICENSE.md). All distributions of this mod and copied/modified source sections must remain under MMPL; binary distributions must provide the complete corresponding source at no cost.

## Development principles

1. Preserve original features and behavior; do not silently omit functionality.
2. Keep ProjectE-specific behavior behind a small compatibility layer.
3. Use Forge capabilities and stable server-side APIs for automation.
4. Treat EMC operations as transactions; prevent duplication and lost EMC.
5. Test both integrated and dedicated servers.
6. Keep optional integrations optional and isolate them from the core mod.
