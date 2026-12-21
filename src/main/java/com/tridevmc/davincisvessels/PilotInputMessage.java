package com.tridevmc.davincisvessels;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

@RegisteredMessage(destination = LogicalSide.SERVER, channel = DavincisVessels.ID)
public final class PilotInputMessage extends Message {
    public int vesselId;
    public int lift;
    public boolean braking;
    public int look;

    public PilotInputMessage() {}

    public PilotInputMessage(int vesselId, int lift, boolean braking) {
        this(vesselId, lift, braking, 0);
    }

    public PilotInputMessage(int vesselId, int lift, boolean braking, int look) {
        this.look = look;
        this.vesselId = vesselId;
        this.lift = lift;
        this.braking = braking;
    }

    @Override
    public void handle(Player player) {
        if (player instanceof ServerPlayer pilot && pilot.getVehicle() instanceof Vessel vessel
                && vessel.getId() == vesselId && vessel.getFirstPassenger() == pilot
                && pilot.mayBuild() && lift >= -1 && lift <= 1 && Math.abs((long) look) <= 180) {
            vessel.input(lift, braking, look);
        }
    }
}
