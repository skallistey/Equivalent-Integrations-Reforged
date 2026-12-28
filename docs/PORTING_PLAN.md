# Porting plan — Minecraft 1.18.2 Forge

## Goal

Deliver a faithful, full-featured port of upstream Equivalent Integrations from its Minecraft 1.12.2 codebase to Minecraft 1.18.2 on Forge, using Java 17. Preserve the original mechanics and supported compatibility where feasible; document any unavoidable API-driven differences explicitly.

## Phase 0 — Source audit (substantially complete; final dependency/resource checks remain)

- [x] Identify upstream repository and target source line (1.12.2).
- [x] Read upstream README, Technical-Details, Gradle properties/build configuration.
- [x] Locate core EMC manager, ProjectE wrapper, EMC inventory/handler, chamber and generator code, item classes, GUI and network entry points.
- [x] Enumerate registered blocks/items, machine/UI/network/command/config surfaces, recipes, model families, textures and localization keys; remaining unused-resource reconciliation is tracked in the feature matrix.
- [ ] Trace every dependency on Mike's Mods Library and classify reusable helpers versus code to replace.
- [x] Verify and include the complete upstream MMPL license text in `LICENSE.md`.
- [x] Inspect ProjectE `mc1.18.x` API signatures and registry names; identify PE1.0.2 as the latest 1.18.2 Forge release.

**Exit criteria:** a feature matrix and dependency/API migration map with no unexplained upstream packages or assets.

## Phase 1 — Repository and build foundation (scaffold committed; CI build passed)

Selected baseline: Minecraft 1.18.2, Forge 40.3.0, Java 17, ProjectE 1.18.2-PE1.0.2 (CurseForge file 4860857). ProjectE's own 1.18.x source declares Forge 40.1.16 as its minimum; Forge 40.3.0 is a later 1.18.2 recommended build. Match ForgeGradle/Gradle wrapper versions to the official Forge 40.3.0 MDK template.

- [x] Establish ForgeGradle build configuration for Minecraft 1.18.2 / Java 17.
- [ ] Generate and commit the Gradle wrapper from the official Forge 40.3.0 MDK template.
- [x] Select and document the Forge and ProjectE baseline; final MDK template pins are part of scaffold creation.
- [x] Create initial mod entry point, deferred registries, resources and metadata.
- [ ] Add config and complete run configurations as gameplay systems are introduced.
- [x] Add GitHub Actions build workflow.
- [x] Obtain first successful CI compile and fix any ForgeGradle/MDK integration issues (initial scaffold build passed; EMC integration build is running separately).
- [ ] Confirm clean client and dedicated-server development launches.

## Phase 2 — Core EMC compatibility layer (initial implementation committed; validation pending)

- [x] Implement ProjectE API adapter for EMC item values (`emc/ProjectEEmcAdapter.java`); knowledge lookup/mutation is still pending. Balance access/mutation/sync is implemented in `emc/EmcService.java`.
- [x] Reimplement the managed EMC balance abstraction for online and offline owners using ProjectE's mutable online provider and persistent offline SavedData shadow.
- [ ] Preserve EMC change notifications and cache invalidation behavior.
- [x] Confine EMC balance operations to the logical server thread and make each deposit/withdraw operation synchronous; machine-level transaction tests remain pending.
- [ ] Define behavior for ProjectE remaps, NBT-sensitive items, damaged items, and unavailable/invalid owners.

**Exit criteria:** automated tests or reproducible server tests prove no EMC duplication/loss across concurrent operations, logout/login, and restart.

## Phase 3 — Inventory and automation mechanics (virtual EMC handler and generator FE path implemented; runtime parity testing remains)

- [x] Port virtual EMC inventory semantics through a Forge 1.18.2 sided item handler.
- [x] Preserve the virtual listing of affordable known items, compatibility slots and cached knowledge/balance refresh.
- [x] Implement EMC-priced insertion/extraction, online learning, slot compatibility behavior, NBT/damage filters and catalyst costs; run full automation parity tests.
- [x] Register Chamber/Disassembler blocks with shared persistent internal inventory, talisman ownership and server menus; complete original GUI parity and transaction edge-case tests.
- [x] Implement Generator ownership/upgrades, EMC batch fuel accounting, FE buffer/capability, adjacent output, generation toggle, configured multiplier and unused-EMC refunds; run runtime parity tests.
- [ ] Verify every additional upstream machine/block discovered in the full inventory; do not infer features from names alone.

## Phase 4 — Items and player interactions (base item data and recipes implemented; advanced interactions remain)

- [x] Add Soulbound Talisman UUID/name binding and machine-slot ownership checks; finish original edge cases/tooltips.
- [x] Register Alchemical Algorithms item; connect its learning effect to the virtual EMC inventory.
- [x] Register Efficiency Catalyst with four-stack limit and generator efficiency tiers; connect Chamber efficiency thresholds.
- [x] Add Conjuration Assembler owner/filter/color data, ghost-slot GUI, 16-color selector/model overrides, transactional block-use conversion and matching pickup capture; finish original animated rendering parity and gameplay tests.
- [ ] Preserve NBT and item damage restrictions and stack behavior.

## Phase 5 — UI, networking, persistence, commands (machine screens and validated control packets started)

- [ ] Complete all original menus/screens and their server-authoritative container logic.
- [x] Add validated server packets for generator toggle and Chamber NBT/damage restrictions; port remaining actions.
- [x] Add machine block-entity save/load and client update synchronization.
- [x] Add the core common config values and original defaults/ranges; verify remaining config effects.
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
