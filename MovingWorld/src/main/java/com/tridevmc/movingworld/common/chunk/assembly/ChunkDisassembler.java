package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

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
        return fits(level, origin, chunk) && ChunkTransfer.transfer(level, origin, chunk.parts(), true);
    }
}
