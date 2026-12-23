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
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

// Hides the fluid inside of a hull the way boats do, with an invisible sheet just above its surface.
public class WaterMaskRenderer {
    private final Model.Simple sheet;

    private static final float OFFSET = 0.02F;

    public WaterMaskRenderer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("sheet", CubeListBuilder.create().addBox(0, 0, 0, 16, 0, 16), PartPose.ZERO);
        this.sheet = new Model.Simple(LayerDefinition.create(mesh, 64, 64).bakeRoot(), t -> RenderTypes.waterMask());
    }

    public Mask extract(EntityMovingWorld entity, RenderMovingWorld.State state) {
        OptionalDouble surface = this.findSurface(entity);
        if (surface.isEmpty()) {
            return Mask.NONE;
        }

        float height = (float) (surface.getAsDouble() - state.y) + OFFSET;
        return new Mask(height, this.findStrips(entity.getMobileChunk(), state, height));
    }

    public void submit(RenderMovingWorld.State state, PoseStack matrix, SubmitNodeCollector collector) {
        matrix.pushPose();
        this.alignToHull(state, matrix);
        for (Strip strip : state.waterMask.strips()) {
            matrix.pushPose();
            matrix.translate(strip.x(), 0, strip.z());
            matrix.scale(1, 1, strip.length());
            collector.submitModel(this.sheet, Unit.INSTANCE, matrix, TextureAtlas.LOCATION_BLOCKS,
                    state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            matrix.popPose();
        }
        matrix.popPose();
    }

    private OptionalDouble findSurface(EntityMovingWorld entity) {
        Level level = entity.level();
        BlockPos.MutableBlockPos pos = entity.blockPosition().mutable();
        int bottom = Mth.floor(entity.getBoundingBox().minY);
        for (int y = Mth.floor(entity.getBoundingBox().maxY); y >= bottom; y--) {
            FluidState fluid = level.getFluidState(pos.setY(y));
            if (!fluid.isEmpty()) {
                return OptionalDouble.of(y + fluid.getHeight(level, pos));
            }
        }
        return OptionalDouble.empty();
    }

    // Neighbouring cells share a sheet, one per block would be a lot of sheets on a big ship.
    private List<Strip> findStrips(MobileChunk chunk, RenderMovingWorld.State state, float height) {
        List<Strip> strips = new ArrayList<>();
        for (int x = chunk.minX(); x < chunk.maxX(); x++) {
            int start = chunk.minZ();
            for (int z = chunk.minZ(); z <= chunk.maxZ(); z++) {
                if (z == chunk.maxZ() || !this.isSurfaceEnclosed(chunk, state, height, x, z)) {
                    if (z > start) {
                        strips.add(new Strip(x, start, z - start));
                    }
                    start = z + 1;
                }
            }
        }
        return strips;
    }

    // The surface stays level while the hull banks, so it can enter and leave a column at different blocks.
    private boolean isSurfaceEnclosed(MobileChunk chunk, RenderMovingWorld.State state, float height, int x, int z) {
        float pitch = state.pitch * Mth.DEG_TO_RAD;
        float tan = Mth.sin(pitch) / Mth.cos(pitch);
        float middle = height / Mth.cos(pitch)
                + ((z + 0.5F - state.fz) * state.rx - (x + 0.5F - state.fx) * state.rz) * tan;
        float halfRise = Mth.abs(tan) / 2;
        return chunk.isEnclosed(new BlockPos(x, Mth.floor(middle - halfRise) + state.minY, z))
                || chunk.isEnclosed(new BlockPos(x, Mth.floor(middle + halfRise) + state.minY, z));
    }

    // A level slice through a banked hull is shifted sideways and slightly stretched.
    private void alignToHull(RenderMovingWorld.State state, PoseStack matrix) {
        float pitch = state.pitch * Mth.DEG_TO_RAD;
        float stretch = 1 / Mth.cos(pitch);
        float height = state.waterMask.height();
        float shift = height * Mth.sin(pitch) * stretch;
        matrix.rotateDegrees(Axis.YP, state.yaw);
        matrix.translate(-shift * state.rz, height, shift * state.rx);
        matrix.scale(state.rz == 0 ? 1 : stretch, 1, state.rx == 0 ? 1 : stretch);
        matrix.translate(-state.fx, 0, -state.fz);
    }

    public record Mask(float height, List<Strip> strips) {
        public static final Mask NONE = new Mask(0, List.of());
    }

    public record Strip(int x, int z, int length) {
    }
}
