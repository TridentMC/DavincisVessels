package com.tridevmc.movingworld.common.chunk;

import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class CompressedChunkData {
    private final byte[] data;

    public CompressedChunkData(MobileChunk chunk) {
        var bytes = new ByteArrayOutputStream();
        try (var stream = new DataOutputStream(new GZIPOutputStream(bytes))) {
            stream.writeShort(chunk.parts().size());
            for (var block : chunk.parts()) {
                var pos = block.offset();
                stream.writeByte(pos.getX());
                stream.writeByte(pos.getY());
                stream.writeByte(pos.getZ());
                stream.writeInt(Block.getId(block.state()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to compress mobile chunk", e);
        }
        data = bytes.toByteArray();
    }

    public CompressedChunkData(ByteBuf from) {
        int length = from.readInt();
        if (length < 0 || length > from.readableBytes()) {
            throw new IllegalArgumentException("Invalid compressed chunk length: " + length);
        }
        data = new byte[length];
        from.readBytes(data);
    }

    public CompressedChunkData(byte[] from) {
        data = from;
    }

    public void writeTo(ByteBuf buf) {
        buf.writeInt(data.length);
        buf.writeBytes(data);
    }

    public byte[] getBytes() {
        return data;
    }

    public MobileChunk loadBlocks() {
        try (var input = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(data)))) {
            int count = input.readShort();
            if (count < 1 || count > MobileChunk.LIMIT) {
                throw new IOException("Invalid mobile chunk block count: " + count);
            }
            var blocks = new ArrayList<LocatedBlock>(count);
            for (int i = 0; i < count; i++) {
                var pos = new BlockPos(input.readByte(), input.readByte(), input.readByte());
                blocks.add(new LocatedBlock(pos, Block.stateById(input.readInt())));
            }
            return new MobileChunk(blocks);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read mobile chunk", e);
        }
    }
}
