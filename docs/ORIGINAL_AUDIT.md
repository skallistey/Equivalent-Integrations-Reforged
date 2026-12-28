# Upstream source audit

- Upstream: https://github.com/pkmnfrk/equivalentintegrations
- Audited ref: `1.12.2`
- Target: Minecraft 1.18.2 / Forge / Java 17
- Audit status: structural inventory completed; behavior-level audit remains in progress.
- Upstream tree: 166 tracked entries (including source, resources, build files, documentation, and binary assets).

## Project identity and dependencies

The upstream README describes Equivalent Integrations as a ProjectE addon that exposes EMC/transmutation to automation systems.

The old mod metadata declares hard dependencies:
- ProjectE `[1.12.2-PE1.4.1,)`
- Mike's Mods Library `[1.0.2,)`

The old Gradle configuration also references compatibility dependencies or repositories for Hwyla, The One Probe, ProjectEX, CommonCapabilities, Refined Storage, and Better Builders Wands. These are legacy declarations only; each 1.18.2 counterpart and API must be verified independently.

## Confirmed architecture

### Managed EMC abstraction

Upstream `Technical-Details.md` explicitly documents `IEMCManager` as a Forge Capability abstraction over ProjectE. It delegates to ProjectE when the owner is online and mutable, maintains a separate balance while offline, synchronizes it on login, and emits an EMC-change event to avoid machine polling.

Source: `impl/ManagedEMCManager.java`, `api/events/EMCChangedEvent.java`, `integrations/projecte/ProjectEWrapper.java`, `OfflineEMCWorldData.java`.

Port requirement: preserve online/offline ownership lifecycle and avoid directly mutating ProjectE internals.

### Virtual EMC inventory

The Chamber exposes an external virtual item-handler view based on the owner's learned items and current EMC. The quantity exposed for each known item reflects how much could be purchased using the available EMC. Extraction spends EMC; insertion converts items into EMC. The virtual handler also exposes compatibility slots that remain empty. A separate real internal inventory stores the Soulbound Talisman and machine upgrades. Sided access distinguishes the external virtual view from the internal inventory.

Source: `storage/EMCInventory.java`, `storage/EMCItemHandler.java`, `storage/SlotlessEMCItemHandler.java`, `block/transmutation_chamber/TransmutationChamberTileEntity.java`, `TransmutationChamberItemStackHandler.java`.

Port requirement: retain the virtual-vs-real inventory distinction; this is not a conventional chest.

### Transmutation Chamber and Disassembler — corrected finding

There are two registered block IDs: `transmutation_chamber` and `transmutation_disassembler`. Both are instances of the same `TransmutationChamber` class, constructed with different IDs in `block/ModBlocks.java`. The same `TransmutationChamberTileEntity` implementation is registered for the chamber ID and the block class is shared. The resource tree independently confirms Disassembler blockstate/model, recipe, GUI texture, and block texture assets.

There is no separate Java class named `TransmutationDisassemblerTileEntity` in the audited tree. The correct conclusion is **not** that the Disassembler is absent: it is a distinct registered block/resource set implemented through shared Chamber code. Its exact behavioral differences must be extracted from `TransmutationChamber.java`, its tile entity, containers, and GUI before porting.

Relevant source:
- `block/ModBlocks.java`
- `block/transmutation_chamber/TransmutationChamber.java`
- `TransmutationChamberTileEntity.java`
- `TransmutationChamberContainer.java`
- `TransmutationChamberContainerGui.java`
- `TransmutationChamberItemStackHandler.java`

### Transmutation Generator

The Generator has its own block, tile entity, container, GUI, and stack handler. Its tile entity implements the old Forge energy-storage contract and ticking behavior. Persisted state includes generation enabled state, FE buffer, power-per-tick, previous-tick generation state, and an internal EMC buffer. It discovers neighboring energy receivers and pushes FE to them. Exact formulas and config interactions still require line-by-line review.

Relevant source: `block/transmutation_generator/*`.

