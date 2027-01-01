package com.mc.wfutobang.reversed;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@EventBusSubscriber
public final class CraftingGridReturnFix {

    private static Field craftSlotsField;

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        AbstractContainerMenu menu = findMenu(event);
        if (!(menu instanceof CraftingMenu craftingMenu)) return;

        try {
            if (craftSlotsField == null) {
                craftSlotsField = CraftingMenu.class.getDeclaredField("craftSlots");
                craftSlotsField.setAccessible(true);
            }
            var grid = (Container) craftSlotsField.get(craftingMenu);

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

    /** 不同 NeoForge 版本的方法名不一致，逐个尝试反射获取菜单 */
    private static AbstractContainerMenu findMenu(PlayerContainerEvent.Close event) {
        // 优先：事件对象上的方法
        for (String name : new String[]{"getContainerMenu", "getContainer", "getMenu"}) {
            try {
                Method m = event.getClass().getMethod(name);
                Object o = m.invoke(event);
                if (o instanceof AbstractContainerMenu menu) return menu;
            } catch (ReflectiveOperationException ignored) {
            }
        }
        // 兜底：关闭瞬间 player.containerMenu 还挂着正在关的菜单
        return playerMenu(event.getEntity());
    }

    private static AbstractContainerMenu playerMenu(Player player) {
        try {
            var f = Player.class.getField("containerMenu");
            Object o = f.get(player);
            if (o instanceof AbstractContainerMenu menu) return menu;
        } catch (ReflectiveOperationException ignored) {
        }
        return null;
    }
}

