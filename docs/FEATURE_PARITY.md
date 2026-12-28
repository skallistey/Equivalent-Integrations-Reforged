# Feature parity checklist

Source of truth: upstream `pkmnfrk/equivalentintegrations`, ref `1.12.2`.
Target: Minecraft 1.18.2, Forge, Java 17.

Statuses:
- `CONFIRMED`: existence/registration is confirmed by upstream source or tracked resources.
- `AUDIT_PENDING`: feature exists, but exact behavior still needs source tracing.
- `PORT_PENDING`: required port work; no target implementation is claimed yet.

## Blocks and machines

| Feature | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| Transmutation Chamber | `block/ModBlocks.java`, `block/transmutation_chamber/*` | CONFIRMED / AUDIT_PENDING | Preserve virtual EMC inventory, internal inventory, GUI controls, filters, upgrades, ownership and sided capabilities. |
| Transmutation Disassembler | Separate registry ID in `ModBlocks.java`; dedicated blockstate/model/recipe/texture/GUI texture; shares `TransmutationChamber` implementation | CONFIRMED / AUDIT_PENDING | Port as a distinct block identity; inspect constructor/GUI differences and exact disassembly rules. Do not invent a separate tile-entity class. |
| Transmutation Generator | `block/transmutation_generator/*` | CONFIRMED / AUDIT_PENDING | Preserve EMC-to-FE generation, buffers, FE output, neighbor discovery, controls and config formula. |
| Conjuration Assembler | `item/ConjurationAssembler.java`, item container and custom renderer/model | CONFIRMED / AUDIT_PENDING | Preserve owner binding, filter/inventory, animated/custom appearance, interactions and pickup behavior. |

## Items

| Feature | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| Soulbound Talisman | `item/SoulboundTalisman.java`, item model/recipe/texture | CONFIRMED / AUDIT_PENDING | Preserve UUID/name binding, unbound interaction and invalid-owner rules. |
| Alchemical Algorithms | `item/AlchemicalAlgorithms.java`, recipe/model/texture | CONFIRMED / AUDIT_PENDING | Trace and preserve exact machine effect. |
| Efficiency Catalyst | `item/EfficiencyCatalyst.java`, recipe/model/texture | CONFIRMED / AUDIT_PENDING | Preserve stack limit and all machine efficiency tiers/effects. |
| Conjuration Assembler item | `item/ConjurationAssembler.java`, container, GUI, renderer and 0–15/active model assets | CONFIRMED / AUDIT_PENDING | Preserve owner-bound filtered EMC conversion on block placement and matching pickup capture, ghost-slot GUI, 16 colors and animated model; harden menu validation and make conversion transactional. |
| Debug Test Items | `item/TestItem.java`, `ModItems.java`, config gate | CONFIRMED / AUDIT_PENDING | Keep disabled by default; preserve debug-only behavior only if still useful. |
| Builder Bag assets | `models/item/builder_bag.json`, texture | CONFIRMED / AUDIT_PENDING | Determine whether this is a legacy/unused asset or registered gameplay item before deciding parity scope. |

## EMC, inventory and automation

| Feature | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| Managed EMC owner abstraction | `impl/ManagedEMCManager.java`, `OfflineEMCWorldData.java`, Technical Details | CONFIRMED / AUDIT_PENDING | Safe online/offline balance handling and login reconciliation. |
| EMC change event | `api/events/EMCChangedEvent.java` | CONFIRMED | Preserve event-driven invalidation/updates. |
| ProjectE adapter | `integrations/projecte/ProjectEWrapper.java`, `DummyKnowledgeProvider.java`; ProjectE `mc1.18.x` API sources | CONFIRMED / AUDIT_PENDING | Use `IEMCProxy.getValue/getSellValue`, `IKnowledgeProvider` BigInteger EMC and Set<ItemInfo> knowledge, `ServerPlayer` sync; handle immutable offline providers with our own persisted balance. |
| Virtual EMC inventory | `storage/EMCInventory.java`, `EMCItemHandler.java` | CONFIRMED / AUDIT_PENDING | Preserve known-item listing and EMC-priced extraction/insertion; normal Chamber imports/exports, Disassembler imports only. |
| Slotless automation handler | `storage/SlotlessEMCItemHandler.java`, CommonCapabilities adapter | CONFIRMED / AUDIT_PENDING | Verify exact optional capability behavior and automation compatibility. |
| Real machine inventory | `TransmutationTileEntityBase.java`, machine stack handlers | CONFIRMED / AUDIT_PENDING | Keep owner talisman/upgrades separate from virtual external inventory. |
| Item/NBT/damage matching | `util/ItemStackUtils.java`, EMC/storage code | AUDIT_PENDING | Preserve equivalence rules and avoid accidental NBT/durability merging. |