### Items

Registered gameplay items:
- `SoulboundTalisman`: owner UUID/name data; binds an unbound talisman on player interaction.
- `AlchemicalAlgorithms`: item whose machine effect must be traced through Chamber logic.
- `EfficiencyCatalyst`: stack limit 4; machine logic and GUI tooltips reference its effect/levels.
- `ConjurationAssembler`: owner/filter data, custom inventory/container, model/property behavior, and event-driven interactions.

Other source includes `TestItem` (debug/dummy items gated by config), `IItemConfig`, and supporting inventory/slot classes. Do not infer complete behavior from tooltips alone.

### Commands, configuration, networking, compatibility

Confirmed commands:
- `CleanupCommand`
- `DumpCacheCommand`

Confirmed config values in `ModConfig.java`:
- `generatorEMCMultiplier` (default 1.0; range 0.01–100)
- `maximumExposedStackSize` (default 1,000,000; minimum 64)
- `exposeInvalidTalisman` (default false)
- `exposeDummyTestItems` (default false)

Network message classes include `CtoSMessage`, `ItemConfigMessage`, and `PacketHandlerServer`. The main compatibility registrar currently invokes the Better Builders Wands adapter when that mod is loaded. A CommonCapabilities handler exists, but its registration path must be checked carefully: `registerComCap()` is present but is not called by `registerAll()` in the audited source. Do not silently assume it is active.

### Disassembler resource evidence

The upstream resource tree includes:
- `blockstates/transmutation_disassembler.json`
- `models/block/transmutation_disassembler.json`
- `recipes/transmutation_disassembler.json`
- `textures/blocks/transmutation_disassembler_side.png`
- `textures/gui/transmutation_disassembler_gui.png`

This confirms the block is part of the original user-facing content even though it shares Java implementation with the Chamber.

## Resource inventory (confirmed from upstream tree)

- English localization: `assets/equivalentintegrations/lang/en_us.lang`.
- Blockstates: Conjuration Assembler, Chamber, Disassembler, Generator.
- Block models: Conjuration Assembler variants, Chamber, Disassembler, Generator.
- Item models: Alchemical Algorithms, Builder Bag, Conjuration Assembler states 0–15 and active state, Efficiency Catalyst, Soulbound Talisman.
- Recipes: Alchemical Algorithms, Conjuration Assembler, Efficiency Catalyst, Soulbound Talisman, Chamber, Disassembler, Generator.
- Textures: Chamber, Disassembler, Generator, GUI backgrounds/buttons, item textures, and 16 numbered Conjuration Assembler texture frames plus active texture; several have animation metadata.
- Metadata: `mcmod.info`, `pack.mcmeta`.
- Design sources: `psds/logo.psd`, `psds/transmutation_chamber_gui.psd`.

The full file-level checklist is in [FEATURE_PARITY.md](FEATURE_PARITY.md).

## Build-system migration

The upstream 1.12.2 build uses ForgeGradle 2.3, Forge 1.12.2-14.23.5.2811, Java 8, and legacy dependency configurations. The old build cannot be reused as the 1.18.2 build. ProjectE and all optional dependency versions/API coordinates must be revalidated for the target.

## License

The upstream `LICENSE.md` is the Minecraft Mod Public License, version 2018-07-16, derived from MMPL 1.0.1. It expressly requires distributions of the mod (including modified sources/binaries and portions containing copied source) to remain under MMPL, and binary distributions must provide access to the complete corresponding source at no cost. Preserve the full upstream license text and notices when adding derived code or distributing builds.


## Detailed behavior findings (source-level pass)

### Chamber / Disassembler modes and slots

`TransmutationChamber.createNewTileEntity` creates the shared tile entity with type `0` for the Chamber and `1` for the Disassembler. The tile entity persists this type. The GUI selects a separate background and title based on type.

