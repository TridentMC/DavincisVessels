package com.tridevmc.davincisvessels.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tridevmc.davincisvessels.common.content.block.BlockHelm;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class TileEntityHelmRenderer implements BlockEntityRenderer<TileHelm, TileEntityHelmRenderer.State> {
    private static final int[] NO_TINTS = {};

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileHelm helm, State state, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(helm, state, partialTicks, camera, breakProgress);
        BlockState blockState = helm.getBlockState();
        Direction facing = blockState.getValue(BlockHelm.FACING);

        state.vesselPitch = helm.getParentMovingWorld() == null ? 0 : helm.getParentMovingWorld().getXRot(partialTicks);
        if (facing == Direction.NORTH || facing == Direction.WEST) {
            state.vesselPitch *= -1;
        }
        state.onZAxis = facing.getAxis() == Direction.Axis.Z;

        state.wheel.clear();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet()
                .get(blockState.setValue(BlockHelm.IS_WHEEL, true))
                .collectParts(RandomSource.create(0), state.wheel);
    }

    @Override
    public void submit(State state, PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
        matrix.pushPose();
        matrix.translate(.5F, 10F / 16F, .5F);
        matrix.rotateDegrees(state.onZAxis ? Axis.ZP : Axis.XP, state.vesselPitch * 10);
        matrix.translate(-.5F, -10F / 16F, -.5F);
        collector.submitBlockModel(matrix, Sheets.cutoutBlockItemSheet(), List.copyOf(state.wheel), NO_TINTS,
                state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        matrix.popPose();
    }

    public static class State extends BlockEntityRenderState {
        public final List<BlockStateModelPart> wheel = new ArrayList<>();
        public float vesselPitch;
        public boolean onZAxis;
    }
}
