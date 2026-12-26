package com.mc.wfutobang;

import com.mc.wfutobang.portal.NegativeDimensions;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 211 扩展钩子。
 * <p>
 * 只有当 ModList 中存在 mod211 时才启用。实体的模型、AI、掉落等内容全部由扩展模组实现，
 * 本模组只从注册表读取 EntityType，并在负世界中定期生成。
 */
public class ExtensionHook {

    /** 扩展模组的 mod id。 */
    public static final String EXTENSION_ID = "mod211";

    /** 扩展模组注册的实体 id（mod211:white_creature）。 */
    private static final ResourceLocation ENTITY_ID =
            ResourceLocation.fromNamespaceAndPath(EXTENSION_ID, "white_creature");

    /** 每 600 tick（30 秒）尝试生成一次。 */
    private static final int SPAWN_INTERVAL = 600;

    private static int tickCount;

    private ExtensionHook() {
    }

    /** 是否加载了 211 扩展模组。 */
    public static boolean isExtensionLoaded() {
        return ModList.get().isLoaded(EXTENSION_ID);
    }

    /** 从注册表读取扩展模组的实体类型，未加载或未注册时返回 null。 */
    public static EntityType<?> resolveEntityType() {
        if (!isExtensionLoaded()) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.get(ENTITY_ID)
                .map(net.minecraft.core.Holder.Reference::value)
                .orElse(null);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!isExtensionLoaded()) {
            return;
        }
        if (++tickCount % SPAWN_INTERVAL != 0) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel level = server.getLevel(NegativeDimensions.NEGATIVE_LEVEL);
        if (level == null) {
            return;
        }
        List<? extends ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        EntityType<?> type = resolveEntityType();
        if (type == null) {
            return;
        }
        // 21.9 起 MinecraftServer 没有 getRandom()，用维度自带的随机源
        net.minecraft.util.RandomSource random = level.getRandom();
        ServerPlayer player = players.get(random.nextInt(players.size()));
        double x = player.getX() + (random.nextDouble() - 0.5D) * 24.0D;
        double z = player.getZ() + (random.nextDouble() - 0.5D) * 24.0D;
        double y = player.getY() + 4.0D;

        // 21.9 起 EntityType.create 需要显式给出刷怪原因
        Entity entity = type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (entity == null) {
            return;
        }
        // 21.9 起 Entity 没有 moveTo 了，用 setPos + 旋转设置（这三个是稳定 API）
        entity.setPos(x, y, z);
        entity.setYRot(random.nextFloat() * 360.0F);
        entity.setXRot(0.0F);
        level.addFreshEntity(entity);
        // 极轻的提示音，避免刷怪过于突兀
        level.playSound(null, x, y, z,
                net.minecraft.sounds.SoundEvents.RESPAWN_ANCHOR_CHARGE,
                net.minecraft.sounds.SoundSource.HOSTILE, 0.1F, 0.4F);
    }
}