- Both types have a Soulbound Talisman slot at internal slot 0.
- Both types have an Alchemical Algorithms slot at internal slot 1.
- Only normal Chamber type 0 exposes the Efficiency Catalyst slot at internal slot 2.
- Normal Chamber: an Algorithms item in slot 1 enables learning; an empty slot disables learning.
- Disassembler: an Algorithms item enables learning; an empty slot selects `SKIP` learning behavior rather than disabling the inventory operation.
- The tile entity forwards learning mode, efficiency threshold, NBT restriction and damaged-item restriction to its EMC item handler.
- The two restrictions are persisted as `forbidNbt` and `forbidDamaged`, and the GUI toggles them with buttons/tooltips.
- Catalyst thresholds are 10, 100, 1,000 and 10,000 for stack counts 0–3; count above 3 returns an effectively infinite threshold. The slot itself is only present in the Chamber GUI/container, not the Disassembler.

The base machine interaction opens the GUI server-side. The GUI dimensions are 182×154 in the legacy client. Player inventory slots are the standard 27 main slots plus 9 hotbar slots.

### Generator behavior

The Generator:
- Has one Soulbound Talisman slot and one upgrade slot.
- Exposes Forge Energy capability on all sides; it can extract but cannot receive energy.
- Defaults to generation disabled and 10 FE/t.
- Accepts configured power-per-tick only when greater than 0 and less than 50,000.
- Has a buffer whose reported capacity is at least `powerPerTick * 20 * 10` (or current buffer if larger).
- Scans all six neighboring faces for energy handlers that can receive, then pushes buffered FE to them.
- Uses the upgrade stack count to select raw efficiency: 0→0.5, 1→1, 2→2, 3→3, 4+→4. The `generatorEMCMultiplier` config divides this efficiency (clamped to at least 0.01).
- Calculates EMC cost per generated FE from the effective efficiency. It withdraws EMC into an internal buffer in batches based on `ceil(powerPerTick * 20 / efficiency)`; disabling generation refunds remaining internal EMC to the owner.
- Persists enabled state, output buffer, power-per-tick, previous-tick generation state and internal EMC buffer.

These are compatibility targets, not an endorsement of the old implementation's edge cases. The port must preserve intended behavior while making extraction/refund and FE transfer atomic and safe.

### Network security requirements

The old `PacketHandlerServer` schedules changes on the server thread and supports generator on/off, generator power delta, Chamber NBT restriction, and Chamber damaged-item restriction. However, the old handler only checks the tile entity type at the supplied position; it does not visibly validate dimension, player distance, owner UUID, or whether the sender is authorized to control that machine. The 1.18.2 port must not reproduce that trust model: validate dimension, loaded block position, distance, machine owner/access policy, and bounded values server-side before applying any packet.


### Exact virtual-handler import/export semantics

The source-level storage pass established additional distinctions:
- A normal Chamber creates its handler with import enabled and export enabled.
- A Disassembler creates the same handler with import enabled but export disabled. In practice, the Disassembler is the insertion/EMC-conversion-only variant; it does not expose item extraction.
- The cached virtual inventory is sized as the number of currently materializable known stacks plus 64 compatibility slots. The extra slots are empty; the real materialized stacks have effectively unbounded slot limits, capped per item by `maximumExposedStackSize`.
- A known stack's displayed count is floor(current EMC / item EMC cost), capped by the config. Zero-value items are omitted.
- Insertion requires a ProjectE EMC value and respects the NBT/damage restrictions. If learning is enabled and the owner does not already know the item, the handler attempts to learn it (including the ProjectE player-attempt-learn event path). It then deposits the item's ProjectE sell value multiplied by count, less the efficiency cost.
- Extraction checks item EMC cost and available balance, limits the amount to what can be afforded, applies the efficiency cost, then withdraws EMC.
- The efficiency cost is a flat one EMC per item in the stack when the transaction total reaches the configured threshold; otherwise it is zero. The threshold is controlled by the Chamber catalyst stack count.
- `EMCInventory` caches known-item lists and item indexes; it refreshes on knowledge changes/remaps and marks itself dirty after EMC change events rather than rebuilding on every query.

