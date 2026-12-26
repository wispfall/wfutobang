package com.mc.wfutobang.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * 交界之处生物群系源。
 * <p>
 * 包一层原版主世界生物群系源，在部分 512×512 的区域内把生物群系替换为交界之处。
 * 这样交界之处就会自然出现在主世界，而其余区域仍然是原版地貌。
 * <p>
 * 该类通过 {@code data/minecraft/dimension/overworld.json} 覆盖原版主世界的生物群系源。
 */
public class BoundaryBiomeSource extends BiomeSource {

    /** 单片交界之处的边长（方块），取 2 的幂便于按位分片。 */
    private static final int REGION_SHIFT = 9; // 512

    /** 每片成为交界之处的概率。 */
    private static final double CHANCE = 0.12D;

    /** 判定缓存，避免每个采样点都重算噪声。 */
    private static final Long2BooleanMap CACHE = new Long2BooleanOpenHashMap();

    /**
     * 21.9 起群系注册表不再是 BuiltInRegistries.BIOME；
     * {@code Biome.CODEC} 直接就是 Codec&lt;Holder&lt;Biome&gt;&gt;，可以字段化使用。
     * lambda 参数显式写类型，避免 javac 推断失败。
     */
    public static final MapCodec<BoundaryBiomeSource> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    BiomeSource.CODEC.fieldOf("base")
                            .forGetter((BoundaryBiomeSource source) -> source.base),
                    Biome.CODEC.fieldOf("biome")
                            .forGetter((BoundaryBiomeSource source) -> source.boundary))
                    .apply(instance, BoundaryBiomeSource::new));

    private final BiomeSource base;
    private final Holder<Biome> boundary;

    public BoundaryBiomeSource(BiomeSource base, Holder<Biome> boundary) {
        this.base = base;
        this.boundary = boundary;
    }

    /** 21.9 起群系源必须提供自己的 MapCodec，BIOME_SOURCE 注册表里存的就是它。 */
    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    /**
     * 父类构造函数会在我们的字段赋值之前调用 collectPossibleBiomes()，
     * 那时 base 还是 null，直接用字段会空指针，所以这里返回空，由 possibleBiomes() 延迟计算。
     */
    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.empty();
    }

    private java.util.Set<Holder<Biome>> cachedBiomes;

    /** 真正的候选群系集合：原版主世界全部群系 + 交界之处，首次调用时计算并缓存。 */
    @Override
    public java.util.Set<Holder<Biome>> possibleBiomes() {
        if (cachedBiomes == null) {
            cachedBiomes = Stream.concat(this.base.possibleBiomes().stream(), Stream.of(this.boundary))
                    .collect(java.util.stream.Collectors.toSet());
        }
        return cachedBiomes;
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        if (isBoundaryRegion(x, z)) {
            return this.boundary;
        }
        return this.base.getNoiseBiome(x, y, z, sampler);
    }

    /** 判断某一片区域是否为交界之处。 */
    public static boolean isBoundaryRegion(int x, int z) {
        long region = ((long) (x >> REGION_SHIFT) << 32)
                ^ ((long) (z >> REGION_SHIFT) & 0xFFFFFFFFL);
        if (CACHE.containsKey(region)) {
            return CACHE.get(region);
        }
        double value = hash(x >> REGION_SHIFT, z >> REGION_SHIFT);
        boolean result = value < CHANCE;
        CACHE.put(region, result);
        return result;
    }

    private static double hash(int x, int z) {
        long seed = (long) x * 341873128712L + (long) z * 132897987541L;
        seed = (seed ^ (seed >>> 30)) * 0xBF58476D1CE4E5B9L;
        seed = (seed ^ (seed >>> 27)) * 0x94D049BB133111EBL;
        seed = seed ^ (seed >>> 31);
        return Mth.clamp((seed >>> 11) / (double) (1L << 53), 0.0D, 1.0D);
    }

    /** 便于调试：给出某坐标是否位于交界之处。 */
    public static boolean isBoundaryAt(BlockPos pos) {
        return isBoundaryRegion(pos.getX(), pos.getZ());
    }
}
