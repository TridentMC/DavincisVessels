package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;
import java.util.Objects;

@RegisteredMessage(destination = LogicalSide.CLIENT, channel = DavincisVesselsMod.MOD_ID)
public final class VesselHullMessage extends Message {
    public int entityId;
    public CompoundTag geometry = new CompoundTag();

    public VesselHullMessage() {}

    public VesselHullMessage(EntityVessel vessel) {
        entityId = vessel.getId();
        geometry = vessel.visibleGeometry();
    }

    public static CompoundTag encode(MobileChunk hull) {
        var positions = new long[hull.parts().size()];
        var states = new int[positions.length];
        for (int i = 0; i < positions.length; i++) {
            var part = hull.parts().get(i);
            positions[i] = part.offset().asLong();
            states[i] = Block.getId(part.state());
        }
        var tag = new CompoundTag();
        tag.putLongArray("positions", positions);
        tag.putIntArray("states", states);
        return tag;
    }

    public static void track(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityVessel vessel && event.getEntity() instanceof ServerPlayer player) {
            var message = new VesselHullMessage(vessel);
            var channel = message.getNetwork().getMsgConcept(message).getMessageId();
            if (NetworkRegistry.hasChannel(player.connection, channel)) message.sendTo(player);
        }
    }

    MobileChunk decode() {
        var positions = geometry.getLongArray("positions").orElseThrow();
        var states = geometry.getIntArray("states").orElseThrow();
        if (positions.length != states.length || states.length == 0 || states.length > MobileChunk.LIMIT) {
            throw new IllegalArgumentException("Invalid vessel geometry");
        }
        var parts = new ArrayList<LocatedBlock>(positions.length);
        for (int i = 0; i < positions.length; i++) {
            parts.add(new LocatedBlock(BlockPos.of(positions[i]), Block.stateById(states[i])));
        }
        return new MobileChunk(parts);
    }

    @Override
    public void handle(Player player) {
        if (Objects.nonNull(player) && player.level().getEntity(entityId) instanceof EntityVessel vessel) {
            vessel.setMobileChunk(decode());
        }
    }
}
