package com.mc.wfutobang.portal;

import com.mc.wfutobang.ModBlocks;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import java.util.Set;

/**
 * 负世界维度相关工具：维度键、传送、冷却。
 */
public final class NegativeDimensions {
    /** 负世界的维度键，与 data/wfutobang/dimension/negative_world.json 对应。 */
    public static final ResourceKey<Level> NEGATIVE_LEVEL = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(com.mc.wfutobang.Wfutobang.MODID, "negative_world"));

    /** 同一实体两次传送的最短间隔（tick）。 */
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

    /** 在主世界与负世界之间往返；落地处若没有回程传送门，会补建一个 2×3 的传送门方块。 */
    public static void teleport(ServerLevel from, Entity entity) {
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
        double x = entity.getX();
        double y = Math.max(destination.getMinY() + 2, entity.getY());
        double z = entity.getZ();
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();

        LAST_TELEPORT.put(entity.getUUID(), from.getGameTime());

        if (entity instanceof ServerPlayer player) {
            player.teleportTo(destination, x, y, z, Set.of(), yaw, pitch, true);
        } else {
            entity.teleportTo(destination, x, y, z, Set.of(), yaw, pitch, true);
        }
        buildReturnPortal(destination, BlockPos.containing(x, y, z));
    }

    /** 在落点铺一个 2×3 的传送门方块，避免玩家被"困"在负世界。 */
    private static void buildReturnPortal(ServerLevel level, BlockPos base) {
        BlockState portal = ModBlocks.NEGATIVE_PORTAL.get().defaultBlockState();
        int air = 0;
        for (int dx = 0; dx < 2; dx++) {
            for (int dz = 0; dz < 3; dz++) {
                BlockPos pos = base.offset(dx, air, dz);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, portal, 2);
                }
            }
        }
    }
}
