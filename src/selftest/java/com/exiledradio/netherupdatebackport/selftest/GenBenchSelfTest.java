package com.exiledradio.netherupdatebackport.selftest;

import com.exiledradio.netherupdatebackport.NetherUpdateBackport;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.ChunkGeneratorEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Timings for the performance stream, run only when asked by name ({@code -Pselftest=genbench}), never with
 * {@code all}. In one process, so other load on the machine hits every number alike:
 * <ul>
 *   <li>terrain: {@code generateChunk} of fresh nether chunks (no population, nothing kept), and the part of it spent
 *       in ReplaceBiomeBlocks handlers (this mod's {@code NetherSurfaces}), measured between a highest- and a
 *       lowest-priority listener;</li>
 *   <li>repellent: the piglin repellent scan (1.16's 17x9x17 box) over the same terrain.</li>
 * </ul>
 * Logs {@code SELFTEST genbench ...} lines; compare runs from before and after a change.
 */
public final class GenBenchSelfTest implements SelfTest {

    private long eventStart;
    private long eventTotal;

    @Override
    public String name() {
        return "genbench";
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void first(ChunkGeneratorEvent.ReplaceBiomeBlocks e) {
        this.eventStart = System.nanoTime();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void last(ChunkGeneratorEvent.ReplaceBiomeBlocks e) {
        this.eventTotal += System.nanoTime() - this.eventStart;
    }

    @Override
    public void run(Check c) throws Exception {
        String asked = System.getProperty(NetherUpdateBackport.MOD_ID + ".selftest", "");
        if (!java.util.Arrays.asList(asked.split(",")).contains("genbench")) {
            return;
        }
        WorldServer nether = c.world.getMinecraftServer().getWorld(-1);
        IChunkGenerator gen = ((ChunkProviderServer) nether.getChunkProvider()).chunkGenerator;
        MinecraftForge.TERRAIN_GEN_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(this);
        try {
            for (int round = 0; round < 4; round++) {
                this.eventTotal = 0;
                int n = round == 0 ? 400 : 1500;
                long t0 = System.nanoTime();
                for (int i = 0; i < n; i++) {
                    gen.generateChunk(-2000 + round * 100 + i % 40, 3000 + i / 40);
                }
                long t = System.nanoTime() - t0;
                NetherUpdateBackport.LOGGER.info("SELFTEST genbench terrain round {}: {} chunks, {} us/chunk, of which surfaces event {} us/chunk",
                        round, n, t / 1000 / n, this.eventTotal / 1000 / n);
            }
        } finally {
            MinecraftForge.TERRAIN_GEN_BUS.unregister(this);
            MinecraftForge.EVENT_BUS.unregister(this);
        }
        // The repellent scan, on loaded terrain: generate a small area, then scan from its middle many times.
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
                nether.getChunkProvider().provideChunk(-3000 + x, -3000 + z);
            }
        }
        BlockPos at = new BlockPos(-3000 * 16 + 32, 40, -3000 * 16 + 32);
        int found = 0;
        for (int round = 0; round < 4; round++) {
            long t0 = System.nanoTime();
            int n = 4000;
            for (int i = 0; i < n; i++) {
                found += com.exiledradio.netherupdatebackport.piglin.PiglinTasks.findNearestRepellent(nether, at.up(i % 40)) == null ? 0 : 1;
            }
            NetherUpdateBackport.LOGGER.info("SELFTEST genbench repellent round {}: {} scans, {} us/scan", round, n, (System.nanoTime() - t0) / 1000 / n);
        }
        c.ok(found >= 0, "genbench ran");
    }
}
