package com.exiledradio.netherupdatebackport.selftest;

import com.exiledradio.netherupdatebackport.NetherUpdateBackport;
import com.exiledradio.netherupdatebackport.biome.NetherLightRepair;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.io.File;
import java.io.PrintWriter;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Generation output fingerprint, for checking that a performance change leaves generation identical.
 *
 * <pre>    ./gradlew runServer -Pselftest=genhash -PdeployDir= -PcoreDeployDir=    (fresh world; seed from server.properties)</pre>
 *
 * Generates a fixed grid of nether chunks (and a smaller one in the overworld) in a fixed order on the server thread,
 * with nothing unloading in between, so the result does not depend on timing: 1.12.2's nether population keeps
 * using the generator's random without reseeding it, so a pregenerator's order and pace change the output. Then it
 * runs the nether light repair over the grid as the game's ticks would, and writes one line per inner chunk to
 * {@code genhash-<seed>.txt}: a hash of every block state (by registry name and meta), the biomes, the tile
 * entities' NBT, the entities' types and block positions, and separately the block light. Compare two files from
 * before and after a change with {@code diff}. Run only when asked by name, not with {@code all}.
 */
public final class GenHashSelfTest implements SelfTest {

    static final int NETHER_SIZE = 14;
    static final int OVERWORLD_SIZE = 8;

    @Override
    public String name() {
        return "genhash";
    }

    @Override
    public void run(Check c) throws Exception {
        String asked = System.getProperty(NetherUpdateBackport.MOD_ID + ".selftest", "");
        if (!java.util.Arrays.asList(asked.split(",")).contains("genhash")) {
            return;
        }
        pinGeneratorOrder();
        WorldServer nether = c.world.getMinecraftServer().getWorld(-1);
        long seed = c.world.getSeed();
        List<String> lines = new ArrayList<String>();
        long t0 = System.nanoTime();
        // Away from spawn and from what other tests generate; the same place for every seed.
        grid(nether, 40, 40, NETHER_SIZE);
        long t1 = System.nanoTime();
        NetherUpdateBackport.LOGGER.info("SELFTEST genhash: {} nether chunks generated in {} ms", (NETHER_SIZE + 2) * (NETHER_SIZE + 2),
                (t1 - t0) / 1000000);
        TickEvent.WorldTickEvent end = new TickEvent.WorldTickEvent(Side.SERVER, TickEvent.Phase.END, nether);
        for (int i = 0; i < 400 && NetherLightRepair.queued(nether) > 0; i++) {
            int before = NetherLightRepair.queued(nether);
            NetherLightRepair.tick(end);
            if (NetherLightRepair.queued(nether) == before) {
                break;
            }
        }
        NetherUpdateBackport.LOGGER.info("SELFTEST genhash: light repair in {} ms", (System.nanoTime() - t1) / 1000000);
        hash(nether, "nether", 40, 40, NETHER_SIZE, lines);
        grid(c.world, 60, 60, OVERWORLD_SIZE);
        hash(c.world, "overworld", 60, 60, OVERWORLD_SIZE, lines);
        File out = c.world.getMinecraftServer().getFile("genhash-" + seed + ".txt");
        PrintWriter w = new PrintWriter(out, "UTF-8");
        for (String l : lines) {
            w.println(l);
        }
        w.close();
        NetherUpdateBackport.LOGGER.info("SELFTEST genhash: {} chunk lines written to {}", lines.size(), out.getAbsolutePath());
        c.ok(!lines.isEmpty(), "genhash wrote its chunk hashes");
    }

