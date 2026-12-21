package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;

public final class ChunkDisassembler {
    public static boolean fits(ServerLevel level, BlockPos origin, MobileChunk chunk) {
        for (LocatedBlock part : chunk.parts()) {
            BlockPos pos = origin.offset(part.offset());
            if (!canOccupy(level, pos)) return false;
        }
        return true;
    }

    public static boolean canOccupy(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.isInWorldBounds(pos)
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.WATER);
    }

    public static boolean disassemble(ServerLevel level, BlockPos origin, MobileChunk chunk) {
        if (!fits(level, origin, chunk)) return false;
        var previous = new ArrayList<BlockState>(chunk.parts().size());
        for (var block : chunk.parts()) {
            var pos = origin.offset(block.offset());
            var state = level.getBlockState(pos);
            if (!block.place(level, pos)) {
                for (int i = previous.size() - 1; i >= 0; i--) {
                    level.setBlock(origin.offset(chunk.parts().get(i).offset()), previous.get(i),
                            Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
                }
                return false;
            }
            previous.add(state);
        }
        chunk.updateNeighbors(level, origin);
        return true;
    }
}
