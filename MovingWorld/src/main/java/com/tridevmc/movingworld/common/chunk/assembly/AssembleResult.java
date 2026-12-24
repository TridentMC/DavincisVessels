package com.tridevmc.movingworld.common.chunk.assembly;

import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import com.tridevmc.movingworld.common.tile.TileMovingMarkingBlock;
import com.tridevmc.movingworld.common.util.LocatedBlockList;
import com.tridevmc.movingworld.common.util.MaterialDensity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;

public class AssembleResult {

    public final LocatedBlockList assembledBlocks = new LocatedBlockList();
    static final int WORLD_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    public BlockPos offset;
    public MovingWorldAssemblyInteractor assemblyInteractor;
    LocatedBlock movingWorldMarkingBlock;
    ResultType resultType;
    int blockCount;
    int tileEntityCount;
    float mass;

    public AssembleResult(ResultType resultCode, ByteBuf buf) {
        this.resultType = resultCode;
        if (resultCode == ResultType.RESULT_NONE) return;
        blockCount = buf.readInt();
        tileEntityCount = buf.readInt();
        mass = buf.readFloat();
    }

    public AssembleResult(CompoundTag tag, Level world) {
        resultType = ResultType.fromByte(tag.getByteOr("res", (byte) 0));
        blockCount = tag.getIntOr("blockc", 0);
        tileEntityCount = tag.getIntOr("tec", 0);
        mass = tag.getFloatOr("mass", 0);
        offset = new BlockPos(tag.getIntOr("xO", 0),
                tag.getIntOr("yO", 0),
                tag.getIntOr("zO", 0));
        if (tag.contains("list")) {
            ListTag list = tag.getListOrEmpty("list");
            for (int i = 0; i < list.size(); i++) {
                CompoundTag comp = list.getCompoundOrEmpty(i);
                assembledBlocks.add(new LocatedBlock(comp, world));
            }
        }
        if (tag.contains("marker")) {
            CompoundTag comp = tag.getCompoundOrEmpty("marker");
            movingWorldMarkingBlock = new LocatedBlock(comp, world);
        }
    }

    AssembleResult() {
        clear();
    }

    void assembleBlock(LocatedBlock lb) {
        assembledBlocks.add(lb);
        blockCount = assembledBlocks.size();
        if (lb.tile != null) {
            tileEntityCount++;
        }
        mass += MaterialDensity.getDensity(lb.state);
        offset = new BlockPos(Math.min(offset.getX(), lb.pos.getX()),
                Math.min(offset.getY(), lb.pos.getY()),
                Math.min(offset.getZ(), lb.pos.getZ()));
    }

    public void clear() {
        resultType = ResultType.RESULT_NONE;
        movingWorldMarkingBlock = null;
        assembledBlocks.clear();
        offset = BlockPos.ZERO;
    }

    public EntityMovingWorld getEntity(Level world, EntityMovingWorld entity) {
        if (!isOK()) return null;

        if (entity == null) {
            MovingWorldMod.LOG.error("A null movingWorld was attempted!");
            return null;
        }

        Direction facing = assemblyInteractor.getFrontDirection(movingWorldMarkingBlock);
        BlockPos riderDestination = new BlockPos(movingWorldMarkingBlock.pos.getX() - offset.getX(), movingWorldMarkingBlock.pos.getY() - offset.getY(), movingWorldMarkingBlock.pos.getZ() - offset.getZ());

        entity.setRiderDestination(facing, riderDestination);
        entity.getMobileChunk().setCreationSpotBiome(world.getBiome(movingWorldMarkingBlock.pos));

        ArrayList<LocatedBlockList> separatedLbLists = assembledBlocks.getSortedAssemblyBlocks();

        try {
            for (LocatedBlockList locatedBlockList : separatedLbLists) {
                if (locatedBlockList != null && !locatedBlockList.isEmpty()) {
                    setWorldBlocksToAir(world, entity, locatedBlockList);
                }
            }
        } catch (Exception e) {
            resultType = ResultType.RESULT_ERROR_OCCURED;
            MovingWorldMod.LOG.error("Result code: RESULT ERROR OCCURRED was reached when attempting to getEntity from assembly result. Printing stacktrace...");
            MovingWorldMod.LOG.error(e.getMessage(), e);
            return null;
        }

        entity.getMobileChunk().setChunkModified();
        entity.getMobileChunk().onChunkLoad();
        entity.snapTo(offset.getX() + entity.getMobileChunk().getCenterX(), offset.getY(), offset.getZ() + entity.getMobileChunk().getCenterZ(), 0F, 0F);
        entity.assembleResultEntity();

        return entity;
    }

