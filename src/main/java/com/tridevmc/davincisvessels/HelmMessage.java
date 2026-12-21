package com.tridevmc.davincisvessels;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

@RegisteredMessage(destination = LogicalSide.SERVER, channel = "davincisvessels")
public final class HelmMessage extends Message {
    public enum Action { ALIGN, DOCK, INVENTORY, SUBMERGE }

    public int vesselId;
    public Action action;

    public HelmMessage() {}

    public HelmMessage(int vesselId, Action action) {
        this.vesselId = vesselId;
        this.action = action;
    }

    @Override
    public void handle(Player player) {
        if (player instanceof ServerPlayer pilot && pilot.getVehicle() instanceof Vessel vessel
                && vessel.getId() == vesselId && vessel.getFirstPassenger() == pilot && pilot.mayBuild()
                && action != null) {
            vessel.control(pilot, action);
        }
    }
}
