package com.exiledradio.netherupdatebackport.selftest;

import com.exiledradio.netherupdatebackport.ModConfig;
import com.exiledradio.netherupdatebackport.NetherUpdateBackport;
import com.exiledradio.netherupdatebackport.biome.BiomeContent;
import com.exiledradio.netherupdatebackport.biome.NetherBiomeSource;
import com.exiledradio.netherupdatebackport.biome.NetherBiomes;
import com.exiledradio.netherupdatebackport.biome.WorldProviderNether;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;

import java.util.Map;
import java.util.TreeMap;

/**
 * Another mod's nether (Biomes O' Plenty's): with {@code biomes.overrideOtherMods} off it is kept and its biomes
 * generate; with it on, 1.16's nether wins. Run it once with each setting and Biomes O' Plenty in eclipse/mods; without
 * that mod there is nothing to test.
 *
 * <p>Biomes O' Plenty 7.0.1.2445 asks for Forge 2858 and the dev run is 2847: the copy at
 * {@code G:/VBPTest/devjars/BiomesOPlenty-1.12.2-7.0.1.2445-forge2847.jar} has only that requirement changed. Delete the
 * test world when adding or removing it, and take it out of eclipse/mods afterwards.
 */
public final class OtherNetherSelfTest implements SelfTest {

    private static final String BOP = "biomesoplenty";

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
        boolean override = ModConfig.biomes.overrideOtherMods;
        WorldServer nether = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(-1);
        String provider = nether.provider.getClass().getName();
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: override={} type={} provider={} biomes={}", override,
                DimensionManager.getProviderType(-1), provider, nether.getBiomeProvider().getClass().getName());

        // Biomes the generator really gives, from chunks it makes, as namespace -> columns.
        Map<String, Integer> seen = new TreeMap<String, Integer>();
        for (int cx = -40; cx <= 40; cx += 8) {
            for (int cz = -40; cz <= 40; cz += 8) {
                Chunk chunk = nether.getChunkProvider().provideChunk(cx, cz);
                for (int x = 0; x < 16; x += 4) {
                    for (int z = 0; z < 16; z += 4) {
                        Biome b = chunk.getBiome(new BlockPos(x, 64, z), nether.getBiomeProvider());
                        String key = b.getRegistryName() == null ? "?" : b.getRegistryName().toString();
                        Integer n = seen.get(key);
                        seen.put(key, n == null ? 1 : n + 1);
                    }
                }
            }
        }
        NetherUpdateBackport.LOGGER.info("SELFTEST othernether: biomes generated {}", seen);
        int bop = 0;
        int ours = 0;
        for (Map.Entry<String, Integer> e : seen.entrySet()) {
            if (e.getKey().startsWith(BOP + ":")) {
                bop += e.getValue();
            }
            if (e.getKey().startsWith(NetherUpdateBackport.MOD_ID + ":")) {
                ours += e.getValue();
            }
        }

        if (!override) {
            c.ok(!BiomeContent.providerReplaced(), "override off: the other mod's nether is kept");
            c.ok(provider.startsWith(BOP + "."), "override off: the nether's provider is Biomes O' Plenty's: " + provider);
            c.ok(!(nether.getBiomeProvider() instanceof NetherBiomeSource), "override off: the biome source is not 1.16's");
            c.ok(!NetherBiomes.active(nether), "override off: 1.16's surfaces and decoration stay out");
            c.ok(bop > 0, "override off: Biomes O' Plenty's nether biomes generate: " + seen);
            c.eq(0, ours, "override off: none of 1.16's biomes generate");
        } else {
            c.ok(BiomeContent.providerReplaced(), "override on: dimension -1's provider was replaced");
            c.ok(nether.provider instanceof WorldProviderNether, "override on: the nether's provider is ours: " + provider);
            c.ok(nether.getBiomeProvider() instanceof NetherBiomeSource, "override on: the biome source is 1.16's");
            c.ok(ours > 0, "override on: 1.16's biomes generate: " + seen);
            c.eq(0, bop, "override on: no Biomes O' Plenty nether biome generates");
        }
    }
}
