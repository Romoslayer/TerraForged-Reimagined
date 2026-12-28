# TerraForged Reimagined

An unofficial port of [TerraForged](https://www.curseforge.com/minecraft/mc-mods/terraforged) to
**Minecraft 1.21.1**, for **Fabric**, **NeoForge** and **Forge**. (The `main` branch is Minecraft 26.2.) It
replaces the overworld generator with large-scale, erosion-shaped landscapes: continents, mountain
ranges, river networks and climate-driven biome placement.

## Original mod and credit

This is a port of **TerraForged**, created by the TerraForged team: **dags** (dagsu on CurseForge,
author) and **Won-Ton** (won_ton_ on CurseForge, contributor).

- Original mod: [TerraForged on CurseForge](https://www.curseforge.com/minecraft/mc-mods/terraforged)
- Original source code: [TerraForged/TerraForged](https://github.com/TerraForged/TerraForged)

TerraForged's terrain, erosion, river and climate systems are their design and their code. This project
carries them to current Minecraft versions and to Fabric, NeoForge and Forge. The original is no longer
updated; its last release is for Minecraft 1.18.2 on Forge. This port is unofficial and is not affiliated
with or endorsed by the TerraForged team, so please report problems with it here rather than to them.

## Download

[TerraForged Reimagined on CurseForge](https://www.curseforge.com/minecraft/mc-mods/terraforged-reimagined).
This is a **beta**: please report problems in [Issues](https://github.com/Romoslayer/TerraForged-Reimagined/issues)
with your seed, the coordinates, and your mod list.

## Requirements

- Minecraft 1.21.1 and Java 21
- **Fabric:** Fabric Loader 0.16 or newer, and Fabric API
- **NeoForge:** NeoForge 21.1
- **Forge:** Forge 52 (Minecraft Forge for 1.21.1)

All three loaders generate the same world. Other Minecraft versions have their own branches: `main` (26.2),
`26.3`, `26.4` and `1.20.1`; CurseForge has files for each.

## Usage

Choose the **TerraForged** world type on the create-world screen. **Customize** opens the settings
screen, with pages for world, climate, terrain, rivers, filters, structures and miscellaneous options,
a preview map, and built-in and user presets. Settings are saved with the world.

## Dedicated servers

Install the mod on the server **before the server first creates its world**, then start it. New worlds are
TerraForged worlds: there is nothing to set in `server.properties`. On that first start the mod copies its
datapack into the new world (`world/datapacks/TerraForged-v0.2.zip`) and the server loads it, the same
datapack the create-world screen puts into a single-player world. A world created in single-player can also
be copied to the server as it is.

This applies when `level-type` is `minecraft:normal`, the value Minecraft writes there itself. (Before
0.4.5 it had to be set to `terraforged\:normal`, which still works.) Any other `level-type`, such as flat or
another mod's, is used as it is.

### Vanilla worlds with the mod installed

To have `minecraft:normal` mean vanilla terrain again, set this in
`config/terraforged/dedicated_server.properties` before the world is created:

```
terraforged-by-default=false
```

The first server start writes that file, but creates the world too. To set it before then, create the file
yourself with that one line.

### Presets

`terraforged:normal` is TerraForged's only world type; its settings come from a **preset**. A server's new
world uses the preset named in the server's `config/terraforged/default_preset.txt`, and Default if there is
none. To use another, create that file with the preset's name on one line before the first start:

```
Huge Biomes
```

The built-in presets are Default, Beautiful, Huge Biomes, Lite and Vanilla-ish (their full names start
with "TerraForged - ", which can be left out; case does not matter). For your own settings, save a preset
from the Customize screen in single-player and copy its file from your game's `config/terraforged/presets`
folder to the server's. Every server start writes `default_preset.txt` with these notes if it does not
exist yet. It is the same file single-player's "Set As Default" writes.

### Existing worlds

The level-type, the off switch and the preset are only read when a world is created: an existing world keeps
the world type and settings it was made with. To switch a server to TerraForged or to another preset, delete
its world folder (`world`, unless `level-name` says otherwise) or set a new `level-name`, then start it.

Worlds set up by hand for 0.4.2 and older keep working as they are. If a new world already has the datapack
copied in by hand, the mod leaves it and does not add a second copy.

## Compatibility

- **Overworld only.** The Nether and the End are vanilla.
- **Biome mods work.** Biomes added by other mods are picked up from the biome registry and placed by
  climate, alongside vanilla's.
- **Terralith works**, on every supported version and loader, as a mod (with or without Lithostitched) or
  as a datapack: its biomes, their surfaces and its structures appear in TerraForged worlds, while the
  terrain shape stays TerraForged's. Terralith's datapack form defines its own overworld; since 0.4.3 that no
  longer replaces a TerraForged world's terrain.
- **Terrain-shaping mods have no effect.** Mods that change vanilla's noise settings or density
  functions are never consulted, because TerraForged computes its own heightmap.
- **Updating the mod can change generation.** Chunks generated by a newer version may not line up with
  chunks from an older one, so start a fresh world when you can.

## How this differs from the original

This port is based on the source code of TerraForged's last development branch (`0.3.x`, written for
Minecraft 1.19 on Forge). The last TerraForged release on CurseForge is 0.3.1-ALPHA-2, for Minecraft
1.18.2.

- **Minecraft versions and loaders.** Runs on Minecraft 26.2 (`main`), 26.3, 26.4, 1.21.1 (this branch) and 1.20.1,
  with Fabric, NeoForge or Forge. The original supports Forge only, up to Minecraft 1.18.2.
- **Rebuilt terrain engine.** The 0.3.x code depended on a library whose source and published builds
  no longer exist. It was rebuilt from a surviving older fork and from the code that calls it. As a
  result, mountains have no valley carving, and erosion droplets are placed differently, so fine erosion
  detail differs. The overall terrain shape is the same.
- **Underground biomes and deeper caves.** Cave biomes such as lush caves, dripstone caves and the deep
  dark are placed in a layer below y=0, so ancient cities can generate. A deep cave pass based on
  vanilla's cave noise fills the depth that newer Minecraft versions added. TerraForged's own cave
  layers are kept.
- **Newer Minecraft content.** Biomes and structures added since Minecraft 1.19, such as cherry groves
  and trial chambers, are part of generation.
- **Settings screen.** A settings screen modelled on TerraForged's 1.16.5 version, with pages for each
  group of options, a preview map, and built-in and user presets. The 0.3.x branch's Customize button
  never worked.
- **Trees.** Forests use vanilla tree placement. TerraForged's own vegetation placement system is
  included but switched off, as it effectively was in the 0.3.x code.
- **Fixes.** Generation bugs found during the port are fixed, including seams at chunk borders, terrain
  that could differ between runs of the same seed, and structures placed at the wrong height or
  undermined by caves.

## Building

```
./gradlew build
```

This builds all three loaders from the same sources: the Fabric jar in `build/libs/`, the NeoForge jar in
`neoforge/build/libs/` and the Forge jar in `forge/build/libs/`. To have each build copied into a
Minecraft instance, set `terraforged.deploy.fabric.1.21.1`, `terraforged.deploy.neoforge.1.21.1` or
`terraforged.deploy.forge.1.21.1` to that instance's `mods` folder in your user-level
`~/.gradle/gradle.properties`.

## Credits

- **[TerraForged](https://www.curseforge.com/minecraft/mc-mods/terraforged)** by dags and Won-Ton
- **Noise2D** by dags, and **Cereal**, both TerraForged libraries included in source form
- **FastNoise** by Jordan Peck, which parts of Noise2D derive from

## License

TerraForged is released under the MIT License (Copyright (c) 2020 TerraForged). This port is released
under the same MIT License and keeps TerraForged's copyright and permission notice unchanged in
[LICENSE](LICENSE), which also ships inside the mod jar. The included Noise2D and FastNoise code keeps
its own notices, in [LICENSE-Noise2D](LICENSE-Noise2D) (Copyright (c) 2018 dags) and
[LICENSE-FastNoise](LICENSE-FastNoise) (Copyright (c) 2017 Jordan Peck), both also in the jar. Cereal
is covered by TerraForged's own notice.
