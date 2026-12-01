# Architecture

Nether Update Backport: Java Edition 1.16 (the Nether Update, with 1.16.1 to 1.16.5) on Minecraft 1.12.2. The plan
is [docs/PLAN.md](docs/PLAN.md); this file only says where things are.

Code: `src/main/java/com/exiledradio/netherupdatebackport/`. Entry points: `NetherUpdateBackport` (the `@Mod` class)
and `ModConfig` (`config/netherupdatebackport.cfg`).

## Layout

| Class | Path | What it is |
| --- | --- | --- |
| `ModConfig` | `ModConfig.java` | Every config category, one per stream, each with an `enabled` switch |
| `Content` | `common/Content.java` | Registration helpers and item models for every stream |
| `ClientSetup` | `client/ClientSetup.java` | Client init: calls each stream's `client` class; starts the client self-tests |
| `Owners` | `common/Owners.java` | Another stream's item by name (`Owners.ours`), null when that stream is off; other mods' blocks |
| `NetworkHandler` | `network/NetworkHandler.java` | Packets, one id block per stream |
| `LookAndFeel` | `lookfeel/LookAndFeel.java` | 1.16's non-content changes, registered with Core's `presentation` |

Other classes:

- `ConfigMigration.java` (top level): settings renamed between releases, rewritten in the config file from the mod
  constructor, before Forge's first sync. So far 1.2.1's `biomes.overrideOtherMods` -> `biomes.otherMods`.
