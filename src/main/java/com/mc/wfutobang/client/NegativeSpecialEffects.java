package com.mc.wfutobang.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/**
 * 负世界的维度渲染效果：整体走"负片"色调。
 * <p>
 * 天空、雾、云层都取反色，形成与主世界相反的观感。
 * 注意：这是维度级的天空/雾渲染，方块贴图反色由 ClientNegativeEffects 的后处理负责。
 */
public class NegativeSpecialEffects extends DimensionSpecialEffects {

    public NegativeSpecialEffects() {
        // 无天空盒、不加亮光照贴图、不用恒定环境光
        // 21.9 起云层高度参数已移除，构造器只剩三个参数
        super(SkyType.NONE, false, false);
    }

    /** 雾色取反：主世界亮色 → 负世界暗色，反之亦然。 */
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
