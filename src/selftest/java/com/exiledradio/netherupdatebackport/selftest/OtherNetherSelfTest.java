package com.exiledradio.netherupdatebackport.selftest;

import com.exiledradio.backportcore.structure.ScatteredStructure;
import com.exiledradio.backportcore.structure.Structures;
import com.exiledradio.netherupdatebackport.ModConfig;
import com.exiledradio.netherupdatebackport.NetherUpdateBackport;
import com.exiledradio.netherupdatebackport.biome.BiomeContent;
import com.exiledradio.netherupdatebackport.biome.NetherBiomeSource;
import com.exiledradio.netherupdatebackport.biome.NetherBiomes;
import com.exiledradio.netherupdatebackport.biome.NetherMode;
import com.exiledradio.netherupdatebackport.biome.OtherNethers;
import com.exiledradio.netherupdatebackport.biome.WorldProviderNether;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;
import java.util.TreeMap;

/**
 * Another mod's nether (Biomes O' Plenty's) and {@code biomes.otherMods}: BOTH puts its biomes in the 1.16 nether,
 * OURS keeps only 1.16's, THEIRS keeps only its own nether. Run once per setting with Biomes O' Plenty in
 * eclipse/mods; without that mod there is nothing to test.
 *
 * <p>Biomes O' Plenty 7.0.1.2445 asks for Forge 2858 and the dev run is 2847: the copy at
 * {@code G:/VBPTest/devjars/BiomesOPlenty-1.12.2-7.0.1.2445-forge2847.jar} has only that requirement changed. Delete the
 * test world when adding or removing it, and take it out of eclipse/mods afterwards. The world saves its mode
 * ({@link NetherMode}): delete it too before a run with another {@code biomes.otherMods}.
 *
 * <p>BOTH pregenerates a 24 x 24 chunk area across a region border, counts its biomes, checks each column has its own
 * biome's blocks, finds fortresses and bastions, and writes {@code eclipse/othernether-map.png} (each column's floor,
 * in map colors, with region borders) to look at.
 */
public final class OtherNetherSelfTest implements SelfTest {

    private static final String BOP = "biomesoplenty";
    private static final int AREA = 24;

    @Override
    public String name() {
        return "othernether";
    }

    @Override
    public void run(Check c) throws Exception {
        if (!Loader.isModLoaded(BOP) || !BiomeContent.enabled()) {
            c.ok(true, "no Biomes O' Plenty in this run (or biomes off): nothing to test");
            return;
        }
        // This world's mode (saved in it; a new test world takes biomes.otherMods).
        ModConfig.OtherMods mode = NetherMode.current();
        WorldServer nether = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(-1);
        String provider = nether.provider.getClass().getName();
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: mode={} type={} provider={} biomes={} regions={}", mode,
                DimensionManager.getProviderType(-1), provider, nether.getBiomeProvider().getClass().getName(), OtherNethers.regions());

        Map<String, Integer> sparse = sparse(nether);
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: biomes over 81 chunks 128 blocks apart {}", sparse);
        int bop = count(sparse, BOP + ":");
        int ours = count(sparse, NetherUpdateBackport.MOD_ID + ":");

