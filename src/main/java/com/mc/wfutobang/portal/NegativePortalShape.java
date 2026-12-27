package com.mc.wfutobang.portal;

import com.mc.wfutobang.ModBlocks;
import java.util.Optional;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.mutable.MutableInt;

/**
 * 负世界传送门门框判定，逐行移植原版 {@code net.minecraft.world.level.portal.PortalShape}（1.21.10）。
 * <p>
 * 与原版唯一的区别是"门框材料"：原版是黑曜石，这里是负元块。
 * 规则和原版完全一致：
 * <ul>
 *   <li>宽 2~21、高 3~21；</li>
 *   <li>底边、左右两侧、顶边必须是门框材料，四个角可以省略；</li>
 *   <li>门洞内必须是空气、火或已有的传送门方块；</li>
 *   <li>{@link #findEmptyPortalShape} 只接受"门洞里一个传送门方块都没有"的门框（对应原版点燃前的状态）。</li>
 * </ul>
 * 从门洞里任意一格开始扫，所以点门框的任意一块都能定位到同一扇门。
 */
public final class NegativePortalShape {

    private static final int MIN_WIDTH = 2;
    private static final int MAX_WIDTH = 21;
    private static final int MIN_HEIGHT = 3;
    private static final int MAX_HEIGHT = 21;

    private final Direction.Axis axis;
    private final Direction rightDir;
    private final int numPortalBlocks;
    private final BlockPos bottomLeft;
    private final int height;
    private final int width;

    private NegativePortalShape(Direction.Axis axis, int numPortalBlocks, Direction rightDir,
                                BlockPos bottomLeft, int width, int height) {
        this.axis = axis;
        this.numPortalBlocks = numPortalBlocks;
        this.rightDir = rightDir;
        this.bottomLeft = bottomLeft;
        this.width = width;
        this.height = height;
    }

    /** 原版 findEmptyPortalShape：在给定门洞格周围找一扇"未激活"的有效门框，先试 X 轴再试 Z 轴。 */
    public static Optional<NegativePortalShape> findEmptyPortalShape(LevelAccessor level, BlockPos pos, Direction.Axis axis) {
        return findPortalShape(level, pos, shape -> shape.isValid() && shape.numPortalBlocks == 0, axis);
    }

    public static Optional<NegativePortalShape> findPortalShape(LevelAccessor level, BlockPos pos,
                                                                 Predicate<NegativePortalShape> predicate, Direction.Axis axis) {
        Optional<NegativePortalShape> result = Optional.of(findAnyShape(level, pos, axis)).filter(predicate);
        if (result.isPresent()) {
            return result;
        }
        Direction.Axis other = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        return Optional.of(findAnyShape(level, pos, other)).filter(predicate);
    }

    /** 原版 findAnyShape：从门洞内任意一格出发，算出这扇门的左下角、宽、高。 */
    public static NegativePortalShape findAnyShape(BlockGetter level, BlockPos pos, Direction.Axis axis) {
        Direction rightDir = axis == Direction.Axis.X ? Direction.WEST : Direction.SOUTH;
        BlockPos bottomLeft = calculateBottomLeft(level, rightDir, pos);
        if (bottomLeft == null) {
            return new NegativePortalShape(axis, 0, rightDir, pos, 0, 0);
        }
        int width = calculateWidth(level, bottomLeft, rightDir);
        if (width == 0) {
            return new NegativePortalShape(axis, 0, rightDir, bottomLeft, 0, 0);
        }
        MutableInt numPortalBlocks = new MutableInt();
        int height = calculateHeight(level, bottomLeft, rightDir, width, numPortalBlocks);
        return new NegativePortalShape(axis, numPortalBlocks.getValue(), rightDir, bottomLeft, width, height);
    }

    /** 原版 calculateBottomLeft：先竖直往下走到贴着底边，再水平往左走到贴着左边。 */
    @Nullable
    private static BlockPos calculateBottomLeft(BlockGetter level, Direction rightDir, BlockPos pos) {
        int minY = Math.max(level.getMinY(), pos.getY() - MAX_HEIGHT);
        while (pos.getY() > minY && isEmpty(level.getBlockState(pos.below()))) {
            pos = pos.below();
        }
        Direction leftDir = rightDir.getOpposite();
        int distance = getDistanceUntilEdgeAboveFrame(level, pos, leftDir) - 1;
        if (distance < 0) {
            return null;
        }
        return pos.relative(leftDir, distance);
    }

    /** 原版 calculateWidth：从左下角向右扫，必须是 2~21 格。 */
    private static int calculateWidth(BlockGetter level, BlockPos pos, Direction rightDir) {
        int distance = getDistanceUntilEdgeAboveFrame(level, pos, rightDir);
        if (distance < MIN_WIDTH || distance > MAX_WIDTH) {
            return 0;
        }
        return distance;
    }

