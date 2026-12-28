# Upstream behavior specification (1.12.2 -> 1.18.2)

Source of truth: `pkmnfrk/equivalentintegrations`, tag/ref `1.12.2`, commit `293060099e961467eeda2db84e3f55a2bacfe972`.
Target: Minecraft 1.18.2, Forge 40.3.0, Java 17.
Purpose: behavioral migration specification. A port is complete only when every applicable behavior below is implemented and verified, not merely when the project compiles.

## 1. What the original mod is

Equivalent Integrations is an automation addon for ProjectE. Its central contract is to expose a player's transmutation knowledge and EMC balance to automation as an item-handler inventory, and to provide machines/items that consume or create EMC. The original README lists ProjectE and Mike's Mods Library as required dependencies.

### Original mandatory dependencies

- **ProjectE**: required. Owns item EMC valuation, transmutation knowledge and online EMC balances.
- **Mike's Mods Library (mikesmodslib)**: required by the 1.12.2 mod metadata/build and imported by many original classes. It supplies shared base classes for blocks, tile entities, containers, GUI controls, inventories, network helpers, item bases and utilities.

For this 1.18.2 port, Mike's Mods Library is not automatically a runtime dependency: the target source must either port the used behavior or include a compatible library. The current target has reimplemented many of these responsibilities in Forge 1.18.2 classes and has no declared `mikesmodslib` dependency. This must be confirmed by a source-wide import/build audit before release. Do not bundle the obsolete 1.12.2 library JAR.

## 2. Blocks and machines

### Transmutation Chamber

- Owner-bound by a Soulbound Talisman stored in its internal inventory.
- Internal slots: talisman, Alchemical Algorithms, Efficiency Catalyst.
- Exposes a sided Forge item-handler capability as a *virtual inventory* of items the owner knows and can afford with their EMC.
- Virtual inventory is not a conventional chest: its displayed stacks are calculated from EMC; extraction spends EMC; insertion converts items to EMC.
- Has compatibility empty slots in addition to the dynamic knowledge slots.
- Learning is enabled only when Alchemical Algorithms is installed.
- Efficiency Catalyst count sets conversion threshold: 0 -> 10, 1 -> 100, 2 -> 1,000, 3 -> 10,000; more than 3 -> effectively disabled.
- Configurable NBT and damaged-item restrictions.
- Owner/knowledge/EMC changes must invalidate the virtual inventory cache without polling every machine continuously.
- The internal inventory is exposed separately from the sided virtual inventory.

### Transmutation Disassembler

- Separate registered block/item, recipe, blockstate/model, texture and GUI from Chamber.
- Shares the Chamber tile entity/GUI implementation with a persisted machine type.
- No Catalyst slot.
- Its virtual handler is import-only: insertion is accepted and converts items to EMC; extraction is disabled.
- With Alchemical Algorithms installed, it may learn new items; without it, learning mode is SKIP (it still accepts known items) rather than Chamber's CANNOT.
- Must preserve NBT/damage filters and owner-bound EMC accounting.

### Transmutation Generator

- Owner-bound by Soulbound Talisman; second slot accepts Efficiency Catalyst upgrades.
- Generates Forge Energy (FE) from the owner's EMC.
- Defaults: generation disabled, 10 FE/t.
- Adjustable power/tick must remain within original accepted range (>0 and <50,000).
- Catalyst efficiency tiers: 0 -> 0.5, 1 -> 1, 2 -> 2, 3 -> 3, 4+ -> 4.
- `generatorEMCMultiplier` divides effective efficiency (minimum 0.01); it changes EMC cost, not FE output.
- Internal FE buffer; capacity at least powerPerTick * 20 * 10 (or current buffer if larger).
- Exposes extract-only energy capability; discovers adjacent receivers and pushes buffered FE.
- Persists enabled state, previous-tick generation state, FE buffer, power/tick, internal EMC buffer and timing/diagnostic state.
- On owner change, outstanding internal EMC must be refunded to the previous owner; no EMC may be lost or duplicated.
- Preserve original generation batching, rounding, output discovery and GUI controls.

## 3. Items

- **Soulbound Talisman**: binds an unbound talisman to the interacting player's UUID/name; ownership is used by machines. Invalid-owner talismans have configurable exposure behavior.
- **Alchemical Algorithms**: machine upgrade that enables learning new ProjectE transmutation knowledge during item insertion.
- **Efficiency Catalyst**: stack limit 4; changes Chamber insertion efficiency thresholds and Generator conversion efficiency tiers.
- **Conjuration Assembler**: owner-bound portable item with one ghost filter slot and a 16-color selector. The filter must be a valid ProjectE-valued item. The assembler captures matching dropped items into EMC-backed storage and can conjure/use filtered items when interacting with blocks by temporarily offering the required items, charging only what was consumed and refunding the remainder. Preserve protected held-slot behavior, ownership checks, filter persistence, pickup handling, color/model state and transactional refund behavior.
- **Debug Test Items**: gated by config and hidden by default.
- **Builder Bag**: original resource asset exists; determine from registration/source whether it is live gameplay content or unused legacy art before claiming it as a feature.

## 4. EMC, knowledge and storage semantics

