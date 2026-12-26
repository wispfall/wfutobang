package com.mc.wfutobang.worldgen;

import com.mc.wfutobang.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 倒转之门（对照用户示意图实现）。
 * <p>
 * 整体是从上往下倒挂的传送门遗址，而不是立在地上的：
 * <pre>
 *   v9-10  顶部岩板（负块，边缘随机缺角）
 *   v8     横梁（负块）
 *   v7     门框顶排（负元块，贴梁）
 *   v4-6   门框左右柱（负元块），中间 2×3 门洞留空
 *   v3     门框底排（负元块，悬空）
 *   两侧   倒挂立柱（负块）
 *   v0-2   底部阶梯料堆（负块，贴地）
 * </pre>
 * 示意图中的箱子和金块按标注去除，不生成。
 * 门框为标准 4×5、14 块负元块、内含 2×3 空洞，可被传送门检测逻辑识别。
 */
public class InvertedGateFeature extends Feature<NoneFeatureConfiguration> {

    public InvertedGateFeature(com.mojang.serialization.Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        BlockState fill = ModBlocks.NEGATIVE_BLOCK.get().defaultBlockState();
        BlockState frame = ModBlocks.NEGATIVE_FRAME_BLOCK.get().defaultBlockState();

        // 门框平面随机朝向；front 为朝向观察者的方向
        Direction right = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        Direction front = right.getClockWise();

        // ---------- 底部阶梯料堆（贴地） ----------
        for (int u = 1; u <= 4; u++) {
            int height = u <= 2 ? 2 : 3;
            for (int v = 0; v < height; v++) {
                set(level, p(origin, right, front, u, v, 0), fill);
            }
        }

        // ---------- 门框（14 块，门洞留空） ----------
        for (int u = 1; u <= 4; u++) {
            set(level, p(origin, right, front, u, 3, 1), frame); // 底排（悬空）
            set(level, p(origin, right, front, u, 7, 1), frame); // 顶排（贴梁）
        }
        for (int v = 4; v <= 6; v++) {
            set(level, p(origin, right, front, 1, v, 1), frame); // 左柱
            set(level, p(origin, right, front, 4, v, 1), frame); // 右柱
        }

        // ---------- 横梁 ----------
        for (int u = 0; u <= 5; u++) {
            for (int w = 1; w <= 2; w++) {
                set(level, p(origin, right, front, u, 8, w), fill);
            }
        }
        // 横梁左端台阶块
        set(level, p(origin, right, front, 0, 9, 1), fill);

        // ---------- 顶部岩板（两层，随机缺角） ----------
        for (int v = 9; v <= 10; v++) {
            for (int u = 0; u <= 5; u++) {
                for (int w = 0; w <= 2; w++) {
                    boolean corner = (u == 0 || u == 5) && (w == 0 || w == 2);
                    boolean edge = (u == 0 || u == 5) || (w == 0 || w == 2);
                    // 角上必缺一半、边缘随机缺、内部保留
                    if (corner && random.nextBoolean()) {
                        continue;
                    }
                    if (edge && v == 10 && random.nextBoolean()) {
                        continue;
                    }
                    set(level, p(origin, right, front, u, v, w), fill);
                }
            }
        }

        // ---------- 两侧倒挂立柱 ----------
        for (int v = 5; v <= 7; v++) {
            set(level, p(origin, right, front, 0, v, 0), fill); // 左柱
        }
        for (int v = 4; v <= 7; v++) {
            set(level, p(origin, right, front, 5, v, 0), fill); // 右柱（原箱子位置，去除）
        }

        // ---------- 框外随机点缀 6 块负元块（避开门洞与门框本体） ----------
        List<BlockPos> candidates = new ArrayList<>();
        for (int u = 1; u <= 4; u++) {
            for (int v = 4; v <= 7; v++) {
                candidates.add(p(origin, right, front, u, v, 0)); // 门框前面
            }
        }
        for (int v = 4; v <= 7; v++) {
            candidates.add(p(origin, right, front, 0, v, 1)); // 门框左外侧
            candidates.add(p(origin, right, front, 5, v, 1)); // 门框右外侧
        }
        for (int i = 0; i < 6 && !candidates.isEmpty(); i++) {
            BlockPos pos = candidates.remove(random.nextInt(candidates.size()));
            set(level, pos, frame);
        }
        return true;
    }

    /** 局部坐标 → 世界坐标：u 沿门框横向，v 向上，w 朝观察者。 */
    private static BlockPos p(BlockPos origin, Direction right, Direction front, int u, int v, int w) {
        return origin.relative(right, u).relative(front, w).offset(0, v, 0);
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }
}
