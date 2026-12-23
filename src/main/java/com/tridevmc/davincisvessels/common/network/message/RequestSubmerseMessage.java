package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import java.util.Objects;

/**
 * Created by darkevilmac on 1/29/2017.
 */
@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.SERVER)
public class RequestSubmerseMessage extends Message {

    public int vesselId;
    public boolean doSumberse;

    public RequestSubmerseMessage(EntityVessel vessel, boolean doSumberse) {
        super();
        this.vesselId = vessel.getId();
        this.doSumberse = doSumberse;
    }

    public RequestSubmerseMessage() {
        super();
    }

    @Override
    public void handle(Player sender) {
        if (!(sender.level().getEntity(vesselId) instanceof EntityVessel vessel)
                || !Objects.equals(vessel.getControllingPassenger(), sender))
            return;

        if (doSumberse && !vessel.canSubmerge()) {
            if (sender instanceof ServerPlayer) {
                ((ServerPlayer) sender).connection.disconnect(Component.literal("Invalid submerse request!" +
                        "\nCheating to go underwater... reconsider your life choices."));
                DavincisVesselsMod.LOG.warn("A user tried to submerse in a vessel that can't, user info: " + sender.getGameProfile());
            }
            return;
        }

        vessel.setSubmerge(doSumberse);
    }
}
