package com.mc.wfutobang;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** 负之元心：普通材料，但手持它右键方块会在方块表面点燃负火（见 NegativeFireBlock）。 */
public class NegativeCoreItem extends Item {

    public NegativeCoreItem(Properties properties) {
        super(properties);
    }

    /** 对着方块右键：在点击面相邻的那格生成负火，和打火石用的是一个位置规则。 */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos firePos = context.getClickedPos().relative(context.getClickedFace());
        if (!level.getBlockState(firePos).isAir()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        level.setBlock(firePos, ModBlocks.NEGATIVE_FIRE.get().getStateForPlacement(firePos, level), 3);
        level.playSound(null,
                firePos.getX() + 0.5D, firePos.getY() + 0.5D, firePos.getZ() + 0.5D,
                SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F,
                0.6F + level.random.nextFloat() * 0.4F);
        return InteractionResult.CONSUME;
    }
}
