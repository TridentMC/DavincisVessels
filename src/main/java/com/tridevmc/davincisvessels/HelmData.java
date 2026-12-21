package com.tridevmc.davincisvessels;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

final class HelmData extends BlockEntity {
    static final String NAME = "VesselName";
    private String name = "";

    HelmData(BlockPos pos, BlockState state) {
        super(DavincisVessels.HELM_DATA.get(), pos, state);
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

    void rename(String value) {
        name = value;
        setChanged();
    }

    String name() {
        return name;
    }
}
