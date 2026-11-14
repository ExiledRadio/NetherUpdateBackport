# Stream: performance

Branch `nu-perf`. Measured first, then changed only what the measurements showed, and only where generation and
behavior stay exactly as they were.

## What was measured

All on Forge 14.23.5.2860, Java 8, spark 1.6.3 (the build in the user's instance; on Windows it uses the
built-in Java sampler), Backport Core 1.2.0 and Fluidlogged API 3.3.3, seed 12345, on a dedicated test server
(`G:\NetherTest\perf-server`). "Without" is the same server and seed with Nether Update Backport removed. The
machine was shared with other sessions' servers (CPU load 60-80%), so wall-clock numbers move between runs; the
shares and the in-process benchmarks are the numbers to trust.

### The user's own profiles

| profile | what | Nether Update's share of the server thread |
|---|---|---|
| `OmZ541olNu` | Caves & Cliffs overworld, spectator fast flight, 180 s | **0.37%** (ruined portal placement) |
| `teL8cwRMh1` | Caves & Cliffs overworld, spectator fast flight, 180 s | **0.32%** |

In both, the server thread was 91-95% busy, almost all of it generation by the other family mods (Caves & Cliffs
36-40%, Backport Core 17%, Update Aquatic 7%, Tricky Trials 6%, Wild Update 5-7%). Nothing of ours to fix there.

### Nether generation (pregenerate 60 x 60 chunks around 0,0 with Chunk Pregenerator)

| | run 1 | run 2 |
|---|---|---|
| with Nether Update 1.0.0 | 65 s | 59 s |
| without | 48 s | 46 s |

Inclusive share of the server thread that is this mod's code: **10.8% and 9.5%**. Of that:

| | share of the server thread |
|---|---|
| `NetherSurfaces` (1.16 biome surfaces) | 4.9-5.2% |
| `NetherDecorator` (1.16 biome features) | 2.3-2.7% |
| bastions, fossils, ruined portals (our pieces) | ~0.8% |
| `NetherBiomeSource` (the 1.16 biome layout) | ~0.5% |
| blackstone, gold, debris generators | ~0.7% |

The rest of the wall-clock difference is the world doing more with more blocks: more of them to place, light and
save. Backport Core's `ScatteredStructure$Driver.generate` (our structures' placement) adds 1.4-1.6%, which is in
Core. The light repair (`NetherLightRepair`) does not show in generation: it waits until the area is loaded, and a
pregenerator unloads too fast.

Inside `NetherSurfaces` (an in-process timer, `genbench` self-test below), per chunk that has a 1.16 biome:
vanilla's column pass 540-600 us (it replaces vanilla's own `buildSurfaces`, which pays the same: 256 `Random`
calls per column), the 1.16 builders 130-220 us, primer writes 115-190 us, primer reads 80-120 us, the biome lookup
about 60 us, setup about 36 us. Terrain as a whole (`generateChunk`, no population) is about 2.4-3 ms per chunk.

### Ticking (a headless bot player, creative, 40 s to settle and a 60 s profile per spot)

Median tick (ms) and our share of the tick's time (`MinecraftServer.tick`):

| spot | tick, with | tick, without | Nether Update in the tick | of which piglins |
|---|---|---|---|---|
| nether wastes | 1.7 | 1.4 | 10% | 5% |
| warped forest | 1.7 | 1.8 | 14% | 0% (striders 8%) |
| crimson forest | 2.8 | 1.5 | 24% | 19% |
| basalt deltas | 2.4 | 1.3 | 11% | 3% (striders 8%) |
| soul sand valley | 2.0 | 1.4 | 6% | 1% (striders 4%) |
| bastion | 2.5 | 1.5 | 33% | 24% |

