package com.mc.wfutobang.client;

import com.mc.wfutobang.portal.NegativeDimensions;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * 负世界的"整屏反色"效果。
 * <p>
 * 使用原版自带的后处理链 {@code minecraft:shaders/post/invert.json}
 * （与蜘蛛/末影人视角同款），进入负世界时开启，离开时关闭。
 * <p>
 * 说明：1.21.6 之后后处理 API 在版本间变动频繁（PostChain → PostEffect/ResourceKey）。
 * 这里用反射适配，找不到方法时静默降级为"不生效"，不影响游戏运行。
 * 若编译后确认了具体 API，可把这段替换为直接调用。
 */
public final class ClientNegativeEffects {

    private static boolean active;
    private static boolean resolved;
    private static Method applyMethod;
    private static Object invertEffect;

    private ClientNegativeEffects() {
    }

    /** 每帧/每 tick 调用：根据当前维度开启或关闭反色。 */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        boolean inNegative = minecraft.level.dimension().equals(NegativeDimensions.NEGATIVE_LEVEL);
        if (inNegative == active) {
            return;
        }
        if (!resolved) {
            resolved = true;
            resolve(minecraft);
        }
        if (applyMethod == null) {
            return;
        }
        try {
            applyMethod.invoke(minecraft.gameRenderer, inNegative ? invertEffect : null);
            active = inNegative;
        } catch (Throwable ignored) {
            // 适配失败就不开启，避免影响正常游玩
            applyMethod = null;
        }
    }

    /** 反射查找 1.21.6+ 的 PostEffect 应用方法。 */
    private static void resolve(Minecraft minecraft) {
        try {
            invertEffect = buildInvertEffectKey();
        } catch (Throwable ignored) {
            invertEffect = null;
        }
        if (invertEffect == null) {
            return;
        }
        for (Method method : minecraft.gameRenderer.getClass().getMethods()) {
            if (!method.getName().equals("setPostEffect")) {
                continue;
            }
            Class<?>[] params = method.getParameterTypes();
            if (params.length == 1 && params[0].isInstance(invertEffect)) {
                applyMethod = method;
                return;
            }
        }
    }

    /** 构造 minecraft:invert 的 PostEffect 资源键。 */
    private static Object buildInvertEffectKey() throws Throwable {
        Class<?> registries = Class.forName("net.minecraft.core.registries.Registries");
        Object registryKey = registries.getField("POST_EFFECT").get(null);
        ResourceLocation id = ResourceLocation.withDefaultNamespace("invert");
        // ResourceKey.create(RegistryKey, ResourceLocation)
        return ResourceKey.class
                .getMethod("create", ResourceKey.class, ResourceLocation.class)
                .invoke(null, registryKey, id);
    }
}
