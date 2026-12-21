package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.common.chunk.LocatedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class ChunkTransfer {
    static boolean transfer(ServerLevel level, BlockPos origin, List<LocatedBlock> parts, boolean placing) {
        List<BlockState> previous = new ArrayList<>();
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
        Map<BlockPos, BlockEntity> restored = new HashMap<>();
        for (LocatedBlock part : parts) {
            if (part.data().isEmpty()) continue;
            BlockPos pos = origin.offset(part.offset());
            var entity = BlockEntity.loadStatic(pos, part.state(), part.data().get().copy(), level.registryAccess());
            if (Objects.isNull(entity)) return false;
            restored.put(pos, entity);
        }
        for (LocatedBlock part : parts) {
            BlockPos pos = origin.offset(part.offset());
            BlockState old = level.getBlockState(pos);
            BlockState next = placing ? part.state() : old.getFluidState().createLegacyBlock();
            if ((!placing && !Objects.equals(old, part.state())) || !level.setBlock(pos, next, flags)) {
                for (int i = previous.size() - 1; i >= 0; --i)
                    level.setBlock(origin.offset(parts.get(i).offset()), previous.get(i), flags);
                if (!placing) restored.forEach((at, entity) -> {
                    if (Objects.equals(level.getBlockState(at), entity.getBlockState())) level.setBlockEntity(entity);
                });
                return false;
            }
            previous.add(old);
        }
        if (placing) restored.values().forEach(level::setBlockEntity);
        for (LocatedBlock part : parts) {
            BlockPos pos = origin.offset(part.offset());
            level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        }
        return true;
    }
}
