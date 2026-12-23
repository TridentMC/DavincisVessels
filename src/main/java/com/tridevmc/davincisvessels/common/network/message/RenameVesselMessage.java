package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.client.gui.ContainerHelm;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.LogicalSide;

/**
 * Created by darkevilmac on 2/2/2017.
 */
@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.SERVER)
public class RenameVesselMessage extends Message {

    public BlockPos pos;
    public String newVesselName;

    public RenameVesselMessage(TileHelm helm, String newVesselName) {
        super();
        this.newVesselName = newVesselName;
        this.pos = helm.getBlockPos();
    }

    public RenameVesselMessage() {
        super();
    }

    @Override
    public void handle(Player sender) {
        if (!(sender.containerMenu instanceof ContainerHelm container)
                || !container.helm.getBlockPos().equals(pos) || !container.stillValid(sender))
            return;

        TileHelm helm = container.helm;

        helm.getInfo().setName(StringUtil.truncateStringIfNecessary(newVesselName, 127, false));
        helm.setChanged();
        helm.getLevel().sendBlockUpdated(helm.getBlockPos(), helm.getBlockState(), helm.getBlockState(), Block.UPDATE_CLIENTS);
    }
}
