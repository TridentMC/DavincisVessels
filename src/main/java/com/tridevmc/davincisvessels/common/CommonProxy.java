package com.tridevmc.davincisvessels.common;

import com.tridevmc.davincisvessels.common.command.DavincisCommands;
import com.tridevmc.davincisvessels.common.handler.CommonHookContainer;
import com.tridevmc.davincisvessels.common.handler.CommonPlayerTicker;
import com.tridevmc.davincisvessels.common.handler.ConnectionHandler;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class CommonProxy {
    public void registerHandlers(IEventBus bus) {
    }

    public void onSetup(FMLCommonSetupEvent e) {
        NeoForge.EVENT_BUS.register(new CommonPlayerTicker());
        NeoForge.EVENT_BUS.register(new CommonHookContainer());
        NeoForge.EVENT_BUS.register(new ConnectionHandler());

        NeoForge.EVENT_BUS.addListener(DavincisCommands::register);
    }

    public Level getWorld(ResourceKey<Level> dimension) {
        return ServerLifecycleHooks.getCurrentServer().getLevel(dimension);
    }
}