This insertion-only behavior is a critical Disassembler parity point and must be tested independently from the normal Chamber.


## Conjuration Assembler — detailed behavior pass

The Assembler is an item, not a placed block. It is single-stack, owner-bound, and stores a one-item filter plus a 4-bit color value in its NBT.

- Sneak-right-click in the main hand binds it to the current player if needed, then opens its configuration GUI.
- The GUI has one ghost filter slot. The selected item must have a ProjectE EMC value. It has 16 color choices, persisted in the item's NBT.
- The player's inventory slot containing the Assembler is protected against taking/swapping while its GUI is open.
- Right-clicking a block while holding a configured Assembler checks the owner's filtered virtual EMC inventory. If at least one matching item is available, it temporarily places up to 64 items in the player's hand, delegates the block-use action to that real ItemStack, then calculates the consumed quantity and withdraws that quantity from the owner's EMC inventory.
- Picking up a matching dropped item while carrying the configured Assembler inserts it into the owner's filtered EMC inventory instead of retaining it as a normal pickup.
- The virtual handler used by the Assembler forbids learning, NBT-bearing items and damaged items, and sets the efficiency threshold to effectively unlimited. The filter is matched ignoring durability.
- Its custom item model has active/inactive and color properties, with 16 visual states/animation assets.

Security/robustness requirements for the port:
- The old container reports `canInteractWith=true` without checking that the Assembler is still held, owned by the player, or that the protected inventory slot is unchanged. The new menu must validate these conditions server-side on every relevant action.
- Item placement and pickup conversion must be transactional. The old implementation simulates the placement using a temporary hand stack and then withdraws the delta; exceptions or changed stack identity/count must not create or destroy items.
- Validate color index 0–15 and sanitize owner/filter NBT.
- Avoid client-only classes in common item code; isolate rendering/model properties safely.

## Exact upstream crafting recipes

The seven upstream recipe files were inspected. The target port must reproduce their ingredient intent using 1.18.2 recipe JSON/tags and ProjectE registry names:

| Output | Upstream ingredients and pattern |
|---|---|
| Alchemical Algorithms | Writable books around ProjectE Transmutation Table (cross pattern). |
| Conjuration Assembler | Iron ingots around ProjectE Transmutation Tablet and Alchemical Bag (center/bottom-center pattern; old metadata wildcard). |
| Efficiency Catalyst | Emeralds with Lapis Lazuli at center. |
| Soulbound Talisman | ProjectE Repair Talisman around ProjectE Transmutation Table. |
| Transmutation Chamber | Obsidian corners, iron blocks on side centers, ProjectE Transmutation Tablet center. |
| Transmutation Disassembler | Obsidian corners, iron ingots on side centers, ProjectE Transmutation Table center. |
| Transmutation Generator | Furnaces at corners, iron blocks on side centers, ProjectE Transmutation Tablet center. |

Legacy ore dictionary keys must become appropriate Forge/Minecraft tags. Confirm exact ProjectE item registry IDs in the pinned 1.18.2 release before writing final recipe JSON.

## ProjectE 1.18.2 dependency baseline

The latest published Forge release for Minecraft 1.18.2 found in the ProjectE file history is **ProjectE 1.18.2-PE1.0.2**, published 2023-11-12. The corresponding API-only artifact is also published. CurseForge identifies the main file as file ID `4860857` and API file as `4860860`; the Curse Maven coordinates are `curse.maven:projecte-226410:4860857` (runtime/deobfuscated dependency) and `curse.maven:projecte-226410:4860860` (API-only artifact). Use the full ProjectE mod as the runtime dependency and use API artifact only if the build needs a separate compile surface. Verify actual classes/method signatures against the API jar before implementing the adapter.

