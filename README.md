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

Minimal compilable scaffold only:

- Gradle + ModDevGradle NeoForge project
- Empty `@Mod` entry class (`Slimefun`)
- `neoforge.mods.toml` metadata

No Slimefun gameplay, API, or addon logic yet.

## Sibling repos

- [slimefun-addons-neoforge](https://github.com/ImAZEre/slimefun-addons-neoforge)
- [slimefun-resourcepack](https://github.com/ImAZEre/slimefun-resourcepack)

Pylon is out of scope for this project.

## Build

```bash
./gradlew build
```

Requires network access for Gradle, NeoForge, and the Java 25 toolchain (Foojay resolver).
