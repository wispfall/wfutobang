package com.mc.wfutobang.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 负世界传送门方块。站进去后传送到负世界（或从负世界返回主世界）。
 * 为避免来回抖动，同一个实体 3 秒内只触发一次（见 NegativeDimensions）。
 */
public class NegativePortalBlock extends Block {

    public NegativePortalBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 21.9 起 entityInside 多了 InsideBlockEffectApplier 和 intersects 两个参数，这里不追加任何方块内效果。 */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effectApplier, boolean intersects) {
        if (level.isClientSide()) {
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!NegativeDimensions.canTeleport(entity)) {
            return;
        }
        NegativeDimensions.teleport(serverLevel, entity);
        // 极轻的音效与粒子，保持"负片"质感
        serverLevel.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.15F, 0.5F);
        serverLevel.sendParticles(ParticleTypes.PORTAL,
                pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                12, 0.4D, 0.6D, 0.4D, 0.02D);
    }

    /** 站上去时轻微下沉，营造"被吸入"的感觉。21.9 起 Block 里是 public，子类不能缩小可见性。 */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        super.fallOn(level, state, pos, entity, fallDistance * 0.2D);
    }
}
