package com.mc.wfutobang;

import com.mc.wfutobang.client.ClientEvents;
import com.mc.wfutobang.portal.PortalPrompt;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Wfutobang.MODID)
public class Wfutobang {
    public static final String MODID = "wfutobang";

    public Wfutobang(IEventBus modEventBus) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);

        NeoForge.EVENT_BUS.addListener(PortalPrompt::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(PortalPrompt::onPlayerJoin);
        NeoForge.EVENT_BUS.addListener(PortalPrompt::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(PortalPrompt::onServerTick);
        NeoForge.EVENT_BUS.addListener(ExtensionHook::onServerTick);

        // 21.9 起 FMLEnvironment.dist 字段改成了 getDist() 方法
        if (FMLEnvironment.getDist().isClient()) {
            NeoForge.EVENT_BUS.addListener(ClientEvents::onClientTick);
            modEventBus.addListener(ClientEvents::registerDimensionEffects);
        }
    }
}
