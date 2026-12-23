package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AssembleResult {

    public final List<LocatedBlock> assembledBlocks = new ArrayList<>();
    public BlockPos offset;
    public MovingWorldAssemblyInteractor assemblyInteractor;
    LocatedBlock movingWorldMarkingBlock;
    ResultType resultType;
    int blockCount;
    int tileEntityCount;
    float mass;

    AssembleResult() {
        clear();
    }

    void assembleBlock(LocatedBlock lb) {
        assembledBlocks.add(lb);
        blockCount = assembledBlocks.size();
        if (Objects.nonNull(lb.tile)) {
            tileEntityCount++;
        }
        mass += assemblyInteractor.getBlockMass(lb);
        offset = new BlockPos(Math.min(offset.getX(), lb.pos.getX()),
                Math.min(offset.getY(), lb.pos.getY()),
                Math.min(offset.getZ(), lb.pos.getZ()));
    }

    public void clear() {
        resultType = ResultType.RESULT_NONE;
        movingWorldMarkingBlock = null;
        assembledBlocks.clear();
        blockCount = tileEntityCount = 0;
        mass = 0;
        offset = BlockPos.ZERO;
    }

    public MobileChunk getMobileChunk(ServerLevel world) {
        var parts = new ArrayList<LocatedBlock>(blockCount);
        for (LocatedBlock lb : assembledBlocks) {
            var data = Optional.ofNullable(world.getBlockEntity(lb.pos))
                    .map(tile -> tile.saveWithFullMetadata(world.registryAccess()));
            parts.add(new LocatedBlock(lb.pos.subtract(movingWorldMarkingBlock.pos), world.getBlockState(lb.pos), data));
        }
        return new MobileChunk(parts);
    }

    public boolean setWorldBlocksToAir(ServerLevel level, MobileChunk chunk) {
        BlockPos origin = movingWorldMarkingBlock.pos;
        for (var block : chunk.parts()) {
            var pos = origin.offset(block.pos);
            if (!level.hasChunkAt(pos) || !Objects.equals(level.getBlockState(pos), block.state)) return false;
            if (block.state.hasBlockEntity() && !Objects.equals(block.data, Optional.ofNullable(level.getBlockEntity(pos))
                    .map(tile -> tile.saveWithFullMetadata(level.registryAccess())))) return false;
        }
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
        for (int i = 0; i < chunk.parts().size(); i++) {
            var block = chunk.parts().get(i);
            var pos = origin.offset(block.pos);
            if (level.setBlock(pos, block.state.getFluidState().createLegacyBlock(), flags)) continue;
            for (int j = i - 1; j >= 0; j--) {
                var removed = chunk.parts().get(j);
                removed.place(level, origin.offset(removed.pos));
            }
            return false;
        }
        chunk.updateNeighbors(level, origin);
        return true;
    }

    public ResultType getType() {
        return resultType;
    }

    public boolean isOK() {
        return Objects.equals(resultType, ResultType.RESULT_OK) || Objects.equals(resultType, ResultType.RESULT_OK_WITH_WARNINGS);
    }

    public LocatedBlock getMovingWorldMarker() {
        return movingWorldMarkingBlock;
    }

    public int getBlockCount() {
        return blockCount;
    }

    public int getTileEntityCount() {
        return tileEntityCount;
    }

    public float getMass() {
        return mass;
    }

    public void checkConsistent(Level world) {
        boolean warn = false;
        for (LocatedBlock lb : assembledBlocks) {
            if (!world.hasChunkAt(lb.pos) || !world.getWorldBorder().isWithinBounds(lb.pos)) {
                resultType = ResultType.RESULT_INCONSISTENT;
                return;
            }
            BlockState blockState = world.getBlockState(lb.pos);
            Block block = blockState.getBlock();
            if (!Objects.equals(block, lb.state.getBlock())
                    || blockState.hasBlockEntity() && Objects.isNull(world.getBlockEntity(lb.pos))) {
                resultType = ResultType.RESULT_INCONSISTENT;
                return;
            }
            if (!Objects.equals(blockState, lb.state)) {
                var current = new LocatedBlock(blockState, world.getBlockEntity(lb.pos), lb.pos);
                if (assemblyInteractor.isBlockAllowed(world, current).justCancel) {
                    resultType = ResultType.RESULT_INCONSISTENT;
                    return;
                }
                warn = true;
            }
        }
        resultType = warn ? ResultType.RESULT_OK_WITH_WARNINGS : ResultType.RESULT_OK;
    }

    public enum ResultType {
        RESULT_NONE, RESULT_OK, RESULT_BLOCK_OVERFLOW, RESULT_MISSING_MARKER, RESULT_ERROR_OCCURED,
        RESULT_BUSY_COMPILING, RESULT_INCONSISTENT, RESULT_OK_WITH_WARNINGS
    }
}
