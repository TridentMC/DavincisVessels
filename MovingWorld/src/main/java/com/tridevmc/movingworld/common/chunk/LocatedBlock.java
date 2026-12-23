package com.tridevmc.movingworld.common.chunk;

import com.google.common.base.MoreObjects;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class LocatedBlock {
    public static final LocatedBlock AIR = new LocatedBlock(Blocks.AIR.defaultBlockState(), BlockPos.ZERO);

    public final BlockState state;
    public final BlockEntity tile;
    public final BlockPos pos;
    public final BlockPos posNoOffset;

    public LocatedBlock(BlockState state, BlockPos pos) {
        this(state, null, pos);
    }

    public LocatedBlock(BlockState state, BlockEntity tileentity, BlockPos pos) {
        this(state, tileentity, pos, null);
    }

    public LocatedBlock(BlockState state, BlockEntity tile, BlockPos pos, BlockPos posNoOffset) {
        this.state = state;
        this.tile = tile;
        this.pos = pos;
        this.posNoOffset = posNoOffset;
    }

    public LocatedBlock(CompoundTag tag, Level world) {
        this.state = Block.stateById(tag.getIntOr("block", 0));
        this.pos = BlockPos.of(tag.getLongOr("pos", 0));
        this.posNoOffset = null;
        this.tile = world == null ? null : world.getBlockEntity(this.pos);
    }

    @Override
    public String toString() {
        return MoreObjects.toStringHelper(this)
                .add("state", this.state)
                .add("tile", this.tile)
                .add("pos", this.pos)
                .add("posNoOffset", this.posNoOffset)
                .toString();
    }

    @Override
    public LocatedBlock clone() {
        return new LocatedBlock(this.state, this.tile, this.pos, this.posNoOffset);
    }

    public Block getBlock() {
        return this.state.getBlock();
    }

    public void writeToNBT(CompoundTag tag) {
        tag.putInt("block", Block.getId(this.state));
        tag.putLong("pos", this.pos.asLong());
    }
}
