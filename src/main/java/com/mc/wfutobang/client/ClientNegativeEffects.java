package com.mc.wfutobang.client;

import com.mc.wfutobang.portal.NegativeDimensions;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 负世界的"整屏反色"效果。
 * <p>
 * 使用原版自带的后处理 {@code minecraft:invert}
 * （与蜘蛛视角同款），进入负世界时开启，离开时关闭。
 * <p>
 * 1.21.6 之后后处理 API 在版本间变动频繁，这里用反射适配；
 * 每一步的成败都写进日志（搜 "[负世界]"），游戏里反色没生效时看日志就知道卡在哪一步。
 */
public final class ClientNegativeEffects {

    private static final Logger LOG = LoggerFactory.getLogger("wfutobang");
    /** 原版可能在切换视角实体时清掉后处理，所以定期重新套用。 */
    private static final int REAPPLY_INTERVAL = 40;

    private static boolean active;
    private static boolean resolved;
    private static int tickCounter;
    private static Method applyMethod;
    private static Method clearMethod;
    private static Object invertEffect;

    private ClientNegativeEffects() {
    }

    /** 每个客户端 tick：根据当前维度开启或关闭反色。 */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.gameRenderer == null) {
            return;
        }
        NegativeSpecialEffects.resolveOverworldSkyType(minecraft.level.registryAccess());
        boolean inNegative = minecraft.level.dimension().equals(NegativeDimensions.NEGATIVE_LEVEL);
        if (inNegative != active) {
            if (!resolved) {
                resolved = true;
                resolve(minecraft);
            }
            active = inNegative;
            apply(minecraft, inNegative);
            return;
        }
        if (inNegative && ++tickCounter % REAPPLY_INTERVAL == 0) {
            apply(minecraft, true);
        }
    }

    private static void apply(Minecraft minecraft, boolean enable) {
        try {
            if (enable) {
                if (applyMethod != null) {
                    applyMethod.invoke(minecraft.gameRenderer, invertEffect);
                }
            } else if (clearMethod != null) {
                clearMethod.invoke(minecraft.gameRenderer);
            }
        } catch (Throwable t) {
            LOG.warn("[负世界] 切换反色后处理失败: {}", t.toString());
        }
    }

    /** 反射查找 GameRenderer 上接收 PostEffect 资源键的方法和清除方法。 */
    private static void resolve(Minecraft minecraft) {
        invertEffect = findInvertEffectKey();
        if (invertEffect == null) {
            LOG.info("[负世界] 构造 minecraft:invert 效果键失败，反色效果关闭");
            return;
        }
        for (Method method : minecraft.gameRenderer.getClass().getMethods()) {
            String name = method.getName().toLowerCase(Locale.ROOT);
            if (!name.contains("posteffect") || method.getParameterCount() != 1) {
                continue;
            }
            if (name.startsWith("clear")) {
                clearMethod = method;
            } else if (method.getParameterTypes()[0].isInstance(invertEffect)) {
                applyMethod = method;
            }
        }
        LOG.info("[负世界] 反色后处理: 应用方法={} 清除方法={}", applyMethod, clearMethod);
    }

    /** 构造 minecraft:invert 的 PostEffect 资源键。 */
    private static Object findInvertEffectKey() {
        // 21.9 渲染重构后注册表字段改了名，逐个候选试，并把命中的名字打出来
        String[] candidates = {"POST_EFFECT", "POST_CHAIN", "POST_EFFECTS", "POST_CHAINS"};
        try {
            Class<?> registries = Class.forName("net.minecraft.core.registries.Registries");
            for (String name : candidates) {
                try {
                    Object registryKey = registries.getField(name).get(null);
                    LOG.info("[负世界] PostEffect 注册表字段: Registries.{}", name);
                    return ResourceKey.class
                            .getMethod("create", ResourceKey.class, ResourceLocation.class)
                            .invoke(null, registryKey, ResourceLocation.withDefaultNamespace("invert"));
                } catch (NoSuchFieldException ignored) {
                    // 这个名字不存在，试下一个
                }
            }
            LOG.info("[负世界] Registries 里没有 PostEffect 注册表字段，候选已全部试过");
        } catch (Throwable t) {
            LOG.info("[负世界] 查找 PostEffect 注册表失败: {}", t.toString());
        }
        return null;
    }
}
