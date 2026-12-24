package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.common.DavincisUIHooks;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import java.util.Objects;

@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.SERVER)
public class OpenGuiMessage extends Message {

    public int entityId;

    public OpenGuiMessage(int entityId) {
        super();
        this.entityId = entityId;
    }

    public OpenGuiMessage() {
        super();
    }

    @Override
    public void handle(Player sender) {
        if (sender instanceof ServerPlayer && sender.level().getEntity(entityId) instanceof EntityVessel vessel
                && Objects.equals(sender.getVehicle(), vessel)) {
            DavincisUIHooks.openGui(sender, vessel);
        }
    }
}
