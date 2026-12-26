package com.mc.wfutobang.worldgen;

import com.mc.wfutobang.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 交界之处的地表替换：把放置点周围的地表与次表层换成负块。
 * <p>
 * 原版地表方块由噪声设置的地表规则决定，模组无法直接覆盖，因此这里用放置地物
 * 在交界之处生物群系内"刷"出负块地表。
 */
public class NegativeSurfaceFeature extends Feature<NoneFeatureConfiguration> {

    /** 单次覆盖半径。 */
    private static final int RADIUS = 2;

    public NegativeSurfaceFeature(com.mojang.serialization.Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        BlockState state = ModBlocks.NEGATIVE_BLOCK.get().defaultBlockState();

        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                BlockPos top = origin.offset(dx, 0, dz);
                level.setBlock(top, state, 2);
                level.setBlock(top.below(), state, 2);
            }
        }
        return true;
    }
}
