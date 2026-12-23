package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class EntitySeat extends Entity {

    private static final EntityDataAccessor<BlockPos> CHUNK_POS = SynchedEntityData.defineId(EntitySeat.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> VESSEL_ID = SynchedEntityData.defineId(EntitySeat.class, EntityDataSerializers.INT);

    public EntitySeat(Level worldIn) {
        super(DavincisVesselsMod.CONTENT.entitySeat, worldIn);
    }

    public void setupVessel(EntityVessel vessel, BlockPos chunkPos) {
        setPos(vessel.getX(), vessel.getY(), vessel.getZ());
        setVessel(vessel);
        setChunkPos(chunkPos);
    }

    @Override
    public void tick() {
        EntityVessel vessel = getVessel();
        if (vessel != null) {
            vessel.updatePassengerPosition(this, getChunkPos(), 0);
        }
        super.tick();
    }

    // The position always comes from the vessel.
    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return InterpolationHandler.NO_OP;
    }

    // Seats are recreated by the vessel that owns them.
    @Override
    public boolean save(ValueOutput output) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput compound) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput compound) {
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        } else if (!this.isVehicle() && !this.level().isClientSide()) {
            player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel world, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CHUNK_POS, BlockPos.ZERO);
        builder.define(VESSEL_ID, 0);
    }

    public boolean setChunkPos(BlockPos chunkPos) {
        if (!getChunkPos().equals(chunkPos)) {
            entityData.set(CHUNK_POS, chunkPos);
            return true;
        }
        return false;
    }

    public BlockPos getChunkPos() {
        return entityData.get(CHUNK_POS);
    }

    public EntityVessel getVessel() {
        return level().getEntity(getVesselId()) instanceof EntityVessel vessel ? vessel : null;
    }

    public int getVesselId() {
        return entityData.get(VESSEL_ID);
    }

    // Passenger code below.

    // Riders are turned after their own tick, their view would snap instead of following the vessel smoothly otherwise.
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);
        EntityVessel vessel = getVessel();
        if (vessel != null) {
            vessel.applyYawToEntity(passenger);
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, -0.05D, 0);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return this.position();
    }

    @Override
    public boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty();
    }

    public boolean setVessel(EntityVessel vessel) {
        if (vessel != null && getVesselId() != vessel.getId()) {
            entityData.set(VESSEL_ID, vessel.getId());
            return true;
        }
        return false;
    }
}
