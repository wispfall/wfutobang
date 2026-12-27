package com.mc.wfutobang.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 语言键诊断：进游戏后只跑一次，把物品/方块/实体在运行时真实的翻译键、
 * 以及语言表里有没有这个键，打到日志里。用来排查"语言文件在、名字却显示键名"。
 */
public final class NameDebug {

    private static final Logger LOG = LoggerFactory.getLogger("wfutobang");
    private static boolean done;

    private NameDebug() {
    }

    public static void tick() {
        if (done || Minecraft.getInstance().level == null) {
            return;
        }
        done = true;
        try {
        for (String ns : List.of("wfutobang", "mod211")) {
            LOG.info("[语言诊断] ===== 命名空间 {} =====", ns);
            for (Item item : BuiltInRegistries.ITEM) {
                if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(ns)) {
                    continue;
                }
                String key = item.getDescriptionId();
                LOG.info("[语言诊断] 物品 {}  类型={}  键={}  语言表有={}",
                        BuiltInRegistries.ITEM.getKey(item), item.getClass().getSimpleName(), key, I18n.exists(key));
                if (item instanceof BlockItem blockItem) {
                    String blockKey = blockItem.getBlock().getDescriptionId();
                    LOG.info("[语言诊断]   对应方块键={}  语言表有={}", blockKey, I18n.exists(blockKey));
                }
            }
            for (Block block : BuiltInRegistries.BLOCK) {
                if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(ns)) {
                    continue;
                }
                String key = block.getDescriptionId();
                LOG.info("[语言诊断] 方块 {}  键={}  语言表有={}", BuiltInRegistries.BLOCK.getKey(block), key, I18n.exists(key));
            }
            BuiltInRegistries.ENTITY_TYPE.forEach(entityType -> {
                if (BuiltInRegistries.ENTITY_TYPE.getKey(entityType).getNamespace().equals(ns)) {
                    String key = entityType.getDescriptionId();
                    LOG.info("[语言诊断] 实体 {}  键={}  语言表有={}", BuiltInRegistries.ENTITY_TYPE.getKey(entityType), key, I18n.exists(key));
                }
            });
        }
        LOG.info("[语言诊断] ===== 结束 =====");
        } catch (Throwable t) {
            LOG.info("[语言诊断] 自身出错: {}", t.toString());
        }
    }
}
