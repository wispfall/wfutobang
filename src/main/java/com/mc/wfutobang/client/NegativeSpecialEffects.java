package com.mc.wfutobang.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 负世界的维度渲染效果：天空、日月、云层、昼夜沿用主世界那套，颜色整体取反。
 * <p>
 * 21.9 起 {@code SkyType} 的常量名有变动（{@code NORMAL} 已不存在），这里不去猜名字：
 * 构造时用已确认存在的 {@code NONE}，再覆写 {@link #skyType()} 返回主世界的天空类型。
 * 主世界的维度类型在动态注册表里（随世界加载），所以由客户端 tick 在世界加载后调用
 * {@link #resolveOverworldSkyType(RegistryAccess)} 去取。
 * <p>
 * 天空/雾颜色经 {@link #getBrightnessDependentFogColor} 取反，形成"负片"观感；
 * 方块贴图反色由 ClientNegativeEffects 的后处理负责。
 */
public class NegativeSpecialEffects extends DimensionSpecialEffects {

    private static final Logger LOG = LoggerFactory.getLogger("wfutobang");
    private static boolean resolved;
    private static SkyType overworldSkyType = SkyType.NONE;

    public NegativeSpecialEffects() {
        // 不加亮光照贴图、不用恒定环境光；天空类型见 skyType()
        // 21.9 起云层高度参数已移除，构造器只剩三个参数
        super(SkyType.NONE, false, false);
    }

    /** 返回主世界的天空类型（有天空盒、日月、星星）；还没取到时为无天空。 */
    @Override
    public SkyType skyType() {
        return overworldSkyType;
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

    /** 世界加载后从动态注册表取主世界的维度类型，读它的天空类型；只做一次。 */
    public static void resolveOverworldSkyType(RegistryAccess access) {
        if (resolved) {
            return;
        }
        resolved = true;
        try {
            // 1.21.10 的 Registry#get 返回 Optional<Reference<T>>，要从 Reference 里取值
            DimensionType type = access.lookupOrThrow(Registries.DIMENSION_TYPE)
                    .get(BuiltinDimensionTypes.OVERWORLD)
                    .map(Holder.Reference::value)
                    .orElse(null);
            DimensionSpecialEffects effects = type == null ? null : DimensionSpecialEffects.forType(type);
            if (effects != null && effects.skyType() != null) {
                overworldSkyType = effects.skyType();
                LOG.info("[负世界] 天空类型沿用主世界: {}", overworldSkyType);
            } else {
                LOG.info("[负世界] 没取到主世界的维度效果，天空保持关闭");
            }
        } catch (Throwable t) {
            LOG.info("[负世界] 读取主世界天空类型失败: {}", t.toString());
        }
    }
}
