package com.tridevmc.davincisvessels.client.handler;

import com.tridevmc.davincisvessels.client.render.RenderVessel;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.HashSet;
import java.util.Objects;

public final class ClientHookContainer {
    private final HashSet<EntityVessel> tracked = new HashSet<>();
    private final HashSet<Integer> extracted = new HashSet<>();

    public void register(IEventBus bus) {
        bus.addListener(this::join);
        bus.addListener(this::leave);
        bus.addListener(this::unload);
        bus.addListener(this::extract);
        bus.addListener(this::cameraDistance);
    }

    private void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof EntityVessel ship) tracked.add(ship);
    }

    private void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof EntityVessel ship) tracked.remove(ship);
    }

    private void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) tracked.removeIf(ship -> Objects.equals(ship.level(), event.getLevel()));
    }

    private void cameraDistance(CalculateDetachedCameraDistanceEvent event) {
        var rider = event.getCamera().entity();
        if (Objects.isNull(rider) || !(rider.getVehicle() instanceof EntityVessel ship)) return;
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if (dispatcher.getRenderer(ship) instanceof RenderVessel renderer) {
            event.setDistance(Math.max(event.getDistance(), renderer.cameraDistance(ship)));
        }
    }

    private void extract(ExtractLevelRenderStateEvent event) {
        if (tracked.isEmpty()) return;
        var states = event.getRenderState().entityRenderStates;
        extracted.clear();
        for (var state : states) {
            if (state instanceof RenderVessel.State hull) extracted.add(hull.vesselId);
        }
        // Vanilla also rejects entities when the section containing their origin is hidden.
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        var camera = event.getCamera().position();
        for (var ship : tracked) {
            if (!Objects.equals(ship.level(), event.getLevel()) || ship.isRemoved() || extracted.contains(ship.getId())) continue;
            float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(
                    !event.getLevel().tickRateManager().isEntityFrozen(ship));
            if (dispatcher.shouldRender(ship, event.getFrustum(), camera.x, camera.y, camera.z, partial)) {
                states.add(dispatcher.extractEntity(ship, partial));
            }
        }
    }
}
