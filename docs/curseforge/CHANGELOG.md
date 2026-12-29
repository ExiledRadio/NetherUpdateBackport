# 1.5.3

*   Fixed: throwing an ender pearl into an End gateway crashed the world, and it crashed again each time it was opened. Such a world opens again with this version.
*   Needs Backport Core 1.9.1 or later.

# 1.5.2

*   Fixed: crimson and warped forests had only a few huge fungi, and few roots and small fungi. They now grow as thick as in modern Minecraft.
*   Fixed the same way: basalt deltas had too few lava pools and basalt columns.
*   Only newly made land changes. Forests you have already visited stay as they are.
*   Needs Backport Core 1.9.1 or later.

# 1.5.1

*   Fixed: without Village & Pillage Backport, a crossbow's arrow could drop at the shooter's feet instead of flying off. It was only drawn wrong; the real arrow flew on.
*   Needs Backport Core 1.9.1 or later. The sounds are Mojang's files, so they are no longer in this jar: a chat message offers to download them from Mojang's servers.

# 1.5.0

*   Crimson and warped fungus and roots can be planted in flower pots.
*   Data pack advancements can test for target blocks and crossbow shots.
*   With Extra Golems, the netherite golem has Extra Golems' own 1.16 texture.
*   Fixed: an iron golem, wolf, polar bear, enderman or zombified piglin hit right after its kill did not fight back.
*   Fixed: the lantern this mod adds when Village & Pillage Backport is not installed could not be waterlogged.
*   Fixed: the game crashed when a world opened with Soul Fire switched off.
*   Fixed: with Village & Pillage or Buzzy Bees Backport, the soul campfire ignored the campfire's extra and excluded foods.
*   1.16's sounds: rain is heard evenly from all around you, also with Minimal particles. The smallest slimes and magma cubes jump at a higher pitch, small slimes have their own sounds, snow golems throw at a lower pitch, nether brick slabs sound like nether bricks, and portal sounds follow the Ambient slider. Setting: Core's Newer Sounds (on).
*   Needs Backport Core 1.9.0 or later.

# 1.4.2

*   **Nether's Delight Legacy support**: it now runs on this mod's crimson and warped plants, soul soil, blackstone, hoglins, striders and piglin bartering. Before, it stopped the game at startup unless Netherized, Unseen's Nether Backport or Farmer's Future Delight was installed. The netherite machete upgrades on the smithing table, and the campfire works in its blackstone stove recipe.
*   Fixed a server crash (ConcurrentModificationException in PlayerAdvancements) when a world loaded or after `/reload` in large packs. Adding 1.16's animals to Two by Two and blackstone to Stone Age no longer reloads every player's advancements.
*   **Extra Golems**: a netherite golem, built from four netherite blocks and a golem head or pumpkin, as in modern Extra Golems.
*   Fixed: with Future MC installed, the 1.14 crossbow was missing, since this mod stepped aside for Future MC's, which Future MC 0.2.x never adds. It now steps aside only when Future MC's crossbow is on.
*   Fixed: on Cleanroom, or with Buzzy Bees Backport installed, mobs could walk onto magma blocks.
*   Less lag when world generation places blocks next to this mod's blocks.
*   The mod list shows the mod's icon.
*   Needs Backport Core 1.8.0 or later.

# 1.4.0

*   **Nether API support**: with Nether API (and NetherEx or BetterNether on it), the crimson forest, warped forest, soul sand valley and basalt deltas now generate in its Nether, with their surfaces, plants, fog and particles. Nether API keeps the terrain and height, 256-tall included. Before, these biomes silently never generated there. Other mods' biomes no longer get the nether wastes' decoration.
*   Enchantments use current Java's `minecraft:` ids. Items in existing worlds keep their enchantments.
*   Music now uses Mojang's current vanilla audio files, about half the size, same tracks.
*   Sound effects and title panoramas shared with other backports now come from Backport Core, so the jar is smaller. Nothing sounds or looks different.
*   Needs Backport Core 1.7.0 or later.

# 1.3.0

