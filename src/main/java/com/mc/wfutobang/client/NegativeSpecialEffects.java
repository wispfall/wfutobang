package com.mc.wfutobang.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/**
 * 负世界的维度渲染效果：主世界式天空（有太阳、月亮、星星和昼夜），颜色整体取反。
 * <p>
 * 天空盒类型用 NORMAL，天空颜色经 {@link #getBrightnessDependentFogColor} 取反：
 * 白天的蓝天变成暗橙色、夜晚的黑暗变成亮色，形成"负片"观感。
 * 方块贴图反色由 ClientNegativeEffects 的后处理负责。
 */
public class NegativeSpecialEffects extends DimensionSpecialEffects {

    public NegativeSpecialEffects() {
        // 有天空盒、不加亮光照贴图、不用恒定环境光
        // 21.9 起云层高度参数已移除，构造器只剩三个参数
        super(SkyType.NORMAL, false, false);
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
}
