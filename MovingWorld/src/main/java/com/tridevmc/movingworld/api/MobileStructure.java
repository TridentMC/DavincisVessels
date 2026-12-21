package com.tridevmc.movingworld.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.function.Predicate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

public record MobileStructure(List<Part> parts) {
    public record Part(BlockPos offset, BlockState state, Optional<CompoundTag> data) {
        public Part(BlockPos offset, BlockState state) {
            this(offset, state, Optional.empty());
        }

        static final Codec<Part> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                BlockPos.CODEC.fieldOf("offset").forGetter(Part::offset),
                BlockState.CODEC.fieldOf("state").forGetter(Part::state),
                CompoundTag.CODEC.optionalFieldOf("data").forGetter(Part::data)
        ).apply(builder, Part::new));
    }

    public static final int LIMIT = 2048;
    public static final Codec<MobileStructure> CODEC = Part.CODEC.listOf(1, LIMIT)
            .xmap(MobileStructure::new, MobileStructure::parts);

    public MobileStructure {
        parts = List.copyOf(parts);
    }

    public static Optional<MobileStructure> scan(ServerLevel level, BlockPos origin,
                                                Predicate<BlockState> boundary) {
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        List<Part> parts = new ArrayList<>();
        queue.add(origin);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.remove();
            if (!visited.add(pos)) continue;
            if (!level.hasChunkAt(pos)) return Optional.empty();
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.liquid() || boundary.test(state)) continue;
            if (parts.size() >= LIMIT || state.getDestroySpeed(level, pos) < 0
                    || !level.getWorldBorder().isWithinBounds(pos)) return Optional.empty();
            BlockEntity entity = level.getBlockEntity(pos);
            if (state.hasBlockEntity() && entity == null) return Optional.empty();
            parts.add(new Part(pos.subtract(origin), state, Optional.ofNullable(entity)
                    .map(value -> value.saveWithFullMetadata(level.registryAccess()))));
            for (Direction direction : Direction.values()) queue.add(pos.relative(direction));
        }
        return parts.isEmpty() ? Optional.empty() : Optional.of(new MobileStructure(parts));
    }

    public MobileStructure rotate(Rotation rotation) {
        if (rotation == Rotation.NONE) return this;
        return new MobileStructure(parts.stream().map(part -> new Part(part.offset.rotate(rotation),
                part.state.rotate(rotation), part.data)).toList());
    }

    public boolean fits(ServerLevel level, BlockPos origin) {
        for (Part part : parts) {
            BlockPos pos = origin.offset(part.offset);
            if (!canOccupy(level, pos)) return false;
        }
        return true;
    }

    public static boolean canOccupy(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.isInWorldBounds(pos)
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.WATER);
    }

    public boolean assemble(ServerLevel level, BlockPos origin) {
        for (var part : parts) {
            var pos = origin.offset(part.offset);
            if (!level.hasChunkAt(pos) || level.getBlockState(pos) != part.state) return false;
            var current = Optional.ofNullable(level.getBlockEntity(pos))
                    .map(entity -> entity.saveWithFullMetadata(level.registryAccess()));
            if (!part.data.equals(current)) return false;
        }
        return transfer(level, origin, false);
    }

    public boolean disassemble(ServerLevel level, BlockPos origin) {
        return transfer(level, origin, true);
    }

    private boolean transfer(ServerLevel level, BlockPos origin, boolean placing) {
        if (placing && !fits(level, origin)) return false;
        List<BlockState> previous = new ArrayList<>();
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
        Map<BlockPos, BlockEntity> restored = new HashMap<>();
        for (Part part : parts) {
            if (part.data.isEmpty()) continue;
            BlockPos pos = origin.offset(part.offset);
            var entity = BlockEntity.loadStatic(pos, part.state, part.data.get().copy(), level.registryAccess());
            if (entity == null) return false;
            restored.put(pos, entity);
        }
        for (Part part : parts) {
            BlockPos pos = origin.offset(part.offset);
            BlockState old = level.getBlockState(pos);
            BlockState next = placing ? part.state : old.getFluidState().createLegacyBlock();
            if ((!placing && old != part.state) || !level.setBlock(pos, next, flags)) {
                for (int i = previous.size() - 1; i >= 0; --i)
                    level.setBlock(origin.offset(parts.get(i).offset), previous.get(i), flags);
                if (!placing) restored.forEach((at, entity) -> {
                    if (level.getBlockState(at) == entity.getBlockState()) level.setBlockEntity(entity);
                });
                return false;
            }
            previous.add(old);
        }
        if (placing) restored.values().forEach(level::setBlockEntity);
        for (Part part : parts) {
            BlockPos pos = origin.offset(part.offset);
            level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        }
        return true;
    }
}
