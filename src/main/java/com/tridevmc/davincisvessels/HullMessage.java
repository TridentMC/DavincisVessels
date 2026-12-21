package com.tridevmc.davincisvessels;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.movingworld.api.MobileStructure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;

@RegisteredMessage(destination = LogicalSide.CLIENT, channel = DavincisVessels.ID)
public final class HullMessage extends Message {
    public int entityId;
    public CompoundTag geometry = new CompoundTag();

    public HullMessage() {}

    HullMessage(Vessel vessel) {
        entityId = vessel.getId();
        geometry = vessel.visibleGeometry();
    }

    static CompoundTag encode(MobileStructure hull) {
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

    static void track(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Vessel vessel && event.getEntity() instanceof ServerPlayer player) {
            var message = new HullMessage(vessel);
            var channel = message.getNetwork().getMsgConcept(message).getMessageId();
            if (NetworkRegistry.hasChannel(player.connection, channel)) message.sendTo(player);
        }
    }

    MobileStructure decode() {
        var positions = geometry.getLongArray("positions").orElseThrow();
        var states = geometry.getIntArray("states").orElseThrow();
        if (positions.length != states.length || states.length == 0 || states.length > MobileStructure.LIMIT) {
            throw new IllegalArgumentException("Invalid vessel geometry");
        }
        var parts = new ArrayList<MobileStructure.Part>(positions.length);
        for (int i = 0; i < positions.length; i++) {
            parts.add(new MobileStructure.Part(BlockPos.of(positions[i]), Block.stateById(states[i])));
        }
        return new MobileStructure(parts);
    }

    @Override
    public void handle(Player player) {
        if (player != null && player.level().getEntity(entityId) instanceof Vessel vessel) {
            vessel.setHull(decode());
        }
    }
}
