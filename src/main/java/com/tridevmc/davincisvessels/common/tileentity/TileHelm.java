package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.entity.VesselAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.assembly.AssembleResult;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkAssembler;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class TileHelm extends BlockEntity {
    public static final String NAME = "VesselName";
    private String name = "";

    public TileHelm(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileHelm.get(), pos, state);
    }

    public AssembleResult assembleMovingWorld() {
        ChunkAssembler assembler = new ChunkAssembler(level, worldPosition, MobileChunk.LIMIT);
        return assembler.doAssemble(new VesselAssemblyInteractor());
    }

    public boolean mountMovingWorld(ServerPlayer pilot, AssembleResult result) {
        var server = pilot.level();
        var pos = worldPosition;
        var aft = pos.relative(getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
        var seat = server.getBlockState(aft);
        if ((!seat.is(DavincisVesselsMod.CONTENT.blockSeat.get()) && !seat.getCollisionShape(server, aft).isEmpty())
                || !server.getBlockState(aft.above()).getCollisionShape(server, aft.above()).isEmpty()) return false;
        var vessel = new EntityVessel(DavincisVesselsMod.CONTENT.entityVessel.get(), server);
        if (!name.isBlank()) vessel.setCustomName(Component.literal(name));
        vessel.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        var hull = result.getMobileChunk(server);
        vessel.setMobileChunk(hull);
        if (!server.addFreshEntity(vessel)) return false;
        if (!result.setWorldBlocksToAir(server, hull)) {
            vessel.discard();
            return false;
        }
        pilot.startRiding(vessel);
        vessel.loadCrates(server);
        return true;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        name = input.getStringOr(NAME, "");
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString(NAME, name);
    }

    public void rename(String value) {
        name = value;
        setChanged();
    }

    public String name() {
        return name;
    }
}
