package com.tridevmc.davincisvessels.common.network.marshallers;

import com.tridevmc.compound.network.marshallers.Marshaller;
import com.tridevmc.compound.network.marshallers.RegisteredMarshaller;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;

@RegisteredMarshaller(channel = "davincisvessels", acceptedTypes = {BlockPos.class}, ids = {"blockpos"})
public class BlockPosMarshaller extends Marshaller<BlockPos> {

    @Override
    public BlockPos readFrom(ByteBuf in) {
        return BlockPos.of(in.readLong());
    }

    @Override
    public void writeTo(ByteBuf out, BlockPos pos) {
        out.writeLong(pos.asLong());
    }
}
