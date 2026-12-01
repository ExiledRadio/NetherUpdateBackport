# Nether Update Backport: screenshots

Taken in the Backport Showcase instance (Prism, world `Backport Showcase`, NetherUpdateBackport-1.0.0.jar). Every scene
is real generated terrain with posed mobs: frozen (no AI), silent, invulnerable, and they stay put. Paste the teleport
command; it puts you on the scene's redstone block with the exact facing. Time and weather don't matter in the nether.
Shaders on, F1 to hide the HUD. Save each as the name below; they get converted to JPEG under 2 MB afterwards.

| # | File | Teleport | In frame |
| --- | --- | --- | --- |
| 1 | `nu-crimson-forest-hoglins` | `/tp @p -41.5 41 52.5 -60 -6` | Crimson forest on the lava-sea shore: a huge crimson fungus with shroomlight and weeping vines, four hoglins with a cub on the nylium, a piglin raising its crossbow at them (piglins hunt hoglins), striders on the lava behind |
| 2 | `nu-warped-forest` | `/tp @p -307.5 68 55.5 -90 -8` | Warped forest: huge warped fungi, twisting vines, a lavafall; two endermen (one carrying warped nylium) and a hoglin turning away from warped fungi, which hoglins avoid |
| 3 | `nu-bastion-piglins` | `/tp @p 225.5 87 46.5 113 4` | A generated bastion remnant rising out of a soul sand valley, lava pouring inside; piglins in front: one looking over a gold ingot (bartering), a brute with a golden axe, one with a crossbow and gold armor, one with a golden sword, a cub |
| 4 | `nu-basalt-deltas` | `/tp @p 141.5 61 233.5 126 -2` | Basalt pillars and blackstone over lava pools, ash falling; magma cubes of three sizes, a strider standing in a pool, a ghast past the opening |
| 5 | `nu-soul-sand-valley` | `/tp @p 146.5 53 28.5 163 -4` | Soul sand valley under a low ceiling with a nether fossil's bone ribs ahead; soul fire on soul soil, a soul campfire, soul lanterns hanging on chains, skeletons by the fossil, a ghast in the haze |
| 6 | `nu-strider-lava` | `/tp @p -21.5 39 52.5 -110 14` | The lava sea off the crimson shore: a strider jockey (zombified piglin with a warped fungus on a stick), a cub riding an adult, a saddled strider, one stranded on the soul sand shivering purple, a ghast over the sea |
| 7 | `nu-netherite` | `/tp @p 16.5 61 0.5 90 8` | A camp on a soul sand ledge: armor stand in full netherite with a netherite sword and axe, ancient debris, a netherite block, a smithing table, a charged respawn anchor and a lodestone, with the cavern and crimson forest behind |
| 8 | `nu-ruined-portal` | `/tp @p 727.5 74 -259.5 162.5 15` (overworld) | A ruined portal generated in an oak forest, its netherrack, magma and gold spread around; untouched worldgen. Morning light (`/time set 1000`) |
| 9 | `nu-settings` | (your own screen) | Backport Core settings screen on the Nether page |

Scenes 1-7 are in the nether, and `/tp` can't cross dimensions in 1.12: first walk through the lit portal at the
overworld spawn (`/tp @p 247.5 64 -28.5 180 0` puts you in front of it), then paste the scene's `/tp`. Its nether end
is at 34 55 -24, behind the netherite camp's camera.

The page header is `nu-warped-forest-2` (the warped forest with the lavafall, from 2026-11-10_19.23.11.png); #1-#4 form the 2x2 biome grid under Biomes; #9 goes at the end, as on the other pages.

## Revamp, 2026-12-01 (REVAMP_PLAN R2, R3, R4, R5)

The dark nether shots were relit and moved closer. A hero shot of the nether's mobs and the missing features were added, along with three GIFs. The drafts were approved on 2026-12-01 and the finals are shot.

* **Where the scenes are built:** a copy of the instance's `Backport Showcase` world at `G:\VBPTest\showcase-vpnu` (Forge 2860, ports 26460/26461, the 1.5.1 jar set with V&P 2.8.2, plus a ShowcaseHelper build with `/sch go <player> <dim> x y z yaw pitch` for crossing dimensions). Start it with `bash G:\VBPTest\showcase-vpnu\tools\start_server.sh`. The instance's own copy of the world does not have these scenes.
* **Scene scripts:** in `tools\scenes`:
  * `nur_light.py <scene> [step] [level]` places Caves & Cliffs' invisible `light` blocks on a grid, in air only.
  * `nur_soul.py`, `nur_warped.py`, `nur_netherite.py`, `nur_strider.py` are the relit scenes.
  * `nur_gate.py` is the hero.
  * `nur_outpost.py` is the respawn anchor room with its chains and lanterns.
  * `nur_zoglin.py`, `nur_target.py` and `nur_debris.py` are the gap scenes.
  * GIFs come from `gif_strider.py`, `gif_anchor.py` and `gif_barter.py`.
