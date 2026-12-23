package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.content.block.BlockBalloon;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.assembly.CanAssemble;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Objects;

public class VesselAssemblyInteractor extends MovingWorldAssemblyInteractor {
    private int balloonCount;

    @Override
    public void blockAssembled(LocatedBlock locatedBlock) {
        if (locatedBlock.getBlock() instanceof BlockBalloon) balloonCount++;
    }

    @Override
    public void blockDisassembled(LocatedBlock locatedBlock) {
        if (locatedBlock.tile instanceof TileAnchorPoint anchor) anchor.reconnect();
    }

    @Override
    public boolean isBlockMovingWorldMarker(Block block) {
        return Objects.equals(block, DavincisVesselsMod.CONTENT.blockHelm.get());
    }

    @Override
    public boolean isTileMovingWorldMarker(BlockEntity tile) {
        return tile instanceof TileHelm;
    }

    @Override
    public CanAssemble isBlockAllowed(Level world, LocatedBlock lb) {
        CanAssemble canAssemble = super.isBlockAllowed(world, lb);
        if (lb.state.is(BlockTags.BASE_STONE_OVERWORLD) || lb.state.is(BlockTags.BASE_STONE_NETHER)
                || lb.state.is(BlockTags.DIRT) || lb.state.is(BlockTags.SAND) || lb.state.is(Blocks.BEDROCK)) {
            canAssemble.justCancel = true;
        }
        if (lb.state.is(DavincisVesselsMod.CONTENT.blockStickyBuffer.get())
                || lb.state.is(Blocks.LEVER) || lb.state.is(BlockTags.BUTTONS)) {
            canAssemble.assembleThenCancel = true;
        }
        if (lb.tile instanceof TileAnchorPoint anchor && !anchor.ship()
                || lb.state.is(DavincisVesselsMod.CONTENT.blockBuffer.get())) {
            canAssemble.justCancel = true;
        }
        return canAssemble;
    }

    @Override
    public float getBlockMass(LocatedBlock block) {
        if (block.getBlock() instanceof BlockBalloon) return .2F;
        if (block.state.is(DavincisVesselsMod.CONTENT.blockFloater.get())) return .4F;
        return super.getBlockMass(block);
    }

    public int getBalloonCount() {
        return balloonCount;
    }
}