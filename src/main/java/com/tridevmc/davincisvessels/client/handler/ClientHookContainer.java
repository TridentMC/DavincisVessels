package com.tridevmc.davincisvessels.client.handler;

import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;

public class ClientHookContainer {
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
}
