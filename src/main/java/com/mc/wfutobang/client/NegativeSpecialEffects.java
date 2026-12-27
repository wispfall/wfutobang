package com.mc.wfutobang.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;

/**
 * 负世界的维度渲染效果：天空、日月、云层、昼夜沿用主世界那套，颜色整体取反。
 * <p>
 * 21.9 起 {@code SkyType} 的常量名有变动（{@code NORMAL} 已不存在），这里不去猜名字：
 * 构造时用已确认存在的 {@code NONE}，再覆写 {@link #skyType()} 在运行时取主世界的天空类型。
 * 天空/雾颜色经 {@link #getBrightnessDependentFogColor} 取反，形成"负片"观感；
 * 方块贴图反色由 ClientNegativeEffects 的后处理负责。
 */
public class NegativeSpecialEffects extends DimensionSpecialEffects {

    private static DimensionSpecialEffects overworldEffects;

    public NegativeSpecialEffects() {
        // 不加亮光照贴图、不用恒定环境光；天空类型见 skyType()
        // 21.9 起云层高度参数已移除，构造器只剩三个参数
        super(SkyType.NONE, false, false);
    }

    /** 运行时取主世界的天空类型（有天空盒、日月、星星）；取不到就退回无天空。 */
    @Override
    public SkyType skyType() {
        DimensionSpecialEffects overworld = overworld();
        return overworld != null ? overworld.skyType() : SkyType.NONE;
    }

    /** 天空/雾色取反：主世界亮色 → 负世界暗色，反之亦然。 */
    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(1.0D - color.x, 1.0D - color.y, 1.0D - color.z);
    }

    /** 不额外加雾，保持"负片"而不是灰蒙蒙。 */
    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    /** 从注册表拿主世界的维度效果，延迟到渲染时才查，避免注册时机过早。 */
    private static DimensionSpecialEffects overworld() {
        if (overworldEffects == null) {
            DimensionType type = BuiltInRegistries.DIMENSION_TYPE.get(BuiltinDimensionTypes.OVERWORLD);
            overworldEffects = type == null ? null : DimensionSpecialEffects.forType(type);
        }
        return overworldEffects;
    }
}
