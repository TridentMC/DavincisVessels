package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.movingworld.api.IMovingTile;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

public class TileCrate extends BlockEntity implements IMovingTile {
    private EntityVessel parentVessel;
    private UUID containedEntityId;
    private Entity containedEntity;
    private int refreshTime;
    private BlockPos chunkPos;

    public TileCrate(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileCrate, pos, state);
        parentVessel = null;
        containedEntityId = null;
        containedEntity = null;
        refreshTime = 0;
    }

    @Override
    public void setParentMovingWorld(EntityMovingWorld movingWorld, BlockPos pos) {
        chunkPos = pos;
        parentVessel = (EntityVessel) movingWorld;
    }

    @Override
    public EntityVessel getParentMovingWorld() {
        return parentVessel;
    }

    @Override
    public void setParentMovingWorld(EntityMovingWorld entityMovingWorld) {
        setParentMovingWorld(entityMovingWorld, BlockPos.ZERO);
    }

    @Override
    public BlockPos getChunkPos() {
        return chunkPos;
    }

    @Override
    public void setChunkPos(BlockPos chunkPos) {
        this.chunkPos = chunkPos;
    }

    @Override
    public void tick(MobileChunk mobileChunk) {
        this.tick();
    }

    public boolean canCatchEntity() {
        return refreshTime == 0;
    }

    public void releaseEntity() {
        setContainedEntity(null);
        refreshTime = 60;
    }

    public Entity getContainedEntity() {
        return containedEntity;
    }

    public void setContainedEntity(Entity entity) {
        containedEntity = entity;
        containedEntityId = containedEntity == null ? null : containedEntity.getUUID();
        refreshTime = 0;
        if (level != null && !level.isClientSide()) {
            this.setChanged();
        }
    }

    @Override
    protected void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        containedEntity = null;
        containedEntityId = tag.read("contained", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        tag.storeNullable("contained", UUIDUtil.CODEC, containedEntityId);
    }

    public void tick() {
        if (containedEntity == null && containedEntityId != null) {
            containedEntity = level.getEntity(containedEntityId);
        }

        if (containedEntity == null) {
            if (refreshTime > 0) {
                refreshTime--;
            }
        } else if (!containedEntity.isAlive()) {
            setContainedEntity(null);
        } else {
            containedEntity.setDeltaMovement(0, 0, 0);
            if (parentVessel == null) {
                containedEntity.setPos(worldPosition.getX() + 0.5d, worldPosition.getY() + 0.15f, worldPosition.getZ() + 0.5d);
            } else {
                parentVessel.updatePassengerPosition(containedEntity, worldPosition, 2);
            }

            if (!level.isClientSide() && (containedEntity.getInvulnerableTime() > 0 || containedEntity.isShiftKeyDown())) {
                containedEntity.setPos(containedEntity.getX(), containedEntity.getY() + 1d, containedEntity.getZ());
                releaseEntity();
            }
        }
    }
}
