# Architecture — Slimefun NeoForge core

Public addon surface lives under `io.github.imazere.slimefun.api`.
Gameplay bridges (Minecraft binding) live under `io.github.imazere.slimefun.bridge`.

## Package map

| Package | Responsibility |
| --- | --- |
| `api.item` | `SlimefunItemId`, `SlimefunItem`, `ItemRegistry` |
| `api.recipe` | `RecipeType`, `SlimefunRecipe`, `RecipeRegistry` (stubs) |
| `api.tick` | `TickingMachine`, `TickBudget`, `MachineTickScheduler` |
| `api.energy` | `EnergyNode`, `EnergyNetwork` transfer stubs |
| `api.persistence` | Versioned `WorldPersistenceHooks` / `PersistedPayload` |
| `bridge.item` | `MinecraftItemBridge` — SlimefunItem ↔ NeoForge Item/Block |
| `bridge.energy` | FE (`EnergyHandler`) stubs over `EnergyNetwork` nodes |
| `bridge.command` | `/slimefun items` / `/slimefun bindings` |
| `registry` | `ModItems` / `ModBlocks` deferred registers |

Facade: `SlimefunApi` (from `Slimefun.api()` once the mod is loaded).
Bridges: `Slimefun.getInstance().itemBridge()` / `energyFeBridge()`.

## Design notes

- **API-first:** addons depend on `api.*` types; Minecraft binding goes through `bridge.*`.
- **Item/block bridge:** bind during mod construction into `DeferredRegister`s for the `slimefun` namespace. Sample entries: `slimefun:bridge_marker` (block+item), `slimefun:bridge_dust` (item).
- **Energy FE bridge:** `EnergyNodeHandler` implements NeoForge `EnergyHandler`; `EnergyNetworkFeBridge` caches handlers per node. Default conversion is 1 SF = 1 FE. Block capability registration waits on machine BlockEntities.
- **Tick budget:** machines share a per-tick cost budget with round-robin fairness.
- **Persistence:** payloads carry a schema version (`PersistenceVersion.CURRENT`). Migrations are not implemented — incompatible versions are rejected.
- **Guide:** `/slimefun items` lists the logical registry; `/slimefun bindings` lists Minecraft binds. Full guide UI is later.
- **Not in this cut:** full recipe matching, world BlockEntity wiring, addon content packs.

## Versions

Minecraft **26.3** / NeoForge **26.3.0.119** / Java **25**.
