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
| `api.fluid` | `FluidStack` / `FluidTank` / `FluidNetwork` |
| `api.world` | `WorldEnvironmentView` (water/lava/weather/sky) |
| `api.combat` | Projectiles, damage listeners, tool damage modifiers |
| `api.food` | Hunger / saturation / potion food components |
| `api.network` | Wireless channels + `StorageNetwork` (MSS-style) |
| `api.worldgen` | Ore / plant / structure feature registration |
| `api.guide` | ItemGroups, researches, player unlock + guide session |
| `bridge.item` | `MinecraftItemBridge` — SlimefunItem ↔ NeoForge Item/Block/MachineBlock |
| `bridge.machine` | `MachineBlock` / `MachineBlockEntity`, server tick + FE/item caps |
| `bridge.inventory` | `MachineInventory`, `LogicalItemStackBridge`, chest GUI open |
| `bridge.multiblock` | Level world view + right-click detection |
| `bridge.energy` | FE (`EnergyHandler`) stubs over `EnergyNetwork` nodes |
| `bridge.command` | `/slimefun items|bindings|groups|researches|unlock|progress|guide` |
| `bridge.world` | `LevelWorldEnvironmentView` |
| `bridge.fluid` | `FluidTankHandler` / `FluidNetworkCapBridge` (Fluid.BLOCK caps) |
| `bridge.combat` | LivingDamage → `CombatRegistry`; `ProjectileSpawner` + NBT tag |
| `bridge.food` | Item finish → `FoodRegistry` effects |
| `bridge.worldgen` | Registry-driven ore/plant features + datapack biome modifiers |
| `bridge.guide` | Research SavedData + chest guide UI |
| `bridge.persistence` | WorldPersistenceHooks ↔ SavedData (barrel/warp) |
| `registry` | `ModItems` / `ModBlocks` / `ModBlockEntities` / `ModFeatureTypes` |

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
- **Guide:** groups/researches + per-player unlock progress (SavedData); `/slimefun guide` opens chest UI.
- **Block menus:** register a `BlockMenuPreset`, place opens a chest-sized GUI; item capability on the BE.
- **Multiblocks:** register a pattern + handler; right-click on the origin block matches and dispatches.
- **Fluids / env:** `PlacedMachineContext.environment()` + Level view; Fluid.BLOCK caps over tanks; per-placement fluid/storage/wireless.
- **Combat / food:** registries + projectile spawn/NBT + NeoForge damage/eat bridges.
- **Networks / worldgen:** wireless transfer helper + storage pools; registry-driven features via datapack biome modifiers.
- **Persistence:** research unlocks + barrel/warp keys mirrored into overworld SavedData.

## Versions

Minecraft **26.3** / NeoForge **26.3.0.119** / Java **25**.
