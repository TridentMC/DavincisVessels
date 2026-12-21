package com.tridevmc.davincisvessels.client.render;

import com.tridevmc.davincisvessels.common.content.block.BlockHelm;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.entity.VesselPose;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.WeakHashMap;

public final class RenderVessel extends EntityRenderer<EntityVessel, RenderVessel.State> {
    private final WeakHashMap<EntityVessel, Geometry> cache = new WeakHashMap<>();

    public RenderVessel(EntityRendererProvider.Context context) {
        super(context);
    }

    public static final class State extends EntityRenderState {
        public int vesselId;
        VesselPose pose;
        List<MovingBlockRenderState> blocks = List.of();
    }

    private static final class Geometry {
        private final MobileChunk hull;
        private final AABB bounds;
        private final List<LocatedBlock> surface;
        private BlockPos origin = BlockPos.ZERO;
        private List<MovingBlockRenderState> blocks = List.of();

        Geometry(MobileChunk hull) {
            this.hull = hull;
            var box = new AABB(BlockPos.ZERO);
            var opaque = new HashSet<BlockPos>();
            for (var part : hull.parts()) {
                box = box.minmax(new AABB(part.offset()));
                if (part.state().isSolidRender()) opaque.add(part.offset());
            }
            var directions = Direction.values();
            surface = hull.parts().stream().filter(part -> {
                if (!Objects.equals(part.state().getRenderShape(), RenderShape.MODEL)) return false;
                for (var direction : directions) {
                    if (!opaque.contains(part.offset().relative(direction))) return true;
                }
                return false;
            }).toList();
            bounds = box.move(-.5, 0, -.5);
        }

        AABB worldBounds(Vec3 position, VesselPose pose) {
            var center = pose.rotate(bounds.getCenter()).add(position);
            var x = pose.rotate(new Vec3(bounds.getXsize(), 0, 0));
            var y = pose.rotate(new Vec3(0, bounds.getYsize(), 0));
            var z = pose.rotate(new Vec3(0, 0, bounds.getZsize()));
            return AABB.ofSize(center,
                    Math.abs(x.x) + Math.abs(y.x) + Math.abs(z.x),
                    Math.abs(x.y) + Math.abs(y.y) + Math.abs(z.y),
                    Math.abs(x.z) + Math.abs(y.z) + Math.abs(z.z)).inflate(.5);
        }

        List<MovingBlockRenderState> blocks(ClientLevel level, BlockPos position) {
            if (!blocks.isEmpty() && Objects.equals(position, origin)) return blocks;
            var next = new ArrayList<MovingBlockRenderState>(surface.size());
            for (var part : surface) {
                var block = new MovingBlockRenderState();
                block.blockPos = position.offset(part.offset());
                block.randomSeedPos = part.offset();
                block.blockState = part.state();
                block.biome = level.getBiome(block.blockPos);
                block.cardinalLighting = level.cardinalLighting();
                block.lightEngine = level.getLightEngine();
                next.add(block);
            }
            origin = position;
            blocks = next;
            return blocks;
        }
    }

    private Geometry geometry(EntityVessel vessel) {
        var current = cache.get(vessel);
        if (Objects.isNull(current) || !Objects.equals(current.hull, vessel.getMobileChunk())) {
            current = new Geometry(vessel.getMobileChunk());
            cache.put(vessel, current);
        }
        return current;
    }

    public float cameraDistance(EntityVessel vessel) {
        var bounds = geometry(vessel).bounds;
        double reach = Math.max(Math.max(Math.abs(bounds.minX), Math.abs(bounds.maxX)),
                Math.max(Math.abs(bounds.minZ), Math.abs(bounds.maxZ)));
        return (float) Math.max(reach + 3, bounds.getYsize() * 1.35);
    }

    @Override
    public boolean shouldRender(EntityVessel vessel, Frustum frustum, double x, double y, double z, float partial) {
        return frustum.isVisible(getBoundingBoxForCulling(vessel, partial));
    }

    @Override
    protected AABB getBoundingBoxForCulling(EntityVessel vessel, float partial) {
        return geometry(vessel).worldBounds(vessel.getPosition(partial), vessel.pose(partial));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityVessel vessel, State state, float partial) {
        super.extractRenderState(vessel, state, partial);
        state.vesselId = vessel.getId();
        state.pose = vessel.pose(partial);
        state.blocks = geometry(vessel).blocks((ClientLevel) vessel.level(), vessel.blockPosition());
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.rotateDegrees(Axis.YP, -state.pose.yaw() - state.pose.heading());
        poses.rotateDegrees(Axis.ZP, -state.pose.bank());
        poses.rotateDegrees(Axis.YP, state.pose.heading());
        for (var block : state.blocks) {
            var offset = block.randomSeedPos;
            poses.pushPose();
            poses.translate(offset.getX() - .5, offset.getY(), offset.getZ() - .5);
            if (block.blockState.getBlock() instanceof BlockHelm) {
                TileEntityHelmRenderer.submit(state, poses, collector);
            } else {
                collector.submitMovingBlock(poses, block, state.outlineColor);
            }
            poses.popPose();
        }
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
