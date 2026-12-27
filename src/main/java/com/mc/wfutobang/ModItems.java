package com.mc.wfutobang;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 物品注册。
 * <p>
 * 21.9 起 Item.Properties 必须先 setId(注册键) 再构造物品，
 * 否则抛 "Item id not set"。
 */
public class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(Wfutobang.MODID);

    /** 元：普通合成材料。 */
    public static final DeferredItem<Item> YUAN = ITEMS.register(
            "yuan_item", id -> new Item(props(id)));

    /** 负之元心：手持右键方块点燃负火，同时也是合成材料。 */
    public static final DeferredItem<NegativeCoreItem> NEGATIVE_CORE = ITEMS.register(
            "negative_core_item", id -> new NegativeCoreItem(props(id)));

    /** 负块的方块物品。 */
    public static final DeferredItem<BlockItem> NEGATIVE_BLOCK_ITEM = ITEMS.register(
            "negative_block", id -> new BlockItem(ModBlocks.NEGATIVE_BLOCK.get(), props(id)));

    /** 负元块的方块物品。 */
    public static final DeferredItem<BlockItem> NEGATIVE_FRAME_ITEM = ITEMS.register(
            "negative_frame_block", id -> new BlockItem(ModBlocks.NEGATIVE_FRAME_BLOCK.get(), props(id)));

    /** 带注册键的物品属性。 */
    private static Item.Properties props(ResourceLocation id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }
}
