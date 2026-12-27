package com.mc.wfutobang.portal;

import com.mc.wfutobang.ModBlocks;
import com.mc.wfutobang.NegativeUtils;
import com.mc.wfutobang.Wfutobang;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * "Are you human?" 传送门激活机制。
 * <p>
 * 流程：
 * <ol>
 *   <li>玩家右键负元块时检测周围是否存在标准传送门框架（14 块，含四角，内部 2×3 空洞）。</li>
 *   <li>存在则把该玩家记为"待回答"，并在聊天框发送询问。待答状态写入存档目录下的文本文件，
 *       因此未回答 n 之前每次进服都会再问一次。</li>
 *   <li>输入 /wfutobang n → 在 2×3 门洞内生成负世界传送门方块并清除待答状态。</li>
 *   <li>输入 /wfutobang y → 抛出异常，游戏进入崩溃界面；存档本身不受影响。</li>
 * </ol>
 * 说明：1.21.9 的签名聊天改造后聊天拦截事件不稳定，为一次成功改用命令方式接收 y/n，
 *       后续如需真正的聊天行输入可替换为 ServerChatEvent。
 */
public class PortalPrompt {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("wfutobang");

    public static final String PROMPT =
            "Are you human?[y/n]<Input \"/wfutobang n\" to continue.>";

    private static final String PENDING_FILE = "wfutobang_pending.txt";

    /** 待答玩家各自对应哪扇门框（内存即可，重进后按附近搜索兜底）。 */
    private static final Map<UUID, BlockPos> PENDING_FRAMES = new HashMap<>();

    private PortalPrompt() {
    }

    // ---------- 事件 ----------

