package com.mc.wfutobang.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

/**
 * 客户端事件。
 * <p>
 * 说明：原本还有一个"负世界里物品名倒转"的 tooltip 处理，但 21.9 起 {@code ItemTooltipEvent}
 * 被移除，替代事件的类名未能核实，为避免再次编译失败先去掉，之后确认新事件再加回来。
 */
public class ClientEvents {

    private ClientEvents() {
    }

    /** 注册负世界的维度渲染效果（主世界式天空 + 雾色反色）。 */
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(
                ResourceLocation.fromNamespaceAndPath(com.mc.wfutobang.Wfutobang.MODID, "negative_world"),
                new NegativeSpecialEffects());
    }

    /** 每个客户端 tick 检查维度，切换整屏反色后处理。 */
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientNegativeEffects.tick();
        NameDebug.tick();
    }
}
