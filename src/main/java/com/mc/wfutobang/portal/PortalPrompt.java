package com.mc.wfutobang.portal;

import com.mc.wfutobang.ModBlocks;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * "Are you human?" 传送门激活机制。
 * <p>
 * 门框判定直接套原版下界传送门的逻辑（{@link NegativePortalShape}，移植自原版 PortalShape，
 * 只把黑曜石换成负元块）：宽 2~21、高 3~21，底边 / 两侧 / 顶边为负元块，四角可省，门洞为空。
 * <p>
 * 流程：
 * <ol>
 *   <li>玩家<b>空手右键</b>负元块：以被点方块的相邻空格为起点找门框（对应原版"在门框旁点火"）。</li>
 *   <li>找到就记为"待回答"，并以玩家身份执行 /wfutobang prompt 发问。待答状态写入存档目录，
 *       未回答 n 之前每次进服都会再问一次。</li>
 *   <li>/wfutobang n → 在门洞内生成负世界传送门方块并清除待答状态。</li>
 *   <li>/wfutobang y → 抛出异常，游戏进入崩溃界面；存档本身不受影响。</li>
 * </ol>
 * 手持负之元心右键方块点燃负火时，也按原版"点火激活传送门"的逻辑检测门框并发问（见 NegativeFireBlock）。
 * 玩家摆负元块拼出门框时也会自动检测并发问（见 NegativeFrameBlock）。
 */
public class PortalPrompt {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("wfutobang");

    public static final String PROMPT =
            "Are you human?[y/n]<Input \"/wfutobang n\" to continue.>";

    private static final String HINT = "[门框] 未检测到可激活的门框。规则同原版下界传送门："
            + "宽 2~21、高 3~21，底边 / 两侧 / 顶边为负元块（四角可省略），门洞内必须全空。";

    private static final String PENDING_FILE = "wfutobang_pending.txt";

    /** 待答玩家各自对应哪扇门（内存即可，重进后按附近搜索兜底）。 */
    private static final Map<UUID, NegativePortalShape> PENDING_FRAMES = new HashMap<>();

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

    /** 玩家摆上负元块后自动检测：周围拼出有效门框就发问。 */
    public static void onFrameFormed(ServerLevel level, BlockPos pos) {
        NegativePortalShape shape = findPortalShape(level, pos);
        if (shape == null) {
            return;
        }
        promptNearby(level, pos, shape);
    }

    /**
     * 负火点燃时触发，对应原版 BaseFireBlock.onPlace：从火所在格开始找一扇"未激活"的门框，
     * 找到就给附近的玩家发问。与原版唯一的区别是这里不直接生成传送门，而是先问"Are you human?"。
     */
    public static void onNegativeFirePlaced(ServerLevel level, BlockPos firePos) {
        NegativePortalShape.findEmptyPortalShape(level, firePos, Direction.Axis.X)
                .ifPresent(shape -> promptNearby(level, firePos, shape));
    }

