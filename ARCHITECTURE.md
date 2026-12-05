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
| `api.machine` | `MachineDefinition`, `WorldMachineTracker`, place lifecycle |
| `api.inventory` | `BlockMenuPreset`, `BlockMenu`, `LogicalItemStack` |
| `api.multiblock` | Patterns, matcher, interaction handlers |
| `api.persistence` | Versioned `WorldPersistenceHooks` / `PersistedPayload` |
| `bridge.item` | `MinecraftItemBridge` — SlimefunItem ↔ NeoForge Item/Block/MachineBlock |
| `bridge.machine` | `MachineBlock` / `MachineBlockEntity`, server tick + FE/item caps |
| `bridge.inventory` | `MachineInventory`, `LogicalItemStackBridge`, chest GUI open |
| `bridge.multiblock` | Level world view + right-click detection |
| `bridge.energy` | FE (`EnergyHandler`) stubs over `EnergyNetwork` nodes |
| `bridge.command` | `/slimefun items` / `/slimefun bindings` |
| `registry` | `ModItems` / `ModBlocks` / `ModBlockEntities` deferred registers |

Facade: `SlimefunApi` (from `Slimefun.api()` once the mod is loaded).
Bridges: `Slimefun.getInstance().itemBridge()` / `energyFeBridge()`.

## Design notes

- **API-first:** addons depend on `api.*` types; Minecraft binding goes through `bridge.*`.
- **Item/block bridge:** bind during mod construction into `DeferredRegister`s. Use
  `registerBoundMachine` for placeable machines (EntityBlock + shared `slimefun:machine` BE).
- **World machines:** register a `MachineDefinition` (energy +/or logic factory), then bind a
  machine block. On place/chunk-load the BE attaches into `WorldMachineTracker` (energy node +
  ticker). Break/unload detaches. Sample: `slimefun:bridge_generator`.
- **Energy FE bridge:** `EnergyNodeHandler` implements NeoForge `EnergyHandler`; machine BEs
  expose `Capabilities.Energy.BLOCK`. Default conversion is 1 SF = 1 FE.
- **Tick budget:** `ServerTickEvent.Post` runs `MachineTickScheduler.runTick()` once per server tick.
- **Persistence:** payloads carry a schema version (`PersistenceVersion.CURRENT`). Machine BEs
  also persist energy UUID + stored SF on the block entity itself.
- **Guide:** `/slimefun items` lists the logical registry; `/slimefun bindings` lists Minecraft binds. Full guide UI is later.
- **Block menus:** register a `BlockMenuPreset`, place opens a chest-sized GUI; item capability on the BE.
- **Multiblocks:** register a pattern + handler; right-click on the origin block matches and dispatches.
- **Not in this cut:** addon event listeners, research/ItemGroup, full recipe matching.

## Versions

Minecraft **26.3** / NeoForge **26.3.0.119** / Java **25**.
