# Feature parity checklist

Source of truth: upstream `pkmnfrk/equivalentintegrations`, ref `1.12.2`.
Target: Minecraft 1.18.2, Forge, Java 17.

Statuses:
- `CONFIRMED`: existence/registration is confirmed by upstream source or tracked resources.
- `AUDIT_PENDING`: feature exists, but exact behavior still needs source tracing.
- `PARTIAL`: some target code exists, but essential original behavior is still missing.
- `PORT_PENDING`: required port work; no target implementation is claimed yet.

## Blocks and machines

| Feature | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| Transmutation Chamber | `block/ModBlocks.java`, `block/transmutation_chamber/*` | PARTIAL | Registered block/entity, talisman-owned 3-slot inventory, server menu and NBT/damage controls exist. Virtual EMC inventory, learning, EMC-priced insertion/extraction and full GUI behavior remain. |
| Transmutation Disassembler | Separate registry ID in `ModBlocks.java`; dedicated blockstate/model/recipe/texture/GUI texture; shares `TransmutationChamber` implementation | PARTIAL | Registered as a distinct block sharing the machine entity/menu; catalyst slot is disabled. Import-only virtual EMC behavior and original GUI parity remain. |
| Transmutation Generator | `block/transmutation_generator/*` | PARTIAL | Persistent owner/upgrades, server menu/control, EMC batch accounting, FE capability/output, adjacent handler discovery and catalyst tiers exist. Original config multiplier, exact GUI parity and runtime tests remain. |
| Conjuration Assembler | `item/ConjurationAssembler.java`, item container and custom renderer/model | PARTIAL | Item registration and owner/filter/color NBT helpers exist. Filter GUI, protected held-slot validation, block-use EMC transaction and pickup capture remain. |

## Items

| Feature | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| Soulbound Talisman | `item/SoulboundTalisman.java`, item model/recipe/texture | PARTIAL | Registered, stack-limited and binds UUID/name on right-click; machine slots accept only bound talismans. Tooltip and complete original invalid-owner behavior remain. |
| Alchemical Algorithms | `item/AlchemicalAlgorithms.java`, recipe/model/texture | PARTIAL | Registered, stack-limited, recipe and model added; knowledge-learning integration remains. |
| Efficiency Catalyst | `item/EfficiencyCatalyst.java`, recipe/model/texture | PARTIAL | Registered with stack limit 4, recipe/model added; generator tiers are implemented. Chamber thresholds still need to be connected to EMC transactions. |
| Conjuration Assembler item | `item/ConjurationAssembler.java`, container, GUI, renderer and 0–15/active model assets | PARTIAL | Owner binding, filter GUI, 16-color selector/model overrides, transactional block-use EMC conversion and matching dropped-item capture are implemented. Original active/inactive rendering and gameplay verification remain. |
| Debug Test Items | `item/TestItem.java`, `ModItems.java`, config gate | CONFIRMED / AUDIT_PENDING | Keep disabled by default; preserve debug-only behavior only if still useful. |
| Builder Bag assets | `models/item/builder_bag.json`, texture | CONFIRMED / AUDIT_PENDING | Determine whether this is a legacy/unused asset or registered gameplay item before deciding parity scope. |

## EMC, inventory and automation

| Feature | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| Managed EMC owner abstraction | `impl/ManagedEMCManager.java`, `OfflineEMCWorldData.java`, Technical Details | CONFIRMED / AUDIT_PENDING | Safe online/offline balance handling and login reconciliation. |
| EMC change event | `api/events/EMCChangedEvent.java` | CONFIRMED | Preserve event-driven invalidation/updates. |
| ProjectE adapter | `integrations/projecte/ProjectEWrapper.java`, `DummyKnowledgeProvider.java`; ProjectE `mc1.18.x` API sources | PARTIAL | Item valuation and BigInteger online/offline EMC balance services are implemented. Knowledge mutation/events, cache invalidation and transaction tests remain. |
| Virtual EMC inventory | `storage/EMCInventory.java`, `EMCItemHandler.java` | PARTIAL | Implemented a ProjectE-backed sided item handler with 64 compatibility slots, known/affordable item listing, EMC-priced insert/extract, online learning, NBT/damage filters, catalyst costs and knowledge/remap invalidation. Extraction now matches the original charging rule: determine output count from base EMC first, then clamp the efficiency surcharge to the remaining balance. Needs full automation/gameplay parity testing and exact cache behavior verification. |
| Slotless automation handler | `storage/SlotlessEMCItemHandler.java`, CommonCapabilities adapter | PORT_PENDING | Still needs the original slotless compatibility handler and optional CommonCapabilities integration. |
| Real machine inventory | `TransmutationTileEntityBase.java`, machine stack handlers | CONFIRMED / AUDIT_PENDING | Keep owner talisman/upgrades separate from virtual external inventory. |
| Item/NBT/damage matching | `util/ItemStackUtils.java`, EMC/storage code | AUDIT_PENDING | Preserve equivalence rules and avoid accidental NBT/durability merging. |

