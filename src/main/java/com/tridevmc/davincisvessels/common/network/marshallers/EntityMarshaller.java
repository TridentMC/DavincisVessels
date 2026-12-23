package com.tridevmc.davincisvessels.common.network.marshallers;

import com.tridevmc.compound.network.marshallers.Marshaller;
import com.tridevmc.compound.network.marshallers.RegisteredMarshaller;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

@RegisteredMarshaller(channel = "davincisvessels", acceptedTypes = {Entity.class}, ids = {"entity"})
public class EntityMarshaller extends Marshaller<Entity> {

    @Override
    public Entity readFrom(ByteBuf in) {
        if (in.readBoolean()) {
            FriendlyByteBuf buf = new FriendlyByteBuf(in);
            Level world = DavincisVesselsMod.PROXY.getWorld(buf.readResourceKey(Registries.DIMENSION));
            int entityID = buf.readInt();
            return world == null ? null : world.getEntity(entityID);
        } else {
            return null;
        }
    }

    @Override
    public void writeTo(ByteBuf out, Entity entity) {
        if (entity != null) {
            out.writeBoolean(true);
            FriendlyByteBuf buf = new FriendlyByteBuf(out);
            buf.writeResourceKey(entity.level().dimension());
            buf.writeInt(entity.getId());
        } else {
            out.writeBoolean(false);
        }
    }
}
