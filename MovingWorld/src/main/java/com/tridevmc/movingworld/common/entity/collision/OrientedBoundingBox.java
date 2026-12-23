package com.tridevmc.movingworld.common.entity.collision;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.tridevmc.movingworld.common.util.Vec3dMod;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A bounding box for real men, with none of that axis aligned nonsense.
 */
public class OrientedBoundingBox {

    private final AABB bb;
    private final float xAngle, yAngle, zAngle;

    private final List<Vec3dMod> points;
    private final List<Vec3dMod> normals;

    public OrientedBoundingBox(AABB bb, float xAngle, float yAngle, float zAngle) {
        this.bb = bb;
        this.xAngle = xAngle;
        this.yAngle = yAngle;
        this.zAngle = zAngle;

        this.points = Lists.newArrayList(new Vec3dMod(bb.minX, bb.minY, bb.minZ).rotate(bb.getCenter(), xAngle, yAngle, zAngle),
                new Vec3dMod(bb.maxX, bb.minY, bb.minZ).rotate(bb.getCenter(), xAngle, yAngle, zAngle),
                new Vec3dMod(bb.maxX, bb.minY, bb.maxZ).rotate(bb.getCenter(), xAngle, yAngle, zAngle),
                new Vec3dMod(bb.minX, bb.minY, bb.maxZ).rotate(bb.getCenter(), xAngle, yAngle, zAngle),
                new Vec3dMod(bb.minX, bb.maxY, bb.minZ).rotate(bb.getCenter(), xAngle, yAngle, zAngle),
                new Vec3dMod(bb.maxX, bb.maxY, bb.minZ).rotate(bb.getCenter(), xAngle, yAngle, zAngle),
                new Vec3dMod(bb.maxX, bb.maxY, bb.maxZ).rotate(bb.getCenter(), xAngle, yAngle, zAngle),
                new Vec3dMod(bb.minX, bb.maxY, bb.maxZ).rotate(bb.getCenter(), xAngle, yAngle, zAngle));

        this.normals = Lists.newArrayList(new Vec3dMod(1, 0, 0), new Vec3dMod(0, 1, 0), new Vec3dMod(0, 0, 1)).stream()
                .map(v -> v.rotate(Vec3.ZERO, xAngle, yAngle, yAngle))
                .collect(Collectors.toList());
    }

    public OrientedBoundingBox(AABB bb) {
        this.bb = bb;
        this.xAngle = this.yAngle = this.zAngle = 0;

        this.points = Lists.newArrayList(new Vec3dMod(bb.minX, bb.minY, bb.minZ),
                new Vec3dMod(bb.maxX, bb.minY, bb.minZ),
                new Vec3dMod(bb.maxX, bb.minY, bb.maxZ),
                new Vec3dMod(bb.minX, bb.minY, bb.maxZ),
                new Vec3dMod(bb.minX, bb.maxY, bb.minZ),
                new Vec3dMod(bb.maxX, bb.maxY, bb.minZ),
                new Vec3dMod(bb.maxX, bb.maxY, bb.maxZ),
                new Vec3dMod(bb.minX, bb.maxY, bb.maxZ));

        this.normals = Lists.newArrayList(new Vec3dMod(1, 0, 0), new Vec3dMod(0, 1, 0), new Vec3dMod(0, 0, 1)).stream()
                .map(v -> v.rotate(Vec3.ZERO, xAngle, yAngle, yAngle))
                .collect(Collectors.toList());
    }

    private OrientedBoundingBox(OrientedBoundingBox boundingBox, Vec3dMod offset) {
        this.bb = boundingBox.getBb();
        this.xAngle = boundingBox.getXAngle();
        this.yAngle = boundingBox.getYAngle();
        this.zAngle = boundingBox.getZAngle();

        this.points = boundingBox.getPoints().stream().map(p -> new Vec3dMod(p.add(offset))).collect(Collectors.toList());
        this.normals = boundingBox.getNormals();
    }

    /**
     * The axis aligned area covered by this box while it moves, used to gather anything it could collide with.
     */
    public AABB getSweptBounds(Vec3 move) {
        AABB bounds = new AABB(this.points.get(0), this.points.get(0));
        for (Vec3dMod point : this.points) {
            bounds = bounds.minmax(new AABB(point, point));
        }
        return bounds.expandTowards(move);
    }

    public double getXSize() {
        return bb.getXsize();
    }

    public double getYSize() {
        return bb.getYsize();
    }

    public double getZSize() {
        return bb.getZsize();
    }

