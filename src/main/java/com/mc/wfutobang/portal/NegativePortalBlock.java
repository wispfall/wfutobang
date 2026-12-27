package com.mc.wfutobang.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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
        if (!NegativeDimensions.canTeleport(entity) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        NegativeDimensions.teleport(serverLevel, player);
        // 低沉的音效 + 墨黑粒子，紫黑色负片质感，刻意与下界传送门的紫色漩涡区分
        serverLevel.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.4F, 0.5F);
        serverLevel.sendParticles(ParticleTypes.SQUID_INK,
                pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                12, 0.4D, 0.6D, 0.4D, 0.02D);
    }

    /** 客户端：门洞里偶尔冒出墨黑粒子。 */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.SQUID_INK,
                    pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0.0D, 0.02D, 0.0D);
        }
    }

    /** 站上去时轻微下沉，营造"被吸入"的感觉。21.9 起 Block 里是 public，子类不能缩小可见性。 */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        super.fallOn(level, state, pos, entity, fallDistance * 0.2D);
    }
}
