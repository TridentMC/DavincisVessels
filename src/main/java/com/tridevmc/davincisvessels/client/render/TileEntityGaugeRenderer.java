package com.tridevmc.davincisvessels.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.content.block.BlockGauge;
import com.tridevmc.davincisvessels.common.tileentity.TileGauge;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class TileEntityGaugeRenderer implements BlockEntityRenderer<TileGauge, TileEntityGaugeRenderer.State> {
    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return 16;
    }

    @Override
    public void extractRenderState(TileGauge gauge, State state, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(gauge, state, partialTicks, camera, breakProgress);
        EntityMovingWorld vessel = gauge.parentVessel;
        state.extended = gauge.getBlockState().getBlock() == DavincisVesselsMod.CONTENT.blockGaugeExtended;
        state.meta = gauge.getBlockState().getValue(BlockGauge.FACING).get2DDataValue();

        float height = gauge.getBlockPos().getY();
        if (vessel == null) {
            state.northGaugeAngle = state.meta * 90F;
            state.velGaugeAngle = 0F;
            state.vertGaugeAng = 0F;
        } else {
            state.velGaugeAngle = -(vessel.getHorizontalVelocity() * 3.6F * 20) / 60F * 270F; //vel in m/s * Tick rate (20 Hz) * 3.6 (conversion to km/h) with 60 km/h being 270 degrees.
            if (vessel.level().dimension() == Level.OVERWORLD) {
                state.northGaugeAngle = -vessel.getYRot(partialTicks) + state.meta * 90F;
            } else {
                state.northGaugeAngle = (vessel.tickCount + partialTicks) * 42F + vessel.getYRot(partialTicks) / 3F;
            }
            state.vertGaugeAng = Mth.clamp(((float) vessel.getDeltaMovement().y * 3.6F * 20) / 40F * 360F, -90F, 90F);
            height += (float) vessel.getPosition(partialTicks).y;
        }
        state.heightGaugeLongAng = -height / 10F * 360F;
        state.heightGaugeShortAng = state.heightGaugeLongAng / 10F;
    }

    @Override
    public void submit(State state, PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
        matrix.pushPose();
        matrix.translate(0.5F, 0.05F, 0.5F);
        matrix.rotateDegrees(Axis.YP, 180F - state.meta * 90F);

        //Direction gauge
        matrix.pushPose();
        matrix.translate(-0.28125F, 0.02F, -0.28125F);
        matrix.rotateDegrees(Axis.YP, state.northGaugeAngle);
        needle(matrix, collector, 0F, 0F, 0.15F, 0xFFFF0000);
        needle(matrix, collector, 0F, 0F, -0.15F, 0xFFFFFFFF);
        matrix.popPose();

        //Velocity gauge
        matrix.pushPose();
        matrix.translate(0.25F, 0.02F, -0.25F);
        matrix.rotateDegrees(Axis.YP, state.velGaugeAngle);
        needle(matrix, collector, 0F, 0F, 0.2F, 0xFF000080);
        matrix.popPose();

        if (state.extended) {
            //Vertical velocity gauge
            matrix.pushPose();
            matrix.translate(0.25F, 0.02F, 0.25F);
            matrix.rotateDegrees(Axis.YP, state.vertGaugeAng);
            needle(matrix, collector, 0.2F, 0F, 0F, 0xFF000080);
            matrix.popPose();

            //Height gauge
            matrix.pushPose();
            matrix.translate(-0.25F, 0.02F, 0.25F);
            matrix.pushPose();
            matrix.rotateDegrees(Axis.YP, state.heightGaugeLongAng);
            needle(matrix, collector, 0F, 0F, -0.2F, 0xFFE6E600);
            matrix.popPose();

            matrix.translate(0F, -0.01F, 0F);
            matrix.rotateDegrees(Axis.YP, state.heightGaugeShortAng);
            needle(matrix, collector, 0F, 0F, -0.15F, 0xFFB3B300);
            matrix.popPose();
        }
        matrix.popPose();
    }

    private static void needle(PoseStack matrix, SubmitNodeCollector collector, float x, float y, float z, int color) {
        collector.submitCustomGeometry(matrix, RenderTypes.lines(), (pose, buffer) -> {
            buffer.addVertex(pose, 0F, 0F, 0F).setColor(color).setNormal(pose, x, y, z).setLineWidth(6F);
            buffer.addVertex(pose, x, y, z).setColor(color).setNormal(pose, x, y, z).setLineWidth(6F);
        });
    }

    public static class State extends BlockEntityRenderState {
        public boolean extended;
        public int meta;
        public float northGaugeAngle, velGaugeAngle, vertGaugeAng, heightGaugeLongAng, heightGaugeShortAng;
    }
}
