package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.CompressedChunkData;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Objects;

@RegisteredMessage(destination = LogicalSide.CLIENT, channel = MovingWorldMod.MOD_ID)
public final class VesselHullMessage extends Message {
    public int entityId;
    public CompressedChunkData compressedChunkData;

    public VesselHullMessage() {}

    public VesselHullMessage(EntityVessel vessel) {
        entityId = vessel.getId();
        compressedChunkData = new CompressedChunkData(vessel.getMobileChunk());
    }

    public static void track(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityVessel vessel && event.getEntity() instanceof ServerPlayer player) {
            new VesselHullMessage(vessel).sendTo(player);
        }
    }

    @Override
    public void handle(Player player) {
        if (Objects.nonNull(player) && player.level().getEntity(entityId) instanceof EntityVessel vessel) {
            vessel.setMobileChunk(compressedChunkData.loadBlocks());
        }
    }
}
