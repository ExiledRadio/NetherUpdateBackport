package com.exiledradio.netherupdatebackport;

import com.exiledradio.backportcore.worldgen.BiomeWeights;
import com.exiledradio.netherupdatebackport.common.Content;
import com.exiledradio.netherupdatebackport.network.NetworkHandler;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Nether Update Backport: Minecraft 1.16's nether blocks, mobs and items for 1.12.2.
 *
 * <h2>Layout</h2>
 * One package per stream of content (see {@code docs/PLAN.md}): each registers its own blocks, items,
 * entities and sounds from its own {@code @Mod.EventBusSubscriber} class, behind its own config
 * category's {@code enabled} switch. {@code common} holds what several streams share. This class only
 * calls each stream's lifecycle hooks, one line per stream.
 *
 * <h2>Behavior source</h2>
 * Current Java Edition as minecraft.wiki describes it, with 1.14.4's decompiled code for the numbers the
 * wiki leaves out (1.16.5's for 1.16 content). Where today's game differs from 1.16, today's wins.
 *
 * <h2>Name</h2>
 * The display name is not final. It is substituted from {@code gradle.properties} ({@code mod_name}) at
 * build time; never write it anywhere else. The mod id is permanent.
 */
@Mod(
        modid = NetherUpdateBackport.MOD_ID,
        name = NetherUpdateBackport.MOD_NAME,
        version = NetherUpdateBackport.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Loaded before quark, so recipes are listed first: its trapdoor recipe takes any planks, and listed
        // ahead of this mod's it turned this mod's planks into oak trapdoors instead of their own.
        // Newer releases, read by Forge's update check and Backport Core's settings screen.
        updateJSON = "https://raw.githubusercontent.com/ExiledRadio/BackportCore/main/updates/netherupdatebackport.json",
        dependencies = "required-after:backportcore@[1.9.1,);after:golems;before:quark"
)
public final class NetherUpdateBackport {

    public static final String MOD_ID = "netherupdatebackport";
    public static final String MOD_NAME = "@MOD_NAME@";
    public static final String VERSION = "@VERSION@";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    /**
     * How much room each nether biome takes: this mod's lines in Backport Core's one {@code biomes.weights} list (Core
     * 1.6.0), in the Nether tab of Core's Biome Weights page. Core read this mod's own list, from before, across once.
     * The 1.16 nether reads them as before ({@code BiomeContent.weights}).
     */
    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MOD_ID)
            .register("nether_wastes", 1.0D, "minecraft:netherrack", BiomeWeights.Dimension.NETHER)
            .register("crimson_forest", 1.0D, "netherupdatebackport:crimson_nylium", BiomeWeights.Dimension.NETHER)
            .register("warped_forest", 1.0D, "netherupdatebackport:warped_nylium", BiomeWeights.Dimension.NETHER)
            .register("soul_sand_valley", 1.0D, "minecraft:soul_sand", BiomeWeights.Dimension.NETHER)
            .register("basalt_deltas", 1.0D, "netherupdatebackport:basalt", BiomeWeights.Dimension.NETHER);

    @Mod.Instance(MOD_ID)
    public static NetherUpdateBackport instance;

    public NetherUpdateBackport() {
        // Renamed settings, rewritten in the file before Forge first reads it into ModConfig.
        ConfigMigration.run();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // This mod's spawn eggs in Miscellaneous where vanilla lists each mob's (Backport Core's creative
        // placement).
        com.exiledradio.backportcore.creative.CreativePlacement.placeSpawnEggs(MOD_ID);
        // The soul campfire applies mods.backport.Campfire (Backport Core's docs/CRAFTTWEAKER.md).
        com.exiledradio.backportcore.tweak.RecipeTweaks.register(com.exiledradio.backportcore.tweak.RecipeTweaks.CAMPFIRE,
                MOD_ID, args -> com.exiledradio.netherupdatebackport.soul.campfire.SoulCampfireRecipes.probe(args));
        // 1.16's overworld structure placement numbers, for Backport Core's table (seed parity with 1.16.5).
        com.exiledradio.netherupdatebackport.worldgen.Placement116.register();
        NetworkHandler.init();
        com.exiledradio.netherupdatebackport.changes.VanillaSounds.init();
        com.exiledradio.netherupdatebackport.lookfeel.LookAndFeel.preInit();
        // Today's triggers pack advancements may use; Backport Core tests their conditions.
        com.exiledradio.backportcore.advancement.ModernTrigger.handles("minecraft:shot_crossbow", "minecraft:target_hit");
        com.exiledradio.netherupdatebackport.common.Triggers.init();
        // Family Rule 1: this mod's blocks are claimed here, before any registry event. Claimed only inside the
        // block registry event, a mod that copies one (Trails & Tales' chain) and happened to load first saw no
        // owner and registered its copy beside ours. The registry events still claim them too; that is harmless.
        for (String[] names : new String[][] {com.exiledradio.netherupdatebackport.blocks.BlocksContent.NAMES,
                com.exiledradio.netherupdatebackport.fungus.FungusContent.names().toArray(new String[0]),
                com.exiledradio.netherupdatebackport.netherite.NetheriteContent.NAMES,
                com.exiledradio.netherupdatebackport.soul.SoulContent.NAMES,
                com.exiledradio.netherupdatebackport.stone.StoneContent.NAMES}) {
            com.exiledradio.backportcore.ownership.BlockOwnership.declare(MOD_ID, names);
        }
        com.exiledradio.netherupdatebackport.owned.OwnedContent.preInit();
        com.exiledradio.netherupdatebackport.mobs.MobsContent.preInit();
        com.exiledradio.netherupdatebackport.changes.ChangesContent.preInit();
        com.exiledradio.netherupdatebackport.structure.StructureContent.preInit();
        com.exiledradio.netherupdatebackport.common.FutureMcPairs.preInit();
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this,
                new com.exiledradio.netherupdatebackport.common.GuiHandler());

        // Client-only setup lives in a class a dedicated server never loads. The call names no client
        // type, so this class verifies on a server - a guarded method here would not.
        if (event.getSide().isClient()) {
            com.exiledradio.netherupdatebackport.client.ClientSetup.init();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Content.COMPOST.handOver();
        com.exiledradio.netherupdatebackport.common.Smelting.init();
        com.exiledradio.netherupdatebackport.blocks.BlocksContent.init();
        com.exiledradio.netherupdatebackport.netherite.NetheriteContent.init();
        com.exiledradio.netherupdatebackport.changes.ChangesContent.init();
        com.exiledradio.netherupdatebackport.piglin.PiglinContent.init();
        com.exiledradio.netherupdatebackport.structure.StructureContent.init();
        com.exiledradio.netherupdatebackport.compat.ExtraGolemsCompat.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.exiledradio.netherupdatebackport.strider.StriderContent.postInit();
        com.exiledradio.netherupdatebackport.biome.BiomeContent.postInit();
        com.exiledradio.netherupdatebackport.common.FutureMcPairs.postInit();
        com.exiledradio.netherupdatebackport.compat.NethersDelightCompat.postInit();
    }

    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        com.exiledradio.netherupdatebackport.fungus.FungusContent.noCharcoal();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        if (com.exiledradio.netherupdatebackport.biome.BiomeContent.enabled()) {
            event.registerServerCommand(new com.exiledradio.netherupdatebackport.biome.NetherBiomesCommand());
        }
    }

    @Mod.EventHandler
    public void serverStopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent event) {
        if (com.exiledradio.netherupdatebackport.biome.BiomeContent.enabled()) {
            com.exiledradio.netherupdatebackport.biome.NetherMode.reset();
        }
    }

    /**
     * Starts the headless self-test when a test build asks for one ({@code -Pselftest=<stream>}).
     *
     * <p>Reached by name, so a release jar - which has no test classes - never links against them.
     */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        String selftest = System.getProperty(MOD_ID + ".selftest");
        // "babyrender" is a client test that opens its own world (ClientBabyRenderTest): no server tests run in it.
        if (selftest == null || selftest.isEmpty() || "babyrender".equals(selftest)) {
            return;
        }
        try {
            Class.forName("com.exiledradio.netherupdatebackport.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.

            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
