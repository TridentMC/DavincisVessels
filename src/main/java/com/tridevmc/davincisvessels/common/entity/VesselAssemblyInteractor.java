package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.common.content.block.BlockHelm;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkAssembler;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.Optional;

public final class VesselAssemblyInteractor {
    public static Optional<MobileChunk> scan(ServerPlayer player, TileHelm helm) {
        return ChunkAssembler.scan(player.level(), helm.getBlockPos(), BlockHelm::boundary)
                .filter(hull -> hull.parts().stream().filter(p -> p.state().getBlock() instanceof BlockHelm).count() == 1);
    }

    public static List<LocatedBlock> layout(MobileChunk hull) {
        return hull.parts().stream().map(p -> new LocatedBlock(p.offset(), p.state())).toList();
    }

    public static boolean mount(ServerPlayer pilot, TileHelm helm, MobileChunk hull) {
        var server = pilot.level();
        var pos = helm.getBlockPos();
        var aft = pos.relative(helm.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
        var seat = server.getBlockState(aft);
        if ((!seat.is(DavincisVesselsMod.CONTENT.blockSeat.get()) && !seat.getCollisionShape(server, aft).isEmpty())
                || !server.getBlockState(aft.above()).getCollisionShape(server, aft.above()).isEmpty()) return false;
        var vessel = new EntityVessel(DavincisVesselsMod.CONTENT.entityVessel.get(), server);
        vessel.setMobileChunk(hull);
        if (!helm.name().isBlank()) vessel.setCustomName(Component.literal(helm.name()));
        vessel.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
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