## UI, networking, persistence and commands

| Feature | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| Chamber container/screen | Chamber Container and ContainerGui | CONFIRMED / AUDIT_PENDING | Extract exact slots, buttons, modes, tooltips and server validation. |
| Disassembler screen | Shared chamber GUI code plus dedicated GUI texture | CONFIRMED / AUDIT_PENDING | Verify distinct layout and mode behavior. |
| Generator container/screen | Generator Container and ContainerGui | CONFIRMED / AUDIT_PENDING | Preserve controls, FE/EMC display and server-authoritative updates. |
| Assembler container/screen | Assembler Container and ContainerGui | PARTIAL | Ghost filter slot, protected held-item slot, 16-color selector and server validation are implemented. Compare exact upstream layout/tooltips and verify color rendering in-game. |
| Network messages | `network/CtoSMessage.java`, `ItemConfigMessage.java`, `PacketHandlerServer.java` | CONFIRMED / AUDIT_PENDING | Port packets with server-side ownership, dimension, loaded-position, distance, slot and value validation (the old handler does not enforce these checks). |
| Persistent offline EMC | `OfflineEMCWorldData.java`, manager | CONFIRMED / AUDIT_PENDING | Preserve across logout, restart and login. |
| Cleanup command | `command/CleanupCommand.java` | PARTIAL | `/cleanknowledge` is restored. It rebuilds the online player's ProjectE knowledge from normalized persistent ItemInfo values, repairs damageable stacks, and invalidates the virtual inventory cache. Verify behavior against ProjectE's NBT processor rules in-game. |
| Cache dump command | `command/DumpCacheCommand.java` | PARTIAL | `/dumpeicache` is restored for players and writes the affordable, sorted virtual inventory snapshot to the server log. Verify output against the Chamber's actual side capability. |
| Config values | `ModConfig.java` | PARTIAL | Common config now exposes the upstream defaults/ranges for generator multiplier, maximum virtual stack size and visibility toggles. Verify every setting's runtime effect and complete remaining config parity. |

## Compatibility integrations

| Integration | Upstream evidence | Status | Port requirement |
|---|---|---|---|
| ProjectE | Required mod metadata; original API usage; target ProjectE 1.18.2 API | CONFIRMED | Pin ProjectE 1.18.2-PE1.0.2 (file 4860857); use its API contract and verified registry names. |
| Mike's Mods Library | Required mod metadata; imports throughout source | CONFIRMED / AUDIT_PENDING | Inventory all usages; replace with small local equivalents where practical. |
| Better Builders Wands | `integrations/bbw/TabletContainerHandler.java`; conditional registration | CONFIRMED / AUDIT_PENDING | Optional adapter only if compatible 1.18.2 release exists. |
| CommonCapabilities | `integrations/comcap/CommonCapabilitiesHandler.java` | CONFIRMED / AUDIT_PENDING | Note: method exists but is not invoked by `MainCompatHandler.registerAll()` in current audited source; establish whether it is dead/incomplete before porting. |
| ProjectEX | `ProjectEXWrapper.java`, optional old build declaration | CONFIRMED / AUDIT_PENDING | Verify target API and whether wrapper is actually called. |
| Hwyla / The One Probe | Old build declarations; TOP/Waila interfaces in base block | CONFIRMED / AUDIT_PENDING | Port supported tooltip providers only where target mods exist; core must not depend on them. |
| Refined Storage | Only commented-out Maven/dependency declarations in upstream build; no active RS API imports/adapter found | GENERIC_CAPABILITY | No dedicated upstream RS adapter exists. Test RS External Storage against the Chamber's sided Forge IItemHandler capability; RS is optional, not a core dependency. |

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


## Corrected storage-network compatibility findings

The original Chamber's primary automation surface is Forge `IItemHandler`, exposed on sided capability access. This is the generic integration path for AE2 ME Storage Bus and Refined Storage External Storage. Neither storage mod is a required dependency of Equivalent Integrations itself. The target's release gate is to verify both adapters in an actual game world, including insertion/extraction and side selection.

Upstream Refined Storage declarations in `build.gradle` are commented out and no active RS-specific Java adapter was found. Therefore the port must not invent or advertise a dedicated original RS integration. AE2/RS are supported automation use cases through the generic capability.

Mike's Mods Library was a true original mandatory dependency. The 1.18.2 port intentionally replaces its shared bases with native target implementations rather than shipping the incompatible 1.12.2 library. This is acceptable only after all used behavior is accounted for in the port; see [the upstream behavior specification](UPSTREAM_BEHAVIOR_SPEC.md).
