package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.DavincisVesselsMod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import java.util.Objects;

@RegisteredMessage(destination = LogicalSide.SERVER, channel = DavincisVesselsMod.MOD_ID)
public final class ControlInputMessage extends Message {
    public int vesselId;
    public int lift;
    public boolean braking;
    public int look;

    public ControlInputMessage() {}

    public ControlInputMessage(int vesselId, int lift, boolean braking) {
        this(vesselId, lift, braking, 0);
    }

    public ControlInputMessage(int vesselId, int lift, boolean braking, int look) {
        this.look = look;
        this.vesselId = vesselId;
        this.lift = lift;
        this.braking = braking;
    }

    @Override
    public void handle(Player player) {
        if (player instanceof ServerPlayer pilot && pilot.getVehicle() instanceof EntityVessel vessel
                && vessel.getId() == vesselId && Objects.equals(vessel.getFirstPassenger(), pilot)
                && pilot.mayBuild() && lift >= -1 && lift <= 1 && Math.abs((long) look) <= 180) {
            vessel.input(lift, braking, look);
        }
    }
}
