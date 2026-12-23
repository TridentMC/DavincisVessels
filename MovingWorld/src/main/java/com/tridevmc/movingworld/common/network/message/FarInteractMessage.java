package com.tridevmc.movingworld.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.LogicalSide;

@RegisteredMessage(channel = "movingworld", destination = LogicalSide.SERVER)
public class FarInteractMessage extends Message {

    public EntityMovingWorld movingWorld;
    public InteractionHand hand;

    public FarInteractMessage() {
        super();
    }

    public FarInteractMessage(EntityMovingWorld movingWorld, InteractionHand hand) {
        this.movingWorld = movingWorld;
        this.hand = hand;
    }

    @Override
    public void handle(Player entityPlayer) {
        if (movingWorld == null)
            return;
        entityPlayer.interactOn(movingWorld, hand, Vec3.ZERO);
    }
}
