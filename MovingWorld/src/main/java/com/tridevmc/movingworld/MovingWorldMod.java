package com.tridevmc.movingworld;

import com.tridevmc.compound.config.CompoundConfig;
import com.tridevmc.compound.network.core.CompoundNetwork;
import com.tridevmc.movingworld.common.config.MovingWorldConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(MovingWorldMod.MOD_ID)
public final class MovingWorldMod {
    public static final String MOD_ID = "movingworld";

    public static MovingWorldConfig CONFIG;

    public MovingWorldMod(ModContainer container) {
        CONFIG = CompoundConfig.of(MovingWorldConfig.class, container);
        CompoundNetwork.createNetwork(container, MOD_ID);
    }
}
