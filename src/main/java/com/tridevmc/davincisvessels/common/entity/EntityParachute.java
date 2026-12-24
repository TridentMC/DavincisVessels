package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.movingworld.common.entity.MovingWorldLayer;
import com.tridevmc.movingworld.common.util.Vec3dMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class EntityParachute extends Entity {

    public EntityParachute(Level world) {
        super(DavincisVesselsMod.CONTENT.entityParachute, world);
    }

    public EntityParachute(Level world, EntityVessel vessel, BlockPos pos) {
        this(world);
        Vec3dMod vec = new Vec3dMod(pos.getX() - vessel.getMobileChunk().getCenterX(), pos.getY() - vessel.getMobileChunk().minY(), pos.getZ() - vessel.getMobileChunk().getCenterZ());
        vec = vec.rotateAroundY((float) Math.toRadians(vessel.getYRot()));

        snapTo(vessel.getX() + vec.x, vessel.getY() + vec.y - 2D, vessel.getZ() + vec.z, 0F, 0F);
        this.setDeltaMovement(vessel.getDeltaMovement());
    }

    public EntityParachute(Level world, Entity mounter, Vec3dMod vec, Vec3dMod vesselPos, Vec3dMod motion) {
        this(world);

        snapTo(vesselPos.x + vec.x, vesselPos.y + vec.y - 2D, vesselPos.z + vec.z, 0F, 0F);
        this.setDeltaMovement(motion);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // NO-OP
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this, 3);
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide()) {
            return;
        }

        Entity passenger = getFirstPassenger();
        if (passenger == null || onGround() || isInWater()) {
            ejectPassengers();
            discard();
            return;
        }

        this.setDeltaMovement(this.getDeltaMovement().add(passenger.getDeltaMovement().x, 0, passenger.getDeltaMovement().z));
        if (getDeltaMovement().y > -.5)
            this.setDeltaMovement(this.getDeltaMovement().subtract(0, 0.025D, 0));

        move(MoverType.SELF, this.getDeltaMovement());
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return !(entity instanceof MovingWorldLayer) && super.canCollideWith(entity);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    @Override
    public boolean hurtServer(ServerLevel world, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput compound) {
        // NO-OP
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput compound) {
        // NO-OP
    }

    @Override
    protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
        // NO-OP
    }
}
