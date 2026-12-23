package com.tridevmc.movingworld.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.movingworld.common.chunk.CompressedChunkData;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

/**
 * Sends MobileChunk block data to clients.
 */
@RegisteredMessage(channel = "movingworld", destination = LogicalSide.CLIENT)
public class MovingWorldBlockChangeMessage extends Message {

    public int movingWorldId;
    public CompressedChunkData compressedChunkData;

    public MovingWorldBlockChangeMessage() {
        super();
    }

    public MovingWorldBlockChangeMessage(EntityMovingWorld movingWorld, CompressedChunkData compressedChunkData) {
        super();
        this.movingWorldId = movingWorld.getId();
        this.compressedChunkData = compressedChunkData;
    }

    @Override
    public void handle(Player sender) {
        if (!(sender.level().getEntity(movingWorldId) instanceof EntityMovingWorld movingWorld) || compressedChunkData == null)
            return;
        compressedChunkData.loadBlocks(movingWorld.getMobileChunk());
    }
}
