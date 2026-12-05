# Architecture — Slimefun NeoForge core

Public addon surface lives under `io.github.imazere.slimefun.api`.

## Package map

| Package | Responsibility |
| --- | --- |
| `api.item` | `SlimefunItemId`, `SlimefunItem`, `ItemRegistry` |
| `api.recipe` | `RecipeType`, `SlimefunRecipe`, `RecipeRegistry` (stubs) |
| `api.tick` | `TickingMachine`, `TickBudget`, `MachineTickScheduler` |
| `api.energy` | `EnergyNode`, `EnergyNetwork` transfer stubs |
| `api.persistence` | Versioned `WorldPersistenceHooks` / `PersistedPayload` |

Facade: `SlimefunApi` (from `Slimefun.api()` once the mod is loaded).

## Design notes

- **API-first:** addons depend on these types; Minecraft item/block binding comes in later waves.
- **Tick budget:** machines share a per-tick cost budget with round-robin fairness.
- **Energy:** abstract SF units and an undirected graph; no FE bridge yet.
- **Persistence:** payloads carry a schema version (`PersistenceVersion.CURRENT`). Migrations are not implemented — incompatible versions are rejected.
- **Not in this cut:** guide UI, full recipe matching, world BlockEntity wiring, addon content.

## Versions

Minecraft **26.3** / NeoForge **26.3.0.119** / Java **25**.
