package com.tridevmc.davincisvessels;

import com.tridevmc.compound.config.CompoundConfig;
import com.tridevmc.compound.network.core.CompoundNetwork;
import com.tridevmc.davincisvessels.client.ClientProxy;
import com.tridevmc.davincisvessels.common.CommonProxy;
import com.tridevmc.davincisvessels.common.DavincisVesselsBlockConfig;
import com.tridevmc.davincisvessels.common.DavincisVesselsConfig;
import com.tridevmc.davincisvessels.common.content.DavincisVesselsContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(DavincisVesselsMod.MOD_ID)
public class DavincisVesselsMod {
    public static final String MOD_ID = "davincisvessels";
    public static final Logger LOG = LogManager.getLogger("DavincisVessels");
    public static final DavincisVesselsContent CONTENT = new DavincisVesselsContent();
    public static DavincisVesselsMod INSTANCE;
    public static CommonProxy PROXY;
    public static DavincisVesselsConfig CONFIG;
    public static DavincisVesselsBlockConfig BLOCK_CONFIG;

    private final ModContainer container;

    public DavincisVesselsMod(IEventBus bus, ModContainer container) {
        DavincisVesselsMod.INSTANCE = this;
        this.container = container;
        PROXY = FMLEnvironment.getDist().isClient() ? new ClientProxy() : new CommonProxy();
        CONFIG = CompoundConfig.of(DavincisVesselsConfig.class, container, "davincis-main.toml");
        CompoundNetwork.createNetwork(container, "davincisvessels");

        bus.addListener(this::onSetup);
        bus.register(CONTENT);
        PROXY.registerHandlers(bus);
    }

    private void onSetup(FMLCommonSetupEvent e) {
        BLOCK_CONFIG = CompoundConfig.of(DavincisVesselsBlockConfig.class, this.container, "davincis-blocks.toml");
        PROXY.onSetup(e);
    }

}
