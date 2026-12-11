package com.exiledradio.netherupdatebackport.selftest;

import com.exiledradio.backportcore.ownership.BlockOwnership;
import com.exiledradio.backportcore.structure.ModernPalette;
import com.exiledradio.netherupdatebackport.common.Owners;
import com.exiledradio.netherupdatebackport.fungus.BlockNetherPlant;
import com.exiledradio.netherupdatebackport.fungus.BlockNetherVines;
import com.exiledradio.netherupdatebackport.fungus.BlockPottedPlant;
import com.exiledradio.netherupdatebackport.fungus.FungusContent;
import com.exiledradio.netherupdatebackport.fungus.HugeFungus;
import com.exiledradio.netherupdatebackport.fungus.NetherSigns;
import com.exiledradio.netherupdatebackport.fungus.NetherWood;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.oredict.OreDictionary;

import java.util.Random;

/** Stream F: crimson and warped. */
public final class FungusSelfTest implements SelfTest {

    private static final org.apache.logging.log4j.Logger LOG = com.exiledradio.netherupdatebackport.NetherUpdateBackport.LOGGER;
    private static final String MOD_ID = com.exiledradio.netherupdatebackport.NetherUpdateBackport.MOD_ID;
    private static final BlockPos PACK_AT = new BlockPos(-24000, 120, 24000);


    @Override
    public String name() {
        return "fungus";
    }

