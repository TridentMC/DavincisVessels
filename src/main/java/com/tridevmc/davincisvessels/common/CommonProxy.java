package com.tridevmc.davincisvessels.common;

import com.tridevmc.davincisvessels.common.network.message.VesselHullMessage;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

public class CommonProxy {
    public void registerHandlers(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(VesselHullMessage::track);
    }
}
