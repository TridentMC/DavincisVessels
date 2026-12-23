package com.tridevmc.movingworld.common.chunk.mobilechunk;

import com.google.common.collect.Maps;
import com.tridevmc.movingworld.client.render.MobileChunkRenderer;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.LogicalSide;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class MobileChunkClient extends MobileChunk {
    public Map<BlockPos, BlockEntity> normalTESRS = Maps.newHashMap();
    private MobileChunkRenderer renderer;

    public MobileChunkClient(Level world, EntityMovingWorld movingWorld) {
        super(world, movingWorld);
        this.renderer = new MobileChunkRenderer(this);
    }

    public MobileChunkRenderer getRenderer() {
        return this.renderer;
    }

    @Override
    public void onChunkLoad() {
        super.onChunkLoad();
        ClientLevel level = (ClientLevel) this.entityMovingWorld.level();
        level.dragonParts().addAll(Arrays.asList(this.entityMovingWorld.getParts()));
    }

    @Override
    public void onChunkUnload() {
        List<BlockEntity> iterator = new ArrayList<>(this.chunkTileEntityMap.values());
        for (BlockEntity te : iterator) {
            this.removeChunkBlockTileEntity(te.getBlockPos());
        }
        super.onChunkUnload();
        this.renderer.markRemoved();
    }

    @Override
    public boolean addBlockWithState(BlockPos pos, BlockState state) {
        this.renderer.markDirty(pos);
        return super.addBlockWithState(pos, state);
    }

    @Override
    public boolean setBlockState(BlockPos pos, BlockState state) {
        this.renderer.markDirty(pos);
        return super.setBlockState(pos, state);
    }

    @Override
    public void setBlockEntity(BlockPos pos, BlockEntity tileentity) {
        super.setBlockEntity(pos, tileentity);

        if (tileentity == null) {
            // Removed a tile, remove it from the render lists as well.
            this.normalTESRS.remove(pos);
        } else {
            // Add a tesr, after confirming it has one.
            tileentity = this.chunkTileEntityMap.get(pos);
            if (tileentity != null && Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(tileentity) != null) {
                this.normalTESRS.put(pos, tileentity);
            }
        }
    }

    @Override
    public LogicalSide side() {
        return LogicalSide.CLIENT;
    }
}
