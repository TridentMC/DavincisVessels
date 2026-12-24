package com.tridevmc.movingworld.common.chunk.mobilechunk;

import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.LogicalSide;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

public class MobileChunkServer extends MobileChunk {
    private Set<BlockPos> blockQueue;
    private Set<BlockPos> tileQueue;

    public MobileChunkServer(Level world, EntityMovingWorld entityMovingWorld) {
        super(world, entityMovingWorld);
        this.blockQueue = new HashSet<>();
        this.tileQueue = new HashSet<>();
    }

    @Override
    public Collection<BlockPos> getBlockQueue() {
        return this.blockQueue;
    }

    @Override
    public Collection<BlockPos> getTileQueue() {
        return this.tileQueue;
    }

    @Override
    public boolean addBlockWithState(BlockPos pos, BlockState blockState) {
        if (super.addBlockWithState(pos, blockState)) {
            this.blockQueue.add(pos);
            return true;
        }
        return false;
    }

    @Override
    public boolean setBlockState(BlockPos pos, BlockState state) {
        if (super.setBlockState(pos, state)) {
            this.blockQueue.add(pos);
            return true;
        }
        return false;
    }

    @Override
    public void setBlockEntity(BlockPos pos, BlockEntity tileentity) {
        this.tileQueue.add(pos);
        super.setBlockEntity(pos, tileentity);
    }

    @Override
    public void removeChunkBlockTileEntity(BlockPos pos) {
        this.tileQueue.add(pos);
        super.removeChunkBlockTileEntity(pos);
    }

    @Override
    public void markTileDirty(BlockPos pos) {
        this.tileQueue.add(pos);
        super.markTileDirty(pos);
    }

    @Override
    public LogicalSide side() {
        return LogicalSide.SERVER;
    }
}
