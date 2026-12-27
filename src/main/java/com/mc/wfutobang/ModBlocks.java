package com.mc.wfutobang;

import com.mc.wfutobang.portal.NegativeFireBlock;
import com.mc.wfutobang.portal.NegativeFrameBlock;
import com.mc.wfutobang.portal.NegativePortalBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 方块注册。
 * <p>
 * 21.9 起 BlockBehaviour.Properties 必须先 setId(注册键) 再构造方块，
 * 否则构造时算默认掉落表会抛 "Block id not set"。
 * 这里统一用 register(name, id -> ...) 形式，工厂里拿到 id 后立刻 setId。
 */
public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(Wfutobang.MODID);

    /** 负块：深灰/负片质感的完整方块，硬度接近深板岩。 */
    public static final DeferredBlock<Block> NEGATIVE_BLOCK = BLOCKS.register(
            "negative_block",
            id -> new Block(props(id)
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE)));

    /** 负元块：传送门框架专用，比负块更深更硬；拼出门框（原版规则）时自动触发提问。 */
    public static final DeferredBlock<Block> NEGATIVE_FRAME_BLOCK = BLOCKS.register(
            "negative_frame_block",
            id -> new NegativeFrameBlock(props(id)
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(4.0F, 9.0F)
                    .sound(SoundType.DEEPSLATE_BRICKS)));

    /** 负世界传送门方块，无碰撞、不可破坏，站上去传送到负世界。 */
    public static final DeferredBlock<NegativePortalBlock> NEGATIVE_PORTAL = BLOCKS.register(
            "negative_portal",
            id -> new NegativePortalBlock(props(id)
                    .mapColor(MapColor.COLOR_PURPLE)
                    .noCollision()
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 6)));

    /** 负火：手持负之元心右键点燃；主世界不扩散，负世界向周围任意方块扩散。 */
    public static final DeferredBlock<NegativeFireBlock> NEGATIVE_FIRE = BLOCKS.register(
            "negative_fire",
            id -> new NegativeFireBlock(props(id)
                    .replaceable()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .noCollision()
                    .noOcclusion()
                    .strength(0.0F)
                    .sound(SoundType.WOOL)
                    .lightLevel(state -> 11)));

    /** 带注册键的方块属性。 */
    private static BlockBehaviour.Properties props(net.minecraft.resources.ResourceLocation id) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id));
    }
}
