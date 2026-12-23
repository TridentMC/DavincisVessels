package com.tridevmc.movingworld.common.chunk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public class LocatedBlock {
    public final BlockState state;
    public final BlockEntity tile;
    public final BlockPos pos;
    public final BlockPos posNoOffset;
    public final Optional<CompoundTag> data;

    public LocatedBlock(BlockState state, BlockPos pos) {
        this(state, null, pos);
    }

    public LocatedBlock(BlockState state, BlockEntity tile, BlockPos pos) {
        this(state, tile, pos, null);
    }

    public LocatedBlock(BlockState state, BlockEntity tile, BlockPos pos, BlockPos posNoOffset) {
        this.state = state;
        this.tile = tile;
        this.pos = pos;
        this.posNoOffset = posNoOffset;
        this.data = Optional.empty();
    }

    public LocatedBlock(BlockPos pos, BlockState state, Optional<CompoundTag> data) {
        this.state = state;
        this.tile = null;
        this.pos = pos;
        this.posNoOffset = null;
        this.data = data;
    }

    public Block getBlock() {
        return state.getBlock();
    }

    public boolean place(ServerLevel level, BlockPos pos) {
        var tile = data.map(tag -> BlockEntity.loadStatic(pos, state, tag.copy(), level.registryAccess()));
        if (data.isPresent() && tile.isEmpty()) return false;
        if (!level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS)) return false;
        tile.ifPresent(level::setBlockEntity);
        return true;
    }
}
