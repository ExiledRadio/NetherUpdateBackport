package com.exiledradio.netherupdatebackport.compat;

import com.exiledradio.netherupdatebackport.NetherUpdateBackport;
import com.exiledradio.netherupdatebackport.netherite.NetheriteContent;
import com.golems.entity.GolemBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import java.util.List;

/** Extra Golems' netherite golem (1.16+ in that mod): fireproof. */
public final class EntityNetheriteGolem extends GolemBase {

    public EntityNetheriteGolem(World world) {
        super(world);
        setLootTableLoc(NetherUpdateBackport.MOD_ID, "netherite_golem");
        setImmuneToFire(true);
    }

    @Override
    protected ResourceLocation applyTexture() {
        return makeTexture(NetherUpdateBackport.MOD_ID, "golem_netherite");
    }

    @Override
    public SoundEvent getGolemSound() {
        return NetheriteContent.netheriteBlock != null
                ? NetheriteContent.netheriteBlock.getSoundType().getStepSound() : SoundEvents.BLOCK_METAL_STEP;
    }

    @Override
    public List<String> addSpecialDesc(List<String> list) {
        list.add(TextFormatting.GOLD + trans("entitytip.netherupdatebackport.fireproof"));
        return list;
    }
}
