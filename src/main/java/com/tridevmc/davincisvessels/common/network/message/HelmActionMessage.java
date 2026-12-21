package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import java.util.Objects;

@RegisteredMessage(destination = LogicalSide.SERVER, channel = "davincisvessels")
public final class HelmActionMessage extends Message {
    public enum Action { ALIGN, DOCK, INVENTORY, SUBMERGE }

    public int vesselId;
    public Action action;

    public HelmActionMessage() {}

    public HelmActionMessage(int vesselId, Action action) {
        this.vesselId = vesselId;
        this.action = action;
    }

    @Override
    public void handle(Player player) {
        if (player instanceof ServerPlayer pilot && pilot.getVehicle() instanceof EntityVessel vessel
                && vessel.getId() == vesselId && Objects.equals(vessel.getFirstPassenger(), pilot) && pilot.mayBuild()
                && Objects.nonNull(action)) {
            vessel.control(pilot, action);
        }
    }
}
