# Uncrafter 2

A block that breaks crafted items back into their ingredients. Items with several recipes or
interchangeable materials (any planks, any stone) let the player pick what they get back.

## Download

Get the mod from the [Releases](../../releases) page. Every release is built automatically by
GitHub Actions from the source code of its tag, and lists SHA-256 checksums of the jars.

| File | Loader | Minecraft |
|---|---|---|
| `uncrafter_2-neoforge-1.21.1-<version>.jar` | NeoForge 21.1+ | 1.21.1 |
| `uncrafter_2-fabric-1.21.1-<version>.jar` | Fabric Loader + Fabric API | 1.21.1 |
| `uncrafter_2-forge-1.21.1-<version>.jar` | Forge 52+ | 1.21.1 |

JEI is optional; with it installed, every uncrafting recipe is shown in JEI.

## Config

| Option | Default | Meaning |
|---|---|---|
| `uncrafterXpLevels` | 0 | Experience levels one uncraft costs |
| `ingredientLossPercent` | 0 | Chance that a taken ingredient is lost |
| `allowDamagedItems` | true | Damaged tools and armor can be uncrafted, giving fewer ingredients |
| `allowMaterialChoice` | true | Players choose the material when a recipe accepts several items |
| `blacklist` | empty | Item ids that can never be uncrafted |

NeoForge: `config/uncrafter_2-common.toml`. Fabric and Forge: `config/uncrafter_2.properties`.

## Project layout

| Folder | Contents |
|---|---|
| `common/` | All mod logic, screens, JEI plugin, textures, translations, recipes. Compiled against plain Minecraft. |
| `neoforge/` | NeoForge entry point, registration, config and client setup. |
| `fabric/` | Fabric entry point, registration and client setup. |
| `forge/` | Forge entry point, registration and client setup. |

Loader modules talk to `common` through `Registrar` and `UncrafterConfig` in `org.pingg.uncrafter_2.platform`.

## Building

```
./gradlew buildAll               # every enabled loader, jars in dist/
./gradlew :neoforge:runClient    # start the game with NeoForge
./gradlew :fabric:runClient      # start the game with Fabric
```

IntelliJ shows the same commands as run configurations: *Build all loaders*, *Build NeoForge*,
*Build Fabric*, *Run NeoForge client*, *Run Fabric client*.

`enabled_loaders` in `gradle.properties` picks the loaders to build. Forge is off by default:
add `forge` once `forge/build.gradle` has been checked against the official 1.21.1 MDK.

## Releasing

1. Set `mod_version` in `gradle.properties` and add the changes to `CHANGELOG.md`.
2. Run `release.bat`. It builds everything, commits, pushes the branch and pushes a tag
   `v<mod_version>+<minecraft_version>`, for example `v1.7.0+1.21.1`.
3. GitHub Actions builds every loader from that tag and publishes the release with checksums.
   A tag that does not match `gradle.properties` fails the release.

`build-all.bat` builds every enabled loader into `dist/`. `build-forge.bat` builds only Forge,
so a Forge problem never blocks the NeoForge and Fabric builds.

## Other Minecraft versions

Each Minecraft version lives on its own branch (`1.21.1`, `1.21.11`, ...), with `main` following
the newest one. A fix is made on one branch and cherry-picked to the others.

## License

Apache-2.0, see `LICENSE`.