    /** 每个服务器 tick：所有处于待答状态的玩家被冻结，不能移动。 */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!Pending.isPending(server, player.getUUID())) {
                continue;
            }
            // 极限缓慢 + 负跳跃高度 = 走不动跳不动；每 tick 刷新保持到回答为止
            player.setDeltaMovement(Vec3.ZERO);
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 9, true, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 60, 128, true, false, false));
        }
    }

    /** 玩家摆上负元块后自动检测：恰好拼出标准门框就发问。 */
    public static void onFrameFormed(ServerLevel level, BlockPos pos) {
        BlockPos origin = findPortalFrame(level, pos);
        if (origin == null) {
            return;
        }
        LOG.info("检测到完整门框，左下角 {}", origin.toShortString());
        for (Player player : level.players()) {
            if (player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) > 16.0D * 16.0D) {
                continue;
            }
            if (Pending.isPending(level.getServer(), player.getUUID())) {
                continue; // 已在待答中，不重复发问
            }
            prompt(level, player, origin);
        }
    }

    /** 记下待答状态与对应门框并发问。 */
    private static void prompt(ServerLevel level, Player player, BlockPos frameOrigin) {
        MinecraftServer server = level.getServer();
        Pending.mark(server, player.getUUID());
        PENDING_FRAMES.put(player.getUUID(), frameOrigin);
        player.displayClientMessage(Component.literal(PROMPT), false);
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = serverLevel.getBlockState(pos);
        if (!state.is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())) {
            return;
        }
        BlockPos origin = findPortalFrame(serverLevel, pos);
        if (origin == null) {
            // 不再静默：把最接近的那扇门画成格子图发给玩家，哪格不对一眼可见
            Player player = event.getEntity();
            describeFailure(serverLevel, pos, player);
            return;
        }
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        LOG.info("右键触发问答，玩家 {} 门框左下角 {}", player.getName().getString(), origin.toShortString());
        // 记下这扇门与待答状态（/wfutobang n 激活时按它找门），然后以玩家身份执行 prompt 命令发问
        PENDING_FRAMES.put(player.getUUID(), origin);
        Pending.mark(serverLevel.getServer(), player.getUUID());
        serverLevel.getServer().getCommands()
                .performPrefixedCommand(serverPlayer.createCommandSourceStack(), "wfutobang prompt");
        event.setCanceled(true);
    }

    /**
     * 门框检测失败时：以被右键的方块为基准，枚举它可能所在的 4×5 门框位置，
     * 取"不匹配格子最少"的那扇门画格子图发给玩家并写日志。
     * 格子含义：# 负元块  · 空气  o 传送门  X 不该出现的方块（括号里是方块 ID）
     */
    private static void describeFailure(ServerLevel level, BlockPos clicked, Player player) {
        Direction bestRight = Direction.EAST;
        BlockPos bestBase = null;
        int bestMiss = Integer.MAX_VALUE;
        for (Direction right : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            for (int u = -3; u <= 0; u++) {
                for (int v = -4; v <= 0; v++) {
                    BlockPos base = clicked.relative(right, -u).offset(0, -v, 0);
                    int miss = countMismatch(level, base, right);
                    if (miss < bestMiss) {
                        bestMiss = miss;
                        bestBase = base;
                        bestRight = right;
                    }
                }
            }
        }
        player.displayClientMessage(Component.literal(
                "[门框] 检测未通过：以左下角 " + bestBase.toShortString() + " 为基准有 " + bestMiss + " 格不符合。"), false);
        player.displayClientMessage(Component.literal("[门框] 格子图（上=高 4 宽，#=负元块 ·=空气 o=传送门 X=不符的方块）:"), false);
        for (int v = 4; v >= 0; v--) {
            StringBuilder row = new StringBuilder();
            for (int u = 0; u < 4; u++) {
                BlockPos p = bestBase.relative(bestRight, u).offset(0, v, 0);
                row.append(cell(level, p, u == 0 || u == 3 || v == 0 || v == 4)).append(' ');
            }
            player.displayClientMessage(Component.literal("  y+" + v + "  " + row), false);
            LOG.info("门框检测失败 左下角={} 沿={} y+{} {}", bestBase.toShortString(), bestRight.getName(), v, row);
        }
        player.displayClientMessage(Component.literal("[门框] 标准门框：4 宽 × 5 高，四边 14 块全是负元块（含四角），中间 2×3 空气或传送门。"), false);
    }

    /** 统计以 base 为左下角的 4×5 范围里有多少格不符合门框规则。 */
    private static int countMismatch(BlockGetter level, BlockPos base, Direction right) {
        int miss = 0;
        for (int u = 0; u < 4; u++) {
            for (int v = 0; v < 5; v++) {
                BlockPos pos = base.relative(right, u).offset(0, v, 0);
                BlockState state = level.getBlockState(pos);
                boolean edge = u == 0 || u == 3 || v == 0 || v == 4;
                boolean ok = edge ? state.is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())
                        : state.isAir() || state.is(ModBlocks.NEGATIVE_PORTAL.get());
                if (!ok) {
                    miss++;
                }
            }
        }
        return miss;
    }

    /** 单格字符：符合规则给符号，不符合给 X(方块ID)。 */
    private static String cell(BlockGetter level, BlockPos pos, boolean edge) {
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())) {
            return "#";
        }
        if (state.isAir()) {
            return edge ? "X(空气)" : "·";
        }
        if (state.is(ModBlocks.NEGATIVE_PORTAL.get())) {
            return edge ? "X(传送门)" : "o";
        }
        return "X(" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()) + ")";
    }

    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        if (server != null && Pending.isPending(server, player.getUUID())) {
            player.sendSystemMessage(Component.literal(PROMPT));
        }
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("wfutobang")
                        .then(Commands.literal("n").executes(ctx -> answer(ctx.getSource(), false)))
                        .then(Commands.literal("y").executes(ctx -> answer(ctx.getSource(), true)))
                        .then(Commands.literal("prompt").executes(ctx -> {
                            ctx.getSource().sendSystemMessage(Component.literal(PROMPT));
                            return 1;
                        }))
                        .then(Commands.literal("check").executes(ctx -> check(ctx.getSource()))));
    }

    /**
     * 诊断命令：扫描玩家周围 8 格内的负元块，按门框平面画出 4×5 格子图，
     * 报告检测是否通过；通过但没发问时直接补发。
     */
    private static int check(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("只有玩家可以用诊断。"));
            return 0;
        }
        ServerLevel level = (ServerLevel) player.level();
        BlockPos center = player.blockPosition();
        int radius = 8;
        List<BlockPos> frames = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (level.getBlockState(pos).is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())) {
                frames.add(pos.immutable());
            }
        }
        boolean pending = Pending.isPending(level.getServer(), player.getUUID());
        player.sendSystemMessage(Component.literal("[诊断] 待答状态: " + pending + "，周围负元块: " + frames.size() + " 块"));
        BlockPos found = findPortalFrameNear(level, center, radius);
        if (found != null) {
            player.sendSystemMessage(Component.literal("[诊断] 门框检测通过，左下角 " + found.toShortString()));
            if (!pending) {
                prompt(level, player, found);
                player.sendSystemMessage(Component.literal("[诊断] 已补发提问。"));
            }
            return 1;
        }
        if (frames.isEmpty()) {
            player.sendSystemMessage(Component.literal("[诊断] 8 格内没有负元块。"));
            return 1;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : frames) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        Direction right = (maxX - minX) >= (maxZ - minZ) ? Direction.EAST : Direction.SOUTH;
        BlockPos base = new BlockPos(minX, minY, minZ);
        player.sendSystemMessage(Component.literal("[诊断] 检测未通过。门框平面沿 " + right.getName()
                + "，分布范围 " + (maxX - minX + 1) + "×" + (maxY - minY + 1) + "(高)×" + (maxZ - minZ + 1)
                + "，左下角 " + base.toShortString()));
        player.sendSystemMessage(Component.literal("[诊断] 以左下角为基准的 4 宽 × 5 高 格子图（#=负元块 ·=空气 X=其它方块）:"));
        for (int v = 4; v >= 0; v--) {
            StringBuilder row = new StringBuilder();
            for (int u = 0; u < 4; u++) {
                BlockPos pos = base.relative(right, u).offset(0, v, 0);
                BlockState state = level.getBlockState(pos);
                row.append(state.is(ModBlocks.NEGATIVE_FRAME_BLOCK.get()) ? '#'
                        : state.isAir() ? '·'
                        : state.is(ModBlocks.NEGATIVE_PORTAL.get()) ? 'o' : 'X');
            }
            player.sendSystemMessage(Component.literal("  y+" + v + "  " + row));
        }
        player.sendSystemMessage(Component.literal("[诊断] 标准门框应为四边 #、中间 2×3 为 · 或已激活传送门 o，宽 4 高 5，必须含四角。"));
        return 1;
    }

    // ---------- 回答 ----------

    private static int answer(CommandSourceStack source, boolean yes) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("只有玩家可以回答。"));
            return 0;
        }
        if (yes) {
            // 显式触发崩溃：不修改任何存档数据，重进后存档完好
            throw new IllegalStateException(
                    "[wfutobang] 玩家 " + player.getName().getString() + " 回答了 y —— Are you human?");
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return 0;
        }
        // ServerPlayer 一定在服务端维度里，强转安全；不用已移除的 serverLevel()
        ServerLevel level = (ServerLevel) player.level();
        // 优先用发问时记下的那扇门；没有记录（如重进游戏后才回答）就搜附近
        BlockPos origin = PENDING_FRAMES.remove(player.getUUID());
        if (origin == null) {
            origin = findPortalFrameNear(level, player.blockPosition(), 12);
        }
        Pending.clear(server, player.getUUID());
        if (origin == null) {
            player.sendSystemMessage(Component.literal("附近没有可激活的传送门框架。"));
            return 1;
        }
        fillPortal(level, origin);
        player.sendSystemMessage(Component.literal("传送门已激活。"));
        return 1;
    }

    /** 在 2×3 门洞内填入传送门方块。 */
    private static void fillPortal(ServerLevel level, BlockPos origin) {
        BlockState portal = ModBlocks.NEGATIVE_PORTAL.get().defaultBlockState();
        Direction right = level.getBlockState(origin.relative(Direction.EAST, 1)).is(
                ModBlocks.NEGATIVE_FRAME_BLOCK.get()) ? Direction.EAST : Direction.SOUTH;
        for (int u = 1; u < 3; u++) {
            for (int v = 1; v < 4; v++) {
                level.setBlock(origin.relative(right, u).offset(0, v, 0), portal, 2);
            }
        }
    }

    // ---------- 框架检测 ----------

    /** 以任意一块负元块为起点，寻找完整的 4×5 传送门框架。 */
    public static BlockPos findPortalFrame(BlockGetter level, BlockPos pos) {
        for (Direction right : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            for (int u = -3; u <= 0; u++) {
                for (int v = -4; v <= 0; v++) {
                    BlockPos base = pos.relative(right, -u).offset(0, -v, 0);
                    if (isPortalFrame(level, base, right)) {
                        return base;
                    }
                }
            }
        }
        return null;
    }

    /** 在玩家附近搜索框架，用于回答 n 时定位门洞。 */
    public static BlockPos findPortalFrameNear(ServerLevel level, BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (level.getBlockState(pos).is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())) {
                BlockPos origin = findPortalFrame(level, pos);
                if (origin != null) {
                    return origin;
                }
            }
        }
        return null;
    }

    /** 4×5 框架：14 块负元块（含四角）+ 内部 2×3 为空气或已激活的传送门方块。 */
    private static boolean isPortalFrame(BlockGetter level, BlockPos base, Direction right) {
        for (int u = 0; u < 4; u++) {
            for (int v = 0; v < 5; v++) {
                BlockPos pos = base.relative(right, u).offset(0, v, 0);
                BlockState state = level.getBlockState(pos);
                boolean edge = u == 0 || u == 3 || v == 0 || v == 4;
                if (edge) {
                    if (!state.is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())) {
                        return false;
                    }
                } else if (!state.isAir() && !state.is(ModBlocks.NEGATIVE_PORTAL.get())) {
                    return false;
                }
            }
        }
        return true;
    }

    // ---------- 待答状态持久化 ----------

    /** 待回答玩家列表，存在存档目录下的文本文件中，未答 n 前每次进服都会再问。 */
    public static final class Pending {
        private Pending() {
        }

        private static Path file(MinecraftServer server) {
            return server.getWorldPath(LevelResource.ROOT).resolve(PENDING_FILE);
        }

        public static boolean isPending(MinecraftServer server, UUID id) {
            return read(server).contains(id.toString());
        }

        public static void mark(MinecraftServer server, UUID id) {
            List<String> list = read(server);
            String value = id.toString();
            if (!list.contains(value)) {
                list.add(value);
                write(server, list);
            }
        }

        public static void clear(MinecraftServer server, UUID id) {
            List<String> list = read(server);
            if (list.remove(id.toString())) {
                write(server, list);
            }
        }

        private static List<String> read(MinecraftServer server) {
            try {
                Path path = file(server);
                if (Files.exists(path)) {
                    return new ArrayList<>(Files.readAllLines(path, StandardCharsets.UTF_8));
                }
            } catch (IOException ignored) {
                // 读不到就当作没有待答玩家
            }
            return new ArrayList<>();
        }

        private static void write(MinecraftServer server, List<String> list) {
            try {
                Files.write(file(server), list, StandardCharsets.UTF_8);
            } catch (IOException ignored) {
                // 写失败只影响持久化，不影响当前会话
            }
        }
    }
}
