package com.tridevmc.movingworld.common.chunk.mobilechunk;

import com.tridevmc.movingworld.common.chunk.LocatedBlock;

import net.minecraft.world.level.block.Rotation;

import java.util.List;
import java.util.Objects;

public record MobileChunk(List<LocatedBlock> parts) {
    public static final int LIMIT = 2048;

    public MobileChunk {
        parts = List.copyOf(parts);
    }

    public MobileChunk rotate(Rotation rotation) {
        if (Objects.equals(rotation, Rotation.NONE)) return this;
        return new MobileChunk(parts.stream().map(part -> new LocatedBlock(part.offset().rotate(rotation),
                part.state().rotate(rotation), part.data())).toList());
    }
}
