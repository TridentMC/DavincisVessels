package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import com.tridevmc.movingworld.common.entity.MovingWorldHandlerServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

public class VesselHandlerServer extends MovingWorldHandlerServer {

    private EntityMovingWorld movingWorld;

    public VesselHandlerServer(EntityVessel entityvessel) {
        super(entityvessel);
        this.movingWorld = entityvessel;
    }

    @Override
    public EntityMovingWorld getMovingWorld() {
        return movingWorld;
    }

    @Override
    public void setMovingWorld(EntityMovingWorld movingWorld) {
        this.movingWorld = movingWorld;
    }

    @Override
    public boolean interact(Player player, InteractionHand hand) {
        return movingWorld.getMovingWorldCapabilities().mountEntity(player);
    }

    @Override
    public void onChunkUpdate() {
        super.onChunkUpdate();
        VesselCapabilities capabilities = (VesselCapabilities) movingWorld.getMovingWorldCapabilities();
        capabilities.spawnSeatEntities();
        movingWorld.getEntityData().set(EntityVessel.CAN_SUBMERGE, capabilities.canSubmerge());
    }
}
