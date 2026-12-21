package com.tridevmc.davincisvessels;

import com.tridevmc.compound.network.core.CompoundNetwork;
import com.tridevmc.davincisvessels.client.ClientProxy;
import com.tridevmc.davincisvessels.common.CommonProxy;
import com.tridevmc.davincisvessels.common.content.DavincisVesselsContent;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.ModContainer;

@Mod(DavincisVesselsMod.MOD_ID)
public final class DavincisVesselsMod {
    public static final String MOD_ID = "davincisvessels";
    public static final DavincisVesselsContent CONTENT = new DavincisVesselsContent();
    public static CommonProxy PROXY;

    public DavincisVesselsMod(IEventBus bus, ModContainer container) {
        PROXY = FMLEnvironment.getDist().isClient() ? new ClientProxy() : new CommonProxy();
        CompoundNetwork.createNetwork(container, MOD_ID);
        CONTENT.register(bus);
        PROXY.registerHandlers(bus);
    }
}
