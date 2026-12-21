package com.tridevmc.davincisvessels.common.entity;

import net.minecraft.world.phys.Vec3;

public record VesselPose(float yaw, int heading, float bank) {
    public Vec3 rotate(Vec3 local) {
        return local.yRot((float) Math.toRadians(heading))
                .zRot((float) Math.toRadians(bank))
                .yRot((float) Math.toRadians(-heading - yaw));
    }

    public float pilotYaw() {
        return yaw + heading + 180;
    }

    public float wheel() {
        return bank * 10;
    }
}
