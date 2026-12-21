package com.tridevmc.davincisvessels.client;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.client.control.DavincisKeybinds;
import com.tridevmc.davincisvessels.client.control.VesselKeyHandler;
import com.tridevmc.davincisvessels.client.gui.GuiAnchorPoint;
import com.tridevmc.davincisvessels.client.gui.GuiEngine;
import com.tridevmc.davincisvessels.client.gui.GuiHelm;
import com.tridevmc.davincisvessels.client.gui.GuiVessel;
import com.tridevmc.davincisvessels.client.handler.ClientHookContainer;
import com.tridevmc.davincisvessels.client.render.RenderVessel;
import com.tridevmc.davincisvessels.client.render.TileEntityHelmRenderer;
import com.tridevmc.davincisvessels.common.CommonProxy;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientProxy extends CommonProxy {
    public final DavincisKeybinds keybinds = new DavincisKeybinds();
    private final VesselKeyHandler controls = new VesselKeyHandler(keybinds);

    @Override
    public void registerHandlers(IEventBus bus) {
        super.registerHandlers(bus);
        bus.addListener(this::register);
        bus.addListener(TileEntityHelmRenderer::register);
        bus.addListener(keybinds::register);
        bus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(DavincisVesselsMod.CONTENT.containerHelm.get(), GuiHelm::new);
            event.register(DavincisVesselsMod.CONTENT.containerVessel.get(), GuiVessel::new);
            event.register(DavincisVesselsMod.CONTENT.containerAnchorPoint.get(), GuiAnchorPoint::new);
            event.register(DavincisVesselsMod.CONTENT.containerEngine.get(), GuiEngine::new);
        });
        NeoForge.EVENT_BUS.addListener(controls::updateControl);
        new ClientHookContainer().register(NeoForge.EVENT_BUS);
    }

    private void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DavincisVesselsMod.CONTENT.entityVessel.get(), RenderVessel::new);
    }
}
