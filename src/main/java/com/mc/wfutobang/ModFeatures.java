package com.mc.wfutobang;

import com.mc.wfutobang.worldgen.BoundaryBiomeSource;
import com.mc.wfutobang.worldgen.InvertedGateFeature;
import com.mc.wfutobang.worldgen.NegativeSurfaceFeature;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, Wfutobang.MODID);

    /** 倒转之门：在世界地表低概率生成，框架为 4×5 的负元块，内部 2×3 空洞。 */
    public static final DeferredHolder<Feature<?>, InvertedGateFeature> INVERTED_GATE = FEATURES.register(
            "inverted_gate",
            () -> new InvertedGateFeature((Codec<NoneFeatureConfiguration>) NoneFeatureConfiguration.CODEC));

    /** 交界之处的地表负块。 */
    public static final DeferredHolder<Feature<?>, NegativeSurfaceFeature> NEGATIVE_SURFACE = FEATURES.register(
            "negative_surface",
            () -> new NegativeSurfaceFeature((Codec<NoneFeatureConfiguration>) NoneFeatureConfiguration.CODEC));

    /** 生物群系源：把交界之处注入主世界。21.9 起注册表里存的是 MapCodec 而不是 Codec。 */
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, Wfutobang.MODID);

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<BoundaryBiomeSource>>
            BOUNDARY_SOURCE = BIOME_SOURCES.register(
                    "boundary_zone", () -> BoundaryBiomeSource.CODEC);
}