    private static void promptNearby(ServerLevel level, BlockPos pos, NegativePortalShape shape) {
        LOG.info("检测到完整门框：{}", shape);
        for (Player player : level.players()) {
            if (player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) > 16.0D * 16.0D) {
                continue;
            }
            if (Pending.isPending(level.getServer(), player.getUUID())) {
                continue; // 已在待答中，不重复发问
            }
            prompt(level, player, shape);
        }
    }

    /** 记下待答状态与对应门框并发问。 */
    private static void prompt(ServerLevel level, Player player, NegativePortalShape shape) {
        MinecraftServer server = level.getServer();
        Pending.mark(server, player.getUUID());
        PENDING_FRAMES.put(player.getUUID(), shape);
        player.displayClientMessage(Component.literal(PROMPT), false);
    }

    /** 空手右键负元块 → 按原版规则找门框 → 执行 /wfutobang prompt。 */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        // 只响应空手右键，拿着东西右键交给原版处理
        if (!event.getItemStack().isEmpty()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = event.getPos();
        if (!serverLevel.getBlockState(pos).is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())) {
            return;
        }
        Player player = event.getEntity();
        NegativePortalShape shape = findPortalShape(serverLevel, pos);
        if (shape == null) {
            player.displayClientMessage(Component.literal(HINT), false);
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        LOG.info("右键触发问答，玩家 {} 门框 {}", player.getName().getString(), shape);
        // 记下这扇门与待答状态（/wfutobang n 激活时按它找门），然后以玩家身份执行 prompt 命令发问
        PENDING_FRAMES.put(player.getUUID(), shape);
        Pending.mark(serverLevel.getServer(), player.getUUID());
        serverLevel.getServer().getCommands()
                .performPrefixedCommand(serverPlayer.createCommandSourceStack(), "wfutobang prompt");
        event.setCanceled(true);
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
     * 诊断命令：扫描玩家周围 8 格内的负元块，按原版规则找门框；
     * 找到就报尺寸与朝向，没在待答中就补发提问。
     */
    private static int check(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("只有玩家可以用诊断。"));
            return 0;
        }
        ServerLevel level = (ServerLevel) player.level();
        BlockPos center = player.blockPosition();
        int radius = 8;
        int frames = 0;
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (level.getBlockState(pos).is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())) {
                frames++;
            }
        }
        boolean pending = Pending.isPending(level.getServer(), player.getUUID());
        player.sendSystemMessage(Component.literal("[诊断] 待答状态: " + pending + "，8 格内负元块: " + frames + " 块"));
        NegativePortalShape shape = findPortalShapeNear(level, center, radius);
        if (shape == null) {
            player.sendSystemMessage(Component.literal(HINT));
            return 1;
        }
        player.sendSystemMessage(Component.literal("[诊断] 门框检测通过：" + shape.width() + " 宽 × " + shape.height()
                + " 高，左下角 " + shape.bottomLeft().toShortString() + "，沿 " + shape.axis() + " 轴"));
        if (!pending) {
            prompt(level, player, shape);
            player.sendSystemMessage(Component.literal("[诊断] 已补发提问。"));
        }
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
        // ServerPlayer 一定在服务端维度里，强转安全
        ServerLevel level = (ServerLevel) player.level();
        // 优先用发问时记下的那扇门；没有记录（如重进游戏后才回答）就搜附近
        NegativePortalShape shape = PENDING_FRAMES.remove(player.getUUID());
        if (shape == null) {
            shape = findPortalShapeNear(level, player.blockPosition(), 12);
        }
        Pending.clear(server, player.getUUID());
        if (shape == null) {
            player.sendSystemMessage(Component.literal("附近没有可激活的传送门框架。"));
            return 1;
        }
        shape.createPortalBlocks(level);
        player.sendSystemMessage(Component.literal(
                "传送门已激活（" + shape.width() + " 宽 × " + shape.height() + " 高）。"));
        return 1;
    }

    // ---------- 门框检测（原版 PortalShape 逻辑） ----------

    /**
     * 以任意一块负元块为起点找门框：原版是从"门框旁被点火的空格"开始扫，
     * 这里把被点方块的 6 个相邻格逐个当起点试一遍，门框上任何一块都能定位到同一扇门。
     */
    public static NegativePortalShape findPortalShape(net.minecraft.world.level.LevelAccessor level, BlockPos framePos) {
        for (Direction dir : Direction.values()) {
            BlockPos start = framePos.relative(dir);
            if (!NegativePortalShape.isEmpty(level.getBlockState(start))) {
                continue;
            }
            Optional<NegativePortalShape> found =
                    NegativePortalShape.findEmptyPortalShape(level, start, Direction.Axis.X);
            if (found.isPresent()) {
                return found.get();
            }
        }
        return null;
    }

    /** 在玩家附近搜索门框，用于回答 n 时定位门洞。 */
    public static NegativePortalShape findPortalShapeNear(ServerLevel level, BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (level.getBlockState(pos).is(ModBlocks.NEGATIVE_FRAME_BLOCK.get())) {
                NegativePortalShape shape = findPortalShape(level, pos);
                if (shape != null) {
                    return shape;
                }
            }
        }
        return null;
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
