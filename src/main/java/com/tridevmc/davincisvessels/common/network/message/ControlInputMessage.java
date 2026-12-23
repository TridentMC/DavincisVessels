package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import java.util.Objects;

@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.SERVER)
public class ControlInputMessage extends Message {

    public EntityVessel vessel;
    public int control;

    public ControlInputMessage(EntityVessel vessel, int control) {
        super();
        this.vessel = vessel;
        this.control = control;
    }

    public ControlInputMessage() {
        super();
    }

    @Override
    public void handle(Player sender) {
        if (vessel == null || !Objects.equals(vessel.getControllingPassenger(), sender))
            return;

        vessel.getController().updateControl(vessel, sender, control);
    }
}
