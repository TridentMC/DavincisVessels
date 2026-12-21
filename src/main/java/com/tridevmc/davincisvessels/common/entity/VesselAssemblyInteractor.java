package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.content.block.BlockHelm;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkAssembler;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Objects;
import java.util.Optional;

public final class VesselAssemblyInteractor {
    public static Optional<MobileChunk> scan(ServerPlayer player, TileHelm helm) {
        return ChunkAssembler.scan(player.level(), helm.getBlockPos(), BlockHelm::boundary)
                .filter(hull -> hull.parts().stream().filter(p -> p.state().getBlock() instanceof BlockHelm).count() == 1);
    }

    public static boolean sameLayout(MobileChunk original, MobileChunk current) {
        if (original.parts().size() != current.parts().size()) return false;
        for (int i = 0; i < original.parts().size(); i++) {
            var a = original.parts().get(i);
            var b = current.parts().get(i);
            if (!Objects.equals(a.offset(), b.offset()) || !Objects.equals(a.state(), b.state())) return false;
        }
        return true;
    }

    public static boolean mount(ServerPlayer pilot, TileHelm helm, MobileChunk hull) {
        var server = pilot.level();
        var pos = helm.getBlockPos();
        var aft = pos.relative(helm.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
        var seat = server.getBlockState(aft);
        if ((!seat.is(DavincisVesselsMod.CONTENT.blockSeat.get()) && !seat.getCollisionShape(server, aft).isEmpty())
                || !server.getBlockState(aft.above()).getCollisionShape(server, aft.above()).isEmpty()) return false;
        var vessel = new EntityVessel(DavincisVesselsMod.CONTENT.entityVessel.get(), server);
        if (!helm.name().isBlank()) vessel.setCustomName(Component.literal(helm.name()));
        vessel.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        vessel.setMobileChunk(hull);
        if (!server.addFreshEntity(vessel)) return false;
        if (!ChunkAssembler.assemble(server, pos, hull)) {
            vessel.discard();
            return false;
        }
        pilot.startRiding(vessel);
        vessel.loadCrates(server);
        return true;
    }
}