## UI, networking, persistence and commands

| Feature | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| Chamber container/screen | Chamber Container and ContainerGui | CONFIRMED / AUDIT_PENDING | Extract exact slots, buttons, modes, tooltips and server validation. |
| Disassembler screen | Shared chamber GUI code plus dedicated GUI texture | CONFIRMED / AUDIT_PENDING | Verify distinct layout and mode behavior. |
| Generator container/screen | Generator Container and ContainerGui | CONFIRMED / AUDIT_PENDING | Preserve controls, FE/EMC display and server-authoritative updates. |
| Assembler container/screen | Assembler Container and ContainerGui | CONFIRMED / AUDIT_PENDING | Preserve the single ghost filter slot, 16-color selector, protected held-item slot; add server-side held-item/owner/slot validation (legacy canInteractWith always returns true). |
| Network messages | `network/CtoSMessage.java`, `ItemConfigMessage.java`, `PacketHandlerServer.java` | CONFIRMED / AUDIT_PENDING | Port packets with server-side ownership, dimension, loaded-position, distance, slot and value validation (the old handler does not enforce these checks). |
| Persistent offline EMC | `OfflineEMCWorldData.java`, manager | CONFIRMED / AUDIT_PENDING | Preserve across logout, restart and login. |
| Cleanup command | `command/CleanupCommand.java` | CONFIRMED / AUDIT_PENDING | Determine exact cleanup scope and permission level. |
| Cache dump command | `command/DumpCacheCommand.java` | CONFIRMED / AUDIT_PENDING | Preserve diagnostics or replace with equivalent admin tooling. |
| Config values | `ModConfig.java` | CONFIRMED | Preserve defaults and constraints: generator multiplier 1.0 (0.01–100), max exposed stack 1,000,000 (min 64), expose invalid talisman false, expose dummy test items false. |

## Compatibility integrations

| Integration | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| ProjectE | Required mod metadata; official `mc1.18.x` API source and CurseForge PE1.0.2 release | CONFIRMED | Pin ProjectE 1.18.2-PE1.0.2 (file 4860857); use its API contract and verified registry names. |
| Mike's Mods Library | Required mod metadata; imports throughout source | CONFIRMED / AUDIT_PENDING | Inventory all usages; replace with small local equivalents where practical. |
| Better Builders Wands | `integrations/bbw/TabletContainerHandler.java`; conditional registration | CONFIRMED / AUDIT_PENDING | Optional adapter only if compatible 1.18.2 release exists. |
| CommonCapabilities | `integrations/comcap/CommonCapabilitiesHandler.java` | CONFIRMED / AUDIT_PENDING | Note: method exists but is not invoked by `MainCompatHandler.registerAll()` in current audited source; establish whether it is dead/incomplete before porting. |
| ProjectEX | `ProjectEXWrapper.java`, optional old build declaration | CONFIRMED / AUDIT_PENDING | Verify target API and whether wrapper is actually called. |
| Hwyla / The One Probe | Old build declarations; TOP/Waila interfaces in base block | CONFIRMED / AUDIT_PENDING | Port supported tooltip providers only where target mods exist; core must not depend on them. |
| Refined Storage | Old build properties/repository; dependency commented out | AUDIT_PENDING | Verify whether any actual integration exists before implementing. |

## Original resources to account for

- [x] Four blockstate definitions: Conjuration Assembler, Chamber, Disassembler, Generator.
- [x] Block models for Chamber, Disassembler, Generator and Conjuration Assembler variants.
- [x] Item models for Algorithms, Builder Bag, Assembler (base, 0–15, active), Catalyst and Talisman.
- [x] Seven recipe JSON files: four items plus Chamber, Disassembler and Generator.
- [x] English localization file `en_us.lang`.
- [x] Block/item/GUI textures, including animated Conjuration Assembler texture metadata.
- [ ] Extract every localization key and map it to target language JSON.
- [ ] Verify each asset is used by registered content; identify unused legacy assets.
- [ ] Preserve/convert model geometry, texture animation and GUI dimensions for 1.18.2.

## Release parity gates

- [ ] Two players retain independent EMC knowledge and balances.
- [ ] Online/offline owner transitions and restart persistence do not lose or duplicate EMC.
- [ ] Concurrent extraction/insertion is atomic.
- [ ] Chamber automation sees the same virtual inventory semantics as upstream.
- [ ] Disassembler behavior and recipes match upstream.
- [ ] Generator FE output and EMC consumption match upstream.
- [ ] All item effects, filters, upgrades and ownership rules match upstream.
- [ ] All GUIs, commands, config options and supported optional integrations are covered.
- [ ] Dedicated server and client launch successfully on the documented Forge/JDK versions.
