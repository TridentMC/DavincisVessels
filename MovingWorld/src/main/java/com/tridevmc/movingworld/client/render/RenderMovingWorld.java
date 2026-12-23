package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkClient;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class RenderMovingWorld extends EntityRenderer<EntityMovingWorld, RenderMovingWorld.State> {
    private final WaterMaskRenderer waterMask = new WaterMaskRenderer();

    public RenderMovingWorld(EntityRendererProvider.Context renderManager) {
        super(renderManager);
        shadowRadius = 1F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityMovingWorld entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.entityId = entity.getId();
        state.pitch = entity.getXRot(partialTicks);
        state.yaw = entity.getYRot(partialTicks);
        state.rx = entity.frontDirection.get2DDataValue() == 1 ? -1f : entity.frontDirection.get2DDataValue() == 3 ? 1f : 0f;
        state.rz = entity.frontDirection.get2DDataValue() == 0 ? 1f : entity.frontDirection.get2DDataValue() == 2 ? -1f : 0f;
        state.fx = entity.getMobileChunk().getCenterX();
        state.fz = entity.getMobileChunk().getCenterZ();
        state.minY = entity.getMobileChunk().minY();

        ((MobileChunkClient) entity.getMobileChunk()).getRenderer().extract(state, partialTicks);
        state.waterMask = this.waterMask.extract(entity, state);
    }

    public void renderVehicle(State state, PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
        matrix.pushPose();
        matrix.rotateDegrees(Axis.YP, state.yaw);
        matrix.rotateDegrees(Axis.XP, state.pitch * state.rx);
        matrix.rotateDegrees(Axis.ZP, state.pitch * state.rz);
        matrix.translate(-state.fx, -state.minY, -state.fz); //minY is always 0

        MobileChunkDrawer.submit(state.sections, matrix.last().pose(), camera.viewRotationMatrix);
        for (MovingBlockRenderState block : state.blocks) {
            matrix.pushPose();
            matrix.translate(block.randomSeedPos.getX(), block.randomSeedPos.getY(), block.randomSeedPos.getZ());
            collector.submitMovingBlock(matrix, block, state.outlineColor);
            matrix.popPose();
        }
        for (MobileChunkRenderer.TileRenderState<?> tile : state.tiles) {
            matrix.pushPose();
            matrix.translate(tile.pos().getX(), tile.pos().getY(), tile.pos().getZ());
            tile.submit(matrix, collector, camera);
            matrix.popPose();
        }
        matrix.popPose();
    }

    @Override
    public void submit(State state, PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
        renderVehicle(state, matrix, collector, camera);
        this.waterMask.submit(state, matrix, collector);
        super.submit(state, matrix, collector, camera);
    }

    @Override
    protected AABB getBoundingBoxForCulling(EntityMovingWorld entity, float partialTicks) {
        return entity.getBoundingBox().inflate(1);
    }

    public static class State extends EntityRenderState {
        public int entityId;
        public float pitch, yaw, rx, rz, fx, fz;
        public int minY;
        WaterMaskRenderer.Mask waterMask = WaterMaskRenderer.Mask.NONE;
        List<MobileChunkSection> sections = List.of();
        List<MovingBlockRenderState> blocks = List.of();
        List<MobileChunkRenderer.TileRenderState<?>> tiles = List.of();
    }
}
