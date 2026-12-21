package com.tridevmc.movingworld.common.chunk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public record LocatedBlock(BlockPos offset, BlockState state, Optional<CompoundTag> data) {
    public LocatedBlock(BlockPos offset, BlockState state) {
        this(offset, state, Optional.empty());
    }

    public static LocatedBlock capture(ServerLevel level, BlockPos origin, BlockPos pos) {
        var data = Optional.ofNullable(level.getBlockEntity(pos))
                .map(tile -> tile.saveWithFullMetadata(level.registryAccess()));
        return new LocatedBlock(pos.subtract(origin), level.getBlockState(pos), data);
    }
}
