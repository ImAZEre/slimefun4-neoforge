# slimefun4-neoforge

NeoForge port of [Slimefun4](https://github.com/slimefun/slimefun4) (core).

## Versions

| Component | Version |
| --- | --- |
| Minecraft | **26.3** |
| NeoForge | **26.3.0.119** |
| Java toolchain | **25** (required by NeoForge 26.3) |
| Mod id | `slimefun` |
| Display name | Slimefun |
| Group | `io.github.imazere.slimefun` |

MDK layout based on [NeoForgeMDKs/MDK-26.3-ModDevGradle](https://github.com/NeoForgeMDKs/MDK-26.3-ModDevGradle).

## Status

API foundations plus gameplay bridges (no full content pack yet):

- Item registry / `SlimefunItem` base
- Recipe registration stubs
- Machine tick scheduler with per-tick budget (driven by `ServerTickEvent`)
- Energy network graph stubs + FE (`EnergyHandler`) bridge on machine BEs
- World machine place → `MachineBlockEntity` / `WorldMachineTracker` wiring
- Versioned world persistence hooks
- Minecraft Item/Block/Machine binding via `MinecraftItemBridge`
- In-game `/slimefun items` (and `/slimefun bindings`) listing command
- See [ARCHITECTURE.md](ARCHITECTURE.md) for public API and bridge surfaces

BlockMenu GUIs, multiblocks, guide/research UI, and addon content come next.

## Sibling repos

- [slimefun-addons-neoforge](https://github.com/ImAZEre/slimefun-addons-neoforge)
- [slimefun-resourcepack](https://github.com/ImAZEre/slimefun-resourcepack)

Pylon is out of scope for this project.

## Build

```bash
./gradlew build
```

Requires network access for Gradle, NeoForge, and the Java 25 toolchain (Foojay resolver).
