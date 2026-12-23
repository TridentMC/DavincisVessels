package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.api.IMovingTile;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import com.tridevmc.movingworld.common.event.DisassembleBlockEvent;
import com.tridevmc.movingworld.common.tile.TileMovingMarkingBlock;
import com.tridevmc.movingworld.common.util.FloodFiller;
import com.tridevmc.movingworld.common.util.LocatedBlockList;
import com.tridevmc.movingworld.common.util.MathHelperMod;
import com.tridevmc.movingworld.common.util.RotationHelper;
import com.tridevmc.movingworld.common.util.Vec3dMod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;

public class ChunkDisassembler {
    public boolean overwrite;
    private EntityMovingWorld movingWorld;

    private AssembleResult result;
    private LocatedBlockList removedFluidBlocks;
    private TileMovingMarkingBlock tileMarker;

    public ChunkDisassembler(EntityMovingWorld EntityMovingWorld) {
        this.movingWorld = EntityMovingWorld;
        this.overwrite = false;
    }

    public boolean canDisassemble(MovingWorldAssemblyInteractor assemblyInteractor) {
        if (this.overwrite) {
            return true;
        }
        Level world = this.movingWorld.level();
        MobileChunk chunk = this.movingWorld.getMobileChunk();
        float yaw = Math.round(this.movingWorld.getYRot() / 90F) * 90F;
        yaw = (float) Math.toRadians(yaw);

        float ox = -chunk.getCenterX();
        float oy = -chunk.minY(); //Created the normal way, through a VehicleFiller, this value will always be 0.
        float oz = -chunk.getCenterZ();

        Vec3dMod vec;
        BlockState state;
        BlockPos pos;
        for (int i = chunk.minX(); i < chunk.maxX(); i++) {
            for (int j = chunk.minY(); j < chunk.maxY(); j++) {
                for (int k = chunk.minZ(); k < chunk.maxZ(); k++) {
                    if (chunk.isAirBlock(new BlockPos(i, j, k))) continue;

                    vec = new Vec3dMod(i + ox, j + oy, k + oz);
                    vec = vec.rotateAroundY(yaw);

                    pos = new BlockPos(MathHelperMod.round_double(vec.x + this.movingWorld.getX()),
                            MathHelperMod.round_double(vec.y + this.movingWorld.getY()),
                            MathHelperMod.round_double(vec.z + this.movingWorld.getZ()));

                    state = world.getBlockState(pos);
                    if ((state.hasBlockEntity() || !state.isAir() && !state.liquid() && !assemblyInteractor.canOverwriteState(state))
                            || (MathHelperMod.round_double(vec.y + this.movingWorld.getY()) > world.getMaxY())
                            || !world.isInWorldBounds(pos) || !world.hasChunkAt(pos) || !world.getWorldBorder().isWithinBounds(pos)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public AssembleResult doDisassemble(MovingWorldAssemblyInteractor assemblyInteractor) {
        this.movingWorld.disassembling = true;
        this.tileMarker = null;
        if (this.movingWorld.getMobileChunk().marker != null
                && this.movingWorld.getMobileChunk().marker.tile instanceof TileMovingMarkingBlock)
            this.tileMarker = (TileMovingMarkingBlock) this.movingWorld.getMobileChunk().marker.tile;

        this.removedFluidBlocks = new LocatedBlockList();
        Level world = this.movingWorld.level();
        MobileChunk chunk = this.movingWorld.getMobileChunk();
        LocatedBlockList fillableBlocks = new FloodFiller().floodFillMobileChunk(chunk);
        this.result = new AssembleResult();
        this.result.offset = new BlockPos(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);

        int currentRot = Math.round(this.movingWorld.getYRot() / 90F);
        this.movingWorld.setYRot(currentRot * 90F);
        this.movingWorld.setXRot(0F);
        float yaw = currentRot * MathHelperMod.PI_HALF;

        LocatedBlockList previousBlocks = new LocatedBlockList();

        LocatedBlockList postList = new LocatedBlockList(4);

        float ox = -chunk.getCenterX();
        float oy = -chunk.minY(); //Created the normal way, through a ChunkAssembler, this value will always be 0.
        float oz = -chunk.getCenterZ();

        LocatedBlockList lbList = new LocatedBlockList();

        Vec3dMod vec;
        BlockEntity tileentity;
        BlockState blockState;
        BlockPos pos;
        try {
            for (int i = chunk.minX(); i < chunk.maxX(); i++) {
                for (int j = chunk.minY(); j < chunk.maxY(); j++) {
                    for (int k = chunk.minZ(); k < chunk.maxZ(); k++) {
                        blockState = chunk.getBlockState(new BlockPos(i, j, k));
                        if (blockState.getBlock() == Blocks.AIR) {
                            continue;
                        } else if (blockState.isAir())
                            continue;
                        tileentity = chunk.getBlockEntity(new BlockPos(i, j, k));

                        vec = new Vec3dMod(i + ox, j + oy, k + oz);
                        vec = vec.rotateAroundY(yaw);

                        pos = new BlockPos(MathHelperMod.round_double(vec.x + this.movingWorld.getX()),
                                MathHelperMod.round_double(vec.y + this.movingWorld.getY()),
                                MathHelperMod.round_double(vec.z + this.movingWorld.getZ()));

                        previousBlocks.add(new LocatedBlock(world.getBlockState(pos), pos));
                        lbList.add(new LocatedBlock(blockState, tileentity, pos, new BlockPos(i, j, k)));
                    }
                }
            }

            ArrayList<LocatedBlockList> separatedLbLists = lbList.getSortedDisassemblyBlocks();

            for (LocatedBlockList locatedBlockList : separatedLbLists) {
                if (locatedBlockList != null && !locatedBlockList.isEmpty()) {
                    postList = this.processLocatedBlockList(world, locatedBlockList, postList, assemblyInteractor, fillableBlocks, currentRot);
                }
            }
        } catch (Exception exception) {
            for (LocatedBlock previous : previousBlocks) {
                world.setBlock(previous.pos, previous.state, AssembleResult.WORLD_FLAGS);
            }
            MovingWorldMod.LOG.error("Exception while disassembling, restoring the blocks that were overwritten... ", exception);
            this.result.resultType = AssembleResult.ResultType.RESULT_ERROR_OCCURED;
            return this.result;
        }

        ArrayList<LocatedBlockList> sortedPostList = postList.getSortedDisassemblyBlocks();

        for (LocatedBlockList pList : sortedPostList) {
            if (pList != null && !pList.isEmpty())
                for (LocatedBlock locatedBlockInstance : pList) {
                    pos = locatedBlockInstance.pos;
                    MovingWorldMod.LOG.debug("Post-rejoining block: " + locatedBlockInstance.toString());
                    world.setBlock(pos, locatedBlockInstance.state, AssembleResult.WORLD_FLAGS);
                    assemblyInteractor.blockDisassembled(locatedBlockInstance);
                    DisassembleBlockEvent event = new DisassembleBlockEvent(this.movingWorld, locatedBlockInstance);
                    NeoForge.EVENT_BUS.post(event);
                    this.result.assembleBlock(locatedBlockInstance);
                }
        }

        for (LocatedBlock lb : this.result.assembledBlocks) {
            world.updateNeighborsAt(lb.pos, lb.state.getBlock());
        }

        if (this.tileMarker != null) {
            this.tileMarker.removedFluidBlocks = this.removedFluidBlocks;
        }

        this.movingWorld.discard();

        if (this.result.movingWorldMarkingBlock == null || !assemblyInteractor.isTileMovingWorldMarker(this.result.movingWorldMarkingBlock.tile)) {
            this.result.resultType = AssembleResult.ResultType.RESULT_MISSING_MARKER;
        } else {
            this.result.checkConsistent(world);
        }
        assemblyInteractor.chunkDissasembled(this.result);
        this.result.assemblyInteractor = assemblyInteractor;

        return this.result;
    }

    LocatedBlockList processLocatedBlockList(Level world, LocatedBlockList locatedBlocks, LocatedBlockList postList, MovingWorldAssemblyInteractor assemblyInteractor, LocatedBlockList fillList, int currentRot) {
        LocatedBlockList retPostList = new LocatedBlockList();
        retPostList.addAll(postList);

        BlockEntity tileentity;
        BlockState blockState;
        BlockPos pos;
        BlockState owBlockState;
        Block owBlock;

        for (LocatedBlock locatedBlock : locatedBlocks) {
            locatedBlock = this.rotateBlock(locatedBlock, currentRot);

            int i = locatedBlock.posNoOffset.getX();
            int j = locatedBlock.posNoOffset.getY();
            int k = locatedBlock.posNoOffset.getZ();

            pos = locatedBlock.pos;
            blockState = locatedBlock.state;
            tileentity = locatedBlock.tile;
            blockState = assemblyInteractor.blockRotated(blockState, currentRot);

            owBlockState = world.getBlockState(pos);
            owBlock = owBlockState.getBlock();
            assemblyInteractor.blockOverwritten(owBlock);

            if (!fillList.containsLBOfPos(locatedBlock.posNoOffset)) {
                if (owBlockState.liquid()) {
                    if (!this.removedFluidBlocks.containsLBOfPos(pos))
                        this.removedFluidBlocks.add(new LocatedBlock(owBlockState, pos));
                }
                if (!world.setBlock(pos, blockState, AssembleResult.WORLD_FLAGS) || blockState.getBlock() != world.getBlockState(pos).getBlock()) {
                    retPostList.add(new LocatedBlock(blockState, tileentity, pos));
                    continue;
                }
                if (blockState != world.getBlockState(pos)) {
                    world.setBlock(pos, blockState, AssembleResult.WORLD_FLAGS);
                }
            }
            if (tileentity != null) {
                boolean isMarker = this.tileMarker != null && this.tileMarker == tileentity;
                if (tileentity instanceof IMovingTile) {
                    ((IMovingTile) tileentity).setParentMovingWorld(null, new BlockPos(i, j, k));
                }
                CompoundTag tileTag = tileentity.saveWithFullMetadata(world.registryAccess());
                tileentity = BlockEntity.loadStatic(pos, blockState, tileTag, world.registryAccess());
                world.setBlockEntity(tileentity);

                if (isMarker) {
                    this.tileMarker = (TileMovingMarkingBlock) tileentity;
                }
            }

            blockState = world.getBlockState(pos);
            tileentity = world.getBlockEntity(pos);

            LocatedBlock lb = new LocatedBlock(blockState, tileentity, pos, locatedBlock.posNoOffset);
            assemblyInteractor.blockDisassembled(lb);
            DisassembleBlockEvent event = new DisassembleBlockEvent(this.movingWorld, lb);
            NeoForge.EVENT_BUS.post(event);
            this.result.assembleBlock(lb);
            if (assemblyInteractor.isTileMovingWorldMarker(tileentity)) {
                this.result.movingWorldMarkingBlock = lb;
            }
        }

        return retPostList;
    }

    private LocatedBlock rotateBlock(LocatedBlock locatedBlock, int deltaRot) {
        deltaRot &= 3;
        if (deltaRot != 0) {
            for (int r = 0; r < deltaRot; r++) {
                locatedBlock = RotationHelper.INSTANCE.rotateBlock(locatedBlock, true);
            }
        }
        return locatedBlock;
    }
}
