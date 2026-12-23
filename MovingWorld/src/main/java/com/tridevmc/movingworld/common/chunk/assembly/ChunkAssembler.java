package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.MovingWorldSizeOverflowException;
import com.tridevmc.movingworld.common.event.AssembleBlockEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class ChunkAssembler {
    public final BlockPos start;
    private final int maxBlocks;
    private Level worldObj;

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
            checkDimensions(result);
            if (result.movingWorldMarkingBlock == null) {
                result.resultType = AssembleResult.ResultType.RESULT_MISSING_MARKER;
            } else {
                result.resultType = AssembleResult.ResultType.RESULT_OK;
            }
        } catch (MovingWorldSizeOverflowException e) {
            result.resultType = AssembleResult.ResultType.RESULT_BLOCK_OVERFLOW;
        } catch (Error e) {
            result.resultType = AssembleResult.ResultType.RESULT_ERROR_OCCURED;
            MovingWorldMod.LOG.error(e.toString());
        }
        result.assemblyInteractor.chunkAssembled(result);
        return result;
    }

    /**
     * CompressedChunkData stores each coordinate as a signed byte.
     */
    private void checkDimensions(AssembleResult result) throws MovingWorldSizeOverflowException {
        for (LocatedBlock lb : result.assembledBlocks) {
            BlockPos pos = lb.pos.subtract(result.offset);
            if (Math.max(pos.getX(), Math.max(pos.getY(), pos.getZ())) > Byte.MAX_VALUE) {
                throw new MovingWorldSizeOverflowException();
            }
        }
    }

    private void assembleIterative(AssembleResult result, MovingWorldAssemblyInteractor assemblyInteractor, BlockPos worldPos) throws MovingWorldSizeOverflowException {
        HashSet<BlockPos> openSet = new HashSet<>();
        HashSet<BlockPos> closedSet = new HashSet<>();
        List<BlockPos> iterator = new ArrayList<>();

        LocatedBlock movingWorldMarker = null;

        openSet.add(worldPos.immutable());
        while (!openSet.isEmpty()) {
            iterator.clear();
            iterator.addAll(openSet);
            for (BlockPos mobileChunkPos : iterator) {
                openSet.remove(mobileChunkPos);

                if (closedSet.contains(mobileChunkPos)) {
                    continue;
                }
                if (result.assembledBlocks.size() > maxBlocks) {
                    throw new MovingWorldSizeOverflowException();
                }

                worldPos = mobileChunkPos;

                closedSet.add(mobileChunkPos);

                BlockState blockState = worldObj.getBlockState(worldPos);
                CanAssemble canAssemble = canUseBlockForVehicle(new LocatedBlock(blockState, worldObj.getBlockEntity(worldPos), worldPos), assemblyInteractor);

                if (canAssemble.justCancel) {
                    continue;
                }

                LocatedBlock lb = new LocatedBlock(blockState, worldObj.getBlockEntity(worldPos), mobileChunkPos);
                assemblyInteractor.blockAssembled(lb);
                if (assemblyInteractor.isTileMovingWorldMarker(lb.tile) || assemblyInteractor.isBlockMovingWorldMarker(lb.state.getBlock())) {
                    if (movingWorldMarker == null)
                        movingWorldMarker = lb;
                }
                AssembleBlockEvent event = new AssembleBlockEvent(lb);
                NeoForge.EVENT_BUS.post(event);
                result.assembleBlock(lb);

                if (!canAssemble.assembleThenCancel) {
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
        result.movingWorldMarkingBlock = movingWorldMarker;
    }

    private void assembleRecursive(AssembleResult result, HashSet<BlockPos> set, MovingWorldAssemblyInteractor assemblyInteractor, BlockPos pos) throws MovingWorldSizeOverflowException {
        LocatedBlock movingWorldMarker = null;

        if (result.assembledBlocks.size() > maxBlocks) {
            throw new MovingWorldSizeOverflowException();
        }

        if (set.contains(pos)) return;

        set.add(pos);
        BlockState blockState = worldObj.getBlockState(pos);
        Block block = blockState.getBlock();

        CanAssemble canAssemble = canUseBlockForVehicle(new LocatedBlock(blockState, worldObj.getBlockEntity(pos), pos), assemblyInteractor);

        if (canAssemble.justCancel) {
            return;
        }

        LocatedBlock lb = new LocatedBlock(blockState, worldObj.getBlockEntity(pos), pos);
        assemblyInteractor.blockAssembled(lb);
        if (assemblyInteractor.isBlockMovingWorldMarker(block) || assemblyInteractor.isTileMovingWorldMarker(lb.tile)) {
            if (movingWorldMarker == null)
                movingWorldMarker = lb;
        }
        AssembleBlockEvent event = new AssembleBlockEvent(lb);
        NeoForge.EVENT_BUS.post(event);
        result.assembleBlock(lb);

        if (!canAssemble.assembleThenCancel) {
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
        result.movingWorldMarkingBlock = movingWorldMarker;
    }

    public CanAssemble canUseBlockForVehicle(LocatedBlock lb, MovingWorldAssemblyInteractor assemblyInteractor) {
        return assemblyInteractor.isBlockAllowed(worldObj, lb);
    }
}