    public void setWorldBlocksToAir(Level world, EntityMovingWorld entityMovingWorld, LocatedBlockList locatedBlocks) {

        boolean setFluids = false;

        LocatedBlockList setAirState2 = new LocatedBlockList();

        if (movingWorldMarkingBlock != null && movingWorldMarkingBlock.tile instanceof TileMovingMarkingBlock
                && ((TileMovingMarkingBlock) movingWorldMarkingBlock.tile).removedFluidBlocks != null &&
                !((TileMovingMarkingBlock) movingWorldMarkingBlock.tile).removedFluidBlocks.isEmpty()) {

            setFluids = true;
        }

        BlockEntity tileentity;
        BlockPos iPos;
        for (LocatedBlock lb : locatedBlocks) {
            iPos = new BlockPos(lb.pos.getX() - offset.getX(), lb.pos.getY() - offset.getY(), lb.pos.getZ() - offset.getZ());

            tileentity = lb.tile;
            if (tileentity == null && lb.state.hasBlockEntity()) {
                tileentity = world.getBlockEntity(lb.pos);
            }
            if (entityMovingWorld.getMobileChunk().addBlockWithState(iPos, lb.state)) {
                setAirState2.add(lb);

                entityMovingWorld.getMobileChunk().setBlockEntity(iPos, tileentity);
                if (tileentity != null && lb.pos.equals(movingWorldMarkingBlock.pos)) {
                    entityMovingWorld.getMobileChunk().marker = new LocatedBlock(lb.state, entityMovingWorld.getMobileChunk().getBlockEntity(iPos), iPos);
                }
            }
        }

        for (LocatedBlock lb : setAirState2) {
            try {
                world.setBlock(lb.pos, Blocks.AIR.defaultBlockState(), WORLD_FLAGS);
                world.removeBlockEntity(lb.pos);
            } catch (Exception e) {
                if (!MovingWorldMod.CONFIG.aggressiveDisassembly) throw e;
                MovingWorldMod.LOG.warn("Failed to remove a block from the world, forcing...", e);
                forceBlockRemoval(world, lb);
            }
        }

        for (LocatedBlock lb : locatedBlocks) {
            world.updateNeighborsAt(lb.pos, lb.state.getBlock());
        }

        if (setFluids) {
            ((TileMovingMarkingBlock) movingWorldMarkingBlock.tile).removedFluidBlocks.stream()
                    .filter(fluid -> fluid != null && world.isEmptyBlock(fluid.pos))
                    .forEach(fluid -> world.setBlock(fluid.pos, fluid.state, 2));

            ((TileMovingMarkingBlock) movingWorldMarkingBlock.tile).removedFluidBlocks.stream()
                    .filter(fluid -> fluid != null && world.isEmptyBlock(fluid.pos))
                    .forEach(fluid -> world.setBlock(fluid.pos, fluid.state, 3));
        }


    }

    private void forceBlockRemoval(Level world, LocatedBlock block) {
        BlockState air = Blocks.AIR.defaultBlockState();
        try {
            world.removeBlockEntity(block.pos);
            world.setBlock(block.pos, air, WORLD_FLAGS);
        } catch (Exception e) {
            MovingWorldMod.LOG.warn("Fallback failed, attempting manual removal without telling the block about it...", e);
            LevelChunk chunk = world.getChunkAt(block.pos);
            chunk.getSection(chunk.getSectionIndex(block.pos.getY()))
                    .setBlockState(block.pos.getX() & 15, block.pos.getY() & 15, block.pos.getZ() & 15, air);
            chunk.markUnsaved();
        }
        // The block may already be gone from storage without clients having been told.
        world.sendBlockUpdated(block.pos, block.state, air, WORLD_FLAGS);
    }