    /**
     * Tests movement against a set of boxes, anything already overlapping is ignored so it's always possible to move away.
     */
    public CollisionResult getCollisionResult(List<AABB> other, Vec3 move) {
        double x = this.clampAxis(other, Vec3.ZERO, new Vec3(move.x, 0, 0)) ? 0 : move.x;
        double y = this.clampAxis(other, new Vec3(x, 0, 0), new Vec3(0, move.y, 0)) ? 0 : move.y;
        double z = this.clampAxis(other, new Vec3(x, y, 0), new Vec3(0, 0, move.z)) ? 0 : move.z;
        boolean collided = x != move.x || y != move.y || z != move.z;

        return new CollisionResult()
                .setWillCollide(collided)
                .setColliding(false)
                .setClampedMovement(new Vec3dMod(x, y, z));
    }

    private boolean clampAxis(List<AABB> other, Vec3 moved, Vec3 move) {
        if (move.lengthSqr() == 0) return false;
        OrientedBoundingBox from = this.offset(new Vec3dMod(moved));
        return other.stream()
                .map(bb -> from.getCollisionResult(bb, move))
                .anyMatch(result -> result.isWillCollide() && !result.isColliding());
    }

    /**
     * @return true if this box overlaps anything that the previous box didn't.
     */
    public boolean hasNewCollision(List<AABB> other, OrientedBoundingBox previous) {
        return other.stream().anyMatch(bb -> this.getCollisionResult(bb, Vec3.ZERO).isColliding()
                && !previous.getCollisionResult(bb, Vec3.ZERO).isColliding());
    }

    public CollisionResult getCollisionResult(AABB other, Vec3 move) {
        return this.getCollisionResult(new OrientedBoundingBox(other), move);
    }

    public CollisionResult getCollisionResult(OrientedBoundingBox other, Vec3 move) {
        ImmutableList<Vec3dMod> axes = this.getAxes(other);
        CollisionResult out = new CollisionResult();

        for (Vec3dMod axe : axes) {
            if (axe.equals(Vec3dMod.getOrigin()))
                continue;

            double[] proj = this.getPoints().stream().mapToDouble(p -> p.dot(axe)).toArray();
            double[] otherProj = other.getPoints().stream().mapToDouble(p -> p.dot(axe)).toArray();
            double min = Arrays.stream(proj).min().orElse(0);
            double max = Arrays.stream(proj).max().orElse(0);
            double otherMin = Arrays.stream(otherProj).min().orElse(0);
            double otherMax = Arrays.stream(otherProj).max().orElse(0);

            double dist = min < otherMin ? otherMin - max : min - otherMax;
            if (dist > 0)
                out.setColliding(false);

            double projectedVel = axe.dot(move);
            min += projectedVel < 0 ? projectedVel : 0;
            max += projectedVel >= 0 ? projectedVel : 0;
            dist = min < otherMin ? otherMin - max : min - otherMax;

            if (dist > 0) out.setWillCollide(false);

            if (!out.hasFoundCollision())
                break;
        }

        return out;
    }

    public ImmutableList<Vec3dMod> getAxes(OrientedBoundingBox other) {
        return ImmutableList.copyOf(this.getNormals()
                .stream()
                .flatMap(n0 -> other.getNormals()
                        .stream()
                        .map(n0::cross))
                .collect(Collectors.toList()));
    }

    public ImmutableList<Vec3dMod> getNormals() {
        return ImmutableList.copyOf(this.normals);
    }

    public ImmutableList<Vec3dMod> getPoints() {
        return ImmutableList.copyOf(this.points);
    }

    public AABB getBb() {
        return bb;
    }

    public float getXAngle() {
        return xAngle;
    }

    public float getYAngle() {
        return yAngle;
    }

    public float getZAngle() {
        return zAngle;
    }

    public OrientedBoundingBox offset(Vec3dMod by) {
        return new OrientedBoundingBox(this, by);
    }

    public class CollisionResult {
        public Vec3dMod clampedMovement = Vec3dMod.getOrigin();
        public boolean isColliding = true;
        public boolean willCollide = true;

        public Vec3dMod getClampedMovement() {
            return clampedMovement;
        }

        protected CollisionResult setClampedMovement(Vec3dMod clampedMovement) {
            this.clampedMovement = clampedMovement;
            return this;
        }

        public boolean isColliding() {
            return isColliding;
        }

        protected CollisionResult setColliding(boolean colliding) {
            this.isColliding = colliding;
            return this;
        }

        public boolean isWillCollide() {
            return willCollide;
        }

        protected CollisionResult setWillCollide(boolean willCollide) {
            this.willCollide = willCollide;
            return this;
        }

        public boolean hasFoundCollision() {
            return isColliding || willCollide;
        }
    }

}
