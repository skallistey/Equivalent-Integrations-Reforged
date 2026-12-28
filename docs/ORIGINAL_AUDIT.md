# Upstream source audit

- Upstream: https://github.com/pkmnfrk/equivalentintegrations
- Audited ref: `1.12.2`
- Target: Minecraft 1.18.2 / Forge / Java 17
- Audit status: initial pass; exhaustive file/resource inventory remains open.

## Upstream project identity and dependencies

The upstream README describes Equivalent Integrations as a ProjectE addon that lets automated machines access EMC and transmutation without each automation mod needing to implement ProjectE-specific logic.

The upstream README lists these required dependencies for the old release:
- ProjectE
- Mike's Mods Library

The old Gradle configuration also declares or references compatibility dependencies:
- Hwyla
- The One Probe
- ProjectEX (compile-only)
- CommonCapabilities (provided)
- Refined Storage (repository/version properties present, dependency commented out)
- Better Builders Wands (commented local-jar note)

These are 1.12.2-era declarations, not confirmation that equivalent 1.18.2 versions exist. Each integration must be independently checked before porting.

## Confirmed architectural findings

### Managed EMC abstraction

Upstream `Technical-Details.md` explicitly documents `IEMCManager` as a Forge Capability abstraction over ProjectE. It delegates to ProjectE when the owner is online and mutable, and manages the balance separately while the owner is offline. On player login it synchronizes the managed balance back to ProjectE. It also monitors EMC changes and emits an event so machines do not need to poll constantly.

Relevant source:
- `impl/ManagedEMCManager.java`
- `api/events/EMCChangedEvent.java`
- `integrations/projecte/ProjectEWrapper.java`

Port requirement: preserve the abstraction and online/offline lifecycle without directly mutating ProjectE internals.

### Virtual EMC inventory

Upstream `Technical-Details.md` documents the Transmutation Chamber's external item-handler view as a virtual inventory derived from the owner's learned items and current EMC. The visible quantity for each known item is calculated from the available EMC. Extraction spends EMC; insertion converts accepted items into EMC. The virtual handler exposes additional empty slots for compatibility with automation expecting conventional inventories.

The chamber also has a separate real internal inventory for items such as the Soulbound Talisman and upgrade items. Side/facing selection distinguishes the external virtual inventory from the internal inventory.

Relevant source:
- `storage/EMCInventory.java`
- `storage/EMCItemHandler.java`
- `storage/SlotlessEMCItemHandler.java`
- `block/transmutation_chamber/TransmutationChamberTileEntity.java`
- `block/transmutation_chamber/TransmutationChamberItemStackHandler.java`

Port requirement: do not replace this with a normal chest inventory. Preserve the distinction between virtual external access and the chamber's real internal slots.

### Transmutation Chamber

Confirmed source classes include:
- `block/transmutation_chamber/TransmutationChamber.java`
- `block/transmutation_chamber/TransmutationChamberTileEntity.java`
- `block/transmutation_chamber/TransmutationChamberContainer.java`
- `block/transmutation_chamber/TransmutationChamberContainerGui.java`
- `block/transmutation_chamber/TransmutationChamberItemStackHandler.java`

The GUI/container and network packet code include controls for chamber-specific behavior, including NBT restrictions. The complete control/slot matrix still needs extraction from all source files.

### Transmutation Generator

Confirmed source classes include:
- `block/transmutation_generator/TransmutationGenerator.java`
- `block/transmutation_generator/TransmutationGeneratorTileEntity.java`
- `block/transmutation_generator/TransmutationGeneratorContainer.java`
- `block/transmutation_generator/TransmutationGeneratorContainerGui.java`
- `block/transmutation_generator/TransmutationGeneratorStackHandler.java`

The tile entity implements the old Forge energy storage interface and ticking behavior. Its persisted state includes generation enabled state, FE buffer, power-per-tick, previous-tick generation state, and an internal EMC buffer. It discovers neighboring energy receivers and pushes energy to them. Exact formulas and config interactions must be documented from the complete implementation before porting.

### Items

Confirmed item classes:
- `item/SoulboundTalisman.java`: stores owner UUID and owner name in item NBT; right-click binds an unbound talisman to the player.
- `item/AlchemicalAlgorithms.java`: registered item with tooltip; its actual gameplay effect must be traced through chamber logic.
- `item/EfficiencyCatalyst.java`: stack limit 4; its effect/levels are handled by machine logic and GUI tooltips.
- `item/ConjurationAssembler.java`: owner-bound/filtering item with a custom inventory/container and custom model/property behavior. Its item-use and pickup event behavior must be audited in full.

Do not assume that tooltip text alone describes an item's full behavior; trace all usages and event subscribers.

## Build-system migration

The upstream 1.12.2 build uses ForgeGradle 2.3, Minecraft Forge 1.12.2-14.23.5.2811, Java 8, and old dependency configurations such as `deobfCompile` and `deobfProvided`. It is not reusable as the 1.18.2 build.

The upstream Gradle properties identify ProjectE PE1.4.1 for 1.12.2 and several old optional-mod versions. All coordinates must be revalidated for 1.18.2. Do not carry old dependency coordinates forward.

## Important correction / unresolved inventory item

The initial code search positively located the Chamber and Generator classes above. A separate standalone block class named `TransmutationDisassemblerTileEntity` was not found in the searched upstream paths. Therefore, this audit does **not** currently list a Disassembler as a confirmed standalone block. The exhaustive registry/source inventory must establish whether any disassembly behavior is implemented as a chamber mode or elsewhere. Do not create a new block based only on an earlier unverified description.

## Remaining audit work

- Enumerate all tracked source files and resource files from the upstream ref.
- Read all machine, storage, API, event, packet, command, config, and integration classes.
- Extract every recipe, loot/creative-tab registration, model, texture, localization key, and default config value.
- Trace every use of Mike's Mods Library and decide whether to port only required helpers or replace them.
- Inspect the complete upstream LICENSE.md and carry forward all required notices.
- Produce a feature-by-feature parity matrix before implementation begins.
