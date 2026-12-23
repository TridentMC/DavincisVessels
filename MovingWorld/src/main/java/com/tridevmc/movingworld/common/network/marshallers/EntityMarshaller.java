package com.tridevmc.movingworld.common.network.marshallers;

import com.tridevmc.compound.network.marshallers.Marshaller;
import com.tridevmc.compound.network.marshallers.RegisteredMarshaller;
import com.tridevmc.movingworld.MovingWorldMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

@RegisteredMarshaller(channel = "movingworld", ids = {"entity"}, acceptedTypes = {Entity.class})
public class EntityMarshaller extends Marshaller<Entity> {

    @Override
    public Entity readFrom(ByteBuf in) {
        if (in.readBoolean()) {
            FriendlyByteBuf pBuf = new FriendlyByteBuf(in);
            ResourceKey<Level> dimension = pBuf.readResourceKey(Registries.DIMENSION);
            int entityID = pBuf.readInt();
            Level world = MovingWorldMod.PROXY.getWorld(dimension);
            return world == null ? null : world.getEntity(entityID);
        } else {
            return null;
        }
    }

    @Override
    public void writeTo(ByteBuf out, Entity entity) {
        if (entity != null) {
            out.writeBoolean(true);
            FriendlyByteBuf pBuf = new FriendlyByteBuf(out);
            pBuf.writeResourceKey(entity.level().dimension());
            pBuf.writeInt(entity.getId());
        } else {
            out.writeBoolean(false);
        }
    }
}
