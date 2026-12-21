package com.tridevmc.davincisvessels.common.entity;

import net.minecraft.core.PositionAndRotation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AbstractInterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Arrays;

final class VesselInterpolation extends AbstractInterpolationHandler {
    // Three two-tick movement intervals smooth the byte-quantized network yaw.
    private static final int WINDOW = 6;
    private final PositionAndRotation.Mutable target = new PositionAndRotation.Mutable();
    private final Vec3[] positions = new Vec3[WINDOW];
    private final float[] headings = new float[WINDOW];
    private record Sample(int tick, Vec3 position, float yaw) {}

    private final ArrayDeque<Sample> pending = new ArrayDeque<>();
    private int nextTick;
    private int cursor;
    private int remaining;
    private boolean local;

    VesselInterpolation(EntityVessel vessel) {
        super(vessel, WINDOW);
    }

    @Override
    protected PositionAndRotation.Mutable interpolationData() {
        return target;
    }

    @Override
    protected void startInterpolating(PositionPath path, float yaw, float pitch) {
        boolean piloting = entity.getFirstPassenger() instanceof Player pilot && pilot.isLocalPlayer();
        if (local != piloting || !hasActiveInterpolation()) {
            local = piloting;
            pending.clear();
            nextTick = entity.tickCount + 1;
            Arrays.fill(positions, entity.position());
            Arrays.fill(headings, entity.getYRot());
        }
        target.set(path.endPosition(), yaw, pitch);
        if (local) {
            remaining = 3;
            pending.clear();
            return;
        }
        // Play updates at the tracking cadence, absorbing one tick of arrival jitter.
        if (nextTick < entity.tickCount || nextTick > entity.tickCount + 2) {
            nextTick = entity.tickCount + 1;
            pending.clear();
        }
        pending.add(new Sample(nextTick, path.endPosition(), yaw));
        remaining = WINDOW + nextTick - entity.tickCount;
        nextTick += 2;
    }

    @Override
    protected void doInterpolate() {
        if (local) {
            entity.setPos(entity.position().lerp(target.position(), 1.0 / remaining));
            entity.setYRot(Mth.rotLerp(1F / remaining, entity.getYRot(), target.yRot()));
            remaining--;
            return;
        }
        var last = (cursor + WINDOW - 1) % WINDOW;
        positions[cursor] = positions[last];
        headings[cursor] = headings[last];
        while (!pending.isEmpty() && pending.getFirst().tick() <= entity.tickCount) {
            var sample = pending.removeFirst();
            positions[cursor] = sample.position();
            headings[cursor] = sample.yaw();
        }
        cursor = (cursor + 1) % WINDOW;
        double x = 0, y = 0, z = 0;
        float angle = 0;
        for (int i = 0; i < WINDOW; i++) {
            x += positions[i].x;
            y += positions[i].y;
            z += positions[i].z;
            angle += Mth.wrapDegrees(headings[i] - target.yRot());
        }
        entity.setPos(x / WINDOW, y / WINDOW, z / WINDOW);
        entity.setYRot(entity.getYRot() + Mth.wrapDegrees(target.yRot() + angle / WINDOW - entity.getYRot()));
        remaining--;
    }

    @Override
    public boolean hasActiveInterpolation() {
        return remaining > 0;
    }

    @Override
    public void cancel() {
        pending.clear();
        remaining = 0;
    }
}
