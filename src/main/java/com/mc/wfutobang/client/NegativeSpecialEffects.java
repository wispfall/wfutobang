package com.mc.wfutobang.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * 负世界的维度效果：直接复用原版"主世界"那套。
 * <p>
 * 主世界效果本身就是完整的"有天空、日月星辰、日出日落、云层、昼夜"实现，
 * 负世界的"反色"由整屏后处理（ClientNegativeEffects）统一处理，天空和方块一起反。
 * <p>
 * 21.9 起 {@code SkyType} 的常量名有变动（{@code NORMAL} 已不存在），
 * 不再自己 new，直接取原版实例；万一取不到再退回无天空盒的空效果。
 */
public final class NegativeSpecialEffects {

    private NegativeSpecialEffects() {
    }

    /** 返回主世界同款的维度效果；取不到时退回一个什么都不做的空效果。 */
    public static DimensionSpecialEffects overworldLike() {
        DimensionSpecialEffects overworld = DimensionSpecialEffects.forType(Level.OVERWORLD);
        return overworld != null ? overworld : new DimensionSpecialEffects(SkyType.NONE, false, false);
    }

    /** 负世界的维度键，与 data/wfutobang/dimension/negative_world.json 对应。 */
    public static ResourceKey<Level> negativeKey() {
        return com.mc.wfutobang.portal.NegativeDimensions.NEGATIVE_LEVEL;
    }
}