*   **Nether biome weights moved to Backport Core**: set them under the Nether heading in the Biome Weights section at the bottom of Backport Core's Family page, or `biomes.weights` in `config/backportcore.cfg` (`netherupdatebackport:crimson_forest`). Your old `biomes.weights` values are copied over on first start. `biomes.enabled` and `biomes.otherMods` stay here.
*   The jar is now named `Backport-NetherUpdate-1.3.0.jar`. If you install by hand, delete the old `NetherUpdateBackport-*.jar` first, or Forge stops with a duplicate mod error.
*   For mod authors: the coremod helpers, baby models and the composter hand-over use Backport Core's shared code.

Needs Backport Core 1.6.0 or newer.

# 1.2.1

*   **Biomes O' Plenty's nether biomes and the 1.16 nether biomes generate together** in new worlds. Corrupted sands, undergarden, visceral heap, phantasmagoric inferno and fungi forest appear in regions of their own, as Biomes O' Plenty places its nether biomes in newer versions, and keep their own blocks, decoration and mobs. Only Biomes O' Plenty is tested; another mod that replaces the nether gets its nether biomes placed the same way. The `otherMods` setting can keep only the 1.16 biomes (`OURS`) or only the other mod's nether (`THEIRS`). It replaces `overrideOtherMods`; `overrideOtherMods=true` becomes `OURS`.
*   **Existing worlds keep their nether.** A world whose nether was generated before 1.2.1 keeps what it had: Biomes O' Plenty's nether, or only the 1.16 biomes if `overrideOtherMods` was on. Each world saves its choice; `/netherbiomes both|ours|theirs` changes it from the next start.
*   Piglins check for the blocks that scare them off twice as fast.
*   **CraftTweaker**: the soul campfire takes `mods.backport.Campfire` changes. Piglin bartering is a loot table (`netherupdatebackport:gameplay/piglin_bartering`), so LootTweaker changes it.
*   Basalt generators find Backport Core's blue ice (Backport Core 1.5.1).

Needs Backport Core 1.5.1 or newer.

# 1.2.0

*   Fixed: with Pulsar Lighting Engine, a new chunk with a respawn anchor in it could crash the game while it was lit.
*   **Nether stems and hyphae are logs**: crimson and warped stems and hyphae, stripped too, make campfires, soul campfires and smokers, as 1.16's logs do. As in 1.16, they still don't smelt into charcoal and aren't furnace fuel.
*   **Pistons can't move crying obsidian or respawn anchors**, as with obsidian.
*   **Endermen as in 1.16**: one holding a block never despawns, they dodge wither skulls, magma blocks, fire and other harm no mob caused teleport them away, and they never place a block on bedrock, on anything but a full block, or where an item frame or other entity is.
*   **A pig struck by lightning** becomes a zombified piglin of its own age that never despawns. On Peaceful it is only hurt.
*   **Hoglins and zoglins sink in water**, and never despawn on a lead.
*   **Splash water bottles hurt striders.**
*   **Piglins and hoglins turning zombie keep their seat** in a boat, minecart or on another mob.
*   **Targets burn.**
*   **Levitation stops elytra gliding.**
*   **Sneaking players can't get on** pigs, horses, llamas or other mounts.
*   **Snowballs, eggs, ender pearls and potions fly through** grass, flowers, string, cobwebs and open gates.
*   **Blackstone repairs stone tools** on an anvil.
*   **Mushrooms are brown and red on maps.**
*   **1.16's advancement changes**: Two by Two asks for donkeys, mules, hoglins and striders too, Monster Hunter and Monsters Hunted count hoglins, piglins, piglin brutes and zoglins, blackstone counts for Stone Age, and Serious Dedication is the netherite hoe's alone.
*   **XP for advancements**: Cover Me in Debris and Serious Dedication give 100, Hot Tourist Destinations 500, Bullseye 50.
*   **With Tricky Trials Backport, the lodestone takes an iron ingot** instead of a netherite ingot, as in 1.21.5.
*   **Thorns wears its armor by 2** when it hurts the attacker, and not at all when it doesn't.
*   **Ladders and tripwire hooks go on power sources**: targets, observers and redstone blocks.
*   **Repairing items in the crafting grid keeps their curses.**
*   **Creative buckets**: filling an empty bucket or milking a cow keeps the empty bucket and adds the filled one.
*   **You face your bed or respawn anchor** after respawning at it.
*   **Shearing a snow golem drops its carved pumpkin**, with the shearing sound, by hand or from a dispenser.
*   **Parrots imitate hoglins, piglins, piglin brutes and zoglins.**
*   **With a 26.4 backport (Game Drops Backport 1.1.0), a warped fungus on a stick boosts a strider for 7 to 35 seconds**, as in 26.4. Otherwise it is still 7 to 49.
*   With a 26.4 backport, blocks and heads worn by baby piglins and zombified piglins are drawn smaller, as in 26.4.
*   **Grass and mycelium under water turn to dirt**, as since 1.16.

