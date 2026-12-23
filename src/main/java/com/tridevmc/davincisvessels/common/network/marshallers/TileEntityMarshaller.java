package com.tridevmc.davincisvessels.common.network.marshallers;

import com.tridevmc.compound.network.marshallers.Marshaller;
import com.tridevmc.compound.network.marshallers.RegisteredMarshaller;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

@RegisteredMarshaller(channel = "davincisvessels", acceptedTypes = {BlockEntity.class}, ids = {"tile", "tileentity"})
public class TileEntityMarshaller extends Marshaller<BlockEntity> {

    @Override
    public BlockEntity readFrom(ByteBuf in) {
        if (in.readBoolean()) {
            FriendlyByteBuf buf = new FriendlyByteBuf(in);
            Level world = DavincisVesselsMod.PROXY.getWorld(buf.readResourceKey(Registries.DIMENSION));
            BlockPos pos = buf.readBlockPos();
            return world != null && world.isLoaded(pos) ? world.getBlockEntity(pos) : null;
        }

        return null;
    }

    @Override
    public void writeTo(ByteBuf out, BlockEntity tileEntity) {
        if (tileEntity == null || tileEntity.getLevel() == null) {
            out.writeBoolean(false);
        } else {
            out.writeBoolean(true);

            FriendlyByteBuf buf = new FriendlyByteBuf(out);
            buf.writeResourceKey(tileEntity.getLevel().dimension());
            buf.writeBlockPos(tileEntity.getBlockPos());
        }
    }
}
