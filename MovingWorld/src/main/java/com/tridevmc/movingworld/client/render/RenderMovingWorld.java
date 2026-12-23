package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkClient;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState.ShadowPiece;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = MovingWorldMod.MOD_ID, value = Dist.CLIENT)
public class RenderMovingWorld {
    private static final ContextKey<List<State>> MOVING_WORLDS = new ContextKey<>(Identifier.fromNamespaceAndPath(MovingWorldMod.MOD_ID, "moving_worlds"));
    private static final WaterMaskRenderer WATER_MASK = new WaterMaskRenderer();
    private static final int SHADOW_DEPTH = 32;

    @SubscribeEvent
    public static void onExtractWorld(ExtractLevelRenderStateEvent event) {
        List<State> states = new ArrayList<>();
        for (Entity entity : event.getLevel().entitiesForRendering()) {
            if (entity instanceof EntityMovingWorld movingWorld && event.getFrustum().isVisible(getRenderBounds(movingWorld))) {
                states.add(extractRenderState(movingWorld, event.getDeltaTracker().getGameTimeDeltaPartialTick(
                        !event.getLevel().tickRateManager().isEntityFrozen(movingWorld))));
            }
        }
        event.getRenderState().setRenderData(MOVING_WORLDS, states);
    }

    @SubscribeEvent
    public static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        CameraRenderState camera = event.getLevelRenderState().cameraRenderState;
        PoseStack matrix = event.getPoseStack();
        for (State state : event.getLevelRenderState().getRenderDataOrDefault(MOVING_WORLDS, List.of())) {
            matrix.pushPose();
            matrix.translate(state.position.x - camera.pos.x, state.position.y - camera.pos.y, state.position.z - camera.pos.z);
            renderVehicle(state, matrix, event.getSubmitNodeCollector(), camera);
            WATER_MASK.submit(state, matrix, event.getSubmitNodeCollector());
            event.getSubmitNodeCollector().submitShadow(matrix, state.shadowRadius, state.shadow);
            matrix.popPose();
        }
    }

    private static AABB getRenderBounds(EntityMovingWorld entity) {
        AABB bounds = entity.getBoundingBox();
        return bounds.inflate(new Vec3(bounds.getXsize(), bounds.getYsize(), bounds.getZsize()).length() / 2)
                .expandTowards(0, -SHADOW_DEPTH, 0);
    }

    private static State extractRenderState(EntityMovingWorld entity, float partialTicks) {
        State state = new State();
        state.position = entity.getPosition(partialTicks);
        state.pitch = entity.getXRot(partialTicks);
        state.yaw = entity.getYRot(partialTicks);
        state.rx = entity.frontDirection.get2DDataValue() == 1 ? -1f : entity.frontDirection.get2DDataValue() == 3 ? 1f : 0f;
        state.rz = entity.frontDirection.get2DDataValue() == 0 ? 1f : entity.frontDirection.get2DDataValue() == 2 ? -1f : 0f;
        state.fx = entity.getMobileChunk().getCenterX();
        state.fz = entity.getMobileChunk().getCenterZ();
        state.minY = entity.getMobileChunk().minY();

        ((MobileChunkClient) entity.getMobileChunk()).getRenderer().extract(state, partialTicks);
        state.waterMask = WATER_MASK.extract(entity, state);
        if (Minecraft.getInstance().options.entityShadows().get()) {
            extractShadow(entity, state);
        }
        return state;
    }

    private static void extractShadow(EntityMovingWorld entity, State state) {
        MobileChunk chunk = entity.getMobileChunk();
        state.shadowRadius = (chunk.maxX() - chunk.minX() + chunk.maxZ() - chunk.minZ()) / 4F;
        BlockPos center = BlockPos.containing(state.position);
        int reach = Mth.ceil(state.shadowRadius);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, 0, -reach), center.offset(reach, 0, reach))) {
            extractShadowPiece(entity.level(), state, pos.mutable());
        }
    }

    private static void extractShadowPiece(Level level, State state, BlockPos.MutableBlockPos pos) {
        pos.setY(Math.min(pos.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ())));
        for (; pos.getY() > state.position.y - SHADOW_DEPTH; pos.move(0, -1, 0)) {
            BlockPos below = pos.below();
            if (level.getBlockState(below).isCollisionShapeFullBlock(level, below)) {
                Vec3 offset = Vec3.atLowerCornerOf(pos).subtract(state.position);
                float light = Lightmap.getBrightness(level.dimensionType(), level.getMaxLocalRawBrightness(pos));
                float alpha = Mth.clamp((1 + (float) offset.y / SHADOW_DEPTH) * light / 2, 0, 1);
                state.shadow.add(new ShadowPiece((float) offset.x, (float) offset.y, (float) offset.z, Shapes.block(), alpha));
                return;
            }
        }
    }

    private static void renderVehicle(State state, PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
        matrix.pushPose();
        matrix.rotateDegrees(Axis.YP, state.yaw);
        matrix.rotateDegrees(Axis.XP, state.pitch * state.rx);
        matrix.rotateDegrees(Axis.ZP, state.pitch * state.rz);
        matrix.translate(-state.fx, -state.minY, -state.fz); //minY is always 0

        MobileChunkDrawer.submit(state.sections, matrix.last().pose(), camera.viewRotationMatrix);
        for (MobileChunkRenderer.TileRenderState<?> tile : state.tiles) {
            matrix.pushPose();
            matrix.translate(tile.pos().getX(), tile.pos().getY(), tile.pos().getZ());
            tile.submit(matrix, collector, camera);
            matrix.popPose();
        }
        matrix.popPose();
    }

    public static class State {
        public Vec3 position;
        public float pitch, yaw, rx, rz, fx, fz;
        public int minY;
        float shadowRadius;
        final List<ShadowPiece> shadow = new ArrayList<>();
        WaterMaskRenderer.Mask waterMask = WaterMaskRenderer.Mask.NONE;
        List<MobileChunkSection> sections = List.of();
        List<MobileChunkRenderer.TileRenderState<?>> tiles = List.of();
    }
}
