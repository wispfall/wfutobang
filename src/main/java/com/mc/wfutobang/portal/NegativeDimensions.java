package com.mc.wfutobang.portal;

import com.mc.wfutobang.ModBlocks;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * 负世界维度相关工具：维度键、传送、冷却。
 */
public final class NegativeDimensions {
    /** 负世界的维度键，与 data/wfutobang/dimension/negative_world.json 对应。 */
    public static final ResourceKey<Level> NEGATIVE_LEVEL = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(com.mc.wfutobang.Wfutobang.MODID, "negative_world"));
    /** 同一玩家两次传送的最短间隔（tick）。 */
    private static final long COOLDOWN_TICKS = 60L;
    private static final Map<UUID, Long> LAST_TELEPORT = new HashMap<>();
    private NegativeDimensions() {
    }
    public static boolean canTeleport(Entity entity) {
        if (!(entity instanceof ServerPlayer)) {
            return false;
        }
        Long last = LAST_TELEPORT.get(entity.getUUID());
        long now = entity.level().getGameTime();
        return last == null || now - last >= COOLDOWN_TICKS;
    }

    /**
     * 在主世界与负世界之间往返。
     * <p>
     * 落点 = 来时位置沿朝向的反方向退 2 格并落到地表，这样玩家不会站回传送门里来回弹；
     * 落点附近没有传送门时，在面前补建一扇标准回程门（4×5 负元块框架 + 2×3 门洞）。
     */
    public static void teleport(ServerLevel from, ServerPlayer player) {
        MinecraftServer server = from.getServer();
        if (server == null) {
            return;
        }
        ResourceKey<Level> target = from.dimension().equals(NEGATIVE_LEVEL)
                ? Level.OVERWORLD
                : NEGATIVE_LEVEL;
        ServerLevel destination = server.getLevel(target);
        if (destination == null) {
            return;
        }
        float yaw = player.getYRot();
        double forwardX = -Mth.sin(yaw * Mth.DEG_TO_RAD);
        double forwardZ = Mth.cos(yaw * Mth.DEG_TO_RAD);
        int bx = Mth.floor(player.getX() - forwardX * 2.0D);
        int bz = Mth.floor(player.getZ() - forwardZ * 2.0D);
        int by = surfaceY(destination, bx, bz);
        LAST_TELEPORT.put(player.getUUID(), from.getGameTime());
        player.teleportTo(destination, bx + 0.5D, by, bz + 0.5D, Set.of(), yaw, player.getXRot(), true);
        buildReturnPortal(destination, bx, by, bz);
    }

    /**
     * 地表高度。必须先把目标区块同步加载（或生成）好再查：
     * 1.21.9 起 {@code Level.getHeight} 对未加载的区块不去生成，直接返回世界最底层（min_y），
     * 这就是之前传送过去总落在 -64 的原因。
     */
    private static int surfaceY(ServerLevel level, int x, int z) {
        Heightmap.Types type = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        try {
            LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
            if (chunk != null) {
                return chunk.getHeight(type, x & 15, z & 15) + 1;
            }
        } catch (IllegalStateException ignored) {
            // 区块生成失败时退回原方法，至少不中断传送
        }
        return level.getHeight(type, x, z);
    }

    /** 在落点以南 2 格建一扇标准回程门，门洞朝向落点；附近已有传送门则不建。 */
    private static void buildReturnPortal(ServerLevel level, int x, int y, int z) {
        for (BlockPos pos : BlockPos.betweenClosed(x - 6, y - 6, z - 6, x + 6, y + 6, z + 6)) {
            if (level.getBlockState(pos).is(ModBlocks.NEGATIVE_PORTAL.get())) {
                return;
            }
        }
        int frameZ = z + 2;
        int frameX = x - 2;
        int baseY = Math.max(surfaceY(level, frameX, frameZ), surfaceY(level, frameX + 3, frameZ));
        BlockPos base = new BlockPos(frameX, baseY, frameZ);
        for (int u = 0; u < 4; u++) {
            for (int v = 0; v < 5; v++) {
                BlockPos pos = base.offset(u, v, 0);
                boolean edge = u == 0 || u == 3 || v == 0 || v == 4;
                level.setBlock(pos, edge
                        ? ModBlocks.NEGATIVE_FRAME_BLOCK.get().defaultBlockState()
                        : ModBlocks.NEGATIVE_PORTAL.get().defaultBlockState(), 2 | 16);
            }
        }
        // 清出门前两排、地面以上三层的障碍（不动地面），保证玩家能看见并走进去
        for (int u = 0; u < 4; u++) {
            for (int dz = 1; dz <= 2; dz++) {
                for (int v = 1; v <= 3; v++) {
                    BlockPos pos = base.offset(u, v, -dz);
                    if (level.getBlockState(pos).isSolid()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
                    }
                }
            }
        }
    }
}
