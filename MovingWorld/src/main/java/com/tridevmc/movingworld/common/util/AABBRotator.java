package com.tridevmc.movingworld.common.util;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AABBRotator {
    /**
     * @param bb  The axis aligned boundingbox to rotate
     * @param ang The angle to rotate the aabb in radians
     */
    public static AABB rotateAABBAroundY(AABB bb, double xoff, double zoff, float ang) {
        Vec3 center = new Vec3dMod(bb.getCenter().subtract(xoff, 0, zoff)).rotateAroundY(ang).add(xoff, 0, zoff);
        Vec3 halfX = new Vec3dMod(bb.getXsize() / 2D, 0, 0).rotateAroundY(ang);
        Vec3 halfZ = new Vec3dMod(0, 0, bb.getZsize() / 2D).rotateAroundY(ang);
        double x = Math.max(Math.abs(halfX.x), Math.abs(halfZ.x));
        double z = Math.max(Math.abs(halfX.z), Math.abs(halfZ.z));

        return new AABB(center.x - x, bb.minY, center.z - z, center.x + x, bb.maxY, center.z + z);
    }

    public static AABB rotateAABB(Direction.Axis axis, AABB bb, float angle) {
        return rotateAABB(axis, bb, new Vec3dMod(bb.getCenter()), angle);
    }

    public static AABB rotateAABB(Direction.Axis axis, AABB bb, Vec3dMod around, float angle) {
        Vec3dMod min = new Vec3dMod(bb.minX, bb.minY, bb.minZ).rotate(axis, around, angle);
        Vec3dMod max = new Vec3dMod(bb.maxX, bb.maxY, bb.maxZ).rotate(axis, around, angle);
        return new AABB(min, max);
    }

}
