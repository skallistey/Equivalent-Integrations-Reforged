# Changelog

## 1.0.1-beta — Minecraft 1.18.2 / Forge

### Fixed
- Removed `TransmutationInventory` construction from AE2 storage requests to avoid accessing ProjectE player capabilities from an invalid storage-bus context.
- Added guarded access to ProjectE knowledge capabilities when they are temporarily unavailable.
- Improved handling of EMC stored in Klein Stars during virtual inventory transactions.
- Added synchronization for EMC changes, learned-item knowledge and the ProjectE EMC scoreboard.

### Performance
- Kept the learned-item index cached and retryable when ProjectE knowledge data is not yet available.
- Read the EMC balance from ProjectE directly instead of maintaining a separate balance cache.

### Compatibility
- Updated the ProjectE-backed virtual inventory adapter for safer interaction with AE2 storage requests.
- Preserved optional compatibility with AE2 and Refined Storage through Forge item-handler capabilities.

## 1.0-beta — Minecraft 1.18.2 / Forge

First public beta of the 1.18.2 port.

- Transmutation Chamber exposes ProjectE-backed virtual EMC storage to Forge item-handler integrations.
- ProjectE is the authoritative source for player knowledge, EMC valuation, available EMC and EMC transactions.
- Optional compatibility with AE2 ME Storage Bus and Refined Storage External Storage through Forge capabilities.
- Transmutation Disassembler, Generator and Conjuration Assembler.
- Soulbound Talisman, Alchemical Algorithms and Efficiency Catalyst.
- Recipes, localized item/block descriptions and machine interfaces.
- Beta status: gameplay and compatibility testing is ongoing. Report issues with logs and reproduction steps.
