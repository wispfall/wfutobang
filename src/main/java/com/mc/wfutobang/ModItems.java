package com.mc.wfutobang;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(Wfutobang.MODID);

    /** 元：普通合成材料。 */
    public static final DeferredItem<Item> YUAN = ITEMS.register(
            "yuan_item", () -> new Item(new Item.Properties()));

    /** 负之元心：普通合成材料。 */
    public static final DeferredItem<Item> NEGATIVE_CORE = ITEMS.register(
            "negative_core_item", () -> new Item(new Item.Properties()));

    /** 负块的方块物品。 */
    public static final DeferredItem<BlockItem> NEGATIVE_BLOCK_ITEM = ITEMS.register(
            "negative_block",
            () -> new BlockItem(ModBlocks.NEGATIVE_BLOCK.get(), new Item.Properties()));

    /** 负元块的方块物品。 */
    public static final DeferredItem<BlockItem> NEGATIVE_FRAME_ITEM = ITEMS.register(
            "negative_frame_block",
            () -> new BlockItem(ModBlocks.NEGATIVE_FRAME_BLOCK.get(), new Item.Properties()));
}
