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

API foundations (no full item/content port yet):

- Item registry / `SlimefunItem` base
- Recipe registration stubs
- Machine tick scheduler with per-tick budget
- Energy network graph stubs
- Versioned world persistence hooks
- See [ARCHITECTURE.md](ARCHITECTURE.md) for public API surfaces

Gameplay machines, guide, and addon content come in later waves.

## Sibling repos

- [slimefun-addons-neoforge](https://github.com/ImAZEre/slimefun-addons-neoforge)
- [slimefun-resourcepack](https://github.com/ImAZEre/slimefun-resourcepack)

Pylon is out of scope for this project.

## Build

```bash
./gradlew build
```

Requires network access for Gradle, NeoForge, and the Java 25 toolchain (Foojay resolver).
