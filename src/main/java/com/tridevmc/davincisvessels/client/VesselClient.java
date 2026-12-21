package com.tridevmc.davincisvessels.client;

import com.tridevmc.davincisvessels.DavincisVessels;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = DavincisVessels.ID, dist = Dist.CLIENT)
public final class VesselClient {
    private final PilotKeys controls = new PilotKeys();

    public VesselClient(IEventBus bus) {
        bus.addListener(this::register);
        bus.addListener(HelmRenderer::register);
        bus.addListener(controls::register);
        bus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(DavincisVessels.HELM_MENU.get(), HelmScreen::new);
            event.register(DavincisVessels.SHIP_MENU.get(), ShipScreen::new);
            event.register(DavincisVessels.ANCHOR_MENU.get(), AnchorScreen::new);
            event.register(DavincisVessels.ENGINE_MENU.get(), EngineScreen::new);
        });
        NeoForge.EVENT_BUS.addListener(controls::tick);
        new HullVisibility().register(NeoForge.EVENT_BUS);
    }

    private void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DavincisVessels.VESSEL.get(), HullRenderer::new);
    }
}
