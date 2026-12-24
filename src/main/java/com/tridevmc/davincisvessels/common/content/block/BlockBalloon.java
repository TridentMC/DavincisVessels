package com.tridevmc.davincisvessels.common.content.block;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;

public class BlockBalloon extends Block {
    public BlockBalloon(DyeColor colour, Properties properties) {
        super(properties.mapColor(colour).sound(SoundType.WOOL).strength(0.35F, 1F));
    }
}