* **Finals:** shot with the Backport Showcase shader setup (OptiFine HD U G5, Complementary Reimagined r5.7.1 at its defaults), 1920x1080, FOV 70, from a client joined to the build server, because Backport Showcase carries mods the server doesn't. Stills come from `tools\finals.py <name>`, GIFs from the `gif_*.py` scripts and then `tools\gifmake.py`. The files are in `E:\MincraftModding\Releases\screenshot-scenes\vp-nu-revamp\finals`; none are uploaded yet.
* **Brightness** is `lumcheck.py`'s mean of the final (the gate is 60). Without shaders, the nether scenes stayed around 40-50 even with every air block lit, because soul soil, blackstone and netherrack are dark. Composition did more than extra light: bone blocks, a polished basalt forecourt, lava channels and gold, and less sky in frame.
* **GIFs:** 960 px wide with full frames and no transparency. ffmpeg builds one 256-color palette from all the frames and dithers it, so the colors stay true. Each GIF is 13-14 MB; the user chose quality over size on 2026-12-01. The respawn anchor GIF uses real right-clicks with glowstone, so the hand swings on each refill.

### Stills

| File | Replaces | Camera (x y z yaw pitch) | In frame | Brightness |
| --- | --- | --- | --- | --- |
| `nu-hero-gate` | new (header candidate; or `nu-bastion-piglins` under Structures) | nether 222.3 83.6 45.1 113 6 | A hand-built polished blackstone gate at the bastion: zoglin, piglin, brute, strider in a lava tile and hoglin in a row 6 blocks out, a basalt forecourt between lava channels | 83 |
| `nu-soul-sand-valley` | `nu-soul-sand-valley` (Biomes grid) | nether 145.5 53 23.5 163 7 | The nether fossil's ribs 6 blocks closer, soul fire, a soul campfire, soul lanterns on chains, two skeletons at the fossil | 73 |
| `nu-warped-forest` | `nu-warped-forest` (Biomes grid) | nether -298.5 68 55.5 -90 3 | 9 blocks further in: an enderman carrying warped nylium, a second behind, a hoglin turning away from a warped fungus, the lavafall | 81 |
| `nu-warped-forest-2` | `nu-warped-forest-2` (page header, unless the hero takes it) | nether -298.5 69 51.5 -45 6 | Twisting vines over the nylium, warped fungi, an enderman at the edge | 62 |
| `nu-strider-lava` | `nu-strider-lava` (Mobs) | nether 2.5 33.6 72.5 90 4 | Out on the lava sea, 4-6 blocks off: the strider jockey with its warped fungus on a stick, a cub riding an adult, a saddled strider, lavafalls and ghasts behind | 125 |
| `nu-netherite` | `nu-netherite` (Netherite) | nether 17.0 62.3 -1.8 70 22 | The camp rebuilt: crimson plank deck, shroomlight lamps on crimson stems, the netherite armor stand, debris, a netherite block, the anchor and the lodestone | 78 |
| `nu-respawn-anchor` | new (Blocks) | nether 43.6 59 -34 (aimed at the anchor), glowstone in hand | A nether outpost room: the respawn anchor at two charges beside a chest and a crafting table, lanterns on chains | 83 |
| `nu-chains-lanterns` | new (Blocks) | nether 46.8 59 -31.2 140 -28 | The same room looking up: chains with soul lanterns and lanterns from the stripped crimson beams | 67 |
| `nu-ancient-debris` | new (Netherite) | nether 69.8 14 -37.4 (aimed at the face), diamond pickaxe in hand | A torch-lit branch tunnel at y 14: ancient debris in the face with one already mined out, more in the walls | 70 |
| `nu-piglin-bartering` | new (Mobs) | a frame of the bartering GIF | A piglin on the gate forecourt admiring the gold ingot in its off hand | 105 |
| `nu-zoglin` | new (Mobs) | overworld 726.6 70 -261.8 166 4, time 1500 | An adult and a baby zoglin on the netherrack of the forest ruined portal | 86 |
| `nu-lodestone-compass` | new (Blocks) | overworld 252.0 64 -31.8 (aimed at the lodestone), time 6000 | A lodestone beside the spawn nether portal, the lodestone compass in hand pointing at it | 65 |
| `nu-target-block` | new (Blocks) | overworld 645.2 66 216.6 -112 4, time 4000 | A fletcher's practice range at the village: a target on hay with arrows in it, the redstone lamp beside it lit | 129 |

### GIFs

| File | Where | What happens |
| --- | --- | --- |
| `gifs/nu-strider-lava.gif` | Mobs | A saddled strider walks across the lava sea past the posed striders, its legs swinging |
| `gifs/nu-piglin-bartering.gif` | Mobs | A gold ingot lands by a piglin. It picks it up, admires it and throws out what it traded |
| `gifs/nu-respawn-anchor.gif` | Blocks | Four right-clicks with glowstone charge the anchor from empty to full |

### Found while shooting

* An arrow summoned into the target block stuck in it but did not power it; setting `power=15` does light the lamp. This needs a test with a real bow.
* In the shader-less draft client the lit lamp drew as unlit, but in the shaded final it is lit.