    @Override
    public void run(Check c) throws Exception {
        WorldServer world = c.world;
        for (String name : FungusContent.names()) {
            Block block = Owners.ourBlock(name);
            if (!c.ok(block != null, name + " is registered")) {
                continue;
            }
            boolean noItem = name.endsWith("_double_slab") || name.endsWith("_wall_sign") || name.endsWith("_plant");
            c.eq(!noItem, Owners.ours(name) != null, name + (noItem ? " has no item" : " has an item"));
            for (IBlockState state : block.getBlockState().getValidStates()) {
                int meta = block.getMetaFromState(state);
                c.eq(meta, block.getMetaFromState(block.getStateFromMeta(meta)), name + " metadata round trip " + state);
            }
        }
        hardness(c, "crimson_stem", 2.0F);
        hardness(c, "warped_planks", 2.0F);
        hardness(c, "crimson_door", 3.0F);
        hardness(c, "warped_nylium", 0.4F);
        hardness(c, "shroomlight", 1.0F);
        c.eq(EnumFacing.Axis.Y, FungusContent.stem(NetherWood.CRIMSON).getDefaultState().getValue(BlockRotatedPillar.AXIS),
                "stems stand upright by default (huge fungi use the default)");
        c.eq(15, FungusContent.shroomlight.getDefaultState().getLightValue(world, BlockPos.ORIGIN), "shroomlight gives light 15");

        EntityPlayerMP player = Players.real(world, "fungus");
        player.interactionManager.setGameType(GameType.SURVIVAL);
        Block crimsonNylium = FungusContent.nylium(NetherWood.CRIMSON);
        Block warpedNylium = FungusContent.nylium(NetherWood.WARPED);
        Block crimsonFungus = FungusContent.block("crimson_fungus");

        // Plants on nylium --------------------------------------------------------------------------
        BlockPos area = c.area();
        world.setBlockState(area, crimsonNylium.getDefaultState());
        world.setBlockState(area.east(), Blocks.STONE.getDefaultState());
        c.ok(crimsonFungus.canPlaceBlockAt(world, area.up()), "a fungus can go on nylium");
        c.ok(!crimsonFungus.canPlaceBlockAt(world, area.east().up()), "but not on stone");
        world.setBlockState(area.up(), crimsonFungus.getDefaultState());
        world.notifyNeighborsOfStateChange(area, crimsonNylium, false);
        c.eq(crimsonFungus, world.getBlockState(area.up()).getBlock(), "and stays there");
        c.ok(FungusContent.block("warped_roots").isReplaceable(world, area), "roots report replaceable");

        // Nylium under an opaque block turns to netherrack; it drops netherrack.
        BlockPos covered = area.add(2, 0, 0);
        world.setBlockState(covered, warpedNylium.getDefaultState());
        world.setBlockState(covered.up(), Blocks.STONE.getDefaultState());
        warpedNylium.updateTick(world, covered, world.getBlockState(covered), world.rand);
        c.eq(Blocks.NETHERRACK, world.getBlockState(covered).getBlock(), "nylium under stone becomes netherrack");
        c.eq(Item.getItemFromBlock(Blocks.NETHERRACK), warpedNylium.getItemDropped(warpedNylium.getDefaultState(), world.rand, 0), "nylium drops netherrack");

        // Bone meal ---------------------------------------------------------------------------------
        BlockPos field = c.area();
        c.fill(field.add(0, -1, 0), field.add(10, -1, 10), crimsonNylium.getDefaultState());
        bonemeal(player, world, field.add(5, -1, 5));
        int plants = 0;
        for (BlockPos p : BlockPos.getAllInBox(field, field.add(10, 1, 10))) {
            plants += world.getBlockState(p).getBlock() instanceof BlockNetherPlant ? 1 : 0;
        }
        c.ok(plants > 0, "bone meal on crimson nylium grows plants around it: " + plants);

        BlockPos rack = field.add(0, -1, 12);
        world.setBlockState(rack, Blocks.NETHERRACK.getDefaultState());
        world.setBlockState(rack.east(), warpedNylium.getDefaultState());
        c.ok(bonemeal(player, world, rack), "bone meal on netherrack beside nylium is used");
        c.eq(warpedNylium, world.getBlockState(rack).getBlock(), "and spreads that nylium");
        BlockPos lone = field.add(5, -1, 14);
        world.setBlockState(lone, Blocks.NETHERRACK.getDefaultState());
        c.ok(!bonemeal(player, world, lone), "netherrack with no nylium nearby takes no bone meal");

        // Huge fungi -------------------------------------------------------------------------------
        BlockPos tree = c.area();
        world.setBlockState(tree.down(), crimsonNylium.getDefaultState());
        world.setBlockState(tree, crimsonFungus.getDefaultState());
        c.ok(HugeFungus.place(world, new Random(42), tree, NetherWood.CRIMSON, true), "a huge crimson fungus grows on crimson nylium");
        c.eq(FungusContent.stem(NetherWood.CRIMSON), world.getBlockState(tree).getBlock(), "its stem starts where the fungus was");
        int stem = 0;
        int wart = 0;
        for (BlockPos p : BlockPos.getAllInBox(tree.add(-4, 0, -4), tree.add(4, 30, 4))) {
            Block b = world.getBlockState(p).getBlock();
            stem += b == FungusContent.stem(NetherWood.CRIMSON) ? 1 : 0;
            wart += b == Blocks.NETHER_WART_BLOCK ? 1 : 0;
        }
        c.ok(stem >= 4 && stem <= 26, "a stem 4-26 tall: " + stem);
        c.ok(wart > 5, "and a hat of nether wart blocks: " + wart);
        BlockPos wrong = tree.add(10, 0, 0);
        world.setBlockState(wrong.down(), warpedNylium.getDefaultState());
        c.ok(!HugeFungus.place(world, new Random(1), wrong, NetherWood.CRIMSON, true), "not on the other nylium");
        BlockNetherPlant.Fungus fungusBlock = (BlockNetherPlant.Fungus) crimsonFungus;
        world.setBlockState(wrong, crimsonFungus.getDefaultState());
        c.ok(!fungusBlock.canGrow(world, wrong, world.getBlockState(wrong), false), "a crimson fungus on warped nylium takes no bone meal");
        int hits = 0;
        for (int i = 0; i < 1000; i++) {
            hits += fungusBlock.canUseBonemeal(world, world.rand, tree, crimsonFungus.getDefaultState()) ? 1 : 0;
        }
        c.ok(hits > 340 && hits < 460, "bone meal works 40% of the time: " + hits + "/1000");

        // Vines --------------------------------------------------------------------------------------
        vines(c, world, player);

        // Stripping ----------------------------------------------------------------------------------
        BlockPos log = c.area();
        world.setBlockState(log, FungusContent.stem(NetherWood.WARPED).getDefaultState().withProperty(BlockRotatedPillar.AXIS, EnumFacing.Axis.X));
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        PlayerInteractEvent.RightClickBlock click = new PlayerInteractEvent.RightClickBlock(player, EnumHand.MAIN_HAND, log, EnumFacing.UP, new Vec3d(0.5, 1, 0.5));
        MinecraftForge.EVENT_BUS.post(click);
        c.eq(Owners.ourBlock("stripped_warped_stem"), world.getBlockState(log).getBlock(), "an axe strips a warped stem");
        c.eq(EnumFacing.Axis.X, world.getBlockState(log).getValue(BlockRotatedPillar.AXIS), "keeping its axis");
        c.eq(1, player.getHeldItem(EnumHand.MAIN_HAND).getItemDamage(), "and wears the axe");

        // Potted plants -------------------------------------------------------------------------------
        for (String plant : new String[] {"crimson_fungus", "crimson_roots", "warped_fungus", "warped_roots"}) {
            pot(c, world, player, plant);
        }
        potPack(c, world, "potted_crimson_fungus", "potted_crimson_roots", "potted_warped_fungus", "potted_warped_roots");

        // Wood set ------------------------------------------------------------------------------------
        c.eq(0, TileEntityFurnace.getItemBurnTime(new ItemStack(Owners.ours("crimson_planks"))), "crimson planks are not fuel");
        c.eq(0, TileEntityFurnace.getItemBurnTime(new ItemStack(Owners.ours("warped_slab"))), "nor warped slabs");
        c.eq(300, TileEntityFurnace.getItemBurnTime(new ItemStack(Blocks.PLANKS)), "oak planks still are");
        c.eq(0, Blocks.FIRE.getFlammability(Owners.ourBlock("crimson_planks")), "nether wood never catches fire");
        boolean ore = false;
        for (ItemStack s : OreDictionary.getOres("plankWood")) {
            ore |= s.getItem() == Owners.ours("warped_planks");
        }
        c.ok(ore, "warped planks are plankWood");

        netherLogs(c);

        BlockPos fenceAt = c.area();
        world.setBlockState(fenceAt, Owners.ourBlock("crimson_fence").getDefaultState());
        world.setBlockState(fenceAt.east(), Blocks.OAK_FENCE.getDefaultState());
        world.setBlockState(fenceAt.west(), Owners.ourBlock("warped_fence").getDefaultState());
        IBlockState fence = world.getBlockState(fenceAt).getActualState(world, fenceAt);
        c.ok(fence.getValue(BlockFence.EAST) && fence.getValue(BlockFence.WEST), "a crimson fence joins oak and warped fences");

        BlockPos doorAt = fenceAt.add(4, -1, 0);
        place(player, Owners.ours("crimson_door"), doorAt, EnumFacing.UP);
        c.eq(Owners.ourBlock("crimson_door"), world.getBlockState(doorAt.up()).getBlock(), "a crimson door is placed");
        c.eq(BlockDoor.EnumDoorHalf.UPPER, world.getBlockState(doorAt.up(2)).getValue(BlockDoor.HALF), "with its upper half");
        c.eq(Owners.ours("crimson_door"), Owners.ourBlock("crimson_door").getItemDropped(world.getBlockState(doorAt.up()), world.rand, 0),
                "and drops itself");

        BlockPos signAt = fenceAt.add(8, -1, 0);
        place(player, Owners.ours("warped_sign"), signAt, EnumFacing.UP);
        c.eq(Owners.ourBlock("warped_sign"), world.getBlockState(signAt.up()).getBlock(), "a warped sign stands on a block");
        c.ok(world.getTileEntity(signAt.up()) instanceof NetherSigns.Tile, "with the nether sign tile");
        c.ok(world.getTileEntity(signAt.up()) instanceof TileEntitySign, "which is a vanilla sign tile");
        world.setBlockState(signAt.add(0, 1, 2), Blocks.STONE.getDefaultState());
        place(player, Owners.ours("warped_sign"), signAt.add(0, 1, 2), EnumFacing.NORTH);
        c.eq(Owners.ourBlock("warped_wall_sign"), world.getBlockState(signAt.add(0, 1, 1)).getBlock(), "and hangs on a side");

        // Recipes -----------------------------------------------------------------------------------
        Recipes.checkAll(c);
        ItemStack none = ItemStack.EMPTY;
        Crafting.expect(c, Crafting.grid(1, 1, new ItemStack(Owners.ours("stripped_crimson_hyphae"))), new ItemStack(Owners.ours("crimson_planks"), 4),
                "any crimson stem or hyphae makes 4 planks");
        ItemStack cp = new ItemStack(Owners.ours("crimson_planks"));
        ItemStack wp = new ItemStack(Owners.ours("warped_planks"));
        ItemStack oak = new ItemStack(Blocks.PLANKS, 1, 2);
        Crafting.expect(c, Crafting.grid(1, 2, cp, wp), new ItemStack(Items.STICK, 4), "crimson and warped planks make sticks");
        Crafting.expect(c, Crafting.grid(2, 2, cp, oak, wp, cp), new ItemStack(Blocks.CRAFTING_TABLE), "mixed with birch they make a crafting table");
        Crafting.expect(c, Crafting.grid(2, 3, cp, cp, cp, cp, cp, cp), new ItemStack(Owners.ours("crimson_door"), 3), "6 planks make 3 doors");
        ItemStack stick = new ItemStack(Items.STICK);
        Crafting.expect(c, Crafting.grid(3, 3, wp, wp, wp, wp, wp, wp, none, stick, none), new ItemStack(Owners.ours("warped_sign"), 3), "3 signs");
        Crafting.expect(c, Crafting.grid(3, 2, cp, cp, cp, cp, cp, cp), new ItemStack(Owners.ours("crimson_trapdoor"), 2), "2 trapdoors, not oak ones");
        Crafting.expect(c, Crafting.grid(1, 1, wp), new ItemStack(Owners.ours("warped_button")), "a warped button, not an oak one");
        Crafting.expect(c, Crafting.grid(2, 1, cp, cp), new ItemStack(Owners.ours("crimson_pressure_plate")), "a crimson pressure plate");
        Crafting.expect(c, Crafting.grid(3, 1, wp, wp, wp), new ItemStack(Owners.ours("warped_slab"), 6), "6 warped slabs");
        ItemStack oakPlanks = new ItemStack(Blocks.PLANKS);
        Crafting.expect(c, Crafting.grid(3, 3, oakPlanks, oakPlanks, oakPlanks, oakPlanks, oakPlanks, oakPlanks, none, stick, none),
                new ItemStack(Items.SIGN, 3), "oak planks still make oak signs");
    }

