package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

public final class ChunkAssembler {
    public static Optional<MobileChunk> scan(ServerLevel level, BlockPos origin,
                                           Predicate<BlockState> boundary) {
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        List<LocatedBlock> parts = new ArrayList<>();
        queue.add(origin);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.remove();
            if (!visited.add(pos)) continue;
            if (!level.hasChunkAt(pos)) return Optional.empty();
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.liquid() || boundary.test(state)) continue;
            if (parts.size() >= MobileChunk.LIMIT || state.getDestroySpeed(level, pos) < 0
                    || !level.getWorldBorder().isWithinBounds(pos)) return Optional.empty();
            var block = LocatedBlock.capture(level, origin, pos);
            var offset = block.offset();
            if (offset.getX() != (byte) offset.getX() || offset.getY() != (byte) offset.getY()
                    || offset.getZ() != (byte) offset.getZ()) return Optional.empty();
            if (state.hasBlockEntity() && block.data().isEmpty()) return Optional.empty();
            parts.add(block);
            for (Direction direction : Direction.values()) queue.add(pos.relative(direction));
        }
        return parts.isEmpty() ? Optional.empty() : Optional.of(new MobileChunk(parts));
    }

    public static boolean assemble(ServerLevel level, BlockPos origin, MobileChunk chunk) {
        for (var block : chunk.parts()) {
            var pos = origin.offset(block.offset());
            if (!level.hasChunkAt(pos) || !Objects.equals(block, LocatedBlock.capture(level, origin, pos))) {
                return false;
            }
        }
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
        for (int i = 0; i < chunk.parts().size(); i++) {
            var block = chunk.parts().get(i);
            var pos = origin.offset(block.offset());
            if (level.setBlock(pos, block.state().getFluidState().createLegacyBlock(), flags)) continue;
            for (int j = i - 1; j >= 0; j--) {
                var removed = chunk.parts().get(j);
                removed.place(level, origin.offset(removed.offset()));
            }
            return false;
        }
        chunk.updateNeighbors(level, origin);
        return true;
    }
}