    /**
     * Forge runs world generators in weight order, and generators of equal weight in its HashSet's order, which
     * follows identity hash codes and so changes from launch to launch (this mod's gold, debris and blackstone
     * generators share weight 10). For a fingerprint that is the same on every launch, ties are put in class-name
     * order here; the test only, the game is left as it is.
     */
    @SuppressWarnings("unchecked")
    private static void pinGeneratorOrder() throws Exception {
        Class<?> gr = net.minecraftforge.fml.common.registry.GameRegistry.class;
        java.lang.reflect.Field setF = gr.getDeclaredField("worldGenerators");
        java.lang.reflect.Field indexF = gr.getDeclaredField("worldGeneratorIndex");
        java.lang.reflect.Field sortedF = gr.getDeclaredField("sortedGeneratorList");
        setF.setAccessible(true);
        indexF.setAccessible(true);
        sortedF.setAccessible(true);
        final Map<Object, Integer> index = (Map<Object, Integer>) indexF.get(null);
        List<Object> list = new ArrayList<Object>((java.util.Set<Object>) setF.get(null));
        Collections.sort(list, (a, b) -> {
            int w = Integer.compare(index.get(a), index.get(b));
            return w != 0 ? w : a.getClass().getName().compareTo(b.getClass().getName());
        });
        sortedF.set(null, com.google.common.collect.ImmutableList.copyOf(list));
        StringBuilder s = new StringBuilder();
        for (Object o : list) {
            s.append(o.getClass().getSimpleName()).append('(').append(index.get(o)).append(") ");
        }
        NetherUpdateBackport.LOGGER.info("SELFTEST genhash: world generators pinned to {}", s);
    }

    /** Provides chunks (x0-1 .. x0+size) x (z0-1 .. z0+size), x outer, so every inner chunk is populated. */
    private static void grid(WorldServer world, int x0, int z0, int size) {
        for (int x = -1; x <= size; x++) {
            for (int z = -1; z <= size; z++) {
                world.getChunkProvider().provideChunk(x0 + x, z0 + z);
            }
        }
    }

    private static void hash(WorldServer world, String dim, int x0, int z0, int size, List<String> lines) throws Exception {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                Chunk chunk = world.getChunk(x0 + x, z0 + z);
                MessageDigest blocks = MessageDigest.getInstance("SHA-1");
                MessageDigest light = MessageDigest.getInstance("SHA-1");
                for (ExtendedBlockStorage s : chunk.getBlockStorageArray()) {
                    if (s == Chunk.NULL_BLOCK_STORAGE) {
                        continue;
                    }
                    for (int i = 0; i < 4096; i++) {
                        IBlockState st = s.get(i & 15, i >> 8, (i >> 4) & 15);
                        if (st.getBlock() == net.minecraft.init.Blocks.AIR) {
                            continue;
                        }
                        blocks.update((s.getYLocation() + (i >> 8) + "," + (i & 15) + "," + ((i >> 4) & 15) + "="
                                + st.getBlock().getRegistryName() + ":" + st.getBlock().getMetaFromState(st) + ";").getBytes("UTF-8"));
                    }
                }
                for (int i = 0; i < 16 * 16 * 256; i++) {
                    BlockPos p = new BlockPos((chunk.x << 4) + (i & 15), i >> 8, (chunk.z << 4) + ((i >> 4) & 15));
                    light.update((byte) chunk.getLightFor(EnumSkyBlock.BLOCK, p));
                }
                blocks.update(chunk.getBiomeArray());
                Map<String, String> tiles = new TreeMap<String, String>();
                for (TileEntity te : chunk.getTileEntityMap().values()) {
                    tiles.put(te.getPos().toString(), te.writeToNBT(new NBTTagCompound()).toString());
                }
                blocks.update(tiles.toString().getBytes("UTF-8"));
                List<String> ents = new ArrayList<String>();
                for (net.minecraft.util.ClassInheritanceMultiMap<Entity> list : chunk.getEntityLists()) {
                    for (Entity e : list) {
                        ents.add(net.minecraft.entity.EntityList.getKey(e) + "@" + new BlockPos(e));
                    }
                }
                Collections.sort(ents);
                blocks.update(ents.toString().getBytes("UTF-8"));
                lines.add(dim + " " + chunk.x + " " + chunk.z + " blocks=" + hex(blocks.digest()) + " light=" + hex(light.digest()));
            }
        }
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            s.append(String.format("%02x", b[i]));
        }
        return s.toString();
    }
}
