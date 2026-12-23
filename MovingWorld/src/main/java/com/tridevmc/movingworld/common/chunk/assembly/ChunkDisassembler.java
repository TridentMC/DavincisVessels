package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.event.DisassembleBlockEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;

public class ChunkDisassembler {
    private final Entity movingWorld;
    private final MobileChunk chunk;
    private final BlockPos origin;

    public ChunkDisassembler(Entity movingWorld, MobileChunk chunk, BlockPos origin) {
        this.movingWorld = movingWorld;
        this.chunk = chunk;
        this.origin = origin;
    }

    public static boolean canDisassemble(ServerLevel level, BlockPos origin, MobileChunk chunk) {
        for (LocatedBlock part : chunk.parts()) {
            BlockPos pos = origin.offset(part.pos);
            if (!canOccupy(level, pos)) return false;
        }
        return true;
    }

    public static boolean canOccupy(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.isInWorldBounds(pos)
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.WATER) || !state.hasBlockEntity() && MovingWorldMod.CONFIG.canOverwriteState(state);
    }

    public AssembleResult doDisassemble(MovingWorldAssemblyInteractor assemblyInteractor) {
        AssembleResult result = new AssembleResult();
        result.offset = origin;
        result.assemblyInteractor = assemblyInteractor;
        result.resultType = AssembleResult.ResultType.RESULT_ERROR_OCCURED;
        if (!(movingWorld.level() instanceof ServerLevel level) || !canDisassemble(level, origin, chunk)) return result;
        var previous = new ArrayList<BlockState>(chunk.parts().size());
        for (var block : chunk.parts()) {
            var pos = origin.offset(block.pos);
            var state = level.getBlockState(pos);
            assemblyInteractor.blockOverwritten(state.getBlock());
            if (!block.place(level, pos)) {
                for (int i = previous.size() - 1; i >= 0; i--) {
                    level.setBlock(origin.offset(chunk.parts().get(i).pos), previous.get(i),
                            Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
                }
                return result;
            }
            previous.add(state);
        }
        for (LocatedBlock part : chunk.parts()) {
            BlockPos pos = origin.offset(part.pos);
            LocatedBlock lb = new LocatedBlock(part.state, level.getBlockEntity(pos), pos, part.pos);
            if (assemblyInteractor.isTileMovingWorldMarker(lb.tile) || assemblyInteractor.isBlockMovingWorldMarker(lb.getBlock())) {
                result.movingWorldMarkingBlock = lb;
            }
            assemblyInteractor.blockDisassembled(lb);
            NeoForge.EVENT_BUS.post(new DisassembleBlockEvent(movingWorld, lb));
            result.assembleBlock(lb);
        }
        chunk.updateNeighbors(level, origin);
        result.resultType = AssembleResult.ResultType.RESULT_OK;
        assemblyInteractor.chunkDissasembled(result);
        return result;
    }
}
