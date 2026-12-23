package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.MovingWorldSizeOverflowException;
import com.tridevmc.movingworld.common.event.AssembleBlockEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public class ChunkAssembler {
    public final BlockPos start;
    private final int maxBlocks;
    private final Level worldObj;

    public ChunkAssembler(Level world, BlockPos startPos, int maxMovingWorldBlocks) {
        worldObj = world;
        start = startPos;
        maxBlocks = maxMovingWorldBlocks;
    }

    public AssembleResult doAssemble(MovingWorldAssemblyInteractor interactor) {
        AssembleResult result = new AssembleResult();
        result.offset = start;
        result.assemblyInteractor = interactor;
        try {
            if (MovingWorldMod.CONFIG.iterativeAlgorithm) {
                assembleIterative(result, result.assemblyInteractor, start);
            } else {
                assembleRecursive(result, new HashSet<>(), result.assemblyInteractor, start);
            }
            if (Objects.equals(result.resultType, AssembleResult.ResultType.RESULT_NONE)) {
                result.resultType = Objects.isNull(result.movingWorldMarkingBlock)
                        ? AssembleResult.ResultType.RESULT_MISSING_MARKER : AssembleResult.ResultType.RESULT_OK;
            }
        } catch (MovingWorldSizeOverflowException e) {
            result.resultType = AssembleResult.ResultType.RESULT_BLOCK_OVERFLOW;
        }
        result.assemblyInteractor.chunkAssembled(result);
        return result;
    }

    private void assembleIterative(AssembleResult result, MovingWorldAssemblyInteractor assemblyInteractor, BlockPos worldPos) throws MovingWorldSizeOverflowException {
        HashSet<BlockPos> openSet = new HashSet<>();
        HashSet<BlockPos> closedSet = new HashSet<>();
        List<BlockPos> iterator = new ArrayList<>();

        openSet.add(worldPos.immutable());
        while (!openSet.isEmpty()) {
            iterator.clear();
            iterator.addAll(openSet);
            for (BlockPos mobileChunkPos : iterator) {
                openSet.remove(mobileChunkPos);

                if (!closedSet.add(mobileChunkPos)) {
                    continue;
                }
                worldPos = mobileChunkPos;
                if (assembleBlock(result, assemblyInteractor, worldPos)) {
                    openSet.add(worldPos.offset(-1, 0, 0));
                    openSet.add(worldPos.offset(0, -1, 0));
                    openSet.add(worldPos.offset(0, 0, -1));
                    openSet.add(worldPos.offset(1, 0, 0));
                    openSet.add(worldPos.offset(0, 1, 0));
                    openSet.add(worldPos.offset(0, 0, 1));

                    if (assemblyInteractor.doDiagonalAssembly()) {
                        openSet.add(worldPos.offset(-1, -1, +0));
                        openSet.add(worldPos.offset(+1, -1, +0));
                        openSet.add(worldPos.offset(+1, +1, +0));
                        openSet.add(worldPos.offset(-1, +1, +0));

                        openSet.add(worldPos.offset(-1, +0, -1));
                        openSet.add(worldPos.offset(+1, +0, -1));
                        openSet.add(worldPos.offset(+1, +0, +1));
                        openSet.add(worldPos.offset(-1, +0, +1));

                        openSet.add(worldPos.offset(+0, -1, -1));
                        openSet.add(worldPos.offset(+0, +1, -1));
                        openSet.add(worldPos.offset(+0, +1, +1));
                        openSet.add(worldPos.offset(+0, -1, +1));
                    }
                }
            }
        }
    }

    private void assembleRecursive(AssembleResult result, HashSet<BlockPos> set, MovingWorldAssemblyInteractor assemblyInteractor, BlockPos pos) throws MovingWorldSizeOverflowException {
        if (!set.add(pos)) return;
        if (assembleBlock(result, assemblyInteractor, pos)) {
            assembleRecursive(result, set, assemblyInteractor, pos.offset(-1, +0, +0));
            assembleRecursive(result, set, assemblyInteractor, pos.offset(+0, -1, +0));
            assembleRecursive(result, set, assemblyInteractor, pos.offset(+0, +0, -1));
            assembleRecursive(result, set, assemblyInteractor, pos.offset(+1, +0, +0));
            assembleRecursive(result, set, assemblyInteractor, pos.offset(+0, +1, +0));
            assembleRecursive(result, set, assemblyInteractor, pos.offset(+0, +0, +1));

            if (assemblyInteractor.doDiagonalAssembly()) {
                assembleRecursive(result, set, assemblyInteractor, pos.offset(-1, -1, +0));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(+1, -1, +0));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(+1, +1, +0));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(-1, +1, +0));

                assembleRecursive(result, set, assemblyInteractor, pos.offset(-1, +0, -1));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(+1, +0, -1));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(+1, +0, +1));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(-1, +0, +1));

                assembleRecursive(result, set, assemblyInteractor, pos.offset(+0, -1, -1));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(+0, +1, -1));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(+0, +1, +1));
                assembleRecursive(result, set, assemblyInteractor, pos.offset(+0, -1, +1));
            }
        }
    }

    private boolean assembleBlock(AssembleResult result, MovingWorldAssemblyInteractor assemblyInteractor, BlockPos pos) {
        if (!worldObj.hasChunkAt(pos)) {
            result.resultType = AssembleResult.ResultType.RESULT_ERROR_OCCURED;
            return false;
        }
        BlockState blockState = worldObj.getBlockState(pos);
        LocatedBlock lb = new LocatedBlock(blockState, worldObj.getBlockEntity(pos), pos);
        CanAssemble canAssemble = canUseBlockForVehicle(lb, assemblyInteractor);
        if (canAssemble.justCancel) return false;

        BlockPos offset = pos.subtract(start);
        if (result.assembledBlocks.size() >= maxBlocks || offset.getX() != (byte) offset.getX()
                || offset.getY() != (byte) offset.getY() || offset.getZ() != (byte) offset.getZ()) {
            throw new MovingWorldSizeOverflowException();
        }
        if (blockState.getDestroySpeed(worldObj, pos) < 0 || !worldObj.getWorldBorder().isWithinBounds(pos)
                || blockState.hasBlockEntity() && Objects.isNull(lb.tile)) {
            result.resultType = AssembleResult.ResultType.RESULT_ERROR_OCCURED;
            return false;
        }

        assemblyInteractor.blockAssembled(lb);
        if (assemblyInteractor.isTileMovingWorldMarker(lb.tile) || assemblyInteractor.isBlockMovingWorldMarker(lb.getBlock())) {
            if (Objects.nonNull(result.movingWorldMarkingBlock)) {
                result.resultType = AssembleResult.ResultType.RESULT_ERROR_OCCURED;
                return false;
            }
            result.movingWorldMarkingBlock = lb;
        }
        AssembleBlockEvent event = new AssembleBlockEvent(lb);
        NeoForge.EVENT_BUS.post(event);
        result.assembleBlock(lb);
        return !canAssemble.assembleThenCancel;
    }

    public CanAssemble canUseBlockForVehicle(LocatedBlock lb, MovingWorldAssemblyInteractor assemblyInteractor) {
        return assemblyInteractor.isBlockAllowed(worldObj, lb);
    }
}
