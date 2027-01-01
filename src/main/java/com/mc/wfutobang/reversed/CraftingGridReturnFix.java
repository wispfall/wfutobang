package com.mc.wfutobang.reversed;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

import java.lang.reflect.Field;

@EventBusSubscriber
public final class CraftingGridReturnFix {

    private static Field craftSlotsField;

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getEntity().level().isClientSide())) return;      // 只在服务端处理
        if (!(event.getContainerMenu() instanceof CraftingMenu menu)) return;

        // 只管倒转工作台（判断用不到 ReversedContent 内部细节，直接按方块位置查）
        var pos = event.getPos();
        var state = event.getLevel().getBlockState(pos);
        if (!(state.getBlock() instanceof ReversedContent.ReversedCraftingTableBlock)) return;

        try {
            if (craftSlotsField == null) {
                craftSlotsField = CraftingMenu.class.getDeclaredField("craftSlots");
                craftSlotsField.setAccessible(true);
            }
            var grid = (net.minecraft.world.Container) craftSlotsField.get(menu);

            Player player = event.getEntity();
            for (int i = 0; i < grid.getContainerSize(); i++) {
                ItemStack stack = grid.getItem(i);
                if (!stack.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(stack);
                    grid.setItem(i, ItemStack.EMPTY);
                }
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }
}

