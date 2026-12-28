# AE2 / Refined Storage interoperability validation

Target environment: Minecraft 1.18.2, Forge 40.3.0, Java 17.
Pinned test mods: ProjectE PE1.0.2, AE2 11.7.6, Refined Storage 1.10.6, JEI 9.7.1.255.

The upstream mod does not ship dedicated AE2 or Refined Storage adapters. The compatibility contract is the Chamber's sided Forge `IItemHandler` capability. Do not add AE2/RS as mandatory dependencies of the core mod.

## Implemented capability contract

- Unsided (`side == null`) item-handler access exposes the machine's real upgrade/talisman inventory.
- Sided access exposes the virtual EMC inventory, and is unavailable until the machine has an owner talisman.
- Chamber: import and export.
- Disassembler: import only; `getStackInSlot` must remain empty and extraction must always return empty.
- The virtual handler has the upstream 64 compatibility slots beyond the dynamic known-item list.
- Unknown-item insertion is valid only when Alchemical Algorithms is installed.
- Simulated insertion/extraction must not change EMC or ProjectE knowledge.
- Real extraction recalculates affordability from the current ProjectE EMC balance before choosing the output count. This avoids stale cache values when AE2/RS performs an operation between the periodic cache checks.
- Each extraction result is capped at the item's normal maximum stack size, as required by Forge's `IItemHandler` contract. Large AE2 requests are serviced through repeated extraction calls; the virtual `getStackInSlot` count may still exceed the normal stack size as Forge permits.
- NBT and damaged-item filters apply to both enumeration and insertion.
- Capability instances are invalidated when ownership changes or the block entity unloads.

## In-game test matrix

Run each network test against a Chamber with a bound talisman. Attach the ME Storage Bus or RS External Storage to a side face (not the top/bottom unless that face is intentionally being tested).

| Test | Setup / action | Expected result |
|---|---|---|
| Capability separation | Query internal inventory unsided; attach storage network to a side | Unsided access sees only talisman/upgrades; sided access sees only virtual inventory |
| Owner required | Remove talisman, leave network attached | Side capability is unavailable; no EMC is exposed |
| Known-item extraction | Teach an item in ProjectE and provide enough EMC | Network sees an affordable stack; extraction consumes the matching EMC |
| Live-balance extraction | Let network cache an item, spend EMC through ProjectE, then request extraction immediately (before 20 ticks) | Request returns only the amount affordable from the new balance; no stale-cache all-or-nothing failure |
| Simulated extraction | Use a network operation that simulates before committing, including a request larger than one item stack | Simulation does not withdraw EMC; the result respects Forge's per-extraction stack-size contract; committed extraction withdraws once |
| Known-item insertion | Insert a ProjectE-valued known item | Item is accepted and its ProjectE sell value, minus efficiency cost, is deposited exactly once |
| Unknown item without Algorithms | Attempt to insert an item absent from knowledge | Network does not advertise it as valid; real insertion returns the item unchanged |
| Unknown item with Algorithms | Install Alchemical Algorithms and insert an unknown valued item | ProjectE learn event is respected; simulation does not teach; committed insertion teaches and deposits EMC once |
| NBT filter | Enable forbid-NBT and attempt an NBT-bearing item | It is neither listed nor accepted |
| Damage filter | Enable forbid-damaged and attempt a damaged tool | Damaged stack is neither listed nor accepted |
| Disassembler extraction | Attach network to Disassembler | No virtual stacks are advertised and extraction is refused |
| Disassembler insertion | Insert known item, then unknown item with/without Algorithms | Known items convert; unknown items only learn with Algorithms |
| Chunk lifecycle | Keep network attached, unload/reload machine chunk | Capability reconnects; no stale invalid LazyOptional remains |
| Owner change | Replace talisman with another owner's bound talisman | Old capability is invalidated; new owner's knowledge and EMC are used |
| Face coverage | Repeat using all six faces | Sided capability is available consistently on all six faces |

## What has and has not been verified

The source-level fixes in the port implement the contract above. A successful Gradle build verifies compilation only; it does not prove ME network or RS network runtime behavior. The in-game matrix must be completed before claiming full AE2/RS compatibility.
