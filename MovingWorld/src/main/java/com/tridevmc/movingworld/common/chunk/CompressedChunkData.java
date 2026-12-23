package com.tridevmc.movingworld.common.chunk;

import com.google.common.collect.Lists;
import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.util.LocatedBlockList;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.ByteBufOutputStream;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class CompressedChunkData {

    private final MobileChunk chunk;

    private LocatedBlockList locatedBlocks = new LocatedBlockList();
    private DataOutputStream stream;
    private ByteBuf out;

    public CompressedChunkData(MobileChunk mobileChunk, boolean sendAll) {
        this.chunk = mobileChunk;
        try {
            if (sendAll) {
                this.writeAllCompressed();
            } else {
                this.writeCompressed();
            }
        } catch (IOException e) {
            MovingWorldMod.LOG.error("Failed to write mobile chunk data to send over the network. {}", e);
        }
    }

    public CompressedChunkData(ByteBuf from) {
        this.chunk = null;

        try {
            this.readCompressed(from.readBytes(from.readInt()));
        } catch (IOException e) {
            MovingWorldMod.LOG.error("Failed to load mobile chunk data from compressed data. {}", e);
        }
    }

    public CompressedChunkData(byte[] from) {
        this.chunk = null;

        try {
            this.readCompressed(Unpooled.wrappedBuffer(from));
        } catch (IOException e) {
            MovingWorldMod.LOG.error("Failed to load mobile chunk data from compressed data. {}", e);
        }
    }

    public void writeTo(ByteBuf buf) {
        byte[] data = new byte[out.writerIndex()];
        out.getBytes(0, data);
        buf.writeInt(data.length);
        buf.writeBytes(data);
    }

    public byte[] getBytes() {
        byte[] data = new byte[out.writerIndex()];
        out.getBytes(0, data);
        return data;
    }

    public void loadBlocks(MobileChunk chunk) {
        this.locatedBlocks.forEach(chunk::setBlockState);
    }

    private void read(DataInput from) throws IOException {
        int count = from.readShort();

        MovingWorldMod.LOG.debug("Reading mobile chunk data: " + count + " blocks");

        int x, y, z;
        BlockState state;
        for (int i = 0; i < count; i++) {
            x = from.readByte();
            y = from.readByte();
            z = from.readByte();
            state = Block.stateById(from.readInt());
            this.locatedBlocks.add(new LocatedBlock(state, new BlockPos(x, y, z)));
        }
    }

    private void readCompressed(ByteBuf from) throws IOException {
        DataInputStream in = new DataInputStream(new GZIPInputStream(new ByteBufInputStream(from)));
        this.read(in);
        in.close();
    }

    private int write() throws IOException {
        return this.writePositions(this.chunk.getBlockQueue());
    }

    private int writeAll() throws IOException {
        List<BlockPos> nonEmptyPositions = Lists.newArrayList();
        for (int i = this.chunk.minX(); i < this.chunk.maxX(); i++) {
            for (int j = this.chunk.minY(); j < this.chunk.maxY(); j++) {
                for (int k = this.chunk.minZ(); k < this.chunk.maxZ(); k++) {
                    BlockState state = this.chunk.getBlockState(new BlockPos(i, j, k));
                    if (state != null && state.getBlock() != Blocks.AIR) {
                        nonEmptyPositions.add(new BlockPos(i, j, k));
                    }
                }
            }
        }
        MovingWorldMod.LOG.debug("Writing mobile chunk data: " + nonEmptyPositions.size() + " blocks");

        return this.writePositions(nonEmptyPositions);
    }

    private int writePositions(Collection<BlockPos> positions) throws IOException {
        this.stream.writeShort(positions.size());
        for (BlockPos pos : positions) {
            this.writeBlock(this.chunk.getBlockState(pos), pos);
        }
        return positions.size();
    }

    private void writeBlock(BlockState state, BlockPos pos) throws IOException {
        this.stream.writeByte(pos.getX());
        this.stream.writeByte(pos.getY());
        this.stream.writeByte(pos.getZ());
        this.stream.writeInt(Block.getId(state));
    }

    private void writeCompressed() throws IOException {
        this.stream = this.createStream();
        int size = this.write();
        this.postCompress(this.out, size);
    }

    private void writeAllCompressed() throws IOException {
        this.stream = this.createStream();
        int size = this.writeAll();
        this.postCompress(this.out, size);
    }

    private DataOutputStream createStream() throws IOException {
        this.out = Unpooled.buffer();
        ByteBufOutputStream byteBufStream = new ByteBufOutputStream(this.out);
        return new DataOutputStream(new GZIPOutputStream(byteBufStream));
    }

    private void postCompress(ByteBuf data, int size) throws IOException {
        this.stream.flush();
        this.stream.close();

        int byteswritten = data.writerIndex();
        float f = (float) byteswritten / (size * 9);
        MovingWorldMod.LOG.debug(String.format(Locale.ENGLISH, "%d blocks written. Efficiency: %d/%d = %.2f", size, byteswritten, size * 9, f));

        if (byteswritten > 32000) {
            MovingWorldMod.LOG.warn("MobileChunk probably contains too many blocks");
        }
    }

}
