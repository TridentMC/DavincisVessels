package com.tridevmc.movingworld.common.chunk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public record LocatedBlock(BlockPos offset, BlockState state, Optional<CompoundTag> data) {
    public LocatedBlock(BlockPos offset, BlockState state) {
        this(offset, state, Optional.empty());
    }

    public boolean place(ServerLevel level, BlockPos pos) {
        var tile = data.map(tag -> BlockEntity.loadStatic(pos, state, tag.copy(), level.registryAccess()));
        if (data.isPresent() && tile.isEmpty()) return false;
        if (!level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS)) return false;
        tile.ifPresent(level::setBlockEntity);
        return true;
    }

    public static LocatedBlock capture(ServerLevel level, BlockPos origin, BlockPos pos) {
        var data = Optional.ofNullable(level.getBlockEntity(pos))
                .map(tile -> tile.saveWithFullMetadata(level.registryAccess()));
        return new LocatedBlock(pos.subtract(origin), level.getBlockState(pos), data);
    }
}
