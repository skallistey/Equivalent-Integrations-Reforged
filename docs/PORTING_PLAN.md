# Porting plan — Minecraft 1.18.2 Forge

## Goal

Deliver a faithful, full-featured port of upstream Equivalent Integrations from its Minecraft 1.12.2 codebase to Minecraft 1.18.2 on Forge, using Java 17. Preserve the original mechanics and supported compatibility where feasible; document any unavoidable API-driven differences explicitly.

## Phase 0 — Source audit (in progress)

- [x] Identify upstream repository and target source line (1.12.2).
- [x] Read upstream README, Technical-Details, Gradle properties/build configuration.
- [x] Locate core EMC manager, ProjectE wrapper, EMC inventory/handler, chamber and generator code, item classes, GUI and network entry points.
- [ ] Enumerate every source file, resource, recipe, model, texture, localization key, command, config option, and integration.
- [ ] Trace every dependency on Mike's Mods Library and classify reusable helpers versus code to replace.
- [ ] Verify exact upstream license text and preserve notices.
- [ ] Inspect the exact ProjectE 1.18.2 API/version and Forge 1.18.2 APIs before fixing dependency coordinates.

**Exit criteria:** a feature matrix and dependency/API migration map with no unexplained upstream packages or assets.

## Phase 1 — Repository and build foundation

- [ ] Establish Gradle wrapper and ForgeGradle setup for Minecraft 1.18.2 / Java 17.
- [ ] Pin and document the chosen Forge and ProjectE versions.
- [ ] Create mod entry point, registries, resources, metadata, config, and run configurations.
- [ ] Add CI build workflow for compile and test validation.
- [ ] Confirm clean client and dedicated-server development launches.

## Phase 2 — Core EMC compatibility layer

- [ ] Implement ProjectE API adapter for EMC values, knowledge lookup/mutation, and synchronization.
- [ ] Reimplement the upstream managed EMC abstraction for online and offline owners using supported APIs and persistent server data.
- [ ] Preserve EMC change notifications and cache invalidation behavior.
- [ ] Make EMC extraction/insertion atomic and safe against concurrent machine operations.
- [ ] Define behavior for ProjectE remaps, NBT-sensitive items, damaged items, and unavailable/invalid owners.

**Exit criteria:** automated tests or reproducible server tests prove no EMC duplication/loss across concurrent operations, logout/login, and restart.

## Phase 3 — Inventory and automation mechanics

- [ ] Port virtual EMC inventory semantics and Forge 1.18.2 item-handler capabilities.
- [ ] Preserve the virtual listing of craftable known items and its performance-oriented cache.
- [ ] Preserve insertion-as-EMC behavior, extraction cost checks, slot compatibility behavior, filters, and limits.
- [ ] Port the Transmutation Chamber and its real internal inventory separately from its virtual external inventory.
- [ ] Port the Transmutation Generator, EMC consumption, FE buffer, output discovery, and configurable generation behavior.
- [ ] Verify every additional upstream machine/block discovered in the full inventory; do not infer features from names alone.

## Phase 4 — Items and player interactions

- [ ] Port Soulbound Talisman ownership data and binding interaction.
- [ ] Port Alchemical Algorithms and its exact original effects.
- [ ] Port Efficiency Catalyst and all supported efficiency levels/effects.
- [ ] Port Conjuration Assembler, its filter/owner data, GUI, rendering/model behavior, pickup and block-use interactions.
- [ ] Preserve NBT and item damage restrictions and stack behavior.

## Phase 5 — UI, networking, persistence, commands

- [ ] Port all menus/screens and their server-authoritative container logic.
- [ ] Port packet actions with validation, distance/ownership checks, and safe server-side execution.
- [ ] Port block entity save/load and client update synchronization.
- [ ] Port configuration options and defaults.
- [ ] Port commands and diagnostic/cache tools.
- [ ] Preserve data across world reloads and mod updates where possible.

## Phase 6 — Optional integrations

- [ ] Audit each upstream integration individually.
- [ ] Keep optional integrations behind mod-presence checks and isolated adapters.
- [ ] Prioritize ProjectE compatibility first, then verify each optional integration's 1.18.2 availability and API.
- [ ] Never make an optional integration a hard dependency without an explicit design reason.

## Phase 7 — Validation and release

- [ ] Build from a clean checkout using the documented JDK.
- [ ] Launch client and dedicated server.
- [ ] Test two players with independent EMC balances.
- [ ] Test online/offline owner transitions and restart persistence.
- [ ] Test simultaneous extraction/insertion and automation loops.
- [ ] Test NBT/damage filters, catalyst behavior, generator FE output, and all GUIs.
- [ ] Test optional integrations individually.
- [ ] Publish a feature parity checklist, known limitations, license notices, and release artifact.

## Rules for the port

- Full port means feature parity, not merely similarly named blocks.
- Do not invent behavior when upstream implementation is unclear; inspect call sites and tests/resources.
- Do not copy obsolete 1.12.2 APIs mechanically. Reimplement against supported 1.18.2 APIs.
- Keep core functionality independent of optional mods.
- Any deviation from upstream behavior must be documented and justified.