Needs Backport Core 1.5.0 or newer.

# 1.1.3

*   **Lanterns and soul lanterns stand on furniture tables**: MrCrayfish's Furniture Mod and other furniture mods' tables, desks and counters hold them, as any block with a full top does. A lantern goes by the shape of the block's top, as current Java does.

Needs Backport Core 1.4.7 or newer.

# 1.1.2

*   **1.16's look and feel is Backport Core's now**: Entity Distance, Distortion Effects and FOV Effects (with the green nausea overlay), F3 + F4's game mode switcher, F3 + N, the F3 spawn counts and targeted block coordinates, Singleplayer opening Create New World when there is no world, the title and startup logos, the button, check box and Accessibility textures, the multiplayer warning, the splashes and vanilla's 1.16 wording. They work as before, and a later backport installed without this one has them too. Saved option values carry over. The nether panorama and the music stay in this mod.

Needs Backport Core 1.4.7 or newer.

# 1.1.1

*   **With Game Drops Backport, babies get 26.1's models**: baby hoglins, zoglins, striders, piglins and zombified piglins are drawn with their own 26.1 models and textures, baby piglins with their baby armor, helmets and held items. They follow Game Drops Backport's Baby Models setting; without it, they show when Backport Core's look is 26.1 or later, and are 1.16's shrunken adults otherwise.
*   **With Game Drops Backport, piglins love the golden dandelion**: they admire one, pick it up and keep it, as they do the gold they love.

# 1.1.0

Behavior changes from 1.16 to things 1.12.2 already has, and fixes. Each change can be turned off in the Smaller Changes and Mob Changes settings.

*   **Knockback resistance takes its share off every knockback** (netherite armor 10% a piece, hoglins 60%) instead of being a chance to take none.
*   **Mending repairs only damaged items**: XP no longer goes to an undamaged item.
*   **Nether portals link to a portal within 16 blocks on the Nether side** (the overworld side still looks 128 blocks out), so portals built close together in the overworld no longer share one in the Nether.
*   **Flowing lava pushes** mobs, players and items, as flowing water does, faster in the Nether.
*   **Redstone dust**: lone dust is a cross that powers all four sides; use it to make a dot that powers only the block below, and again for a cross. Dust powers every side it points into, corners and junctions too.
*   **Fishing**: treasure only in open water (5x4x5 of water or air around the bobber); lily pads are junk now.
*   **The totem of undying** also gives Fire Resistance for 40 seconds.
*   **Neutral mobs hold a grudge, and forgive**: wolves, endermen, polar bears and iron golems stay angry at whoever hurt them for 20 to 39 seconds after losing them, and the anger is saved with them. A player who dies is forgiven by every one of them nearby, Buzzy Bees Backport's bees included.
*   **Game rules `forgiveDeadPlayers` and `universalAnger`**, on and off by default: with `forgiveDeadPlayers` off, mobs stay angry at a player who died; with `universalAnger` on, a neutral mob, zombified piglin or piglin a player hits is angry at every player nearby.
*   **Mobs riding** a boat, a minecart or another mob never despawn.
*   **Wither skeletons attack piglins** and piglin brutes.
*   **Block sounds**: netherrack, nether bricks, quartz ore, bone blocks, soul sand, nether wart and nether wart blocks sound as in 1.16.
*   **Smaller 1.16 changes**:
    *   Withers can be built on soul soil; wither roses can be planted on it (with Village & Pillage Backport).
    *   Mobs avoid magma blocks when finding their way.
    *   Dispensers put saddles, horse armor, carpets and chests on pigs, striders and tamed horses, donkeys, mules and llamas, and shear mooshrooms and snow golems.
    *   Endermen pick up crimson and warped nylium, fungi and roots, and no longer netherrack.
    *   Hoes take Efficiency, Fortune and Silk Touch at the enchanting table and anvil; compasses take Curse of Vanishing.
    *   Soul sand valleys and warped forests keep their mobs from crowding together.
    *   The cave sound plays after you have spent long enough in the dark, not at random.
    *   Parrots imitate nearby mobs far less often.
    *   Splash and lingering water bottles hurt snow golems.
    *   Skeleton and zombie horses can be put on a lead.
    *   Pistons are harder and a pickaxe breaks them faster.
    *   Walls connect to glass panes and iron bars.
    *   Breaking a furnace gives the experience for what is in its output.
    *   Climbing vines, weeping and twisting vines and scaffolding makes step sounds.
    *   Any burning projectile lights TNT.
    *   Armor stands placed in tall grass or snow leave it where it is.
    *   The End's obsidian platform is rebuilt when any entity comes through, and players arrive in its middle.
    *   Farmland and grass paths suffocate.
    *   Ghasts are heard from 80 blocks, not 160.
    *   Soul campfires throw off their food when put out (not with Caves & Cliffs Backport, as from 1.17).
    *   The strider's saddle sound is quieter, as in current Java.
