package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import org.joml.Matrix4f;

public class WaterMaskRenderer {
    private static final float OFFSET = 0.02F;

    private final Model.Simple sheet;

    public WaterMaskRenderer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("sheet", CubeListBuilder.create().addBox(0, 0, 0, 16, 0, 16), PartPose.ZERO);
        sheet = new Model.Simple(LayerDefinition.create(mesh, 64, 64).bakeRoot(), t -> RenderTypes.waterMask());
    }

    public void extract(EntityMovingWorld entity, RenderMovingWorld.State state) {
        Level level = entity.level();
        BlockPos.MutableBlockPos pos = entity.blockPosition().mutable();
        int bottom = Mth.floor(entity.getBoundingBox().minY);
        for (int y = Mth.floor(entity.getBoundingBox().maxY); y >= bottom; y--) {
            FluidState fluid = level.getFluidState(pos.setY(y));
            if (!fluid.isEmpty()) {
                state.waterHeight = (float) (y + fluid.getHeight(level, pos) - state.position.y) + OFFSET;
                findEnclosed(entity.getMobileChunk(), state);
                return;
            }
        }
    }

    private void findEnclosed(MobileChunk chunk, RenderMovingWorld.State state) {
        for (int x = chunk.minX(); x < chunk.maxX(); x++) {
            for (int z = chunk.minZ(); z < chunk.maxZ(); z++) {
                if (chunk.isEnclosed(new BlockPos(x, Mth.floor(getSurface(state, x, z)), z))
                        || chunk.isEnclosed(new BlockPos(x, Mth.floor(getSurface(state, x + 1, z + 1)), z))) {
                    state.waterMask.add(new BlockPos(x, 0, z));
                }
            }
        }
    }

    public void submit(RenderMovingWorld.State state, PoseStack matrix, SubmitNodeCollector collector) {
        float surface = getSurface(state, 0, 0);
        matrix.pushPose();
        matrix.mulPose(new Matrix4f().m01(getSurface(state, 1, 0) - surface).m21(getSurface(state, 0, 1) - surface).m31(surface));
        for (BlockPos pos : state.waterMask) {
            matrix.pushPose();
            matrix.translate(pos.getX(), 0, pos.getZ());
            collector.submitModel(sheet, Unit.INSTANCE, matrix, TextureAtlas.LOCATION_BLOCKS,
                    LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            matrix.popPose();
        }
        matrix.popPose();
    }

    private float getSurface(RenderMovingWorld.State state, int x, int z) {
        float pitch = state.pitch * Mth.DEG_TO_RAD;
        float slope = (z - state.fz) * state.rx - (x - state.fx) * state.rz;
        return (state.waterHeight + slope * Mth.sin(pitch)) / Mth.cos(pitch) + state.minY;
    }
}