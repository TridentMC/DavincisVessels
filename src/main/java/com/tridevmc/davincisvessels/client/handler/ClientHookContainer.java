package com.tridevmc.davincisvessels.client.handler;

import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.movingworld.client.render.RenderMovingWorld;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class ClientHookContainer {
    private final Set<EntityVessel> tracked = new HashSet<>();

    @SubscribeEvent
    public void onEntitySpawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof EntityVessel vessel) {
            this.tracked.add(vessel);
        }
    }

    @SubscribeEvent
    public void onEntityLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof EntityVessel vessel) {
            this.tracked.remove(vessel);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            this.tracked.removeIf(vessel -> Objects.equals(vessel.level(), event.getLevel()));
        }
    }

    @SubscribeEvent
    public void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        Entity rider = event.getCamera().entity();
        if (rider != null && rider.getVehicle() instanceof EntityVessel vessel) {
            MobileChunk chunk = vessel.getMobileChunk();
            BlockPos seat = vessel.riderDestination;
            int reach = Math.max(Math.max(seat.getX() - chunk.minX(), chunk.maxX() - seat.getX()),
                    Math.max(seat.getZ() - chunk.minZ(), chunk.maxZ() - seat.getZ()));
            event.setDistance(Math.max(event.getDistance(),
                    Math.max(reach + 3F, (chunk.maxY() - chunk.minY()) * 1.35F)));
        }
    }

    /**
     * Vanilla skips entities when the section containing their origin is hidden, vessels can be visible from much further.
     */
    @SubscribeEvent
    public void onExtractWorld(ExtractLevelRenderStateEvent event) {
        if (this.tracked.isEmpty()) {
            return;
        }

        Set<Integer> extracted = new HashSet<>();
        for (EntityRenderState state : event.getRenderState().entityRenderStates) {
            if (state instanceof RenderMovingWorld.State movingWorldState) {
                extracted.add(movingWorldState.entityId);
            }
        }

        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        Vec3 camera = event.getCamera().position();
        for (EntityVessel vessel : this.tracked) {
            if (!Objects.equals(vessel.level(), event.getLevel()) || vessel.isRemoved() || extracted.contains(vessel.getId())) {
                continue;
            }
            float partialTicks = event.getDeltaTracker().getGameTimeDeltaPartialTick(
                    !event.getLevel().tickRateManager().isEntityFrozen(vessel));
            if (dispatcher.shouldRender(vessel, event.getFrustum(), camera.x, camera.y, camera.z, partialTicks)) {
                event.getRenderState().entityRenderStates.add(dispatcher.extractEntity(vessel, partialTicks));
            }
        }
    }
}