    /**
     * 原版 getDistanceUntilEdgeAboveFrame：沿 rightDir 逐格走，每格必须是"空洞"且脚下是门框材料，
     * 遇到第一块门框材料就返回走过的距离；任何一格不满足就返回 0。
     */
    private static int getDistanceUntilEdgeAboveFrame(BlockGetter level, BlockPos pos, Direction rightDir) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 0; i <= MAX_WIDTH; ++i) {
            cursor.set(pos).move(rightDir, i);
            BlockState state = level.getBlockState(cursor);
            if (!isEmpty(state)) {
                if (!isFrame(level, cursor)) {
                    break;
                }
                return i;
            }
            BlockPos below = cursor.below();
            if (!isFrame(level, below)) {
                break;
            }
        }
        return 0;
    }

    /** 原版 calculateHeight：算高度并校验顶边。 */
    private static int calculateHeight(BlockGetter level, BlockPos pos, Direction rightDir, int width, MutableInt numPortalBlocks) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int height = getDistanceUntilTop(level, pos, rightDir, cursor, width, numPortalBlocks);
        if (height < MIN_HEIGHT || height > MAX_HEIGHT || !hasTopFrame(level, pos, rightDir, cursor, width, height)) {
            return 0;
        }
        return height;
    }

    /** 原版 hasTopFrame：顶边每一格都必须是门框材料。 */
    private static boolean hasTopFrame(BlockGetter level, BlockPos pos, Direction rightDir, BlockPos.MutableBlockPos cursor,
                                      int width, int height) {
        for (int i = 0; i < width; ++i) {
            BlockPos.MutableBlockPos check = cursor.set(pos).move(Direction.UP, height).move(rightDir, i);
            if (!isFrame(level, check)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 原版 getDistanceUntilTop：逐层向上，左右两侧必须是门框材料、门洞必须是空洞，
     * 任何一层不满足就返回当前层数；顺便数门洞里已有的传送门方块。
     */
    private static int getDistanceUntilTop(BlockGetter level, BlockPos pos, Direction rightDir, BlockPos.MutableBlockPos cursor,
                                          int width, MutableInt numPortalBlocks) {
        for (int y = 0; y < MAX_HEIGHT; ++y) {
            BlockPos.MutableBlockPos left = cursor.set(pos).move(Direction.UP, y).move(rightDir, -1);
            if (!isFrame(level, left)) {
                return y;
            }
            BlockPos.MutableBlockPos right = cursor.set(pos).move(Direction.UP, y).move(rightDir, width);
            if (!isFrame(level, right)) {
                return y;
            }
            for (int i = 0; i < width; ++i) {
                BlockPos.MutableBlockPos cell = cursor.set(pos).move(Direction.UP, y).move(rightDir, i);
                BlockState state = level.getBlockState(cell);
                if (!isEmpty(state)) {
                    return y;
                }
                if (state.is(ModBlocks.NEGATIVE_PORTAL.get())) {
                    numPortalBlocks.increment();
                }
            }
        }
        return MAX_HEIGHT;
    }

    /** 原版 isEmpty：空气、火、传送门方块都算"空洞"；负火同原版的火，放在门洞里不影响点燃。 */
    public static boolean isEmpty(BlockState state) {
        return state.isAir() || state.is(BlockTags.FIRE) || state.is(ModBlocks.NEGATIVE_FIRE.get())
                || state.is(ModBlocks.NEGATIVE_PORTAL.get());
    }

    private static boolean isFrame(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.NEGATIVE_FRAME_BLOCK.get());
    }

    public boolean isValid() {
        return this.width >= MIN_WIDTH && this.width <= MAX_WIDTH
                && this.height >= MIN_HEIGHT && this.height <= MAX_HEIGHT;
    }

    /** 原版 isComplete：有效且门洞已全部是传送门方块。 */
    public boolean isComplete() {
        return this.isValid() && this.numPortalBlocks == this.width * this.height;
    }

    /** 原版 createPortalBlocks：把整个门洞填成传送门方块。 */
    public void createPortalBlocks(LevelAccessor level) {
        BlockState portal = ModBlocks.NEGATIVE_PORTAL.get().defaultBlockState();
        BlockPos.betweenClosed(this.bottomLeft, this.bottomLeft.above(this.height - 1).relative(this.rightDir, this.width - 1))
                .forEach(pos -> level.setBlock(pos, portal, 18));
    }

    public Direction.Axis axis() {
        return this.axis;
    }

    public Direction rightDir() {
        return this.rightDir;
    }

    public BlockPos bottomLeft() {
        return this.bottomLeft;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    /** 便于日志：左下角 + 尺寸 + 朝向。 */
    @Override
    public String toString() {
        return this.bottomLeft.toShortString() + " " + this.width + "x" + this.height + " 沿 " + this.axis;
    }
}
