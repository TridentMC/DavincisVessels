package com.tridevmc.davincisvessels.common;

import com.tridevmc.davincisvessels.common.command.DavincisCommands;
import com.tridevmc.davincisvessels.common.handler.CommonHookContainer;
import com.tridevmc.davincisvessels.common.handler.CommonPlayerTicker;
import com.tridevmc.davincisvessels.common.handler.ConnectionHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

public class CommonProxy {
    public void registerHandlers(IEventBus bus) {
    }

    public void onSetup(FMLCommonSetupEvent e) {
        NeoForge.EVENT_BUS.register(new CommonPlayerTicker());
        NeoForge.EVENT_BUS.register(new CommonHookContainer());
        NeoForge.EVENT_BUS.register(new ConnectionHandler());

        NeoForge.EVENT_BUS.addListener(DavincisCommands::register);
    }
}
