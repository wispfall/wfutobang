package com.mc.wfutobang;

import com.mc.wfutobang.portal.NegativePortalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(Wfutobang.MODID);

    /** 负块：深灰/负片质感的完整方块，硬度接近深板岩。 */
    public static final DeferredBlock<Block> NEGATIVE_BLOCK = BLOCKS.register(
            "negative_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE)));

    /** 负元块：传送门框架专用，比负块更深更硬；摆成标准门框时自动触发提问。 */
    public static final DeferredBlock<Block> NEGATIVE_FRAME_BLOCK = BLOCKS.register(
            "negative_frame_block",
            () -> new com.mc.wfutobang.portal.NegativeFrameBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(4.0F, 9.0F)
                    .sound(SoundType.DEEPSLATE_BRICKS)));

    /** 负世界传送门方块，无碰撞、不可破坏，站上去传送到负世界。 */
    public static final DeferredBlock<NegativePortalBlock> NEGATIVE_PORTAL = BLOCKS.register(
            "negative_portal",
            () -> new NegativePortalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .noCollision()
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 6)));
}
