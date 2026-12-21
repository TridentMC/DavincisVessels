package com.tridevmc.movingworld.common.chunk;

import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

public final class CompressedChunkData {
    private static final Codec<LocatedBlock> BLOCK = RecordCodecBuilder.create(builder -> builder.group(
            BlockPos.CODEC.fieldOf("offset").forGetter(LocatedBlock::offset),
            BlockState.CODEC.fieldOf("state").forGetter(LocatedBlock::state),
            CompoundTag.CODEC.optionalFieldOf("data").forGetter(LocatedBlock::data)
    ).apply(builder, LocatedBlock::new));

    private static final Codec<List<LocatedBlock>> BLOCKS = BLOCK.listOf(1, MobileChunk.LIMIT);

    public static MobileChunk read(ValueInput input) {
        return new MobileChunk(input.read("Hull", BLOCKS).orElseThrow());
    }

    public static void write(ValueOutput output, MobileChunk chunk) {
        output.store("Hull", BLOCKS, chunk.parts());
    }
}
