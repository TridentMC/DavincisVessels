package com.tridevmc.davincisvessels;

import com.tridevmc.movingworld.api.MobileStructure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayDeque;
import java.util.HashSet;

final class Submersion {
    static boolean allowed(MobileStructure hull) {
        var occupied = new HashSet<BlockPos>();
        for (var part : hull.parts()) occupied.add(part.offset());
        var box = BoundingBox.encapsulatingPositions(occupied).orElseThrow();
        var outside = new ArrayDeque<BlockPos>();
        var visited = new HashSet<>(occupied);
        var directions = Direction.values();
        for (var direction : directions) {
            var start = new BlockPos(box.minX(), box.minY(), box.minZ());
            var end = new BlockPos(box.maxX(), box.maxY(), box.maxZ());
            var axis = direction.getAxis();
            if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                start = new BlockPos(axis == Direction.Axis.X ? box.maxX() : box.minX(),
                        axis == Direction.Axis.Y ? box.maxY() : box.minY(),
                        axis == Direction.Axis.Z ? box.maxZ() : box.minZ());
            } else {
                end = new BlockPos(axis == Direction.Axis.X ? box.minX() : box.maxX(),
                        axis == Direction.Axis.Y ? box.minY() : box.maxY(),
                        axis == Direction.Axis.Z ? box.minZ() : box.maxZ());
            }
            for (var edge : BlockPos.betweenClosed(start, end)) {
                if (visited.add(edge.immutable())) outside.add(edge.immutable());
                if (outside.size() * 10 >= occupied.size() * 3) return false;
            }
        }
        while (!outside.isEmpty()) {
            if ((visited.size() - occupied.size()) * 10 >= occupied.size() * 3) return false;
            var pos = outside.remove();
            for (var direction : directions) {
                var next = pos.relative(direction);
                if (box.isInside(next) && visited.add(next)) outside.add(next);
            }
        }
        return true;
    }
}