    /**
     * The potted plants test pack (pottest:potted_plants, a row of stone under today's potted bamboo, crimson fungus,
     * crimson roots, warped fungus, warped roots and poppy) placed with Core's {@code /place template}: each of this
     * mod's pots comes out as its own block, the rest as a real pot, never air. Skipped when the pack is not in
     * config/backportcore/datapacks (it lives outside the repo, as the real-pack tests do).
     */
    private static void potPack(Check c, WorldServer world, String... ours) {
        java.util.List<String> names = java.util.Arrays.asList("potted_bamboo", "potted_crimson_fungus", "potted_crimson_roots",
                "potted_warped_fungus", "potted_warped_roots", "potted_poppy");
        com.exiledradio.backportcore.mcfunction.Engine engine = com.exiledradio.backportcore.mcfunction.Engine.get();
        java.io.InputStream pack = com.exiledradio.backportcore.structure.DataPacks.open("data/pottest/structures/potted_plants.nbt");
        if (pack != null) {
            try {
                pack.close();
            } catch (java.io.IOException ignored) {
                // only looking
            }
        }
        if (engine == null || pack == null) {
            LOG.warn("SELFTEST potpack skipped: the potted plants test pack is not installed");
            return;
        }
        BlockPos at = PACK_AT;
        world.getChunkProvider().provideChunk(at.getX() >> 4, at.getZ() >> 4);
        int placed = engine.run(com.exiledradio.backportcore.mcfunction.Source.server(world.getMinecraftServer()),
                "place template pottest:potted_plants " + at.getX() + " " + at.getY() + " " + at.getZ());
        if (!c.ok(placed == 1, "/place template pottest:potted_plants places the test pack's structure")) {
            return;
        }
        java.util.List<String> mine = java.util.Arrays.asList(ours);
        for (int x = 0; x < names.size(); x++) {
            String name = names.get(x);
            Block got = world.getBlockState(at.add(x, 1, 0)).getBlock();
            if (mine.contains(name)) {
                c.eq(MOD_ID + ":" + name, String.valueOf(got.getRegistryName()), "the pack's minecraft:" + name + " is ours");
            } else {
                c.ok(got != Blocks.AIR && String.valueOf(got.getRegistryName()).matches(".*:(flower_pot|" + name + ")"),
                        "the pack's minecraft:" + name + " is a pot (got " + got.getRegistryName() + ")");
            }
        }
        net.minecraft.tileentity.TileEntity poppy = world.getTileEntity(at.add(5, 1, 0));
        c.ok(poppy instanceof net.minecraft.tileentity.TileEntityFlowerPot
                && ((net.minecraft.tileentity.TileEntityFlowerPot) poppy).getFlowerItemStack().getItem() == Item.getItemFromBlock(Blocks.RED_FLOWER),
                "and its minecraft:potted_poppy is 1.12.2's pot with a poppy");
    }

