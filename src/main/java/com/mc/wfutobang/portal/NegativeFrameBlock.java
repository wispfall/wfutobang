package com.mc.wfutobang.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 负元块。除了作为门框材料，还负责一件事：
 * 玩家摆上（或补上）任意一块负元块时，检查周围是否恰好拼出
 * 标准 4×5 门框（14 块含四角、内部 2×3 空洞）——拼出即自动发问。
 * <p>
 * 世界生成期间也会走 onPlace，但此时 level 不是 ServerLevel，直接跳过。
 */
public class NegativeFrameBlock extends Block {

    public NegativeFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        LOG.info("负元块放置于 {}，开始检测门框", pos);
        PortalPrompt.onFrameFormed(serverLevel, pos);
    }

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("wfutobang");
}
