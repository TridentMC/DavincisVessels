package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.client.gui.ContainerHelm;
import com.tridevmc.davincisvessels.common.network.HelmClientAction;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

/**
 * Created by darkevilmac on 2/2/2017.
 */
@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.SERVER)
public class HelmActionMessage extends Message {

    public BlockPos pos;
    public HelmClientAction action;

    public HelmActionMessage() {
        super();
    }

    public HelmActionMessage(TileHelm helm, HelmClientAction action) {
        super();
        this.pos = helm.getBlockPos();
        this.action = action;
    }

    @Override
    public void handle(Player sender) {
        if (!(sender.containerMenu instanceof ContainerHelm container)
                || !container.helm.getBlockPos().equals(pos) || !container.stillValid(sender))
            return;

        TileHelm helm = container.helm;

        switch (action) {
            case ASSEMBLE:
                helm.assembleMovingWorld(sender);
                break;
            case MOUNT:
                helm.mountMovingWorld(sender, helm.getMovingWorld(helm.getLevel()));
                break;
            case UNDOCOMPILE:
                helm.undoCompilation(sender);
                break;
            default:
                break;
        }
    }
}
