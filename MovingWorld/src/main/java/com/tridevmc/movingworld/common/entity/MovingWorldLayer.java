package com.tridevmc.movingworld.common.entity;

import com.tridevmc.movingworld.common.util.AABBRotator;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

public class MovingWorldLayer extends PartEntity<EntityMovingWorld> {

    private final AABB bounds;

    public MovingWorldLayer(EntityMovingWorld movingWorld, AABB bounds) {
        super(movingWorld);
        this.bounds = bounds;
        this.updateBoundingBox();
    }

    public void updateBoundingBox() {
        Vec3 position = this.getParent().position();
        this.setBoundingBox(AABBRotator.rotateAABBAroundY(this.bounds.move(position), position.x, position.z,
                (float) Math.toRadians(this.getParent().getYRot())));
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return other == null || other.getRootVehicle() != this.getParent();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

}
