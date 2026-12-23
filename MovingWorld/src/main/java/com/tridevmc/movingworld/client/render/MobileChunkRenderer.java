package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Renders the contents of a MobileChunk, blocks are only collected again when the chunk changes.
 */
public class MobileChunkRenderer {
    /**
     * Boolean for whether this renderer needs to be updated or not
     */
    public boolean needsUpdate;
    public boolean isRemoved;
    private final MobileChunkClient chunk;
    private BlockPos origin = BlockPos.ZERO;
    private List<MovingBlockRenderState> blocks = List.of();

    public MobileChunkRenderer(MobileChunk mobilechunk) {
        chunk = (MobileChunkClient) mobilechunk;
        needsUpdate = true;
    }

    public void extract(RenderMovingWorld.State state, float partialTicks) {
        state.blocks = List.of();
        state.tiles = List.of();
        if (isRemoved) {
            return;
        }

        BlockPos position = chunk.getEntityMovingWorld().blockPosition();
        if (this.needsUpdate || !Objects.equals(position, this.origin)) {
            this.origin = position;
            this.compile();
            this.needsUpdate = false;
        }

        state.blocks = this.blocks;
        state.tiles = this.extractTiles(partialTicks);
    }

    private List<TileRenderState<?>> extractTiles(float partialTicks) {
        BlockEntityRenderDispatcher dispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
        List<TileRenderState<?>> tiles = new ArrayList<>();
        for (BlockEntity tile : chunk.normalTESRS.values()) {
            BlockEntityRenderer<BlockEntity, BlockEntityRenderState> renderer = dispatcher.getRenderer(tile);
            if (renderer != null) {
                BlockEntityRenderState tileState = renderer.createRenderState();
                renderer.extractRenderState(tile, tileState, partialTicks, Vec3.atCenterOf(tile.getBlockPos()), null);
                tiles.add(new TileRenderState<>(renderer, tileState, tile.getBlockPos()));
            }
        }
        return tiles;
    }

    private void compile() {
        List<MovingBlockRenderState> compiled = new ArrayList<>();
        ClientLevel level = (ClientLevel) chunk.world;
        for (int y = chunk.minY(); y < chunk.maxY(); ++y) {
            for (int z = chunk.minZ(); z < chunk.maxZ(); ++z) {
                for (int x = chunk.minX(); x < chunk.maxX(); ++x) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState blockState = chunk.getBlockState(pos);
                    if (!Objects.equals(blockState.getRenderShape(), RenderShape.MODEL) || this.isEnclosed(pos)) {
                        continue;
                    }

                    MovingBlockRenderState block = new MovingBlockRenderState();
                    block.blockPos = this.origin.offset(pos);
                    block.randomSeedPos = pos;
                    block.blockState = blockState;
                    block.biome = level.getBiome(block.blockPos);
                    block.cardinalLighting = level.cardinalLighting();
                    block.lightEngine = level.getLightEngine();
                    compiled.add(block);
                }
            }
        }
        this.blocks = compiled;
    }

    private boolean isEnclosed(BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (!chunk.getBlockState(pos.relative(direction)).isSolidRender()) {
                return false;
            }
        }
        return true;
    }

    public void markDirty() {
        needsUpdate = true;
    }

    public void markRemoved() {
        isRemoved = true;
    }

    public record TileRenderState<S extends BlockEntityRenderState>(BlockEntityRenderer<?, S> renderer, S state, BlockPos pos) {
        public void submit(PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
            this.renderer.submit(this.state, matrix, collector, camera);
        }
    }
}
