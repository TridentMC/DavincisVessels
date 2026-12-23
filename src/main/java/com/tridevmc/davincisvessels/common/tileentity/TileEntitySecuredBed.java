package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.handler.ConnectionHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

public class TileEntitySecuredBed extends BlockEntity {

    public boolean doMove;
    private UUID playerID;

    public TileEntitySecuredBed(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileSecuredBed, pos, state);
    }

    public void setPlayer(Player player) {
        if (!level.isClientSide()) {
            if (player != null) {
                this.playerID = player.getUUID();
                addToConnectionMap(playerID);
            } else {
                this.playerID = null;
            }
            doMove = false;
            this.setChanged();
        }
    }

    public UUID getPlayerID() {
        return playerID;
    }

    public void addToConnectionMap(UUID idForMap) {
        if (!level.isClientSide() && idForMap != null) {
            TileEntitySecuredBed prevBed = ConnectionHandler.playerBedMap.put(idForMap, this);
            if (prevBed != null && prevBed.level != null && !(prevBed.getBlockPos().equals(getBlockPos()) && prevBed.level.dimension() == level.dimension())) {
                prevBed.setPlayer(null);
            }
        }
    }

    public void moveBed(BlockPos newPos) {
        if (level != null && level.isClientSide())
            return;

        if (playerID != null) {
            addToConnectionMap(playerID);

            if (!doMove)
                return;

            if (level.getPlayerByUUID(playerID) instanceof ServerPlayer player) {
                player.setRespawnPosition(new ServerPlayer.RespawnConfig(
                        LevelData.RespawnData.of(level.dimension(), newPos, player.getYRot(), player.getXRot()), true), false);
                doMove = false;
                this.setChanged();
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        tag.storeNullable("uuid", UUIDUtil.CODEC, playerID);
        tag.putBoolean("doMove", doMove);
    }

    @Override
    protected void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        playerID = tag.read("uuid", UUIDUtil.CODEC).orElse(null);
        doMove = tag.getBooleanOr("doMove", false);
    }

    @Override
    public void setLevel(Level world) {
        super.setLevel(world);
        if (!world.isClientSide() && playerID != null && doMove) {
            ConnectionHandler.playerBedMap.putIfAbsent(playerID, this);
        }
    }

}
