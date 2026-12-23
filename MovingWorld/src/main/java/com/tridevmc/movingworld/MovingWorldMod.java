package com.tridevmc.movingworld;

import com.tridevmc.compound.config.CompoundConfig;
import com.tridevmc.compound.network.core.CompoundNetwork;
import com.tridevmc.movingworld.client.ClientProxy;
import com.tridevmc.movingworld.common.CommonProxy;
import com.tridevmc.movingworld.common.config.MovingWorldConfig;
import com.tridevmc.movingworld.common.config.priority.MovingWorldAssemblePriorityConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(MovingWorldMod.MOD_ID)
public class MovingWorldMod {
    public static final String MOD_ID = "movingworld";

    public static MovingWorldMod INSTANCE;
    public static CommonProxy PROXY;
    public static Logger LOG = LogManager.getLogger("MovingWorld");

    public static MovingWorldConfig CONFIG;
    public static MovingWorldAssemblePriorityConfig ASSEMBLY_CONFIG;

    public MovingWorldMod(ModContainer container) {
        MovingWorldMod.INSTANCE = this;
        PROXY = FMLEnvironment.getDist().isClient() ? new ClientProxy() : new CommonProxy();

        CONFIG = CompoundConfig.of(MovingWorldConfig.class, container, "movingworld-main.toml");
        ASSEMBLY_CONFIG = CompoundConfig.of(MovingWorldAssemblePriorityConfig.class, container, "movingworld-priority.toml");
        CompoundNetwork.createNetwork(container, "movingworld");
    }
}
