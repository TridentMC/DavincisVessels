package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

import java.util.ArrayList;
import java.util.List;

/**
 * Hides the water inside of a hull the way boats do, with an invisible sheet just above the water's surface.
 */
public class WaterMaskRenderer {
    private static final float OFFSET = 0.02F;

    private final Model.Simple sheet;

    public WaterMaskRenderer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("sheet", CubeListBuilder.create().addBox(0, 0, 0, 16, 0, 16), PartPose.ZERO);
        this.sheet = new Model.Simple(LayerDefinition.create(mesh, 64, 64).bakeRoot(), t -> RenderTypes.waterMask());
    }

    public void extract(EntityMovingWorld entity, RenderMovingWorld.State state) {
        state.waterStrips = List.of();
        float surface = this.findSurface(entity);
        if (Float.isNaN(surface)) {
            return;
        }

        MobileChunk chunk = entity.getMobileChunk();
        state.waterHeight = (float) (surface - state.y) + OFFSET;
        float sinX = Mth.sin(state.pitch * state.rx * Mth.DEG_TO_RAD), sinZ = Mth.sin(state.pitch * state.rz * Mth.DEG_TO_RAD);
        float cos = Mth.cos(state.pitch * Mth.DEG_TO_RAD);
        List<Strip> strips = new ArrayList<>();
        for (int x = chunk.minX(); x < chunk.maxX(); x++) {
            int start = chunk.minZ();
            for (int z = chunk.minZ(); z <= chunk.maxZ(); z++) {
                // The sheet stays level while the hull banks around it.
                float height = (state.waterHeight + (z + 0.5F - state.fz) * sinX - (x + 0.5F - state.fx) * sinZ) / cos;
                float slope = Mth.abs(sinX + sinZ) / cos / 2;
                if (z == chunk.maxZ() || !chunk.isEnclosed(new BlockPos(x, Mth.floor(height - slope) + state.minY, z))
                        && !chunk.isEnclosed(new BlockPos(x, Mth.floor(height + slope) + state.minY, z))) {
                    if (z > start) {
                        strips.add(new Strip(x, start, z - start));
                    }
                    start = z + 1;
                }
            }
        }
        state.waterStrips = strips;
    }

    private float findSurface(EntityMovingWorld entity) {
        Level level = entity.level();
        BlockPos.MutableBlockPos pos = entity.blockPosition().mutable();
        for (int y = Mth.floor(entity.getBoundingBox().maxY); y >= Mth.floor(entity.getBoundingBox().minY); y--) {
            FluidState fluid = level.getFluidState(pos.setY(y));
            if (fluid.is(FluidTags.WATER)) {
                return y + fluid.getHeight(level, pos);
            }
        }
        return Float.NaN;
    }

    public void submit(RenderMovingWorld.State state, PoseStack matrix, SubmitNodeCollector collector) {
        if (state.waterStrips.isEmpty()) {
            return;
        }

        matrix.pushPose();
        matrix.rotateDegrees(Axis.YP, state.yaw);
        // Where the level sheet cuts through the banked hull, its blocks are shifted and slightly stretched.
        float cos = Mth.cos(state.pitch * Mth.DEG_TO_RAD), tan = Mth.sin(state.pitch * Mth.DEG_TO_RAD) / cos;
        matrix.translate(-state.waterHeight * tan * state.rz, state.waterHeight, state.waterHeight * tan * state.rx);
        matrix.scale(state.rz == 0 ? 1 : 1 / cos, 1, state.rx == 0 ? 1 : 1 / cos);
        matrix.translate(-state.fx, 0, -state.fz);
        for (Strip strip : state.waterStrips) {
            matrix.pushPose();
            matrix.translate(strip.x, 0, strip.z);
            matrix.scale(1, 1, strip.length);
            collector.submitModel(this.sheet, Unit.INSTANCE, matrix, TextureAtlas.LOCATION_BLOCKS, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            matrix.popPose();
        }
        matrix.popPose();
    }

    public record Strip(int x, int z, int length) {
    }
}
