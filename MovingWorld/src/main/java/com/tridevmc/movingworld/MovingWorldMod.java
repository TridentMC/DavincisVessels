package com.tridevmc.movingworld;

import com.tridevmc.compound.config.CompoundConfig;
import com.tridevmc.compound.network.core.CompoundNetwork;
import com.tridevmc.movingworld.common.config.MovingWorldConfig;
import com.tridevmc.movingworld.common.config.priority.MovingWorldAssemblePriorityConfig;
import com.tridevmc.movingworld.common.util.MaterialDensity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.config.ModConfigEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(MovingWorldMod.MOD_ID)
public class MovingWorldMod {
    public static final String MOD_ID = "movingworld";

    public static MovingWorldMod INSTANCE;
    public static Logger LOG = LogManager.getLogger("MovingWorld");

    public static MovingWorldConfig CONFIG;
    public static MovingWorldAssemblePriorityConfig ASSEMBLY_CONFIG;

    public MovingWorldMod(IEventBus bus, ModContainer container) {
        MovingWorldMod.INSTANCE = this;

        CONFIG = CompoundConfig.of(MovingWorldConfig.class, container, "movingworld-main.toml");
        ASSEMBLY_CONFIG = CompoundConfig.of(MovingWorldAssemblePriorityConfig.class, container, "movingworld-priority.toml");
        CompoundNetwork.createNetwork(container, "movingworld");

        bus.addListener(ModConfigEvent.Loading.class, this::onConfig);
        bus.addListener(ModConfigEvent.Reloading.class, this::onConfig);
    }

    private void onConfig(ModConfigEvent e) {
        if (e.getConfig().getFileName().equals("movingworld-main.toml")) {
            MaterialDensity.loadConfig(CONFIG);
        }
    }
}
