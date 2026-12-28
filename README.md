# Equivalent Integrations Reforged

A faithful gameplay port of [Equivalent Integrations](https://github.com/pkmnfrk/equivalentintegrations) from Minecraft 1.12.2 to **Minecraft 1.18.2 / Forge 40.3.0 / Java 17**.

The objective is behavioral parity with the original, not a reimplementation that merely resembles its blocks. The upstream behavior contract is documented in [UPSTREAM_BEHAVIOR_SPEC.md](docs/UPSTREAM_BEHAVIOR_SPEC.md).

## Target platform and dependencies

- Minecraft 1.18.2
- Minecraft Forge 40.3.0
- Java 17
- **ProjectE 1.18.2-PE1.0.2** — required runtime dependency; provides EMC valuation, player knowledge and balances.
- **Mike's Mods Library** was required by the original 1.12.2 build. This port is migrating its used base-class behavior into native 1.18.2/Forge code; the obsolete 1.12.2 library is not a valid runtime dependency for this port. A source-wide audit must confirm that no library behavior was lost.
- **Applied Energistics 2 and Refined Storage are storage-network test targets, not core dependencies.** The Chamber exposes Forge's sided `IItemHandler` capability, which is the generic interface used by AE2 ME Storage Bus and RS External Storage. The original source does not contain an active dedicated Refined Storage adapter; its RS Gradle dependency was commented out.

## Project status

**1.0-beta — public beta for Minecraft 1.18.2 Forge.** Core functionality is implemented; compatibility and gameplay testing are ongoing. The target currently contains the registered Chamber, Disassembler and Generator, EMC/ProjectE services, virtual inventory, menus/screens, generator FE output, Assembler item/menu/renderer, recipes and original visual assets. These implementations still require source-level parity review and in-game acceptance tests.

See:
- [CurseForge publishing guide](docs/CURSEFORGE_PUBLISHING.md)
- [Changelog](CHANGELOG.md)
- [Complete upstream behavior specification](docs/UPSTREAM_BEHAVIOR_SPEC.md)
- [Feature parity checklist](docs/FEATURE_PARITY.md)
- [Original source audit](docs/ORIGINAL_AUDIT.md)
- [Porting plan](docs/PORTING_PLAN.md)
- [Build baseline](docs/BUILD_BASELINE.md)
- [Original GUI specification](docs/ORIGINAL_GUI_SPEC.md)

## Upstream and license

Original project: https://github.com/pkmnfrk/equivalentintegrations

The upstream project is licensed under the Minecraft Mod Public License (MMPL), version 2018-07-16. This port retains the upstream license text in [LICENSE.md](LICENSE.md). Distributions of this mod and copied/modified source sections must remain under MMPL; binary distributions must provide the complete corresponding source at no cost.

## Development principles

1. Preserve original features and behavior; do not silently omit functionality.
2. Keep ProjectE-specific behavior behind a small compatibility layer.
3. Use Forge capabilities and stable server-side APIs for automation.
4. Treat EMC operations as transactions; prevent duplication and lost EMC.
5. Test both integrated and dedicated servers.
6. Keep optional integrations optional and isolate them from the core mod.
