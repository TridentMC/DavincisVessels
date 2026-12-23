package com.tridevmc.movingworld.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkClient;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.fml.LogicalSide;

/**
 * Sends tile entity data in a MobileChunk to clients.
 */
@RegisteredMessage(channel = "movingworld", destination = LogicalSide.CLIENT)
public class MovingWorldTileChangeMessage extends Message {

    public EntityMovingWorld movingWorld;
    public CompoundTag tileData;

    public MovingWorldTileChangeMessage() {
        super();
    }

    public MovingWorldTileChangeMessage(EntityMovingWorld movingWorld, boolean sendAll) {
        super();
        this.movingWorld = movingWorld;
        this.tileData = new CompoundTag();
        ListTag tiles = new ListTag();
        if (sendAll) {
            movingWorld.getMobileChunk().chunkTileEntityMap.forEach((p, t) -> {
                CompoundTag tileCompound = new CompoundTag();
                tileCompound.putIntArray("pos", new int[]{p.getX(), p.getY(), p.getZ()});
                tileCompound.putInt("state", Block.getId(movingWorld.getMobileChunk().getBlockState(p)));
                tileCompound.put("tile", t.saveWithFullMetadata(movingWorld.registryAccess()));
                tiles.add(tileCompound);
            });
        } else {
            movingWorld.getMobileChunk().getTileQueue()
                    .forEach(p -> {
                        BlockEntity t = movingWorld.getMobileChunk().getBlockEntity(p);
                        CompoundTag tileCompound = new CompoundTag();
                        tileCompound.putIntArray("pos", new int[]{p.getX(), p.getY(), p.getZ()});
                        tileCompound.putInt("state", Block.getId(movingWorld.getMobileChunk().getBlockState(p)));
                        tileCompound.put("tile", t != null ? t.saveWithFullMetadata(movingWorld.registryAccess()) : new CompoundTag());
                        tiles.add(tileCompound);
                    });
        }
        this.tileData.put("tiles", tiles);
    }

    @Override
    public void handle(Player sender) {
        if (movingWorld == null || tileData == null || !(movingWorld.getMobileChunk() instanceof MobileChunkClient))
            return;

        ListTag list = tileData.getListOrEmpty("tiles");
        for (Tag nbt : list) {
            CompoundTag compound = (CompoundTag) nbt;
            int[] posArray = compound.getIntArray("pos").orElseThrow();
            int stateId = compound.getIntOr("state", 0);
            CompoundTag tileCompound = compound.getCompoundOrEmpty("tile");
            BlockPos pos = new BlockPos(posArray[0], posArray[1], posArray[2]);
            BlockState state = Block.stateById(stateId);
            try {
                BlockEntity tile = this.movingWorld.getMobileChunk().getBlockEntity(pos);
                if(tile != null)
                    tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, this.movingWorld.registryAccess(), tileCompound));
            } catch (Exception e){
                MovingWorldMod.LOG.error("Failed to deserialize a tile that was sent over the wire for a MovingWorld entity", e);
            }
        }
        ((MobileChunkClient) movingWorld.getMobileChunk()).getRenderer().markDirty();
    }
}