    public ResultType getType() {
        return resultType;
    }

    public boolean isOK() {
        return resultType == ResultType.RESULT_OK || resultType == ResultType.RESULT_OK_WITH_WARNINGS;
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
            BlockState blockState = world.getBlockState(lb.pos);
            Block block = blockState.getBlock();
            if (block != lb.state.getBlock()) {
                resultType = ResultType.RESULT_INCONSISTENT;
                return;
            }
            if (blockState != lb.state) {
                warn = true;
            }
        }
        resultType = warn ? ResultType.RESULT_OK_WITH_WARNINGS : ResultType.RESULT_OK;
    }

    public void writeNBTFully(CompoundTag tag) {
        writeNBTMetadata(tag);
        ListTag list = new ListTag();
        for (LocatedBlock lb : assembledBlocks) {
            CompoundTag comp = new CompoundTag();
            lb.writeToNBT(comp);
            list.add(comp);
        }
        tag.put("list", list);

        if (movingWorldMarkingBlock != null) {
            CompoundTag comp = new CompoundTag();
            movingWorldMarkingBlock.writeToNBT(comp);
            tag.put("marker", comp);
        }
    }

    public void writeNBTMetadata(CompoundTag tag) {
        tag.putByte("res", getType().toByte());
        tag.putInt("blockc", getBlockCount());
        tag.putInt("tec", getTileEntityCount());
        tag.putFloat("mass", getMass());
        tag.putInt("xO", offset.getX());
        tag.putInt("yO", offset.getY());
        tag.putInt("zO", offset.getZ());
    }

    public ByteBuf toByteBuf(ByteBuf buf) {
        buf.writeByte(getType().toByte());
        if (getType() == ResultType.RESULT_NONE) {
            return buf;
        }
        buf.writeInt(getBlockCount());
        buf.writeInt(getTileEntityCount());
        buf.writeFloat(getMass());
        if (assemblyInteractor != null)
            assemblyInteractor.toByteBuf(buf);

        return buf;
    }

    public enum ResultType {
        RESULT_NONE, RESULT_OK, RESULT_BLOCK_OVERFLOW, RESULT_MISSING_MARKER, RESULT_ERROR_OCCURED,
        RESULT_BUSY_COMPILING, RESULT_INCONSISTENT, RESULT_OK_WITH_WARNINGS;

        public static byte toByte(ResultType action) {
            switch (action) {
                case RESULT_OK:
                    return (byte) 1;
                case RESULT_BLOCK_OVERFLOW:
                    return (byte) 2;
                case RESULT_MISSING_MARKER:
                    return (byte) 3;
                case RESULT_ERROR_OCCURED:
                    return (byte) 4;
                case RESULT_BUSY_COMPILING:
                    return (byte) 5;
                case RESULT_INCONSISTENT:
                    return (byte) 6;
                case RESULT_OK_WITH_WARNINGS:
                    return (byte) 7;
                default:
                    return (byte) 0;
            }
        }

        public static ResultType fromByte(byte actionInt) {
            switch (actionInt) {
                case 1:
                    return RESULT_OK;
                case 2:
                    return RESULT_BLOCK_OVERFLOW;
                case 3:
                    return RESULT_MISSING_MARKER;
                case 4:
                    return RESULT_ERROR_OCCURED;
                case 5:
                    return RESULT_BUSY_COMPILING;
                case 6:
                    return RESULT_INCONSISTENT;
                case 7:
                    return RESULT_OK_WITH_WARNINGS;
                default:
                    return RESULT_NONE;
            }
        }

        public byte toByte() {
            return ResultType.toByte(this);
        }
    }

}
