package com.tridevmc.movingworld.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import com.tridevmc.movingworld.common.network.MovingWorldClientAction;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

@RegisteredMessage(channel = "movingworld", destination = LogicalSide.SERVER)
public class MovingWorldClientActionMessage extends Message {

    public int movingWorldId;
    public MovingWorldClientAction action;

    public MovingWorldClientActionMessage() {
        super();
    }

    public MovingWorldClientActionMessage(EntityMovingWorld movingWorld, MovingWorldClientAction action) {
        super();
        this.movingWorldId = movingWorld.getId();
        this.action = action;

        if (action == MovingWorldClientAction.DISASSEMBLE || action == MovingWorldClientAction.DISASSEMBLEWITHOVERWRITE) {
            movingWorld.disassembling = true;
        }
    }

    @Override
    public void handle(Player sender) {
        if (!(sender.level().getEntity(movingWorldId) instanceof EntityMovingWorld movingWorld)
                || sender != movingWorld.getControllingPassenger())
            return;

        switch (action) {
            case DISASSEMBLE:
                movingWorld.alignToGrid(true);
                movingWorld.updatePassengerPosition(sender, movingWorld.riderDestination, 1);
                movingWorld.ejectPassengers();
                movingWorld.disassemble(false);
                break;
            case DISASSEMBLEWITHOVERWRITE:
                movingWorld.alignToGrid(true);
                movingWorld.updatePassengerPosition(sender, movingWorld.riderDestination, 1);
                movingWorld.ejectPassengers();
                movingWorld.disassemble(true);
                break;
            case ALIGN:
                movingWorld.alignToGrid(true);
                break;
            default:
                break;
        }
    }

}