    /** 1.16's {@code potted_<plant>}: filled from an empty pot, emptied by hand, its drops and its pick block. */
    private static void pot(Check c, WorldServer world, EntityPlayerMP player, String plant) {
        Block potted = Owners.ourBlock("potted_" + plant);
        Item item = Owners.ours(plant);
        if (!c.ok(potted instanceof BlockPottedPlant && item != null, "potted_" + plant + " is registered")) {
            return;
        }
        c.ok(Item.getItemFromBlock(potted) == Items.AIR, "potted_" + plant + " has no item, as in 1.16");
        c.eq(potted, BlockOwnership.block("potted_" + plant), "Core's owner lookup finds potted_" + plant);
        net.minecraft.block.state.IBlockState fromPack = ModernPalette.resolve("minecraft:potted_" + plant).state;
        c.eq(potted, fromPack == null ? null : fromPack.getBlock(),
                "a structure's minecraft:potted_" + plant + " is ours, not an empty pot");

        BlockPos at = c.area();
        world.setBlockState(at, Blocks.FLOWER_POT.getDefaultState());
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item, 2));
        PlayerInteractEvent.RightClickBlock click = new PlayerInteractEvent.RightClickBlock(player, EnumHand.MAIN_HAND, at, EnumFacing.UP, new Vec3d(0.5, 0.4, 0.5));
        MinecraftForge.EVENT_BUS.post(click);
        c.eq(potted, world.getBlockState(at).getBlock(), "right-clicking an empty pot with " + plant + " pots it");
        c.ok(click.isCanceled(), "and the click stops there");
        c.eq(1, player.getHeldItem(EnumHand.MAIN_HAND).getCount(), "using up one " + plant);

        // A full pot ignores a plant that could go in a pot, then gives its plant to an empty hand.
        c.ok(!potted.onBlockActivated(world, at, world.getBlockState(at), player, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.4F, 0.5F),
                "a full pot ignores another " + plant);
        c.eq(potted, world.getBlockState(at).getBlock(), "and keeps its own");
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        c.ok(potted.onBlockActivated(world, at, world.getBlockState(at), player, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.4F, 0.5F),
                "an empty hand takes the " + plant + " out");
        c.eq(item, player.getHeldItem(EnumHand.MAIN_HAND).getItem(), "into the hand");
        c.eq(Blocks.FLOWER_POT, world.getBlockState(at).getBlock(), "leaving an empty pot");

        world.setBlockState(at, potted.getDefaultState());
        c.eq(item, potted.getPickBlock(world.getBlockState(at), null, world, at, player).getItem(), "pick block on potted_" + plant + " gives the " + plant);
        world.destroyBlock(at, true);
        int pots = 0;
        int plants = 0;
        for (net.minecraft.entity.item.EntityItem e : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
                new net.minecraft.util.math.AxisAlignedBB(at).grow(2))) {
            pots += e.getItem().getItem() == Items.FLOWER_POT ? e.getItem().getCount() : 0;
            plants += e.getItem().getItem() == item ? e.getItem().getCount() : 0;
            e.setDead();
        }
        c.eq(1, pots, "potted_" + plant + " drops the pot");
        c.eq(1, plants, "and the " + plant);
    }

    /** Stems and hyphae are logs: 1.16's {@code #logs}, but not {@code #logs_that_burn}. */
    private static void netherLogs(Check c) {
        for (NetherWood w : NetherWood.values()) {
            for (Block log : FungusContent.logs(w)) {
                ItemStack stack = new ItemStack(log);
                c.ok(Crafting.containsItem(OreDictionary.getOres("logWood"), stack), log.getRegistryName() + " is logWood");
                c.ok(FurnaceRecipes.instance().getSmeltingResult(stack).isEmpty(), log.getRegistryName() + " does not smelt into charcoal");
                c.eq(0, TileEntityFurnace.getItemBurnTime(stack), log.getRegistryName() + " is not fuel");
            }
        }
        c.eq(Items.COAL, FurnaceRecipes.instance().getSmeltingResult(new ItemStack(Blocks.LOG)).getItem(), "an oak log still smelts into charcoal");
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack none = ItemStack.EMPTY;
        ItemStack stem = new ItemStack(FungusContent.stem(NetherWood.CRIMSON));
        ItemStack hyphae = new ItemStack(Owners.ours("stripped_warped_hyphae"));
        Crafting.expect(c, Crafting.grid(3, 3, none, stick, none, stick, new ItemStack(Owners.ours("soul_soil")), stick, stem, hyphae, stem),
                new ItemStack(Owners.ours("soul_campfire")), "a soul campfire from crimson stems and warped hyphae");
        // A furnace recipe another mod gives logWood is taken off nether logs once every mod has loaded.
        FurnaceRecipes.instance().addSmeltingRecipe(stem, new ItemStack(Items.COAL, 1, 1), 0.15F);
        FurnaceRecipes.instance().addSmeltingRecipe(new ItemStack(Blocks.LOG, 1, 2), new ItemStack(Items.COAL, 1, 1), 0.15F);
        FungusContent.noCharcoal();
        c.ok(FurnaceRecipes.instance().getSmeltingResult(stem).isEmpty(), "a stem's charcoal recipe from another mod is removed");
        c.eq(Items.COAL, FurnaceRecipes.instance().getSmeltingResult(new ItemStack(Blocks.LOG, 1, 2)).getItem(), "but not a birch log's");
    }

    private static void vines(Check c, WorldServer world, EntityPlayerMP player) {
        BlockNetherVines.Head weeping = FungusContent.weepingVines;
        Block weepingPlant = Owners.ourBlock("weeping_vines_plant");
        BlockPos ceiling = c.area().up(20);
        world.setBlockState(ceiling, Blocks.NETHERRACK.getDefaultState());
        BlockPos tip = ceiling.down();
        c.ok(weeping.canPlaceBlockAt(world, tip), "weeping vines hang from a ceiling");
        c.ok(!weeping.canPlaceBlockAt(world, tip.down(3)), "not from nothing");
        world.setBlockState(tip, weeping.getDefaultState().withProperty(BlockNetherVines.AGE, 0));
        int grown = 0;
        Random rand = new Random(7);
        for (int i = 0; i < 400; i++) {
            BlockPos head = tip;
            while (world.getBlockState(head.down()).getBlock() == weeping || world.getBlockState(head.down()).getBlock() == weepingPlant) {
                head = head.down();
            }
            if (world.getBlockState(head).getBlock() != weeping) {
                break;
            }
            weeping.updateTick(world, head, world.getBlockState(head), rand);
        }
        BlockPos p = tip;
        while (world.getBlockState(p).getBlock() == weeping || world.getBlockState(p).getBlock() == weepingPlant) {
            grown++;
            p = p.down();
        }
        c.ok(grown > 3, "random ticks grow the vine down: " + grown + " blocks");
        c.eq(weeping, world.getBlockState(p.up()).getBlock(), "with a tip at the bottom");
        c.eq(weepingPlant, world.getBlockState(tip).getBlock(), "and body above it");
        c.ok(weeping.isLadder(world.getBlockState(tip), world, tip, player), "vines are climbable");
        world.setBlockToAir(ceiling);
        for (int i = 0; i < 40; i++) {
            world.tickUpdates(true);
        }
        c.ok(world.isAirBlock(tip) && world.isAirBlock(tip.down()), "without its ceiling the vine falls");

        // Bone meal and shears on twisting vines.
        BlockNetherVines.Head twisting = FungusContent.twistingVines;
        BlockPos floor = c.area();
        world.setBlockState(floor, Owners.ourBlock("warped_nylium").getDefaultState());
        world.setBlockState(floor.up(), twisting.getDefaultState().withProperty(BlockNetherVines.AGE, 0));
        bonemeal(player, world, floor.up());
        c.ok(world.getBlockState(floor.up()).getBlock() == Owners.ourBlock("twisting_vines_plant")
                || world.getBlockState(floor.up(2)).getBlock() == twisting || world.getBlockState(floor.up()).getBlock() == twisting,
                "bone meal grows twisting vines upward");
        BlockPos top = floor.up();
        while (world.getBlockState(top.up()).getBlock() == twisting || world.getBlockState(top.up()).getBlock() == Owners.ourBlock("twisting_vines_plant")) {
            top = top.up();
        }
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        twisting.onBlockActivated(world, top, world.getBlockState(top), player, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        c.eq(BlockNetherVines.MAX_AGE, world.getBlockState(top).getValue(BlockNetherVines.AGE).intValue(), "shears on the tip stop its growth");
        IBlockState stopped = world.getBlockState(top);
        twisting.updateTick(world, top, stopped, new Random(0));
        c.ok(world.isAirBlock(top.up()), "a stopped tip does not grow");
    }

    private static boolean bonemeal(EntityPlayerMP player, WorldServer world, BlockPos pos) {
        ItemStack meal = new ItemStack(Items.DYE, 1, 15);
        return ItemDye.applyBonemeal(meal, world, pos, player, EnumHand.MAIN_HAND);
    }

    private static void hardness(Check c, String name, float hardness) {
        c.eq(hardness, Owners.ourBlock(name).getDefaultState().getBlockHardness(c.world, BlockPos.ORIGIN), name + " hardness");
    }

    private static void place(EntityPlayerMP player, Item item, BlockPos on, EnumFacing face) {
        ItemStack stack = new ItemStack(item);
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        stack.getItem().onItemUse(player, player.world, on, EnumHand.MAIN_HAND, face, 0.5F, 0.5F, 0.5F);
    }
}
