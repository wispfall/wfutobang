package com.mc.wfutobang.portal;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * 负火：手持负之元心右键方块点着。
 * <p>
 * 贴图是原版火焰反色改出来的蓝紫色火焰，模型沿用原版火焰的模板，朝向也和原版一样按周围实心方块决定。
 * <ul>
 *   <li>主世界：不扩散、不熄灭，一直烧着；</li>
 *   <li>负世界：每个 tick 有概率向周围 1 格内的空气扩散，不挑方块（原版只烧可燃方块），
 *       也有小概率自熄，不会无限铺满已加载区域。</li>
 *   <li>放在负元块门框旁时，按原版"点火激活传送门"的逻辑去检测门框（见 PortalPrompt）。</li>
 * </ul>
 */
public class NegativeFireBlock extends Block {

    /** 两次扩散判定之间的 tick 数（1.5 秒）。 */
    private static final int TICK_INTERVAL = 30;
    /** 负世界里每次判定的扩散概率。 */
    private static final float SPREAD_CHANCE = 0.4F;
    /** 负世界里每次判定的自熄概率。 */
    private static final float BURNOUT_CHANCE = 0.05F;

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;

    private static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION;
    static {
        Map<Direction, BooleanProperty> map = new EnumMap<>(Direction.class);
        map.put(Direction.NORTH, NORTH);
        map.put(Direction.EAST, EAST);
        map.put(Direction.SOUTH, SOUTH);
        map.put(Direction.WEST, WEST);
        map.put(Direction.UP, UP);
        PROPERTY_BY_DIRECTION = map;
    }

    public NegativeFireBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 同原版火焰：哪个方向贴着实心方块就点亮哪个方向属性，模型按这个决定贴地 / 贴墙 / 倒挂。 */
    private BlockState stateWithNeighbors(BlockGetter level, BlockPos pos) {
        BlockState state = this.defaultBlockState();
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = pos.relative(direction);
            boolean solid = level.getBlockState(neighbor).isSolidRender();
            if (direction == Direction.DOWN) {
                continue; // 原版 up 属性表示"头顶有实心方块"（倒挂火焰），脚下不参与
            }
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), solid);
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return stateWithNeighbors(context.getLevel(), context.getClickedPos());
    }

    /** 不经 BlockPlaceContext 的放置入口（负之元心右键点燃用）：按位置周围实心方块决定朝向。 */
    public BlockState getStateForPlacement(BlockPos pos, BlockGetter level) {
        return stateWithNeighbors(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess,
                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (direction == Direction.DOWN) {
            return state;
        }
        boolean solid = neighborState.isSolidRender();
        return state.setValue(PROPERTY_BY_DIRECTION.get(direction), solid);
    }

    /** 放下后：排一个扩散 tick，并走原版"点火 → 检查门框"的逻辑。 */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (level.isClientSide()) {
            return;
        }
        level.scheduleTick(pos, this, TICK_INTERVAL + level.random.nextInt(TICK_INTERVAL));
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            PortalPrompt.onNegativeFirePlaced(serverLevel, pos);
        }
    }

    /** 扩散与自熄。主世界直接返回（不扩散也不熄灭），只续排 tick。 */
    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, TICK_INTERVAL + random.nextInt(TICK_INTERVAL));
        if (!NegativeDimensions.NEGATIVE_LEVEL.equals(level.dimension())) {
            return;
        }
        if (random.nextFloat() < BURNOUT_CHANCE) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            return;
        }
        if (random.nextFloat() < SPREAD_CHANCE) {
            BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
            // 只在已加载区块里扩散，目标必须是空气（任何方块旁边的空气都行，不挑可燃性）
            if (!target.equals(pos) && level.hasChunkAt(target) && level.getBlockState(target).isAir()) {
                level.setBlock(target, stateWithNeighbors(level, target), 3);
            }
        }
    }

    /** 和原版火一样：碰到就把实体点着 8 秒。 */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effectApplier, boolean intersects) {
        if (level.isClientSide()) {
            return;
        }
        entity.setRemainingFireTicks(Math.max(entity.getRemainingFireTicks(), 160));
    }

    /** 和原版火一样是整格判定区域。 */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    /** 和原版火一样：光能穿过它向下传。 */
    @Override
    public boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP);
    }
}
