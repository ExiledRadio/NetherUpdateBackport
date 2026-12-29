package com.exiledradio.netherupdatebackport.selftest;

import com.exiledradio.netherupdatebackport.ModConfig;
import com.exiledradio.netherupdatebackport.blocks.BlocksContent;
import com.exiledradio.netherupdatebackport.asm.SmallChangesTransformer;
import com.exiledradio.netherupdatebackport.changes.ChangeHooks;
import com.exiledradio.netherupdatebackport.changes.MoreFixes;
import com.exiledradio.netherupdatebackport.changes.VanillaAdvancements;
import com.exiledradio.netherupdatebackport.changes.SmallFixes;
import com.exiledradio.netherupdatebackport.changes.SmallHooks;
import com.exiledradio.netherupdatebackport.common.Content;
import com.exiledradio.netherupdatebackport.common.Owners;
import com.exiledradio.netherupdatebackport.hoglin.EntityHoglin;
import com.exiledradio.netherupdatebackport.hoglin.EntityZoglin;
import com.exiledradio.netherupdatebackport.mobs.Endermen;
import com.exiledradio.netherupdatebackport.mobs.PigLightning;
import com.exiledradio.netherupdatebackport.piglin.AbstractPiglin;

import net.minecraft.advancements.Advancement;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EnumDifficulty;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/** The 1.1.4 vanilla-parity fixes from the xisumavoid audit: endermen, small 1.16 fixes, and our own mobs and blocks. */
public final class FixesSelfTest implements SelfTest {

    private static final Method DESPAWN = ReflectionHelper.findMethod(EntityLiving.class, "despawnEntity", "func_70623_bb");
    private static final Method CAN_DESPAWN = ReflectionHelper.findMethod(EntityLiving.class, "canDespawn", "func_70692_ba");

    @Override
    public String name() {
        return "fixes";
    }

    @Override
    public void run(Check c) throws Exception {
        endermanDespawn(c);
        endermanPlacing(c);
        endermanTeleports(c);
        pigLightning(c);
        hoglins(c);
        conversions(c);
        strider(c);
        target(c);
        advancements(c);
        lodestone(c);
        levitation(c);
        sneaking(c);
        throwables(c);
        anvil(c);
        mushrooms(c);
        advancementEdits(c);
        thorns(c);
        attaching(c);
        grassDrowns(c);
        curseRepair(c);
        buckets(c);
        respawnFacing(c);
        snowGolem(c);
        parrots(c);
    }

    // Endermen -------------------------------------------------------------------------------------------------------

