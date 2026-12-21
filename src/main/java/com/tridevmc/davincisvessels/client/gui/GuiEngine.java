package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import static com.tridevmc.davincisvessels.client.gui.VesselPanel.text;

public final class GuiEngine extends ComposedUIContainer<ContainerEngine> {
    public GuiEngine(ContainerEngine menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        VesselPanel.open(scope, frame -> frame.panel(ui -> {
            ui.label(() -> text("engine.title"));
            ui.slots(getMenu(), 0, 4, 2);
            ui.inventory(getMenu(), 4);
        }));
    }
}