Forge 1.18.2 has a later recommended build **40.3.0** (2024-06-05) and the Forge download index also lists 40.3.0. Java 17 is the required JDK for Minecraft 1.18–1.19. The baseline candidate for the first build scaffold is therefore:
- Minecraft 1.18.2
- Forge 40.3.0
- Java 17
- ProjectE 1.18.2-PE1.0.2 (CurseForge file 4860857)
- ForgeGradle 5.x/6.x selection to be matched to the Forge MDK's own build template; do not guess a plugin version independently.

This is a dependency/version selection, not a claim that a build has already passed.


## ProjectE 1.18.2 API migration map (verified against upstream `mc1.18.x` source)

Inspected the official ProjectE source branch `mc1.18.x` and its API classes:
- `ProjectEAPI.getEMCProxy()` and `getTransmutationProxy()` remain the public entry points.
- `IEMCProxy` exposes `hasValue`, `getValue`, `getSellValue`, and `getPersistentInfo`. Old 1.12 names such as `getEmcValue` / `getEmcSellValue` are not the target API.
- `ITransmutationProxy.getKnowledgeProviderFor(UUID)` returns `IKnowledgeProvider`.
- `IKnowledgeProvider.getEmc()` and `setEmc()` use `BigInteger`, not `double`/primitive `long`.
- `IKnowledgeProvider.getKnowledge()` returns a `Set<ItemInfo>`, not a `List<ItemStack>`. Convert with `ItemInfo.createStack()`; preserve ItemInfo's immutable item+NBT identity and avoid merging different NBT variants.
- `IKnowledgeProvider.sync()` accepts a 1.18.2 `ServerPlayer`; the API also separates EMC and knowledge sync methods.
- `PlayerKnowledgeChangeEvent` is a Forge EventBus event carrying a UUID. The 1.12 event package and handler signatures are different.
- Critical: ProjectE documents that the provider returned for an offline UUID is immutable. The port must retain its own persistent offline EMC shadow/balance and reconcile it on login; do not call `setEmc` on an offline ProjectE provider and assume it succeeds.
- `ItemInfo` contains immutable Item + optional CompoundTag identity. `getPersistentInfo` can normalize NBT to ProjectE's persisted knowledge identity; use this deliberately when implementing learned-item matching.

The ProjectE 1.18.x branch `gradle.properties` identifies ProjectE version 1.0.2, Minecraft 1.18.2 and a minimum Forge version of 40.1.16. The selected ProjectE runtime artifact remains CurseForge file 4860857 (PE1.0.2).

### Verified ProjectE 1.18.2 registry names for recipe migration

From `PEBlocks.java` and `PEItems.java` on ProjectE `mc1.18.x`:
- Transmutation Table block item: `projecte:transmutation_table`.
- Transmutation Tablet: `projecte:transmutation_tablet`.
- Repair Talisman: `projecte:repair_talisman`.
- Alchemical Bags are 16 separate items: `projecte:white_alchemical_bag`, `orange_alchemical_bag`, `magenta_alchemical_bag`, `light_blue_alchemical_bag`, `yellow_alchemical_bag`, `lime_alchemical_bag`, `pink_alchemical_bag`, `gray_alchemical_bag`, `light_gray_alchemical_bag`, `cyan_alchemical_bag`, `purple_alchemical_bag`, `blue_alchemical_bag`, `brown_alchemical_bag`, `green_alchemical_bag`, `red_alchemical_bag`, `black_alchemical_bag`.

The 1.12.2 assembler recipe accepted any metadata/color of the old bag. The 1.18.2 recipe must preserve that wildcard behavior by accepting all 16 bag items (or a verified ProjectE item tag if one exists).

## Remaining audit work

- [ ] Read every machine, storage, ProjectE, item, event, packet, command, and integration class in full.
- [ ] Extract exact GUI slot layouts, modes, filters, NBT behavior, recipes, and machine formulas.
- [ ] Trace Mike's Mods Library usage and replace only the required helper behavior with target-version code.
- [ ] Verify exact Forge 1.18.2 and ProjectE 1.18.2 APIs/versions.
- [ ] Reconcile all entries in `FEATURE_PARITY.md` before implementation.