(Without the mod the same coordinates are all nether wastes, with only vanilla's mobs.)

Ticks are cheap everywhere (a tick may take 50 ms). The biggest single item was the piglin repellent scan
(`PiglinTasks.findNearestRepellent`, 1.16's 17 x 9 x 17 box around each piglin every 20 ticks): 0.34 s of every
minute in crimson forests and at bastions, and 60% of it was `isRepellentBlock` building a new
`ResourceLocation` for every block it looked at. Strider, hoglin and piglin movement is mostly Fluidlogged API's
collision hook (`PluginEntity$Hooks.doBlockCollisions` building a `ChunkCache` per move), not this mod. The light
repair is 0-8 ms a minute at every spot.

### Nether fast flight (the bot flies east at 30 blocks a second for 120 s, z = 0, from x = -450)

The first ~900 blocks are the pregenerated area (saved chunks being loaded), the rest is new terrain. Of the server
thread's time in `MinecraftServer.tick`:

| | tick time | Nether Update | decorator | light repair | surfaces | piglins |
|---|---|---|---|---|---|---|
| with 1.0.0 | 43.4 s | 16.3 s (37%) | 9.2 s | 3.7 s | 1.8 s | 0.26 s |
| with `nu-perf` (both changes) | 46.4 s | 16.8 s (36%) | 9.5 s | 4.0 s | 1.8 s | 0.18 s |
| without | 38.5 s | - | - | - | - | - |

This is where the mod costs the most, and it is lighting. About 90% of the decorator's time here is 1.12.2's
`World.checkLightFor` for each block a 1.16 feature places into air (basalt columns, fungus hats, deltas), which a
pregenerator never pays because the neighbors are not loaded; the light repair's time is its relighting
(`checkLightFor`), not its scan. About half of every `checkLightFor` is Fluidlogged API's `getRawLight` hook. Both
are left as they are: placing without the light update, or relighting in another order, changes the light values
1.12.2 ends up with, and generation output (block light included) has to stay identical.

## What changed

1.  **Piglin repellent scan** (`PiglinTasks.isRepellentBlock`): compares the block's namespace with the mod id
    instead of building `Content.id("x")` for every block; the hoglin and zoglin ids it compares with per entity are
    made once. Same answers. In-process (`genbench`, 4,000 scans a round, rounds 1-3 of each run): release code
    132-233 us per scan (four runs, mean **177 us**), new code 54-159 us (five runs, mean **86 us**): about **2x
    faster**. In the bastion tick profile the scan went from 324 ms to 88 ms of the minute.

Tried and dropped: writing only the changed blocks in `NetherSurfaces.build` (the probe put the primer writes at
115-190 us per chunk). Alternating runs measured the whole surface hook at 566 us per chunk with it and 604 us
without, inside the run-to-run noise and under 1% of a nether chunk's full cost, so it was not kept.

Nothing else was changed: the other costs are the 1.16 features themselves, ported line for line, and 1.12.2's
lighting of what they place; making those faster would change what they produce.

## Generation is unchanged

`-Pselftest=genhash` (`GenHashSelfTest`, never in a release jar) generates a 16 x 16 grid of nether chunks and a
10 x 10 grid in the overworld in a fixed order on the server thread, runs the light repair, and writes one line per
inner chunk (196 nether, 64 overworld) with a hash of every block state by registry name and meta, the biomes, the
tile entities' NBT, the entities' types and block positions, and the block light. Seeds 12345, 8675309 and
-4530634556500121041, release code (B1) against the new code with both the repellent change and the dropped surface
change (A1, A2), and again for the final code (F):

    seed 12345: A1-A2=0 A1-B1=0 F-B1=0
    seed 8675309: A1-A2=0 A1-B1=0 F-B1=0
    seed -4530634556500121041: A1-A2=0 A1-B1=0 F-B1=0

(0 = no differing chunk lines of 260.) Biome layout and structure starts are untouched by both changes, so seed maps
(Chunkbase) still match.

Two things make raw world comparisons unreliable, and the test works around both:

*   **1.12.2's nether population does not reseed its random.** `ChunkGeneratorHell.populate` keeps using the
    generator's `rand` from wherever the last generated chunk left it, so ore, magma and gravel positions depend on
    the order and pace chunks are generated in. Two pregenerations of the same seed with the release jar differed in
    477 of 3,600 chunks. The test generates in one fixed order with nothing unloading.
*   **Forge orders world generators of equal weight by identity hash.** Our nether gold, ancient debris and blackstone
    generators all register at weight 10; Forge keeps them in a `HashSet` and sorts only by weight, so their order -
    and which of them wins a block they both want - changes from launch to launch. The test pins the order (weight,
    then class name) for itself; the game is left as it is. See the follow-ups.

`-Pselftest=genbench` (`GenBenchSelfTest`) is the in-process timer used above: `generateChunk` of fresh nether
chunks and the time inside ReplaceBiomeBlocks handlers, and the repellent scan.

## Follow-ups (not done here)

*   Give the three nether ore generators distinct weights in 1.16's feature order, so a seed's ores are the same on
    every launch. It changes which output a world gets (today it is one of several, by launch), so it is its own
    change, not a performance one.
*   Backport Core: `ScatteredStructure$Driver.generate` -> `StartRules.of` does a `WeakHashMap` lookup per candidate
    chunk (17 x 17 per structure per populated chunk): 1.4-1.6% of nether generation, 7.7% of the user's overworld
    profile.
*   Fluidlogged API's `doBlockCollisions` hook (a `ChunkCache` per entity move) is most of mob movement in the nether.

## Tools

The test server scripts (`run.sh`, `gen.sh`, `tick.sh`, `fly.sh`, `cmd.sh`, `stop.sh`), the bot (`bot.py`: a
headless 1.12.2 Forge client, offline mode) and the profile reader (`SparkRead.java`, which reads a spark 1.6
`.sparkprofile` or a viewer upload from `https://spark-usercontent.lucko.me/<code>`) are in
`G:\NetherTest\perf-server\tools`.
