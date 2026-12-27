package com.mc.wfutobang;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 创造模式物品栏里的 wfutobang 分类。 */
public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Wfutobang.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> WFUTOBANG = TABS.register(
            "wfutobang",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.wfutobang"))
                    .icon(() -> new ItemStack(ModItems.NEGATIVE_CORE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.YUAN.get());
                        output.accept(ModItems.NEGATIVE_CORE.get());
                        output.accept(ModItems.NEGATIVE_BLOCK_ITEM.get());
                        output.accept(ModItems.NEGATIVE_FRAME_ITEM.get());
                    })
                    .build());
}