*   **Superflat worlds get no ruined portals**, with or without decoration, as no superflat preset lists them. The Nether keeps them.
*   **Ruined portals in Caves & Cliffs Backport's 1.18 worlds** start where 1.18 puts them, and underground ones go down to y -49.
*   **Backport Core's Look & Feel switch** turned off gives 1.12.2's look: Singleplayer no longer opens Create New World when there are no worlds, and Entity Distance, Distortion Effects and FOV Effects do nothing while hidden.
*   **Fixed crimson and warped wood recipes taking over other mods' recipes**: grids of only vanilla planks made the vanilla bookshelf or chest instead of another mod's per-wood one. They now need crimson or warped wood in the grid.
*   **Fixed two chains with Trails & Tales Backport** when it loaded first: two chain items and two recipes.

Needs Backport Core 1.3.0 or newer.

# 1.0.0

First release: all of 1.16 Nether Update on 1.12.2. Needs Backport Core 1.1.0 or newer. Fluidlogged API comes through Backport Core and only adds waterlogging.

*   **Four new nether biomes**: crimson forest, warped forest, soul sand valley and basalt deltas; the old nether becomes the nether wastes. Laid out as 1.16 lays them out for the seed. Only newly explored nether chunks get them.
*   **Piglins** with bartering, gold anger, hunting and soul-fire fear; **piglin brutes** in bastions; **hoglins** and **zoglins**; **striders** you can ride with a warped fungus on a stick.
*   **Zombified piglins** replace zombie pigmen, with 1.16's model, sounds and anger rules. Existing worlds and farms keep working.
*   **Bastion remnants** (all four kinds), **ruined portals** in every variant, **nether fossils**. Bastions and fortresses share spots as in 1.16. All found by `/locate structure`.
*   **Netherite**: ancient debris, scrap, ingots, the block, and tools and armor upgraded at the smithing table. Netherite drops never burn and float up through lava. Without Village & Pillage, this mod brings its own smithing table and crossbow.
*   **Blackstone** and its polished, brick, cracked, chiseled and gilded forms; **basalt** and polished basalt, with the basalt generator.
*   **Crimson and warped** nylium, fungi (bone meal grows huge fungi), roots, sprouts, weeping and twisting vines, wart block, shroomlight, and every wood block.
*   **Soul fire**, soul soil, soul torch, soul lantern, soul campfire, and **Soul Speed**.
*   **Chain**, **crying obsidian**, **respawn anchor**, **lodestone** and the lodestone compass, **target**, **nether gold ore**, quartz bricks, cracked and chiseled nether bricks.
*   **Pigstep** in bastion chests; 1.16's nether music and per-biome ambience; music finishes instead of cutting off.
*   Hoes mine leaves, hay and wart blocks faster. Fire Resistance lets you see 5 blocks into lava.
*   The Snout banner pattern, every 1.16 advancement for the content above, and waterlogging where 1.16 has it.
*   1.16's look and feel through Backport Core: the nether panorama, splashes, logo, Mojang Studios loading screen, and the new options.
*   Seed maps set to 1.16 show the nether's biomes and structures where they really are.
*   Worlds that used another mod's chains, soul torches, soul lanterns, soul soil, ancient debris, netherite and Pigstep keep them, converted to this mod's.
*   Every setting is on Backport Core's settings screen, under Mod Options.
*   Eighteen languages.