- `common/GuiHandler`: the mod's screens by id (the smithing table copy's upgrade screen).
- `common/Compat`: soft integrations; today only composting (items handed to Village & Pillage's composter at init).
- `common/FutureMcPairs`: this mod's pairs for Core's Future MC table (stream Fm).
- `common/shape/`: shared slabs, stairs, walls, doors, fences and other shapes for the block streams.
- `common/Sounds`, `Smelting`, `StreamCondition`, `Triggers`, `LootFunctions`, `NetherWoodRecipe`, `AngerGameRules`:
  shared by several streams.

## Features

| Package | What it is | Vanilla version |
| --- | --- | --- |
| `stone` | Blackstone and basalt: blocks, generation, the basalt generator (stream S) | 1.16 |
| `blocks` | Chain, crying obsidian, target, respawn anchor, lodestone and compass, nether gold ore (stream U) | 1.16 |
| `fungus` | Crimson and warped: nylium, fungi, vines, roots, both wood sets, signs (stream F) | 1.16 |
| `soul` | Soul soil, soul fire, torch, lantern, soul campfire (`soul/campfire`), Soul Speed (stream L) | 1.16 |
| `netherite` | Ancient debris, netherite items and armor, fireproof items (stream N) | 1.16 |
| `hoglin` | Hoglins and zoglins (stream H) | 1.16 |
| `piglin` | Piglins, piglin brutes, bartering, the 1.16.5 brain (stream P) | 1.16; brutes 1.16.2 |
| `strider` | Striders and the warped fungus on a stick (stream R) | 1.16 |
| `mobs` | Zombified piglins, neutral-mob anger, other mob changes (stream Z) | 1.16 |
| `music` | Pigstep, the nether's music and biome ambience (stream M) | 1.16 |
| `changes` | Smaller changes and fixes: hoes, lava fog, block sounds, fishing, spawn costs (stream C) | 1.16-1.16.5 |
| `biome` | The four nether biomes, biome source, surfaces, decoration, other mods' nethers (stream V) | 1.16 |
| `structure` | Bastion remnants, ruined portals, nether fossils, their loot (stream X) | 1.16 |
| `worldgen` | `Placement116`: overworld structure placement for Core's table (seed parity) | 1.16.5 |
| `owned` | Copies of Village & Pillage's smithing table, crossbow and lantern, registered only without it (stream Ow) | 1.14; 1.16 smithing screen |
| `babies` | 26.1's baby models for this mod's mobs (Game Drops Backport's request 1), client only | 26.1 |
| `lookfeel` | Panorama, splashes, options, F3 keys (stream Lf) | 1.16-1.16.4 |
| `asm` | The coremod | - |
| `client` | `ClientSetup` | - |
| `common` | Shared registration, shapes, sounds, compat | - |
| `network` | `NetworkHandler` | - |

## What comes from Backport Core

Checked against the imports of `com.exiledradio.backportcore`. Full reference:
[Core's API](https://github.com/ExiledRadio/BackportCore/blob/main/docs/API.md).

- `structure.*`: modern templates, jigsaw pools and pieces, processors, palettes, scattered structures, nether
  structure slots (bastions, ruined portals, fossils).
- `worldgen.*`: `StructurePlacements`, `FlatWorlds`.
- `terrain.*`: `NetherHeights`, `WorldHeights`.
- `locate.*`: `StructureLocate`, `LocateChecks` (`/locate`).
- `presentation.*`: the look system (`Presentation`, `GameVersion`, `Look116`, splashes, panorama, debug keys,
  options, game music); `GameVersion` also gates the baby models.
- `settings.Setting`: the settings screen, from `ModConfig`.
- `ownership.BlockOwnership`: declaring and resolving family blocks.
- `smithing.SmithingUpgrades`: netherite upgrades on the smithing table.
- `waterlog.*`: `Waterloggable`, `Waterlogging`.
- `duplicate.DuplicateBlocks`, `migrate.FutureMcTable`, `migrate.FutureMcConvert`: Future MC pairs.
- `creative.CreativePlacement`: creative tab order.
- `asm.DistortionTransformer`: self-tests only (`LookFeelSelfTest`).

## Moving into Core 1.6.0

- Q1, mob-model/animation library (still testing, Core branch `claude/q1-model-lib`): `babies/client/model`'s
  `ModelPart`, `Cube`, `CubeDeformation`, `CubeListBuilder`, `PartDefinition`, `PartPose`, `MeshDefinition`,
  `LayerDefinition`, `BabyModel` and `HeadedModel` move to Core's `client.model`. `babies/client/BabyModels` stays.
- Q2, coremod helpers (merged into Core `release-1128`; this repo's `claude/q2-asm-helpers` not merged yet):
  `asm/Asm` is deleted; the transformers use Core's `asm.AsmUtil`. This repo has no `PatchCheck`.
- Q3, helpers (merged into Core `release-1128`; this repo's `claude/q3-helpers` not merged yet): `common/Compat`'s
  composter hand-over moves to Core's `compat.Composting` (`Content.COMPOST`), and `common/Compat` is deleted.

## Coremod

`asm/NetherUpdateCore` (sorting index 1001, no MixinBooter), named in the jar's manifest and by
`-Dfml.coreMods.load` in dev runs (`build.gradle`). Four transformers in `asm/`: `PigZombieTransformer`,
`JukeboxTransformer`, `MechanicsTransformer`, `SmallChangesTransformer`, with helpers in `asm/Asm`. Every patch
(P1-P28; P3 and P4 now in Core) is in [docs/PATCHES.md](docs/PATCHES.md).

## Self-tests

Tests live in `src/selftest/java/com/exiledradio/netherupdatebackport/selftest/`, compiled in only when
`-Pselftest` is set (`build.gradle`). The value is `all` or a comma list of test names (`stone`, `blocks`,
`fungus`, `soul`, `netherite`, `hoglins`, `piglins`, `striders`, `mobs`, `music`, `changes`, `biome`,
`structure`, `waterlog`, `futuremc`, `lookfeel`, `locate`, `genhash`, `genbench` ...; see `SelfTestRunner.TESTS`).

    ./gradlew runServer -Pselftest=all
    ./gradlew runServer -Pselftest=piglins,mobs
    ./gradlew runClient -Pselftest=client        # title screen and look (ClientLookFeelTest)
    ./gradlew runClient -Pselftest=babyrender    # baby models with screenshots (ClientBabyRenderTest)
    python tools/check_assets.py                 # after any server run

A test run puts the test classes in the jar, so `./gradlew build` (no `-Pselftest`) comes after the last test run.

- `tools/flat/selftest.sh [default|decoration]`: runs the `flat` group in a fresh superflat world, then restores
  `server.properties`.

## tools/

| Folder / script | What it does |
| --- | --- |
| `assets.py` | Shared helpers for the generators: textures from the 1.18.2 jar, sounds from the 1.18 asset index, lang and sounds.json blocks |
| `building.py` | Blockstates, recipes and smelting ported from modern files, for every generator |
| `check_assets.py` | Checks every block state and item has a model, texture and name, from a self-test's dumps |
| `config_lang.py` | Writes the `en_us.lang` lines for every `@Config` field and category |
| `stone/`, `blocks/`, `fungus/`, `soul/`, `netherite/`, `hoglin/`, `piglin/`, `strider/`, `mobs/`, `music/`, `changes/`, `biome/` | Each stream's asset generator (`generate.py`) |
| `structure/` | `generate.py`: 1.16.5's structure templates, pools, processor lists and loot; `oracle/StructureOracle.java`: vanilla 1.16.5's answers for the structure self-test |
| `owned/copy_from_owner.py` | The owner copies' assets, taken from Village & Pillage |
| `babies/models.py` | 26.1's baby textures from the 26.3 client jar |
| `futuremc/states.py` | Writes `migration/futuremc_states.json` from Future MC 0.2.21's jar |
| `flat/selftest.sh` | Superflat self-test runner (see Self-tests) |
| `lang/` | `build_langs.py` (the family's 18 languages), `vanilla_keys.py`, `vanilla_text.py` |

## docs/

Plain Markdown: hand-written plans, API notes, patch notes and checklists, read on GitHub and in the editor and
diffed with the code. Nothing is generated.

- [PLAN.md](docs/PLAN.md): scope, streams, decisions, shared rules.
- [PATCHES.md](docs/PATCHES.md): every coremod patch, and candidates.
- [streams/](docs/streams/): one file per stream: changelog, how it works, tested, not tested.
- [CORE_REQUESTS.md](docs/CORE_REQUESTS.md): what this mod asked of Backport Core.
- [CREATIVE_TABS.md](docs/CREATIVE_TABS.md): where each item goes in the creative tabs.
- [IN_GAME_CHECKLIST.md](docs/IN_GAME_CHECKLIST.md): what only a person in a real game can confirm.
- [curseforge/](docs/curseforge/): the CurseForge description, changelog and screenshot scenes.
