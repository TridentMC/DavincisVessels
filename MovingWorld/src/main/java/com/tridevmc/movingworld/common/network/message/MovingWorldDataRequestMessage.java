package com.tridevmc.movingworld.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

@RegisteredMessage(channel = "movingworld", destination = LogicalSide.SERVER)
public class MovingWorldDataRequestMessage extends Message {

    public int movingWorldId;

    public MovingWorldDataRequestMessage() {
        super();
    }

    public MovingWorldDataRequestMessage(EntityMovingWorld movingWorld) {
        super();
        this.movingWorldId = movingWorld.getId();
    }

    @Override
    public void handle(Player sender) {
        if (!(sender.level().getEntity(movingWorldId) instanceof EntityMovingWorld movingWorld))
            return;

        if (sender instanceof ServerPlayer)
            new MovingWorldTileChangeMessage(movingWorld, true).sendTo((ServerPlayer) sender);
    }
}
