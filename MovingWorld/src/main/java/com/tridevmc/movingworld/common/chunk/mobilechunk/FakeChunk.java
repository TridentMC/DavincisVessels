package com.tridevmc.movingworld.common.chunk.mobilechunk;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

public class FakeChunk extends LevelChunk {
    public FakeChunk(MobileChunk mobileChunk, ChunkPos chunkPos) {
        super(mobileChunk.getFakeWorld(), chunkPos);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return getLevel().getBlockState(pos);
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return getLevel().getBlockEntity(pos);
    }

    @Override
    public void setLoaded(boolean loaded) {
        super.setLoaded(loaded);
    }
}
