package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Renders the contents of a MobileChunk, geometry is only uploaded again when the blocks or the light around them change.
 */
public class MobileChunkRenderer {
    public boolean isRemoved;
    private final MobileChunkClient chunk;
    private final Map<SectionPos, MobileChunkSection> sections = new LinkedHashMap<>();
    private final Set<SectionPos> dirtySections = new HashSet<>();
    private List<MobileChunkSection> drawnSections = List.of();
    private List<MovingBlockRenderState> translucentBlocks = List.of();
    private BlockPos origin = BlockPos.ZERO;
    private Settings settings = Settings.current();
    private int nextLightCheck;

    private static final int FRAMES_PER_LIGHT_CHECK = 30;

    public MobileChunkRenderer(MobileChunk mobilechunk) {
        chunk = (MobileChunkClient) mobilechunk;
    }

    public void extract(RenderMovingWorld.State state, float partialTicks) {
        state.sections = List.of();
        state.blocks = List.of();
        state.tiles = List.of();
        if (isRemoved) {
            return;
        }

        this.updateSettings();
        ShipBlockView view = new ShipBlockView(this.chunk);
        boolean changed = this.compileDirtySections(view) | this.updateLight(view);
        BlockPos position = chunk.getEntityMovingWorld().blockPosition();
        if (changed || !Objects.equals(position, this.origin)) {
            this.origin = position;
            this.collectTranslucentBlocks();
        }

        state.sections = this.drawnSections;
        state.blocks = this.translucentBlocks;
        state.tiles = this.extractTiles(partialTicks);
    }

    private void updateSettings() {
        Settings current = Settings.current();
        if (!Objects.equals(current, this.settings)) {
            this.settings = current;
            this.dirtySections.addAll(this.sections.keySet());
        }
    }

    private boolean compileDirtySections(ShipBlockView view) {
        if (this.dirtySections.isEmpty()) {
            return false;
        }

        for (SectionPos position : this.dirtySections) {
            this.sections.computeIfAbsent(position, MobileChunkSection::new).compile(this.chunk, view, this.settings);
        }
        this.dirtySections.clear();
        this.drawnSections = List.copyOf(this.sections.values());
        return true;
    }

    // Checks a few sections each frame and rebuilds at most one, sailing past a torch shouldn't cost a full rebuild.
    private boolean updateLight(ShipBlockView view) {
        int checks = Math.min(this.drawnSections.size(), this.drawnSections.size() / FRAMES_PER_LIGHT_CHECK + 1);
        for (int i = 0; i < checks; i++) {
            this.nextLightCheck = (this.nextLightCheck + 1) % this.drawnSections.size();
            MobileChunkSection section = this.drawnSections.get(this.nextLightCheck);
            if (section.isLightOutdated(view)) {
                section.compile(this.chunk, view, this.settings);
                return true;
            }
        }
        return false;
    }

    private void collectTranslucentBlocks() {
        ClientLevel level = (ClientLevel) chunk.world;
        List<MovingBlockRenderState> blocks = new ArrayList<>();
        for (MobileChunkSection section : this.drawnSections) {
            for (BlockPos pos : section.getTranslucentBlocks()) {
                MovingBlockRenderState block = new MovingBlockRenderState();
                block.blockPos = this.origin.offset(pos);
                block.randomSeedPos = pos;
                block.blockState = chunk.getBlockState(pos);
                block.biome = level.getBiome(block.blockPos);
                block.cardinalLighting = level.cardinalLighting();
                block.lightEngine = level.getLightEngine();
                blocks.add(block);
            }
        }
        this.translucentBlocks = blocks;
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

    // Neighbouring blocks affect shading and hidden faces, so sections touching the block are included.
    public void markDirty(BlockPos pos) {
        SectionPos.betweenClosedStream(
                SectionPos.blockToSectionCoord(pos.getX() - 1), SectionPos.blockToSectionCoord(pos.getY() - 1), SectionPos.blockToSectionCoord(pos.getZ() - 1),
                SectionPos.blockToSectionCoord(pos.getX() + 1), SectionPos.blockToSectionCoord(pos.getY() + 1), SectionPos.blockToSectionCoord(pos.getZ() + 1)
        ).forEach(this.dirtySections::add);
    }

    public void markRemoved() {
        isRemoved = true;
        this.sections.values().forEach(MobileChunkSection::close);
        this.sections.clear();
        this.drawnSections = List.of();
    }

    public record Settings(BlockStateModelSet models, boolean ambientOcclusion, boolean cutoutLeaves) {
        // Reloading resources replaces the models, which also covers a new texture layout.
        static Settings current() {
            Minecraft minecraft = Minecraft.getInstance();
            return new Settings(minecraft.getModelManager().getBlockStateModelSet(),
                    minecraft.options.ambientOcclusion().get(), minecraft.options.cutoutLeaves().get());
        }
    }

    public record TileRenderState<S extends BlockEntityRenderState>(BlockEntityRenderer<?, S> renderer, S state, BlockPos pos) {
        public void submit(PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
            this.renderer.submit(this.state, matrix, collector, camera);
        }
    }
}
