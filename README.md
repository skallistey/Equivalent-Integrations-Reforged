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

**Stage:** source audit and port planning.

No gameplay implementation has been declared complete yet. See:

- [Porting plan](docs/PORTING_PLAN.md)
- [Original source audit](docs/ORIGINAL_AUDIT.md)

## Upstream

Original project: https://github.com/pkmnfrk/equivalentintegrations

The upstream project is licensed under a modified MMPLv1.0.1. This port must preserve the applicable license notices and comply with the upstream license. See [LICENSE.md](https://github.com/pkmnfrk/equivalentintegrations/blob/1.12.2/LICENSE.md) before distributing builds or source.

## Development principles

1. Preserve original features and behavior; do not silently omit functionality.
2. Keep ProjectE-specific behavior behind a small compatibility layer.
3. Use Forge capabilities and stable server-side APIs for automation.
4. Treat EMC operations as transactions; prevent duplication and lost EMC.
5. Test both integrated and dedicated servers.
6. Keep optional integrations optional and isolate them from the core mod.
