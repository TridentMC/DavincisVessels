package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import com.tridevmc.movingworld.common.chunk.assembly.AssembleResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

/**
 * Created by darkevilmac on 1/29/2017.
 */
@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.CLIENT)
public class AssembleResultMessage extends Message {

    public BlockPos pos;
    public AssembleResult result;
    public boolean setPrevious;

    public AssembleResultMessage(TileHelm helm, AssembleResult result, boolean setPrevious) {
        super();
        this.pos = helm.getBlockPos();
        this.result = result;
        this.setPrevious = setPrevious;
    }

    public AssembleResultMessage() {
        super();
    }

    @Override
    public void handle(Player sender) {
        if (sender == null || !(sender.level().getBlockEntity(pos) instanceof TileHelm helm))
            return;

        if (setPrevious) {
            helm.setPrevAssembleResult(result);
        } else {
            helm.setAssembleResult(result);
        }
    }
}
