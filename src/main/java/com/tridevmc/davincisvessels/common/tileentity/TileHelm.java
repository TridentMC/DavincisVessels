package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class TileHelm extends BlockEntity {
    public static final String NAME = "VesselName";
    private String name = "";

    public TileHelm(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileHelm.get(), pos, state);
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
