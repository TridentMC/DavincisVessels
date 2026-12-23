package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.client.gui.ContainerHelm;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.LogicalSide;

import java.util.Objects;

/**
 * Created by darkevilmac on 2/2/2017.
 */
@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.SERVER)
public class RenameVesselMessage extends Message {

    public TileHelm helm;
    public String newVesselName;

    public RenameVesselMessage(TileHelm helm, String newVesselName) {
        super();
        this.newVesselName = newVesselName;
        this.helm = helm;
    }

    public RenameVesselMessage() {
        super();
    }

    @Override
    public void handle(Player sender) {
        if (helm == null || !(sender.containerMenu instanceof ContainerHelm container)
                || !Objects.equals(container.helm, helm) || !container.stillValid(sender))
            return;

        helm.getInfo().setName(StringUtil.truncateStringIfNecessary(newVesselName, 127, false));
        helm.setChanged();
        helm.getLevel().sendBlockUpdated(helm.getBlockPos(), helm.getBlockState(), helm.getBlockState(), Block.UPDATE_CLIENTS);
    }
}
