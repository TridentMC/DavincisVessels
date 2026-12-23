package com.tridevmc.davincisvessels.client;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.client.control.DavincisKeybinds;
import com.tridevmc.davincisvessels.client.control.VesselKeyHandler;
import com.tridevmc.davincisvessels.client.gui.ContainerAnchorPoint;
import com.tridevmc.davincisvessels.client.gui.ContainerEngine;
import com.tridevmc.davincisvessels.client.gui.ContainerHelm;
import com.tridevmc.davincisvessels.client.gui.ContainerVessel;
import com.tridevmc.davincisvessels.client.gui.GuiAnchorPoint;
import com.tridevmc.davincisvessels.client.gui.GuiEngine;
import com.tridevmc.davincisvessels.client.gui.GuiHelm;
import com.tridevmc.davincisvessels.client.gui.GuiVessel;
import com.tridevmc.davincisvessels.client.handler.ClientHookContainer;
import com.tridevmc.davincisvessels.client.render.ModelParachute;
import com.tridevmc.davincisvessels.client.render.RenderParachute;
import com.tridevmc.davincisvessels.client.render.RenderSeat;
import com.tridevmc.davincisvessels.client.render.TileEntityGaugeRenderer;
import com.tridevmc.davincisvessels.client.render.TileEntityHelmRenderer;
import com.tridevmc.davincisvessels.common.CommonProxy;
import com.tridevmc.davincisvessels.common.content.DavincisVesselsContent;
import com.tridevmc.movingworld.client.render.RenderMovingWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

public class ClientProxy extends CommonProxy {

    public final DavincisKeybinds keybinds = new DavincisKeybinds();

    @Override
    public void registerHandlers(IEventBus bus) {
        super.registerHandlers(bus);
        bus.addListener(this.keybinds::register);
        bus.addListener(this::registerRenderers);
        bus.addListener(this::registerLayers);
        bus.addListener(this::registerScreens);
    }

    @Override
    public void onSetup(FMLCommonSetupEvent e) {
        super.onSetup(e);
        NeoForge.EVENT_BUS.register(new ClientHookContainer());
        NeoForge.EVENT_BUS.register(new VesselKeyHandler(this.keybinds));
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        DavincisVesselsContent content = DavincisVesselsMod.CONTENT;
        e.registerEntityRenderer(content.entityVessel, RenderMovingWorld::new);
        e.registerEntityRenderer(content.entityParachute, RenderParachute::new);
        e.registerEntityRenderer(content.entitySeat, RenderSeat::new);
        e.registerBlockEntityRenderer(content.tileGauge, c -> new TileEntityGaugeRenderer());
        e.registerBlockEntityRenderer(content.tileHelm, c -> new TileEntityHelmRenderer());
    }

    private void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(ModelParachute.LAYER, ModelParachute::createLayer);
    }

    private void registerScreens(RegisterMenuScreensEvent e) {
        e.<AbstractContainerMenu, AbstractContainerScreen<AbstractContainerMenu>>register(DavincisVesselsMod.CONTENT.universalContainerType, this::createScreen);
    }

    @SuppressWarnings("unchecked")
    private AbstractContainerScreen<AbstractContainerMenu> createScreen(AbstractContainerMenu container, Inventory inventory, Component title) {
        AbstractContainerScreen<?> screen = switch (container) {
            case ContainerHelm helm -> new GuiHelm(helm, inventory, title);
            case ContainerVessel vessel -> new GuiVessel(vessel, inventory, title);
            case ContainerAnchorPoint anchorPoint -> new GuiAnchorPoint(anchorPoint, inventory, title);
            case ContainerEngine engine -> new GuiEngine(engine, inventory, title);
            default -> throw new IllegalArgumentException("No screen for container " + container.getClass().getName());
        };
        return (AbstractContainerScreen<AbstractContainerMenu>) screen;
    }

    @Override
    public Level getWorld(ResourceKey<Level> dimension) {
        return Minecraft.getInstance().level;
    }
}
