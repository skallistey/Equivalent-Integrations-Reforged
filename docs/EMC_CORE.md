# EMC Core

## Scope

This stage establishes the shared EMC access layer used by the future Chamber,
Disassembler, Generator, and Conjuration Assembler implementations.

The target is Minecraft 1.18.2 / Forge 40.3.0 / ProjectE PE1.0.2.

## Ownership model

- **Online player:** ProjectE is authoritative. Read and mutate the online
  `IKnowledgeProvider`, then call `syncEmc(ServerPlayer)` after a mutation.
- **Offline player:** ProjectE's `ITransmutationProxy#getKnowledgeProviderFor(UUID)`
  returns an immutable provider when the player is offline. It may be read to
  seed a balance, but it must never be mutated.
- **Offline shadow:** `OfflineEmcSavedData` stores writable offline balances in
  overworld SavedData. Balances are decimal strings backed by `BigInteger`, not
  narrowed to long/int.
- **Logout:** snapshot the online ProjectE balance into the offline shadow.
- **Login:** if a shadow exists, apply it to the now-online ProjectE provider,
  sync EMC to the player, then remove the shadow entry.

## Transaction rules

All operations are server-thread confined. `deposit` and `withdraw` are
synchronous operations; `withdraw` checks funds before changing the balance.
Negative amounts and negative balances are rejected. No client packet may
directly choose an EMC balance; future machine packets must validate ownership,
dimension, loaded position, distance, and operation bounds before calling this
service.

## ProjectE API contract

The implementation uses the public 1.18.x API:

- `ProjectEAPI.getTransmutationProxy()`
- `ITransmutationProxy#getKnowledgeProviderFor(UUID)`
- `IKnowledgeProvider#getEmc()` / `setEmc(BigInteger)`
- `IKnowledgeProvider#syncEmc(ServerPlayer)`

The API documents the offline provider as immutable. EMC values use
`BigInteger`. Item EMC valuation will be isolated behind a separate adapter
when the item-based features are implemented.

## Known follow-up

The offline snapshot is deliberately kept separate from ProjectE player data.
Before shipping gameplay that can operate on offline owners, exercise logout,
offline machine transactions, relogin, world save/restart, and concurrent
machine requests in an integration test. If future ProjectE releases change
provider lifecycle semantics, update this bridge rather than individual machines.