    private static EntityEnderman enderman(Check c, BlockPos at) {
        EntityEnderman e = new EntityEnderman(c.world);
        e.setPosition(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        c.world.spawnEntity(e);
        return e;
    }

    private static void endermanDespawn(Check c) throws Exception {
        BlockPos a = c.area();
        EntityPlayerMP far = Players.real(c.world, "enderdespawn");
        far.setPosition(a.getX() + 200.5, a.getY(), a.getZ() + 0.5);
        c.world.playerEntities.add(far);
        try {
            EntityEnderman holding = enderman(c, a.add(4, 1, 4));
            holding.setHeldBlockState(Blocks.DIRT.getDefaultState());
            c.ok(ChangeHooks.keepRider(holding), "an enderman holding a block is kept");
            DESPAWN.invoke(holding);
            c.ok(!holding.isDead, "and does not despawn 200 blocks from the nearest player");
            holding.setHeldBlockState(null);
            c.ok(!ChangeHooks.keepRider(holding), "once it puts the block down it is not kept");
            DESPAWN.invoke(holding);
            c.ok(holding.isDead, "and despawns");
        } finally {
            c.world.playerEntities.remove(far);
        }
    }

    private static void endermanPlacing(Check c) {
        BlockPos a = c.area();
        EntityEnderman e = enderman(c, a.add(16, 1, 16));
        boolean ours = false;
        boolean old = false;
        Endermen.PlaceBlockGoal goal = null;
        for (EntityAITasks.EntityAITaskEntry entry : e.tasks.taskEntries) {
            if (entry.action instanceof Endermen.PlaceBlockGoal) {
                ours = true;
                goal = (Endermen.PlaceBlockGoal) entry.action;
            }
            old |= entry.action.getClass().getSimpleName().equals("AIPlaceBlock");
        }
        c.ok(ours && !old, "an enderman joining the world gets 1.16's place-block goal instead of 1.12.2's");
        e.setHeldBlockState(Blocks.DIRT.getDefaultState());
        net.minecraft.block.state.IBlockState dirt = Blocks.DIRT.getDefaultState();

        BlockPos onStone = a.add(2, 0, 2);
        c.ok(Endermen.canPlace(c.world, onStone, dirt, e), "it can place a block on stone");
        BlockPos onBedrock = a.add(4, 0, 2);
        c.world.setBlockState(onBedrock.down(), Blocks.BEDROCK.getDefaultState());
        c.ok(!Endermen.canPlace(c.world, onBedrock, dirt, e), "not on bedrock (1.16.2)");
        BlockPos onSlab = a.add(6, 0, 2);
        c.world.setBlockState(onSlab.down(), Blocks.STONE_SLAB.getDefaultState());
        c.ok(!Endermen.canPlace(c.world, onSlab, dirt, e), "not on a bottom slab, which is no full cube");
        BlockPos inFrame = a.add(8, 0, 2);
        c.world.setBlockState(inFrame.south(), Blocks.STONE.getDefaultState());
        EntityItemFrame frame = new EntityItemFrame(c.world, inFrame, EnumFacing.NORTH);
        c.world.spawnEntity(frame);
        c.ok(!Endermen.canPlace(c.world, inFrame, dirt, e), "not where an item frame hangs (1.16.2)");
        frame.setDead();
        c.ok(!Endermen.canPlace(c.world, a.add(10, 3, 2), dirt, e), "not in midair");
        if (goal != null) {
            c.ok(goal.place(c.world, onStone), "the goal places the block");
            c.eq(Blocks.DIRT, c.world.getBlockState(onStone).getBlock(), "dirt is down on the stone");
            c.ok(e.getHeldBlockState() == null, "and the enderman holds nothing");
        }
        e.setDead();
    }

    /**
     * Stone floors 64 blocks across at y 99 and y 67 with air between, so every teleport from y 100 (32 blocks
     * either way) has ground.
     */
    private static BlockPos floor(Check c) {
        BlockPos a = c.area();
        c.fill(a.add(-16, -32, -16), a.add(48, -2, 48), Blocks.AIR.getDefaultState());
        c.fill(a.add(-16, -33, -16), a.add(48, -33, 48), Blocks.STONE.getDefaultState());
        c.fill(a.add(-16, -1, -16), a.add(48, -1, 48), Blocks.STONE.getDefaultState());
        return a;
    }

    private static boolean moved(EntityEnderman e, Vec3d from) {
        return e.getPositionVector().squareDistanceTo(from) > 0.25D;
    }

    private static void endermanTeleports(Check c) {
        BlockPos a = floor(c);
        BlockPos center = a.add(16, 0, 16);
        int hot = 0;
        int hit = 0;
        EntityZombie zombie = new EntityZombie(c.world);
        zombie.setPosition(center.getX(), center.getY(), center.getZ() - 6);
        for (int i = 0; i < 20; i++) {
            EntityEnderman e = enderman(c, center);
            Vec3d from = e.getPositionVector();
            e.attackEntityFrom(DamageSource.HOT_FLOOR, 1.0F);
            hot += moved(e, from) ? 1 : 0;
            e.setDead();
            EntityEnderman f = enderman(c, center);
            from = f.getPositionVector();
            f.attackEntityFrom(DamageSource.causeMobDamage(zombie), 1.0F);
            hit += moved(f, from) ? 1 : 0;
            f.setDead();
        }
        c.ok(hot >= 12, "a magma block's heat teleports an enderman away (9 in 10): " + hot + "/20");
        c.eq(0, hit, "a mob's hit does not");

        EntityEnderman e = enderman(c, center);
        Vec3d from = e.getPositionVector();
        float health = e.getHealth();
        EntityWitherSkull skull = new EntityWitherSkull(c.world, zombie, 0.0D, -1.0D, 0.0D);
        skull.setPosition(e.posX, e.posY + 1.5D, e.posZ);
        boolean cancelled = MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent.Fireball(skull, new RayTraceResult(e)));
        c.ok(cancelled, "a wither skull's hit on an enderman is taken over");
        c.ok(moved(e, from), "the enderman teleports away from it");
        c.eq(health, e.getHealth(), "untouched");
        c.ok(!e.isPotionActive(MobEffects.WITHER), "without Wither");
        c.ok(skull.isDead, "and the skull is gone");
        e.setDead();
        EntityZombie target = new EntityZombie(c.world);
        target.setPosition(center.getX(), center.getY(), center.getZ());
        EntityWitherSkull other = new EntityWitherSkull(c.world, zombie, 0.0D, -1.0D, 0.0D);
        c.ok(!MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent.Fireball(other, new RayTraceResult(target))), "a skull hitting a zombie is left alone");
        other.setDead();
    }

    // Mobs -----------------------------------------------------------------------------------------------------------

    private static void pigLightning(Check c) {
        BlockPos a = c.area();
        EnumDifficulty difficulty = c.world.getDifficulty();
        c.world.getWorldInfo().setDifficulty(EnumDifficulty.NORMAL);
        try {
            EntityPig baby = new EntityPig(c.world);
            baby.setGrowingAge(-24000);
            baby.setPosition(a.getX() + 4.5, a.getY() + 1, a.getZ() + 4.5);
            c.world.spawnEntity(baby);
            EntityLightningBolt bolt = new EntityLightningBolt(c.world, baby.posX, baby.posY, baby.posZ, true);
            c.ok(MinecraftForge.EVENT_BUS.post(new EntityStruckByLightningEvent(baby, bolt)), "lightning on a pig is handled");
            c.ok(baby.isDead, "the pig is gone");
            EntityPigZombie zombie = null;
            for (EntityPigZombie z : c.world.getEntitiesWithinAABB(EntityPigZombie.class, baby.getEntityBoundingBox().grow(1.0D))) {
                zombie = z;
            }
            if (c.ok(zombie != null, "a zombified piglin took its place")) {
                c.ok(zombie.isChild(), "a baby, as the pig was");
                c.ok(zombie.isNoDespawnRequired(), "that never despawns");
                c.eq(Items.GOLDEN_SWORD, zombie.getItemStackFromSlot(EntityEquipmentSlot.MAINHAND).getItem(), "with a golden sword");
                zombie.setDead();
            }
            c.world.getWorldInfo().setDifficulty(EnumDifficulty.PEACEFUL);
            EntityPig pig = new EntityPig(c.world);
            pig.setPosition(a.getX() + 8.5, a.getY() + 1, a.getZ() + 4.5);
            c.world.spawnEntity(pig);
            c.ok(PigLightning.convert(pig) == null && !pig.isDead, "on Peaceful the pig stays a pig");
            c.eq(5.0F, pig.getMaxHealth() - pig.getHealth(), "and takes the lightning's 5 harm");
            pig.setDead();
        } finally {
            c.world.getWorldInfo().setDifficulty(difficulty);
        }
    }

    private static boolean swims(EntityLiving mob) {
        for (EntityAITasks.EntityAITaskEntry entry : mob.tasks.taskEntries) {
            if (entry.action instanceof EntityAISwimming) {
                return true;
            }
        }
        return false;
    }

    private static void hoglins(Check c) throws Exception {
        Entity h = EntityList.createEntityByIDFromName(Content.id("hoglin"), c.world);
        Entity z = EntityList.createEntityByIDFromName(Content.id("zoglin"), c.world);
        if (!c.ok(h instanceof EntityHoglin && z instanceof EntityZoglin, "hoglins and zoglins are registered")) {
            return;
        }
        EntityHoglin hoglin = (EntityHoglin) h;
        EntityZoglin zoglin = (EntityZoglin) z;
        c.ok(!swims(hoglin) && !swims(zoglin), "hoglins and zoglins have no swim task, so they sink (1.16.5's brains)");
        c.ok((Boolean) CAN_DESPAWN.invoke(hoglin), "a hoglin despawns");
        EntityZombie holder = new EntityZombie(c.world);
        hoglin.setLeashHolder(holder, false);
        zoglin.setLeashHolder(holder, false);
        c.ok(!(Boolean) CAN_DESPAWN.invoke(hoglin), "but not on a lead (26.1-pre2)");
        c.ok(!(Boolean) CAN_DESPAWN.invoke(zoglin), "nor a zoglin on a lead");
    }

    private static void conversions(Check c) throws Exception {
        BlockPos a = c.area();
        EntityHoglin hoglin = (EntityHoglin) EntityList.createEntityByIDFromName(Content.id("hoglin"), c.world);
        hoglin.setPosition(a.getX() + 4.5, a.getY() + 1, a.getZ() + 4.5);
        c.world.spawnEntity(hoglin);
        EntityBoat boat = new EntityBoat(c.world, a.getX() + 4.5, a.getY() + 1, a.getZ() + 4.5);
        c.world.spawnEntity(boat);
        hoglin.startRiding(boat, true);
        EntityZoglin zoglin = hoglin.convert();
        c.ok(zoglin.getRidingEntity() == boat, "a hoglin turning zoglin in a boat stays in it (1.16.2's convertTo)");
        zoglin.setDead();

        Entity p = EntityList.createEntityByIDFromName(Content.id("piglin"), c.world);
        if (p instanceof AbstractPiglin) {
            p.setPosition(a.getX() + 8.5, a.getY() + 1, a.getZ() + 4.5);
            c.world.spawnEntity(p);
            p.startRiding(boat, true);
            Method finish = ReflectionHelper.findMethod(AbstractPiglin.class, "finishConversion", null);
            EntityPigZombie zombie = (EntityPigZombie) finish.invoke(p);
            c.ok(zombie.getRidingEntity() == boat, "so does a piglin turning zombified piglin");
            zombie.setDead();
        }
        boat.setDead();
    }

    private static void strider(Check c) throws Exception {
        Entity s = EntityList.createEntityByIDFromName(Content.id("strider"), c.world);
        if (!c.ok(s instanceof EntityLivingBase, "striders are registered")) {
            return;
        }
        c.ok(SmallHooks.waterSensitive((EntityLivingBase) s), "a strider is sensitive to water");
        Method sensitive = ReflectionHelper.findMethod(EntityPotion.class, "isWaterSensitiveEntity", "func_190544_c", EntityLivingBase.class);
        c.eq(true, sensitive.invoke(null, s), "so a splash water bottle hurts it (1.16-pre1)");
    }

    // Our blocks and data --------------------------------------------------------------------------------------------

    private static void target(Check c) {
        c.eq(20, Blocks.FIRE.getFlammability(BlocksContent.target), "a target burns away as hay does (20)");
        c.eq(15, Blocks.FIRE.getEncouragement(BlocksContent.target), "and catches fire as hay does (15)");
    }

    private static String resource(String path) {
        InputStream in = FixesSelfTest.class.getResourceAsStream(path);
        if (in == null) {
            return "";
        }
        Scanner s = new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A");
        return s.hasNext() ? s.next().replaceAll("\\s", "") : "";
    }

    private static void advancements(Check c) {
        String base = "/assets/netherupdatebackport/advancements/";
        c.ok(resource(base + "nether/netherite_armor.json").contains("\"rewards\":{\"experience\":100}"), "Cover Me in Debris gives 100 XP");
        c.ok(resource(base + "nether/explore_nether.json").contains("\"rewards\":{\"experience\":500}"), "Hot Tourist Destinations gives 500 XP");
        c.ok(resource(base + "husbandry/obtain_netherite_hoe.json").contains("\"rewards\":{\"experience\":100}"), "Serious Dedication gives 100 XP");
        c.ok(resource(base + "adventure/bullseye.json").contains("\"rewards\":{\"experience\":50}"), "Bullseye gives 50 XP");
        Advancement armor = c.world.getMinecraftServer().getAdvancementManager().getAdvancement(Content.id("nether/netherite_armor"));
        c.ok(armor != null && armor.getRewards() != null, "and the advancement loads with its rewards");
    }

    private static void lodestone(Check c) {
        boolean tt = Owners.present("trickytrialsbackport");
        c.eq(tt, CraftingManager.getRecipe(Content.id("lodestone_from_iron")) != null, "the 1.21.5 iron lodestone only with Tricky Trials Backport");
        c.eq(!tt, CraftingManager.getRecipe(Content.id("lodestone")) != null, "the netherite one otherwise");
        ItemStack s = new ItemStack(Blocks.STONEBRICK, 1, 3);
        Item netherite = Owners.ours("netherite_ingot");
        ItemStack middle = tt ? new ItemStack(Items.IRON_INGOT) : new ItemStack(netherite);
        Crafting.expect(c, Crafting.grid(3, 3, s, s, s, s, middle, s, s, s, s), new ItemStack(BlocksContent.lodestone), "a lodestone");
    }

    // Small fixes ----------------------------------------------------------------------------------------------------

    private static void levitation(Check c) {
        BlockPos a = c.area();
        EntityPlayerMP player = Players.real(c.world, "levitation");
        player.setPosition(a.getX() + 4.5, a.getY() + 20, a.getZ() + 4.5);
        player.setItemStackToSlot(EntityEquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        player.setElytraFlying();
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(player));
        c.ok(player.isElytraFlying(), "a player glides on");
        player.addPotionEffect(new PotionEffect(MobEffects.LEVITATION, 200, 0));
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(player));
        c.ok(!player.isElytraFlying(), "until Levitation stops the glide (20w19a)");
    }

    private static void sneaking(Check c) {
        BlockPos a = c.area();
        EntityPlayerMP player = Players.real(c.world, "sneak");
        player.setPosition(a.getX() + 4.5, a.getY() + 1, a.getZ() + 4.5);
        EntityPig pig = new EntityPig(c.world);
        pig.setPosition(a.getX() + 5.5, a.getY() + 1, a.getZ() + 4.5);
        c.world.spawnEntity(pig);
        player.setSneaking(true);
        c.ok(!player.startRiding(pig) && !player.isRiding(), "a sneaking player gets on no pig (20w22a)");
        player.setSneaking(false);
        c.ok(player.startRiding(pig) && player.getRidingEntity() == pig, "a standing one does");
        player.dismountRidingEntity();
        pig.setDead();
    }

    private static void throwables(Check c) {
        BlockPos a = c.area();
        BlockPos grass = a.add(4, 0, 4);
        c.world.setBlockState(grass, Blocks.TALLGRASS.getStateFromMeta(1));
        EntitySnowball ball = new EntitySnowball(c.world, grass.getX() + 0.5, grass.getY() + 1.2, grass.getZ() + 0.5);
        ball.motionY = -1.5D;
        c.world.spawnEntity(ball);
        RayTraceResult onGrass = new RayTraceResult(new Vec3d(grass.getX() + 0.5, grass.getY() + 0.8, grass.getZ() + 0.5), EnumFacing.UP, grass);
        c.ok(MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent.Throwable(ball, onGrass)), "a snowball does not stop at grass (1.16.2)");
        c.ok(ball.isDead, "it lands on the stone below in the same tick");
        c.eq(Blocks.TALLGRASS, c.world.getBlockState(grass).getBlock(), "and the grass is untouched");
        EntitySnowball other = new EntitySnowball(c.world, grass.getX() + 2.5, grass.getY() + 1.2, grass.getZ() + 0.5);
        BlockPos stone = a.add(6, -1, 4);
        RayTraceResult onStone = new RayTraceResult(new Vec3d(stone.getX() + 0.5, stone.getY() + 1, stone.getZ() + 0.5), EnumFacing.UP, stone);
        c.ok(!MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent.Throwable(other, onStone)), "a snowball still hits stone");
        // Issue 12: the re-aimed trace found the same gateway forever, a stack overflow on every tick of the world.
        BlockPos gate = grass.up(4);
        c.world.setBlockState(gate, Blocks.END_GATEWAY.getDefaultState(), 2);
        EntitySnowball third = new EntitySnowball(c.world, gate.getX() + 0.5, gate.getY() + 1.2, gate.getZ() + 0.5);
        third.motionY = -1.0D;
        RayTraceResult onGate = new RayTraceResult(new Vec3d(gate.getX() + 0.5, gate.getY() + 1, gate.getZ() + 0.5), EnumFacing.UP, gate);
        c.ok(!MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent.Throwable(third, onGate)), "a throwable hits an end gateway, which sends it through");
        c.world.setBlockToAir(gate);
    }

    private static void anvil(Check c) {
        Block blackstone = Owners.ourBlock("blackstone");
        if (!c.ok(blackstone != null, "blackstone is registered")) {
            return;
        }
        BlockPos a = c.area();
        EntityPlayerMP player = Players.real(c.world, "anvil");
        player.experienceLevel = 30;
        ContainerRepair anvil = new ContainerRepair(player.inventory, c.world, a, player);
        ItemStack pick = new ItemStack(Items.STONE_PICKAXE);
        pick.setItemDamage(100);
        anvil.getSlot(0).putStack(pick);
        anvil.getSlot(1).putStack(new ItemStack(blackstone, 2));
        ItemStack out = anvil.getSlot(2).getStack();
        int quarter = Items.STONE_PICKAXE.getMaxDamage() / 4;
        c.eq(Items.STONE_PICKAXE, out.getItem(), "blackstone repairs a stone pickaxe on the anvil (20w22a)");
        c.eq(100 - 2 * quarter, out.getItemDamage(), "a quarter of its durability per blackstone");
        c.eq(2, anvil.maximumCost, "for two levels");
        anvil.getSlot(1).putStack(new ItemStack(Blocks.COBBLESTONE, 1));
        c.eq(100 - quarter, anvil.getSlot(2).getStack().getItemDamage(), "cobblestone still does");
        ItemStack iron = new ItemStack(Items.IRON_PICKAXE);
        iron.setItemDamage(100);
        anvil.getSlot(0).putStack(iron);
        anvil.getSlot(1).putStack(new ItemStack(blackstone, 1));
        c.ok(anvil.getSlot(2).getStack().isEmpty(), "but blackstone does not repair iron");
        int[] costs = new int[2];
        ItemStack renamed = SmallFixes.repair(pick, 1, "Rocky", 0, costs);
        c.ok("Rocky".equals(renamed.getDisplayName()) && costs[1] == 2, "repairing and renaming costs one level more");
    }

    private static void mushrooms(Check c) {
        c.eq(MapColor.BROWN, Blocks.BROWN_MUSHROOM.getMapColor(Blocks.BROWN_MUSHROOM.getDefaultState(), c.world, BlockPos.ORIGIN), "brown mushrooms are brown on maps (20w07a)");
        c.eq(MapColor.RED, Blocks.RED_MUSHROOM.getMapColor(Blocks.RED_MUSHROOM.getDefaultState(), c.world, BlockPos.ORIGIN), "red mushrooms red");
    }

    // Round 3: vanilla advancements ----------------------------------------------------------------------------------

    private static Advancement advancement(Check c, ResourceLocation id) {
        return c.world.getMinecraftServer().getAdvancementManager().getAdvancement(id);
    }

    private static void advancementEdits(Check c) {
        Advancement two = advancement(c, VanillaAdvancements.TWO_BY_TWO);
        if (c.ok(two != null, "Two by Two exists")) {
            for (String mob : new String[] {"donkey", "mule", "hoglin", "strider"}) {
                c.ok(two.getCriteria().containsKey("minecraft:" + mob), "Two by Two asks for the " + mob + " (1.16)");
            }
            c.ok(two.getCriteria().containsKey("bred_horse") && two.getCriteria().containsKey("bred_llama"), "and still 1.12.2's ten");
            c.eq(two.getCriteria().size(), two.getRequirements().length, "each criterion is a requirement of its own");
            BlockPos a = c.area();
            EntityPlayerMP player = Players.real(c.world, "twobytwo");
            Entity s1 = EntityList.createEntityByIDFromName(Content.id("strider"), c.world);
            Entity s2 = EntityList.createEntityByIDFromName(Content.id("strider"), c.world);
            Entity baby = EntityList.createEntityByIDFromName(Content.id("strider"), c.world);
            if (s1 instanceof net.minecraft.entity.passive.EntityAnimal) {
                net.minecraft.advancements.CriteriaTriggers.BRED_ANIMALS.trigger(player, (net.minecraft.entity.passive.EntityAnimal) s1,
                        (net.minecraft.entity.passive.EntityAnimal) s2, (net.minecraft.entity.EntityAgeable) baby);
                net.minecraft.advancements.CriterionProgress got = player.getAdvancements().getProgress(two).getCriterionProgress("minecraft:strider");
                c.ok(got != null && got.isObtained(), "breeding striders counts for Two by Two");
            }
        }
        Advancement stone = advancement(c, VanillaAdvancements.STONE_AGE);
        if (c.ok(stone != null, "Stone Age exists")) {
            c.ok(stone.getCriteria().containsKey(VanillaAdvancements.BLACKSTONE), "Stone Age takes blackstone (20w20a)");
            c.eq(1, stone.getRequirements().length, "as an alternative to cobblestone, not a second requirement");
            EntityPlayerMP player = Players.real(c.world, "stoneage");
            c.ok(!player.getAdvancements().getProgress(stone).isDone(), "a new player has no Stone Age");
            player.inventory.addItemStackToInventory(new ItemStack(Owners.ourBlock("blackstone")));
            net.minecraft.advancements.CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.inventory);
            c.ok(player.getAdvancements().getProgress(stone).isDone(), "picking up blackstone earns it");
        }
        Advancement hunted = advancement(c, com.exiledradio.backportcore.advancement.MonsterHunter.KILL_ALL_MOBS);
        for (String mob : VanillaAdvancements.MONSTERS) {
            c.ok(com.exiledradio.backportcore.advancement.MonsterHunter.mobs().contains(Content.id(mob)), "the " + mob + " is one of Core's Monster Hunter mobs");
            c.ok(hunted != null && hunted.getCriteria().containsKey(Content.id(mob).toString()), "Monsters Hunted asks for the " + mob + " (20w07a)");
        }
        c.ok(advancement(c, VanillaAdvancements.DIAMOND_HOE) == null, "1.12.2's diamond-hoe Serious Dedication is gone (20w20a)");
        c.ok(advancement(c, Content.id("husbandry/obtain_netherite_hoe")) != null, "the netherite hoe's is there");
    }

    // Round 3: patches P26 and P27 ----------------------------------------------------------------------------------

    private static void thorns(Check c) {
        c.ok(SmallChangesTransformer.appliedP26, "P26 Thorns wear is applied");
        EntityZombie user = new EntityZombie(c.world);
        EntityZombie attacker = new EntityZombie(c.world);
        ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
        chest.addEnchantment(net.minecraft.init.Enchantments.THORNS, 7);
        user.setItemStackToSlot(EntityEquipmentSlot.CHEST, chest);
        net.minecraft.enchantment.EnchantmentHelper.applyThornEnchantments(user, attacker);
        c.eq(2, user.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItemDamage(), "a Thorns hit wears the armor by 2 (1.16.2)");
        c.ok(attacker.getHealth() < attacker.getMaxHealth(), "and hurts the attacker");
        ModConfig.changes.thornsWear = false;
        try {
            EntityZombie other = new EntityZombie(c.world);
            net.minecraft.enchantment.EnchantmentHelper.applyThornEnchantments(user, other);
            // Forge's EnchantmentThorns.damageArmor wears armor that is not ISpecialArmor by 1, whatever vanilla asks.
            c.eq(3, user.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItemDamage(), "with the setting off, Forge 1.12.2's 1");
        } finally {
            ModConfig.changes.thornsWear = true;
        }
    }

    private static void attaching(Check c) {
        c.eq(2, SmallChangesTransformer.appliedP27, "P27 is applied to ladders and tripwire hooks");
        BlockPos a = c.area();
        for (Block power : new Block[] {Blocks.REDSTONE_BLOCK, Blocks.OBSERVER, BlocksContent.target}) {
            BlockPos at = a.add(4, 0, 4);
            c.world.setBlockState(at, power.getDefaultState());
            c.ok(Blocks.LADDER.canPlaceBlockOnSide(c.world, at.north(), EnumFacing.NORTH), "a ladder goes on " + power.getRegistryName() + " (20w10a)");
            c.ok(Blocks.TRIPWIRE_HOOK.canPlaceBlockOnSide(c.world, at.north(), EnumFacing.NORTH), "and a tripwire hook");
        }
        ModConfig.changes.attachToPower = false;
        try {
            c.ok(!Blocks.LADDER.canPlaceBlockOnSide(c.world, a.add(4, 0, 4).north(), EnumFacing.NORTH), "with the setting off, not on a target");
        } finally {
            ModConfig.changes.attachToPower = true;
        }
    }

    /** P28: grass and mycelium under a full block of water turn to dirt on their tick (20w12a); flowing water is not full. */
    private static void grassDrowns(Check c) {
        c.eq(2, SmallChangesTransformer.appliedP28, "P28 is applied to grass and mycelium");
        BlockPos a = c.area();
        java.util.Random random = new java.util.Random(1);
        Block[] kinds = {Blocks.GRASS, Blocks.MYCELIUM};
        for (int i = 0; i < kinds.length; i++) {
            BlockPos at = a.add(4 + 4 * i, 0, 4);
            c.world.setBlockState(at, kinds[i].getDefaultState(), 2 | 16);
            c.world.setBlockState(at.up(), Blocks.WATER.getDefaultState(), 2 | 16);
            kinds[i].updateTick(c.world, at, c.world.getBlockState(at), random);
            c.eq(Blocks.DIRT, c.world.getBlockState(at).getBlock(), kinds[i].getRegistryName() + " under still water turns to dirt");
            c.world.setBlockState(at, kinds[i].getDefaultState(), 2 | 16);
            // The two "lives" checks ask the hook alone: vanilla's own tick still kills grass in the dark under water.
            c.world.setBlockState(at.up(), Blocks.FLOWING_WATER.getDefaultState().withProperty(net.minecraft.block.BlockLiquid.LEVEL, 3), 2 | 16);
            c.ok(!com.exiledradio.netherupdatebackport.changes.SmallHooks.drown(c.world, at) && c.world.getBlockState(at).getBlock() == kinds[i],
                    "but not under shallow flowing water");
            c.world.setBlockState(at.up(), Blocks.FLOWING_WATER.getDefaultState().withProperty(net.minecraft.block.BlockLiquid.LEVEL, 8), 2 | 16);
            kinds[i].updateTick(c.world, at, c.world.getBlockState(at), random);
            c.eq(Blocks.DIRT, c.world.getBlockState(at).getBlock(), "and under falling water it does");
            c.world.setBlockState(at, kinds[i].getDefaultState(), 2 | 16);
            c.world.setBlockState(at.up(), Blocks.WATER.getDefaultState(), 2 | 16);
            ModConfig.changes.grassDrowns = false;
            try {
                c.ok(!com.exiledradio.netherupdatebackport.changes.SmallHooks.drown(c.world, at) && c.world.getBlockState(at).getBlock() == kinds[i],
                        "with the setting off it is left to 1.12.2's light rule");
            } finally {
                ModConfig.changes.grassDrowns = true;
            }
            c.world.setBlockState(at.up(), Blocks.AIR.getDefaultState(), 2 | 16);
        }
    }

    // Round 3: events ----------------------------------------------------------------------------------------------

    private static void curseRepair(Check c) {
        IRecipe recipe = CraftingManager.getRecipe(new ResourceLocation("minecraft", "repairitem"));
        c.ok(recipe instanceof MoreFixes.CurseRepair, "the grid repair recipe is 1.16's");
        ItemStack a = new ItemStack(Items.IRON_PICKAXE);
        a.setItemDamage(200);
        a.addEnchantment(net.minecraft.init.Enchantments.VANISHING_CURSE, 1);
        a.addEnchantment(net.minecraft.init.Enchantments.EFFICIENCY, 3);
        ItemStack b = new ItemStack(Items.IRON_PICKAXE);
        b.setItemDamage(200);
        ItemStack out = CraftingManager.findMatchingResult(Crafting.grid(2, 1, a, b), c.world);
        c.eq(Items.IRON_PICKAXE, out.getItem(), "two iron pickaxes repair into one");
        c.eq(1, net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(net.minecraft.init.Enchantments.VANISHING_CURSE, out), "keeping Curse of Vanishing (20w06a)");
        c.eq(0, net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(net.minecraft.init.Enchantments.EFFICIENCY, out), "but not Efficiency");
    }

    private static void buckets(Check c) {
        BlockPos a = c.area();
        EntityPlayerMP player = Players.real(c.world, "buckets");
        player.setPosition(a.getX() + 2.5, a.getY(), a.getZ() + 2.5);
        player.setGameType(net.minecraft.world.GameType.CREATIVE);
        BlockPos water = a.add(4, 0, 4);
        c.world.setBlockState(water, Blocks.WATER.getDefaultState());
        ItemStack bucket = new ItemStack(Items.BUCKET);
        player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, bucket);
        RayTraceResult hit = new RayTraceResult(new Vec3d(water.getX() + 0.5, water.getY() + 1, water.getZ() + 0.5), EnumFacing.UP, water);
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.FillBucketEvent(player, bucket, c.world, hit));
        c.ok(player.inventory.hasItemStack(new ItemStack(Items.WATER_BUCKET)), "in Creative an empty bucket on water adds a water bucket (1.16-pre1)");
        c.eq(Items.BUCKET, player.getHeldItemMainhand().getItem(), "and keeps the empty one");
        EntityCow cow = new EntityCow(c.world);
        cow.setPosition(a.getX() + 3.5, a.getY(), a.getZ() + 2.5);
        c.world.spawnEntity(cow);
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(player, net.minecraft.util.EnumHand.MAIN_HAND, cow));
        c.ok(player.inventory.hasItemStack(new ItemStack(Items.MILK_BUCKET)), "and milking a cow adds a milk bucket");
        cow.setDead();
    }

    private static void respawnFacing(Check c) {
        BlockPos a = c.area();
        BlockPos bed = a.add(4, 0, 4);
        c.world.setBlockState(bed, Blocks.BED.getDefaultState().withProperty(net.minecraft.block.BlockBed.PART, net.minecraft.block.BlockBed.EnumPartType.HEAD));
        EntityPlayerMP player = Players.real(c.world, "facing");
        player.setSpawnPoint(bed, false);
        player.setPositionAndRotation(bed.getX() + 2.0, bed.getY(), bed.getZ() + 0.5, 0.0F, 30.0F);
        c.ok(MoreFixes.face(player), "a player respawning beside the bed is turned");
        c.eq(90.0F, player.rotationYaw, "to face it, west here (20w30a)");
        c.eq(0.0F, player.rotationPitch, "looking level");
    }

    private static void snowGolem(Check c) {
        BlockPos a = c.area();
        EntityPlayerMP player = Players.real(c.world, "shears");
        player.setPosition(a.getX() + 2.5, a.getY(), a.getZ() + 2.5);
        ItemStack shears = new ItemStack(Items.SHEARS);
        player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, shears);
        EntitySnowman golem = new EntitySnowman(c.world);
        golem.setPosition(a.getX() + 4.5, a.getY(), a.getZ() + 4.5);
        c.world.spawnEntity(golem);
        boolean cancelled = MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(player,
                net.minecraft.util.EnumHand.MAIN_HAND, golem));
        c.ok(cancelled && !golem.isPumpkinEquipped(), "shears take the snow golem's pumpkin");
        boolean dropped = false;
        for (net.minecraft.entity.item.EntityItem item : c.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, golem.getEntityBoundingBox().grow(2.0D))) {
            dropped |= item.getItem().getItem() == Item.getItemFromBlock(Blocks.PUMPKIN);
            item.setDead();
        }
        c.ok(dropped, "and drop it as a carved pumpkin (20w07a)");
        c.eq(1, shears.getItemDamage(), "wearing the shears");
        golem.setDead();
    }

    private static void parrots(Check c) throws Exception {
        java.util.Map<Class<? extends Entity>, net.minecraft.util.SoundEvent> map = MoreFixes.mimicSounds();
        for (String mob : new String[] {"hoglin", "piglin", "piglin_brute", "zoglin"}) {
            net.minecraftforge.fml.common.registry.EntityEntry entry = net.minecraftforge.fml.common.registry.ForgeRegistries.ENTITIES.getValue(Content.id(mob));
            net.minecraft.util.SoundEvent sound = entry == null ? null : map.get(entry.getEntityClass());
            c.ok(sound != null && Content.id("entity.parrot.imitate." + mob).equals(sound.getRegistryName()), "parrots imitate the " + mob + " (20w21a)");
        }
    }
}
