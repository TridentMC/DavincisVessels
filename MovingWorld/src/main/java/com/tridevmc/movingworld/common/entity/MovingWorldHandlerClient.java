package com.tridevmc.movingworld.common.entity;

import com.tridevmc.movingworld.common.network.message.FarInteractMessage;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

public abstract class MovingWorldHandlerClient extends MovingWorldHandlerCommon {
    public MovingWorldHandlerClient(EntityMovingWorld movingWorld) {
        super(movingWorld);
    }

    @Override
    public boolean interact(Player player, InteractionHand hand) {
        if (player.distanceToSqr(getMovingWorld()) >= 36D) {
            new FarInteractMessage(getMovingWorld(), hand).sendToServer();
        }

        return super.interact(player, hand);
    }
}