        switch (mode) {
            case THEIRS:
                c.ok(!BiomeContent.providerReplaced(), "THEIRS: the other mod's nether is kept");
                c.ok(provider.startsWith(BOP + "."), "THEIRS: the nether's provider is Biomes O' Plenty's: " + provider);
                c.ok(!NetherBiomes.active(nether), "THEIRS: 1.16's biome source, surfaces and decoration stay out");
                c.ok(bop > 0, "THEIRS: Biomes O' Plenty's nether biomes generate: " + sparse);
                c.eq(0, ours, "THEIRS: none of 1.16's biomes generate");
                NetherUpdateBackport.LOGGER.info("SELFTEST othernether: THEIRS columns with their biome's top or filler block {}",
                        ownBlocks(nether, -12, -12));
                break;
            case OURS:
                c.ok(BiomeContent.providerReplaced() && nether.provider instanceof WorldProviderNether, "OURS: the provider is ours: " + provider);
                c.ok(OtherNethers.regions().isEmpty(), "OURS: no other mod's regions");
                c.ok(ours > 0, "OURS: 1.16's biomes generate: " + sparse);
                c.eq(0, bop, "OURS: no Biomes O' Plenty nether biome generates");
                break;
            default:
                both(c, nether, sparse, bop, ours, provider);
                break;
        }
    }

    private static void both(Check c, WorldServer nether, Map<String, Integer> sparse, int bop, int ours, String provider) throws Exception {
        c.ok(BiomeContent.providerReplaced() && nether.provider instanceof WorldProviderNether, "BOTH: the provider is ours: " + provider);
        c.ok(nether.getBiomeProvider() instanceof NetherBiomeSource, "BOTH: the biome source is 1.16's");
        c.eq(2, OtherNethers.regions().size(), "BOTH: Biomes O' Plenty's common and rare regions, and no other mod's");
        for (String path : new String[] {"corrupted_sands", "undergarden", "visceral_heap", "phantasmagoric_inferno", "fungi_forest"}) {
            c.ok(OtherNethers.isForeign(ForgeRegistries.BIOMES.getValue(new ResourceLocation(BOP, path))), "BOTH: " + path + " is placed");
        }
        c.ok(bop > 0 && ours > 0, "BOTH: both mods' nether biomes generate: " + sparse);
        NetherBiomeSource source = (NetherBiomeSource) nether.getBiomeProvider();

        // Region shares over a wide area (quart columns every 64 blocks).
        int[] regions = new int[OtherNethers.regions().size() + 1];
        for (int qx = -800; qx < 800; qx += 16) {
            for (int qz = -800; qz < 800; qz += 16) {
                regions[source.region(qx, qz)]++;
            }
        }
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: region columns vanilla={} bop common={} bop rare={}", regions[0], regions[1],
                regions.length > 2 ? regions[2] : 0);
        c.ok(regions[0] > 0 && regions[1] > 0 && regions[2] > 0, "BOTH: vanilla's, common and rare regions all appear");

        // A region border: a vanilla column next to a Biomes O' Plenty one, near the origin.
        int bx = 0;
        int bz = 0;
        search:
        for (int r = 0; r < 400; r += 4) {
            for (int q = -r; q <= r; q += 4) {
                if (source.region(q, -r) == 0 && source.region(q, -r + 4) == 1) {
                    bx = q << 2;
                    bz = (-r + 2) << 2;
                    break search;
                }
            }
        }
        int cx0 = (bx >> 4) - AREA / 2;
        int cz0 = (bz >> 4) - AREA / 2;
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: pregenerating chunks {},{} to {},{} across the border at {},{}", cx0, cz0,
                cx0 + AREA - 1, cz0 + AREA - 1, bx, bz);
        for (int dx = -1; dx <= AREA; dx++) {
            for (int dz = -1; dz <= AREA; dz++) {
                nether.getChunkProvider().provideChunk(cx0 + dx, cz0 + dz);
            }
        }

        Map<String, Integer> area = new TreeMap<String, Integer>();
        Map<String, int[]> own = new TreeMap<String, int[]>(); // biome -> {columns with its own blocks, columns}
        int nyliumInBop = 0;
        int bopColumns = 0;
        int fortressBlocks = 0;
        int bastionBlocks = 0;
        Block blackstoneBricks = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(NetherUpdateBackport.MOD_ID, "polished_blackstone_bricks"));
        Block crimsonNylium = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(NetherUpdateBackport.MOD_ID, "crimson_nylium"));
        BufferedImage map = new BufferedImage(AREA * 16, AREA * 16, BufferedImage.TYPE_INT_RGB);
        BufferedImage biomeMap = new BufferedImage(AREA * 16, AREA * 16, BufferedImage.TYPE_INT_RGB);
        Map<Biome, Integer> palette = new java.util.HashMap<Biome, Integer>();
        int[] colors = {0x7A2E2E, 0x5A4632, 0xC81E1E, 0x14A096, 0x8C8C96, 0xE6C832, 0x50C850, 0xB45AC8, 0xF08C3C, 0x3C64DC};
        for (int dx = 0; dx < AREA; dx++) {
            for (int dz = 0; dz < AREA; dz++) {
                Chunk chunk = nether.getChunk(cx0 + dx, cz0 + dz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int wx = ((cx0 + dx) << 4) + x;
                        int wz = ((cz0 + dz) << 4) + z;
                        Biome biome = chunk.getBiome(new BlockPos(x, 64, z), source);
                        String key = String.valueOf(biome.getRegistryName());
                        bump(area, key);
                        boolean foreign = OtherNethers.isForeign(biome);
                        boolean hasOwn = false;
                        boolean nylium = false;
                        int floor = -1;
                        for (int y = 1; y < 127; y++) {
                            IBlockState s = chunk.getBlockState(x, y, z);
                            Block b = s.getBlock();
                            if (b == Blocks.NETHER_BRICK) {
                                fortressBlocks++;
                            } else if (b == blackstoneBricks && b != null) {
                                bastionBlocks++;
                            }
                            nylium |= b == crimsonNylium && b != null;
                            if (foreign) {
                                hasOwn |= s == biome.topBlock || s == biome.fillerBlock;
                            } else if (NetherBiomes.of(biome) == NetherBiomes.Kind.CRIMSON_FOREST) {
                                hasOwn |= b == crimsonNylium;
                            } else {
                                hasOwn = true;
                            }
                            if (y < 100 && s.getMaterial() != Material.AIR && chunk.getBlockState(x, y + 1, z).getMaterial() == Material.AIR) {
                                floor = y;
                            }
                        }
                        if (foreign) {
                            bopColumns++;
                            if (nylium) {
                                nyliumInBop++;
                            }
                        }
                        int[] o = own.get(key);
                        if (o == null) {
                            own.put(key, o = new int[2]);
                        }
                        o[1]++;
                        if (hasOwn) {
                            o[0]++;
                        }
                        int rgb = 0;
                        if (floor >= 0) {
                            MapColor mc = chunk.getBlockState(x, floor, z).getMapColor(nether, new BlockPos(wx, floor, wz));
                            rgb = mc.colorValue;
                        }
                        // Region borders in white, biome borders in grey.
                        int qx = wx >> 2;
                        int qz = wz >> 2;
                        if ((wx & 3) == 0 && source.region(qx, qz) != source.region(qx - 1, qz)
                                || (wz & 3) == 0 && source.region(qx, qz) != source.region(qx, qz - 1)) {
                            rgb = 0xFFFFFF;
                        }
                        map.setRGB(dx * 16 + x, dz * 16 + z, rgb);
                        Integer bc = palette.get(biome);
                        if (bc == null) {
                            palette.put(biome, bc = colors[palette.size() % colors.length]);
                            NetherUpdateBackport.LOGGER.info("SELFTEST othernether: map color {} = {} (top {}, filler {})",
                                    String.format("#%06X", bc), key, biome.topBlock, biome.fillerBlock);
                        }
                        biomeMap.setRGB(dx * 16 + x, dz * 16 + z, rgb == 0xFFFFFF ? 0xFFFFFF : bc);
                    }
                }
            }
        }
        File png = FMLCommonHandler.instance().getMinecraftServerInstance().getFile("othernether-map.png");
        ImageIO.write(map, "png", png);
        ImageIO.write(biomeMap, "png", FMLCommonHandler.instance().getMinecraftServerInstance().getFile("othernether-biomes.png"));
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: pregenerated area biomes {}", area);
        StringBuilder ownLine = new StringBuilder();
        for (Map.Entry<String, int[]> e : own.entrySet()) {
            ownLine.append(e.getKey()).append('=').append(e.getValue()[0]).append('/').append(e.getValue()[1]).append(' ');
            if (e.getKey().startsWith(BOP + ":")) {
                // Biomes O' Plenty's own nether gives each biome's top or filler block in 70-100% of its columns (THEIRS logs it).
                c.ok(e.getValue()[0] * 10 >= e.getValue()[1] * 6, "BOTH: " + e.getKey() + " columns have its own blocks: "
                        + e.getValue()[0] + "/" + e.getValue()[1]);
            } else if (e.getKey().endsWith(":crimson_forest")) {
                // Columns of the lava sea and bare ceiling have no floor to grow nylium on.
                c.ok(e.getValue()[0] * 2 >= e.getValue()[1], "BOTH: crimson forest columns have crimson nylium: "
                        + e.getValue()[0] + "/" + e.getValue()[1]);
            }
        }
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: columns with their own blocks {}", ownLine);
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: Biomes O' Plenty columns {}, with crimson nylium {}; nether bricks {}, "
                + "polished blackstone bricks {}", bopColumns, nyliumInBop, fortressBlocks, bastionBlocks);
        c.ok(count(area, BOP + ":") > 0 && count(area, NetherUpdateBackport.MOD_ID + ":") > 0, "BOTH: the pregenerated area has both: " + area);
        c.ok(nyliumInBop * 50 <= bopColumns, "BOTH: crimson nylium stays out of Biomes O' Plenty's columns (" + nyliumInBop + "/" + bopColumns + ")");

        // Fortresses and bastions: located across a wide area, and in the other mod's biomes too.
        ScatteredStructure bastions = ScatteredStructure.of(nether, Structures.BASTION_REMNANT);
        int bastionStarts = 0;
        int bastionInBop = 0;
        for (int cx = -150; cx < 150; cx++) {
            for (int cz = -150; cz < 150; cz++) {
                if (bastions != null && bastions.startsAt(nether, cx, cz)) {
                    bastionStarts++;
                    if (OtherNethers.isForeign(source.noiseBiome((cx << 2) + 2, (cz << 2) + 2))) {
                        bastionInBop++;
                    }
                }
            }
        }
        int fortresses = 0;
        int fortressInBop = 0;
        java.util.Set<Long> seen = new java.util.HashSet<Long>();
        for (int x = -2000; x <= 2000; x += 1000) {
            for (int z = -2000; z <= 2000; z += 1000) {
                BlockPos f = nether.findNearestStructure("Fortress", new BlockPos(x, 64, z), false);
                if (f != null && seen.add(((long) f.getX() >> 4) << 32 ^ (f.getZ() >> 4))) {
                    fortresses++;
                    if (OtherNethers.isForeign(source.getBiome(f))) {
                        fortressInBop++;
                    }
                }
            }
        }
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: bastion starts in 300x300 chunks {} ({} in Biomes O' Plenty biomes); "
                + "fortresses found {} ({} in Biomes O' Plenty biomes)", bastionStarts, bastionInBop, fortresses, fortressInBop);
        c.ok(bastionStarts > 20 && bastionInBop > 0, "BOTH: bastions start, in Biomes O' Plenty's biomes too: " + bastionStarts + "/" + bastionInBop);
        c.ok(fortresses > 3, "BOTH: fortresses are found: " + fortresses);
    }

    /** Biome -> "columns with the biome's top or filler block / columns", over a pregenerated area. */
    private static Map<String, String> ownBlocks(WorldServer nether, int cx0, int cz0) {
        Map<String, int[]> own = new TreeMap<String, int[]>();
        for (int dx = 0; dx < AREA; dx++) {
            for (int dz = 0; dz < AREA; dz++) {
                Chunk chunk = nether.getChunk(cx0 + dx, cz0 + dz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        Biome biome = chunk.getBiome(new BlockPos(x, 64, z), nether.getBiomeProvider());
                        boolean has = false;
                        for (int y = 1; y < 127 && !has; y++) {
                            IBlockState st = chunk.getBlockState(x, y, z);
                            has = st == biome.topBlock || st == biome.fillerBlock;
                        }
                        String key = String.valueOf(biome.getRegistryName());
                        int[] o = own.get(key);
                        if (o == null) {
                            own.put(key, o = new int[2]);
                        }
                        o[1]++;
                        if (has) {
                            o[0]++;
                        }
                    }
                }
            }
        }
        Map<String, String> out = new TreeMap<String, String>();
        for (Map.Entry<String, int[]> e : own.entrySet()) {
            out.put(e.getKey(), e.getValue()[0] + "/" + e.getValue()[1]);
        }
        return out;
    }

    /** Biomes stored by chunks the generator makes, 81 chunks 128 blocks apart, as registry name -> columns. */
    private static Map<String, Integer> sparse(WorldServer nether) {
        Map<String, Integer> seen = new TreeMap<String, Integer>();
        for (int cx = -40; cx <= 40; cx += 8) {
            for (int cz = -40; cz <= 40; cz += 8) {
                Chunk chunk = nether.getChunkProvider().provideChunk(cx, cz);
                for (int x = 0; x < 16; x += 4) {
                    for (int z = 0; z < 16; z += 4) {
                        bump(seen, String.valueOf(chunk.getBiome(new BlockPos(x, 64, z), nether.getBiomeProvider()).getRegistryName()));
                    }
                }
            }
        }
        return seen;
    }

    private static void bump(Map<String, Integer> m, String key) {
        Integer n = m.get(key);
        m.put(key, n == null ? 1 : n + 1);
    }

    private static int count(Map<String, Integer> m, String prefix) {
        int n = 0;
        for (Map.Entry<String, Integer> e : m.entrySet()) {
            if (e.getKey().startsWith(prefix)) {
                n += e.getValue();
            }
        }
        return n;
    }
}