- Managed EMC owner abstraction: ProjectE is authoritative while the player is online. The original avoids mutating ProjectE's offline provider directly; it stores an offline balance shadow, synchronizes on login and persists it across logout/restart.
- EMC change event: machines/caches should react to changes rather than continuously poll.
- Item valuation and persistent item identity must use ProjectE APIs.
- Knowledge learning must respect ProjectE's learn event and sync knowledge to the online owner.
- Insertion/extraction must be atomic with respect to EMC, item counts, learning events and failure/refund paths.
- Virtual inventory enumeration must be stable, deterministic, affordable-only and bounded by `maximumExposedStackSize`.
- Item matching must preserve relevant NBT/durability semantics.
- Keep internal real inventory distinct from external virtual inventory.

## 5. Commands and configuration

Commands:
- `/cleanknowledge`: clean invalid/unusable entries from the player's ProjectE knowledge.
- `/dumpeicache`: dump the cached virtual inventory to the server log for diagnostics.

Config defaults and ranges:
- `generatorEMCMultiplier`: 1.0, range 0.01–100.
- `maximumExposedStackSize`: 1,000,000, minimum 64.
- `exposeInvalidTalisman`: false.
- `exposeDummyTestItems`: false.

The original command permission behavior is permissive; the port should preserve the user-visible command function but apply safe modern permission checks where necessary and document any intentional security hardening.

## 6. Compatibility and integrations — important distinction

### Core automation compatibility

The original Chamber exposes Forge's `IItemHandler` capability on its sides and documents that as the automation interface. In 1.18.2, AE2 ME Storage Bus and Refined Storage External Storage can interact through the Forge item-handler capability when configured to access the Chamber's side. This generic capability is the key storage-system bridge; it does not require the core mod to link against AE2 or RS classes.

Therefore:
- **Applied Energistics 2** is a supported use case through the generic item-handler contract, not a mandatory core dependency.
- **Refined Storage** is also a generic capability use case. The original 1.12.2 build contains only commented-out Refined Storage Maven/dependency lines; no active Refined Storage adapter or RS API import was found in the audited Java tree. Do not claim an original dedicated RS integration.
- The 1.18.2 test pack may include AE2 and/or RS to validate real storage-network interoperability, but their presence is a test environment choice, not a required dependency of Equivalent Integrations.

### Optional/legacy integrations found upstream

- **Better Builders Wands**: an actual conditional adapter registers a tablet container handler when the mod is loaded. Port only if a compatible 1.18.2 release/API exists; keep optional and isolated.
- **ProjectEX**: an optional wrapper is selected when ProjectEX is loaded. Verify whether its alternate EMC provider semantics are still applicable to a 1.18.2 counterpart; do not hard-depend on it.
- **CommonCapabilities**: a slotless-item-handler adapter class exists, but its registration method is not called by the audited `MainCompatHandler.registerAll()`. Treat as dormant/incomplete upstream code until proven otherwise; the normal Forge IItemHandler remains the documented core interface.
- **Hwyla / The One Probe**: old build references and base-block tooltip interfaces exist via Mike's Mods Library. Optional display integrations only; never required for core operation.
- **JEI**: used as an optional recipe-viewer/API dependency through the library; not a core requirement of Equivalent Integrations. Refined Storage's optional JEI integration is separate.

## 7. Resource and visual parity

Preserve all original blocks/items, crafting recipes, localization, GUI backgrounds and layouts, generator controls, Chamber/Disassembler differences, Conjuration Assembler 16-color animated item states, model overrides and textures. Assets already copied to the target still require runtime comparison at multiple GUI scales and verification that every original registered item/block resolves to the intended model/texture.

## 8. Current target-port audit snapshot

This is a snapshot, not a release certification:
- The target registers Chamber, Disassembler, Generator, their block entities/menus, core items and recipes.
- The target has ProjectE valuation, EMC service/offline SavedData, a virtual item handler, generator FE implementation, machine filters and an Assembler item/menu/renderer.
- The target does not declare Mike's Mods Library; the migration strategy is to replace the old library with native 1.18.2/Forge implementations. Verify no legacy behavior was lost in the process.
- The target currently lacks confirmed parity for several upstream functions: cleanup/cache-dump commands, slotless CommonCapabilities adapter (if considered in scope), optional BBW adapter (only if a target version exists), ProjectEX wrapper (only if a target version exists), and complete source/runtime parity tests.
- Existing code/build success is not evidence that EMC transaction edge cases, offline balance reconciliation, machine automation, or AE2/RS network interactions are correct.

## 9. Release acceptance checklist

- [ ] Two owners retain independent knowledge and EMC.
- [ ] Online/offline balance transitions, logout/login and server restart neither lose nor duplicate EMC.
- [ ] Concurrent automation insertion/extraction is atomic and respects simulation calls.
- [ ] Chamber virtual inventory shows only affordable known items and updates after learning/EMC changes.
- [ ] Disassembler imports only, with the original learning-mode distinction.
- [ ] Chamber catalyst thresholds and filters match upstream.
- [ ] Generator FE output, catalyst tiers, multiplier, buffering and refunds match upstream.
- [ ] Assembler filter, pickup, block-use, color, owner and refund behavior match upstream.
- [ ] All original recipes, blocks, items, GUIs, localization, models and textures are present.
- [ ] Commands and config behavior are preserved or intentional hardening is documented.
- [ ] AE2 ME Storage Bus and RS External Storage can insert/extract from the correct Chamber side in actual 1.18.2 worlds.
- [ ] Dedicated server and client launch; save/reload, chunk unload/reload and dimension transitions are tested.
- [ ] Optional adapters are isolated and tested only against compatible 1.18.2 mod versions.
