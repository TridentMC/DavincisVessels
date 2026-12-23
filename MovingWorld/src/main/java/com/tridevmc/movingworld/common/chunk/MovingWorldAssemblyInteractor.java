package com.tridevmc.movingworld.common.chunk;

import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.assembly.AssembleResult;
import com.tridevmc.movingworld.common.chunk.assembly.CanAssemble;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MovingWorldAssemblyInteractor {
    public boolean doDiagonalAssembly() {
        return MovingWorldMod.CONFIG.diagonalAssembly;
    }

    public void blockAssembled(LocatedBlock locatedBlock) {
    }

    public void blockOverwritten(Block block) {
    }

    public void blockDisassembled(LocatedBlock locatedBlock) {
    }

    public void chunkAssembled(AssembleResult assembleResult) {
    }

    public void chunkDissasembled(AssembleResult assembleResult) {
    }

    public CanAssemble isBlockAllowed(Level world, LocatedBlock lb) {
        CanAssemble canAssemble = new CanAssemble(false, false);
        BlockState state = lb.state;
        canAssemble.justCancel = state.isAir() || state.liquid() || !MovingWorldMod.CONFIG.isStateAllowed(state)
                || !MovingWorldMod.CONFIG.isTileAllowed(lb.tile);
        return canAssemble;
    }

    public boolean isBlockMovingWorldMarker(Block block) {
        return false;
    }

    public boolean isTileMovingWorldMarker(BlockEntity tile) {
        return false;
    }

    public float getBlockMass(LocatedBlock block) {
        return block.state.is(BlockTags.WOOL) ? 1F : 3.4F;
    }
}