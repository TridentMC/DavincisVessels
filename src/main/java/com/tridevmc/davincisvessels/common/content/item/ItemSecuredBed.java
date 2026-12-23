package com.tridevmc.davincisvessels.common.content.item;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public class ItemSecuredBed extends BlockItem {

    public ItemSecuredBed(Properties properties) {
        super(DavincisVesselsMod.CONTENT.blockSecuredBed, properties.stacksTo(1));
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        return context.getLevel().setBlock(context.getClickedPos(), state, 26);
    }

}
