package com.tridevmc.movingworld;

import com.tridevmc.compound.network.core.CompoundNetwork;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(MovingWorldMod.MOD_ID)
public final class MovingWorldMod {
    public static final String MOD_ID = "movingworld";

    public MovingWorldMod(ModContainer container) {
        CompoundNetwork.createNetwork(container, MOD_ID);
    }
}
